package com.vaadin.securitystatus.team.assistant;

import java.time.Clock;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.ListIterator;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

import com.vaadin.flow.component.ai.provider.LLMProvider.LLMRequest;
import com.vaadin.flow.component.ai.provider.LLMProvider.ToolSpec;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.shared.SharedValueSignal;

/**
 * The last exchanges of every assistant surface, for the diagnostics view: the
 * prompts as they went out, each tool call with its arguments and outcome, and
 * how each turn ended. Kept in memory, the newest {@value #KEEP} entries.
 *
 * <p>
 * Attachments are recorded by name and size only, never by content.
 */
@Component
public class AssistantTail {

    /** How many entries are kept. */
    public static final int KEEP = 200;

    /** How much of one text is kept. */
    static final int TEXT_LIMIT = 2000;

    /** How much of one part of a request is kept: a system prompt with its schema fits. */
    static final int SENT_LIMIT = 20_000;

    /** What an entry records. */
    public enum Kind {
        /** A prompt, as the interceptor saw it go out. */
        PROMPT,
        /** A tool call with its arguments, answered. */
        TOOL,
        /** A tool call the tool refused, with the sentence the model was given. */
        REFUSAL,
        /** A turn that ended with an answer. */
        ANSWER,
        /** A turn that ended with an error. */
        FAILURE
    }

    /**
     * One line of the tail, numbered in the order recorded. {@code surface} is
     * chat, grid or form. A prompt carries what went to the model once the
     * provider has sent it, D-283.
     */
    public record Entry(long number, Instant at, String surface, String user, Kind kind, String text,
            @Nullable Sent sent) {
    }

    /**
     * What one request gave the model: the system prompt, the context of the
     * turn, the tools it could call, the message and the names of its
     * attachments. The earlier turns the provider keeps and sends again are
     * not part of it.
     */
    public record Sent(String system, String context, List<String> tools, String message, List<String> attachments) {

        static Sent of(LLMRequest request) {
            List<String> tools = Stream.concat(request.explicitTools().stream().map(ToolSpec::getName),
                    Arrays.stream(request.tools()).map(tool -> tool.getClass().getSimpleName())).toList();
            List<String> attachments = request.attachments().stream()
                    .map(file -> file.name() + ", " + file.mimeType() + ", " + file.data().length + " bytes").toList();
            return new Sent(cut(request.systemPrompt(), SENT_LIMIT), cut(request.sessionContext(), SENT_LIMIT), tools,
                    cut(request.userMessage(), SENT_LIMIT), attachments);
        }
    }

    private final Clock clock;
    private final LinkedList<Entry> entries = new LinkedList<>();
    private final SharedValueSignal<Long> newestSignal = new SharedValueSignal<>(Long.class);
    private long recorded;

    public AssistantTail(Clock clock) {
        this.clock = clock;
        newestSignal.set(0L);
    }

    public void record(String surface, String user, Kind kind, String text) {
        long number;
        synchronized (entries) {
            number = ++recorded;
            entries.addLast(new Entry(number, clock.instant(), surface, user, kind, cut(text, TEXT_LIMIT), null));
            while (entries.size() > KEEP) {
                entries.removeFirst();
            }
        }
        newestSignal.update(current -> Math.max(current, number));
    }

    /**
     * What the provider sent for the newest prompt of this surface and user
     * that carries nothing yet. The interceptor records the prompt just before
     * the provider is called, so that is the one it belongs to.
     */
    public void sent(String surface, String user, LLMRequest request) {
        Sent sent = Sent.of(request);
        synchronized (entries) {
            ListIterator<Entry> back = entries.listIterator(entries.size());
            while (back.hasPrevious()) {
                Entry entry = back.previous();
                if (entry.kind() == Kind.PROMPT && entry.surface().equals(surface) && entry.user().equals(user)) {
                    if (entry.sent() == null) {
                        back.set(new Entry(entry.number(), entry.at(), surface, user, Kind.PROMPT, entry.text(), sent));
                    }
                    return;
                }
            }
        }
    }

    private static String cut(String text, int limit) {
        return text.length() > limit ? text.substring(0, limit) + "…" : text;
    }

    /**
     * The number of the newest entry as a signal every session may read, so a
     * view showing the tail redraws when an entry arrives.
     */
    public Signal<Long> newestSignal() {
        return newestSignal.asReadonly();
    }

    /** The number of the newest entry, 0 before the first. */
    public long newest() {
        synchronized (entries) {
            return recorded;
        }
    }

    /** Every kept entry, oldest first. */
    public List<Entry> entries() {
        synchronized (entries) {
            return List.copyOf(entries);
        }
    }
}
