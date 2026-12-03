package com.vaadin.securitystatus.data;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.securitystatus.data.model.CaseCatalog;
import com.vaadin.securitystatus.data.model.CasesIndex;
import com.vaadin.securitystatus.data.model.CveAnswer;
import com.vaadin.securitystatus.data.model.ExplorerFront;
import com.vaadin.securitystatus.data.model.ExplorerVersion;
import com.vaadin.securitystatus.data.model.ScanIndex;
import com.vaadin.securitystatus.data.model.VerdictQueue;
import com.vaadin.securitystatus.data.model.VersionAnswer;

/**
 * The only door views and tools have to the published measurements. Every
 * answer comes from the cache.
 *
 * <p>
 * A document every release of the site has, the index for one, is returned as
 * itself. A document per version or per advisory is an {@code Optional}, empty
 * when nobody measured that version or advisory. Any of them throws
 * {@link DataUnreachableException} when there is no cached answer and the site
 * cannot be read.
 */
public class SecurityDataService {

    private static final Logger LOG = LoggerFactory.getLogger(SecurityDataService.class);

    static final Duration INDEX_FRESH_FOR = Duration.ofMinutes(15);
    static final Duration DOCUMENT_FRESH_FOR = Duration.ofHours(6);

    static final String INDEX = "cases/index.json";

    /** How many advisory documents are fetched at once while the cache warms. */
    static final int WARMING_AT_ONCE = 8;

