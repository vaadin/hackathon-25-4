package com.vaadin.securitystatus.customer;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import com.vaadin.securitystatus.data.Severity;
import com.vaadin.securitystatus.data.model.CasesIndex.AdvisoryCatalogEntry;
import com.vaadin.securitystatus.data.model.CasesIndex;

/**
 * The advisories list without components: the order, the filter and the
 * counts the pills carry.
 */
public final class AdvisoryRules {

    /**
     * The verdicts in the order the prototype offers its filters, what needs
     * attention first and what is settled last, D-192.
     */
    public static final List<String> VERDICTS = List.of("risk", "in_triage", "configuration", "no_risk", "not_affected",
            "false_positive", "fixed", "not_current");

    private AdvisoryRules() {
    }

    /**
     * Every advisory, worst severity first, then by id, rule 6.4.22. The rule
     * puts the oldest first between the two, and the index carries no date an
     * advisory was published, so the id is the whole tie break, D-81.
     */
    public static List<AdvisoryCatalogEntry> ordered(CasesIndex index) {
        var rows = new ArrayList<>(index.advisories().values());
        rows.sort(Comparator.comparingInt((AdvisoryCatalogEntry entry) -> Severity.rank(entry.severity())).thenComparing(AdvisoryCatalogEntry::cve));
        return rows;
    }

    // The orders a column of the team's list sorts by, D-296. Ascending puts the most pressing first and
    // what the index leaves unestablished last; the grid keeps the list's own order between equals.

    /** CVE ids by year, then by number, the oldest first; other ids, GHSA ones, after them by their text. */
    public static final Comparator<AdvisoryCatalogEntry> BY_ID = Comparator
            .comparing((AdvisoryCatalogEntry row) -> cveParts(row.cve()).isEmpty())
            .thenComparing(row -> cveParts(row.cve()).map(parts -> parts[0]).orElse(0L))
            .thenComparing(row -> cveParts(row.cve()).map(parts -> parts[1]).orElse(0L))
            .thenComparing(AdvisoryCatalogEntry::cve);

    private static final Pattern CVE_ID = Pattern.compile("CVE-(\\d{4})-(\\d+)");

    private static Optional<long[]> cveParts(String id) {
        Matcher parts = CVE_ID.matcher(id);
        return parts.matches() ? Optional.of(new long[] { Long.parseLong(parts.group(1)), Long.parseLong(parts.group(2)) })
                : Optional.empty();
    }

    /** Worst severity first, an unknown one last. */
    public static final Comparator<AdvisoryCatalogEntry> BY_SEVERITY = Comparator
            .comparingInt(row -> Severity.rank(row.severity()));

    /** Vaadin's fixes, then the dependencies', then the ones nobody established. */
    public static final Comparator<AdvisoryCatalogEntry> BY_OWNER = Comparator
            .comparingInt(row -> rankIn(List.of("vaadin", "upstream"), row.fixOwner()));

    /** The first package, alphabetically, ignoring case; a row with none last. */
    public static final Comparator<AdvisoryCatalogEntry> BY_PACKAGE = Comparator.comparing(
            row -> row.packages().stream().findFirst().map(name -> name.toLowerCase(Locale.ROOT)).orElse(null),
            Comparator.nullsLast(Comparator.naturalOrder()));

    /** The verdicts in the pills' order, real risk first; a row with none last. */
    public static final Comparator<AdvisoryCatalogEntry> BY_VERDICT = Comparator
            .comparingInt(row -> rankIn(VERDICTS, listed(row)));

    private static int rankIn(List<String> order, Optional<String> word) {
        int rank = word.map(order::indexOf).orElse(-1);
        return rank < 0 ? order.size() : rank;
    }

    /**
     * The origins the team's list narrows to, D-297, in the panel's order:
     * every advisory the Spring Boot an application declares brings, alone or
     * beside Vaadin; those it alone brings; those both bring, so dropping Spring
     * Boot does not drop them; and those Vaadin brings, a Vaadin product that
     * needs Spring included. Spring Boot is the sum of the two after it. Then,
     * from the index's {@code modules}, D-298: what a Vaadin kit brings and what
     * only kits bring, and the same for the commercial components.
     */
    public static final List<String> ORIGINS = List.of("spring-boot", "spring-boot-only", "vaadin-and-spring-boot",
            "vaadin", "kits", "kits-only", "components", "components-only");

    /** The modules that are Vaadin kits, D-298. */
    static final Set<String> KITS = Set.of("control-center-starter", "kubernetes-kit-starter", "sso-kit-starter",
            "vaadin-swing-kit-flow", "vaadin-swing-kit-client", "appsec-kit-starter", "observability-kit-starter");

    /** The modules that are Vaadin's commercial components, D-298. */
    static final Set<String> COMPONENTS = Set.of("vaadin-spreadsheet-flow", "@vaadin/vaadin-charts", "@vaadin/charts",
            "vaadin-classic-components-flow", "@vaadin/react-components-pro");

