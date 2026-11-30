package com.vaadin.securitystatus.team.explorer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

import com.vaadin.securitystatus.data.Severity;
import com.vaadin.securitystatus.data.VersionNumber;
import com.vaadin.securitystatus.data.model.ExplorerFront.Finding;
import com.vaadin.securitystatus.data.model.ExplorerFront.Line;
import com.vaadin.securitystatus.data.model.ExplorerFront;
import com.vaadin.securitystatus.data.model.ExplorerVersion;

/**
 * The questions the explorer and the release page share, answered without
 * components: the registry of products, the measurement a line is read from,
 * the order and the cap of a group, the two halves the badges answer for,
 * D-205, and the full version a search jumps to. The front door's own
 * questions are in {@link ExplorerAnswer}. Everything here reads
 * {@code data/front.json} and nothing else.
 */
public final class ExplorerRules {

    /** The colours a ring can take, assigned by catalogue order. The palette itself is in the stylesheet. */
    static final int PALETTE = 6;

    /** A group shows at most this many findings and counts the rest, rule 6.6.10. */
    static final int GROUP_CAP = 150;


    private static final Pattern FULL_VERSION = Pattern
            .compile("^(?:vaadin\\s+)?v?(\\d+\\.\\d+\\.\\d+(?:[.\\-]?[a-z]+\\d*)?)$", Pattern.CASE_INSENSITIVE);

    /**
     * One product of the registry. {@code index} is its position in
     * {@code module_names}, which the findings use; {@code optional}, {@code
     * discontinued}, {@code fixed} and {@code switchesShape} come from
     * {@code profile}; {@code place} is its position in the catalogue, once
     * one has placed it.
     */
    public record Product(int index, String name, boolean optional, boolean discontinued, boolean fixed,
            boolean switchesShape, int place) {

        /**
         * The ring colour, from one fixed palette by catalogue order, as the
         * prototype picks it, so the first product is blue whatever the
         * registry order.
         */
        public int ring() {
            return place % PALETTE;
        }

        /** The same product at this position in the catalogue. */
        Product at(int position) {
            return new Product(index, name, optional, discontinued, fixed, switchesShape, position);
        }

        /** A product every application has cannot be turned off, so it has no chip. */
        public boolean switchable() {
            return !fixed;
        }
    }

    /** The state of one side of a line, which its badge shows. */
    public enum LineState {
        VULNERABLE, UNJUDGED, NOT_AFFECTED
    }

    /** A capped group: what is drawn and how many are left out. */
    public record Capped(List<Finding> shown, int more) {
    }

    private ExplorerRules() {
    }

    // The registry

    /** Every product of the registry, in usage order, most widely used first. */
    public static List<Product> products(ExplorerFront front) {
        Optional<ExplorerFront.Profile> profile = front.profile();
        Set<String> optional = new HashSet<>(profile.map(ExplorerFront.Profile::off).orElse(List.of()));
        Set<String> discontinued = new HashSet<>(
                profile.map(ExplorerFront.Profile::discontinued).orElse(List.of()));
        Set<String> fixed = new HashSet<>(profile.map(ExplorerFront.Profile::fixed).orElse(List.of()));
        Optional<String> shape = profile.flatMap(ExplorerFront.Profile::switchesShape);
        var products = new ArrayList<Product>();
        List<String> names = front.moduleNames();
        for (int index = 0; index < names.size(); index++) {
            String name = names.get(index);
            products.add(new Product(index, name, optional.contains(name), discontinued.contains(name),
                    fixed.contains(name), shape.filter(name::equals).isPresent(), index));
        }
        return products;
    }

    /**
     * The findings of the measurement a line is read from: the one without
     * Spring when the Spring Boot starter is off and the line has one, the
     * full one otherwise.
     */
    static List<Finding> findingsOfShape(Line line, boolean springOff) {
        if (!springOff || Boolean.TRUE.equals(line.noSpring()) || line.withoutSpring().isEmpty()) {
            return line.findings();
        }
        var without = new HashSet<>(line.withoutSpring());
        return line.findings().stream().filter(finding -> without.contains(finding.cve())).toList();
    }

    // Groups

    /** Worst first, then by id so the order is stable, rule 6.4.22 without its age step, D-81. */
    static final Comparator<Finding> WORST_FIRST = Comparator
            .comparingInt((Finding finding) -> Severity.rank(finding.severity())).thenComparing(Finding::cve);

    /** A group cut at {@link #GROUP_CAP}, with the remainder counted. */
    public static Capped capped(List<Finding> findings) {
        if (findings.size() <= GROUP_CAP) {
            return new Capped(findings, 0);
        }
        return new Capped(findings.subList(0, GROUP_CAP), findings.size() - GROUP_CAP);
    }