    /** What a version or an advisory id may be made of, so neither can walk out of its directory. */
    private static final Pattern PATH_SEGMENT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._-]{0,99}");

    private final PagesCache cache;
    private final PagesClient client;
    private final DataRefreshSignal refresh;
    private final Executor publisher;
    private final Executor warming;
    private final AtomicReference<Instant> newest = new AtomicReference<>();

    SecurityDataService(PagesCache cache, PagesClient client, DataRefreshSignal refresh, Executor publisher,
            Executor warming) {
        this.cache = cache;
        this.client = client;
        this.refresh = refresh;
        this.publisher = publisher;
        this.warming = warming;
    }

    public CasesIndex index() {
        CasesIndex index = required(INDEX, CasesIndex.class, INDEX_FRESH_FOR);
        // Told from another thread: a view reads this inside the effect that
        // depends on the refresh signal, and an effect must not change a
        // signal it depends on.
        if (noteGeneratedAt(index)) {
            publisher.execute(() -> refresh.publish(index.generatedAt()));
        }
        return index;
    }

    public Optional<VersionAnswer> version(VersionNumber version) {
        return perId("cases/v/", version.toString(), VersionAnswer.class);
    }

    public Optional<CveAnswer> cve(String id) {
        return perId("cases/cve/", id, CveAnswer.class);
    }

    public ScanIndex scanIndex() {
        return required("cases/scan-index.json", ScanIndex.class, DOCUMENT_FRESH_FOR);
    }

    public CaseCatalog cases() {
        return required("cases/cases.json", CaseCatalog.class, DOCUMENT_FRESH_FOR);
    }

    public ExplorerFront explorerFront() {
        return required("data/front.json", ExplorerFront.class, DOCUMENT_FRESH_FOR);
    }

    public Optional<ExplorerVersion> explorerVersion(VersionNumber version) {
        return perId("data/", version.toString(), ExplorerVersion.class);
    }

    public VerdictQueue queue() {
        return required("data/queue.json", VerdictQueue.class, DOCUMENT_FRESH_FOR);
    }

    /**
     * One per release file, streamed from the publisher and never cached or
     * parsed. Empty when the publisher has no such file.
     */
    public Optional<ExportFile> export(VersionNumber version, ExportKind kind) {
        if (!PATH_SEGMENT.matcher(version.toString()).matches()) {
            return Optional.empty();
        }
        String fileName = kind.fileName(version);
        String path = kind.path(version);
        try {
            return client.open(path).map(stream -> new ExportFile(stream.body(), fileName,
                    stream.contentType() == null ? "application/octet-stream" : stream.contentType(),
                    stream.length()));
        } catch (PagesClient.UnreachableException failure) {
            throw new DataUnreachableException(path, failure);
        }
    }

    /**
     * Asks the publisher whether the index moved, whatever the age of the
     * cached one. When {@code generated_at} is another one, every other cached
     * document becomes due for revalidation and every session is told.
     *
     * <p>
     * Runs when the application starts and then on a schedule. It never
     * throws: with the publisher unreachable the cache keeps answering.
     */
    public void revalidate() {
        try {
            CasesIndex index = cache.revalidate(INDEX, CasesIndex.class, INDEX_FRESH_FOR)
                    .orElseThrow(() -> new DataUnreachableException(INDEX, null));
            if (noteGeneratedAt(index)) {
                refresh.publish(index.generatedAt());
            }
        } catch (DataUnreachableException failure) {
            LOG.debug("Nothing to revalidate against", failure);
        }
    }

    /**
     * Asks the publisher again for every document read so far, whatever its
     * age, for a document corrected on the site without a new
     * {@code generated_at}, D-299. Every entry becomes due and is asked with
     * its {@code ETag}, the index now and the rest when next read, the
     * advisories in the background. Nothing is dropped, so a publisher that
     * cannot be reached leaves the cached answers in place.
     *
     * @return the {@code generated_at} of the index the publisher answered,
     *         empty when it could not be reached
     */
    public Optional<Instant> revalidateAll() {
        cache.expireAll();
        try {
            CasesIndex index = cache.revalidate(INDEX, CasesIndex.class, INDEX_FRESH_FOR)
                    .orElseThrow(() -> new DataUnreachableException(INDEX, null));
            if (!cache.reachable()) {
                return Optional.empty();
            }
            if (noteGeneratedAt(index)) {
                refresh.publish(index.generatedAt());
            } else {
                warmAdvisories(index);
            }
            return Optional.of(index.generatedAt());
        } catch (DataUnreachableException failure) {
            LOG.debug("Nothing to revalidate against", failure);
            return Optional.empty();
        }
    }

    /** True when this index carries another {@code generated_at} than the last one seen. */
    private boolean noteGeneratedAt(CasesIndex index) {
        // Trusted as it comes, backwards too: the pipeline owns the clock.
        Instant before = newest.getAndSet(index.generatedAt());
        if (index.generatedAt().equals(before)) {
            return false;
        }
        if (before != null) {
            cache.expireAllExcept(INDEX);
        }
        warmAdvisories(index);
        return true;
    }

    /**
     * Reads every listed advisory's document in the background, so a list that
     * shows something from each of them, the team's Lines column, D-295, finds
     * them in the cache instead of fetching row by row.
     */
    private void warmAdvisories(CasesIndex index) {
        List<String> ids = List.copyOf(index.advisories().keySet());
        warming.execute(() -> {
            var gate = new Semaphore(WARMING_AT_ONCE);
            try (var each = Executors.newVirtualThreadPerTaskExecutor()) {
                for (String id : ids) {
                    gate.acquireUninterruptibly();
                    each.execute(() -> {
                        try {
                            cve(id);
                        } catch (DataUnreachableException failure) {
                            LOG.debug("Not warmed: {}", id, failure);
                        } finally {
                            gate.release();
                        }
                    });
                }
            }
            LOG.debug("Warmed {} advisory documents", ids.size());
        });
    }

    /** Forgets what was read, for a test that needs a cold start. */
    void forget() {
        cache.clear();
        newest.set(null);
    }

    private <T> T required(String path, Class<T> type, Duration timeToLive) {
        return cache.read(path, type, timeToLive).orElseThrow(() -> new DataUnreachableException(path, null));
    }

    private <T> Optional<T> perId(String directory, String id, Class<T> type) {
        if (!PATH_SEGMENT.matcher(id).matches()) {
            return Optional.empty();
        }
        return cache.read(directory + id + ".json", type, DOCUMENT_FRESH_FOR);
    }
}