    /** An origin the address may name: one of {@link #ORIGINS}, else nothing, so every origin is shown. */
    public static Optional<String> origin(Optional<String> asked) {
        return asked.map(String::strip).filter(ORIGINS::contains);
    }

    /** Whether the row arrives by the origin. */
    public static boolean from(AdvisoryCatalogEntry row, String origin) {
        List<String> origins = row.origins();
        boolean boot = origins.contains("spring-boot");
        boolean vaadin = origins.contains("vaadin") || origins.contains("vaadin-spring-only");
        return switch (origin) {
        case "spring-boot" -> boot;
        case "spring-boot-only" -> boot && origins.stream().allMatch("spring-boot"::equals);
        case "vaadin-and-spring-boot" -> boot && vaadin;
        case "vaadin" -> vaadin;
        case "kits" -> brings(row, KITS);
        case "kits-only" -> bringsOnly(row, KITS);
        case "components" -> brings(row, COMPONENTS);
        case "components-only" -> bringsOnly(row, COMPONENTS);
        default -> false;
        };
    }

    private static boolean brings(AdvisoryCatalogEntry row, Set<String> modules) {
        return row.modules().stream().anyMatch(modules::contains);
    }

    private static boolean bringsOnly(AdvisoryCatalogEntry row, Set<String> modules) {
        return !row.modules().isEmpty() && row.modules().stream().allMatch(modules::contains);
    }

    /** The rows the origin leaves, in the order given. */
    public static List<AdvisoryCatalogEntry> fromOrigin(List<AdvisoryCatalogEntry> rows, Optional<String> origin) {
        return origin.map(wanted -> rows.stream().filter(row -> from(row, wanted)).toList()).orElse(rows);
    }

    /** How many rows each origin would show, every origin in the panel's order, a zero included. */
    public static Map<String, Integer> originCounts(List<AdvisoryCatalogEntry> rows) {
        var counts = new LinkedHashMap<String, Integer>();
        ORIGINS.forEach(origin -> counts.put(origin, (int) rows.stream().filter(row -> from(row, origin)).count()));
        return counts;
    }

    /** A verdict the address may name: one of the closed vocabulary, else nothing, so everything is shown. */
    public static Optional<String> verdict(Optional<String> asked) {
        return asked.map(String::strip).filter(VERDICTS::contains);
    }

    /**
     * The verdict a row is listed under: its applicability, except that one
     * still in triage which no current release reports is "not on a current
     * release", as the CVE screen and the prototype read it, D-192.
     */
    public static Optional<String> listed(AdvisoryCatalogEntry row) {
        return row.applicability().map(said -> "in_triage".equals(said) && Boolean.FALSE.equals(row.current())
                ? "not_current" : said);
    }

    /** The rows the filter leaves, in the order given. */
    public static List<AdvisoryCatalogEntry> filtered(List<AdvisoryCatalogEntry> rows, Optional<String> verdict) {
        if (verdict.isEmpty()) {
            return rows;
        }
        return rows.stream().filter(row -> listed(row).equals(verdict)).toList();
    }

    /**
     * Whether a row answers the words typed over the list, D-285: they appear,
     * ignoring case, in its id, its severity, one of its packages, modules or
     * origins, or the words its verdict is listed under. Nothing typed matches
     * every row.
     */
    public static boolean matches(AdvisoryCatalogEntry row, String typed, Optional<String> verdictWords) {
        String wanted = typed.strip().toLowerCase(Locale.ROOT);
        if (wanted.isEmpty()) {
            return true;
        }
        return Stream.of(Stream.of(row.cve()), row.severity().stream(), row.packages().stream(),
                        row.modules().stream(), row.origins().stream(), verdictWords.stream())
                .flatMap(Function.identity())
                .anyMatch(text -> text.toLowerCase(Locale.ROOT).contains(wanted));
    }

    /** How many rows each verdict would show, in the filters' order, only the verdicts present. */
    public static Map<String, Integer> counts(List<AdvisoryCatalogEntry> rows) {
        var counts = new LinkedHashMap<String, Integer>();
        for (String verdict : VERDICTS) {
            int count = (int) rows.stream().filter(row -> listed(row).filter(verdict::equals).isPresent())
                    .count();
            if (count > 0) {
                counts.put(verdict, count);
            }
        }
        return counts;
    }

    /**
     * The catalogue's label for a verdict as published, lower case. The index
     * carries none for `not_current`, so that one is the prototype's own words
     * from the bundle, D-188, D-192.
     */
    public static Optional<String> label(CasesIndex index, String word, Function<String, String> bundle) {
        return Optional.ofNullable(index.labels().get(word))
                .or(() -> "not_current".equals(word) ? Optional.of(bundle.apply("verdict.label.not_current"))
                        : Optional.empty());
    }

    /** Where the advisory's own record lives, and the host a reader recognises it by. */
    public static String recordHost(String id) {
        return URI.create(CveRules.recordUrl(id)).getHost();
    }
}