    // Badges

    /** What the other half says: Spring Boot's own findings and the versions Spring Boot pins, D-205. */
    public static LineState springBadge(List<Finding> findings) {
        return worst(findings.stream().filter(ExplorerRules::theirs).toList());
    }

    /** The verdicts that answer a finding. Anything else that is not a risk is not assessed yet. */
    static final Set<String> RULED_OUT = Set.of("not_affected", "configuration", "no_risk", "false_positive",
            "fixed");

    /** The worst state of a set of findings: a named risk, then one nobody judged, then answered. */
    static LineState worst(List<Finding> findings) {
        LineState worst = LineState.NOT_AFFECTED;
        for (Finding finding : findings) {
            LineState state = stateOf(finding);
            if (state.ordinal() < worst.ordinal()) {
                worst = state;
            }
        }
        return worst;
    }

    /** The state one finding gives a release. */
    public static LineState stateOf(Finding finding) {
        String verdict = finding.verdict().orElse("");
        if ("risk".equals(verdict)) {
            return LineState.VULNERABLE;
        }
        return RULED_OUT.contains(verdict) ? LineState.NOT_AFFECTED : LineState.UNJUDGED;
    }

    /**
     * A finding a Vaadin release moves: Vaadin's, on a version the release
     * itself publishes. Without Spring nothing pins anything, so there the
     * package is the whole answer.
     */
    static boolean ours(Finding finding, boolean plain) {
        return "vaadin".equals(finding.owner().orElse("")) && (plain || !Boolean.TRUE.equals(finding.springPins()));
    }

    /** A finding the reader's Spring Boot brings or pins, which no Vaadin release moves. */
    static boolean theirs(Finding finding) {
        String owner = finding.owner().orElse("");
        return "spring-boot".equals(owner) || ("vaadin".equals(owner) && Boolean.TRUE.equals(finding.springPins()));
    }

    // Search

    /**
     * The version a search names in full, {@code 24.9.21}, {@code V24.9.21} or
     * {@code Vaadin 24.9.21}, which is a jump to the release rather than a
     * filter.
     */
    public static Optional<VersionNumber> fullVersion(String query) {
        var matcher = FULL_VERSION.matcher(query.strip());
        return matcher.matches() ? Optional.of(VersionNumber.of(matcher.group(1))) : Optional.empty();
    }

    /**
     * A route whose last hop asked for another version of the package and lost
     * to {@code winner}, when the record names who won: it reaches the
     * resolved copy but does not decide its version, D-288.
     */
    public record Overridden(String by, String asks, Optional<String> winner) {
    }

    /**
     * Whether the step right before the package is a declaration the record
     * says did not win. Only the direct declarer counts: that is the one whose
     * request resolution weighed.
     */
    public static Optional<Overridden> overridden(ExplorerVersion.Route route, List<ExplorerVersion.Declared> declared) {
        List<String> steps = route.steps();
        if (steps.size() < 2) {
            return Optional.empty();
        }
        String parent = steps.get(steps.size() - 2);
        Optional<String> winner = declared.stream().filter(one -> Boolean.TRUE.equals(one.won()))
                .map(ExplorerVersion.Declared::by).flatMap(Optional::stream).findFirst();
        return declared.stream()
                .filter(one -> Boolean.FALSE.equals(one.won()) && one.by().filter(parent::equals).isPresent())
                .flatMap(one -> one.version().stream()).findFirst()
                .map(asks -> new Overridden(parent, asks, winner));
    }

    /** How much of a field shows before "more", the prototype's figure. */
    public static final int BRIEF = 240;

    /** The first sentences of a text, and whether anything was left for "more". */
    public record Brief(String text, boolean cut) {
    }

    /**
     * The first sentences of a field, up to about a paragraph, cut where a
     * sentence ends, or at a word when no sentence ends late enough. The rest
     * is the same text, never rewritten.
     */
    public static Brief brief(String text) {
        String whole = text.strip();
        if (whole.length() <= BRIEF) {
            return new Brief(whole, false);
        }
        int stop = -1;
        int at = whole.indexOf(". ");
        while (at >= 0 && at < BRIEF) {
            stop = at;
            at = whole.indexOf(". ", at + 1);
        }
        if (stop < 60) {
            return new Brief(whole.substring(0, BRIEF).replaceFirst("\\s+\\S*$", ""), true);
        }
        return new Brief(whole.substring(0, stop + 1), true);
    }

    /** A frontend finding, which every application carries inside the framework's bundle. */
    public static boolean frontend(Finding finding) {
        String ecosystem = finding.ecosystem().orElse("");
        return "npm".equals(ecosystem) || "javascript".equals(ecosystem);
    }
}
