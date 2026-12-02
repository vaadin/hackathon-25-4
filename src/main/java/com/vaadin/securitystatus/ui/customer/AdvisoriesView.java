package com.vaadin.securitystatus.ui.customer;

import static com.vaadin.securitystatus.ui.common.Parts.css;
import static com.vaadin.securitystatus.ui.common.Parts.decorative;
import static com.vaadin.securitystatus.ui.common.Parts.notice;
import static com.vaadin.securitystatus.ui.common.Parts.panelSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Composite;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.badge.Badge;
import com.vaadin.flow.component.badge.BadgeVariant;
import com.vaadin.flow.component.clipboard.Clipboard;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.contextmenu.GridContextMenu;
import com.vaadin.flow.component.grid.contextmenu.GridMenuItem;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.AnchorTarget;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.shared.Tooltip;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParent;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;
import com.vaadin.securitystatus.customer.AdvisoryRules;
import com.vaadin.securitystatus.customer.CveRules;
import com.vaadin.securitystatus.customer.LookupInput;
import com.vaadin.securitystatus.customer.LookupState;
import com.vaadin.securitystatus.data.DataRefreshSignal;
import com.vaadin.securitystatus.data.DataUnreachableException;
import com.vaadin.securitystatus.data.SecurityDataService;
import com.vaadin.securitystatus.data.model.CasesIndex.AdvisoryCatalogEntry;
import com.vaadin.securitystatus.data.model.CasesIndex;
import com.vaadin.securitystatus.ui.common.DataOutageNotice;
import com.vaadin.securitystatus.ui.common.DrawerContent;
import com.vaadin.securitystatus.ui.common.nav.Address;
import com.vaadin.securitystatus.ui.common.nav.QueryFlag;

import jakarta.annotation.security.PermitAll;

/**
 * Every advisory the index carries, worst first, narrowed by one verdict
 * through {@code ?verdict=} and by the words typed over it through
 * {@code ?q=}. A row opens the answer by CVE; its context menu
 * copies the id, opens the advisory's own record, or carries the id to the
 * lookup to be asked about on the reader's version.
 */
@Route("advisories")
@RouteParent(HomeView.class)
@PageTitle("advisories.title")
@PermitAll
public final class AdvisoriesView extends Composite<Div> implements BeforeEnterObserver, DrawerContent {

    /** What the list is drawn from: the index, or nothing when it could not be read. */
    private record Loaded(Optional<CasesIndex> index, List<AdvisoryCatalogEntry> ordered) {
    }

    private final SecurityDataService data;
    private final LookupState lookup;
    private final ValueSignal<String> path = new ValueSignal<>("advisories");
    private final ValueSignal<Optional<String>> verdict = new ValueSignal<>(Optional.empty());
    /** The origin the team's list is narrowed to, held in {@code ?origin}, D-297. */
    private final ValueSignal<Optional<String>> origin = new ValueSignal<>(Optional.empty());
    /** The words typed over the list, held in {@code ?q}, D-285. */
    private final ValueSignal<String> typed = new ValueSignal<>("");
    private final TextField search = new TextField();
    private final Paragraph matching = new Paragraph();
    /** The field and how many rows match, moved as one into the internal shell's left panel. */
    private final Div searchBox = new Div(search, matching);
    private final Grid<AdvisoryCatalogEntry> grid = new Grid<>();
    private final GridContextMenu<AdvisoryCatalogEntry> menu = new GridContextMenu<>(grid);
    private final Nav pills = new Nav();
    /** The origins, a group of the internal shell's left panel only, D-297. */
    private final Nav originPills = new Nav();
    /** Inside the internal shell: the rows carry their Spring Boot mark, D-297. */
    private boolean team;
    private final Paragraph total = new Paragraph();
    private final Span aside = new Span();
    /**
     * The answer's H2 and its aside, which the internal shell drops: its bar
     * already titles the page, and the count under the tip already counts.
     */
    private final H2 title = new H2();
    private final Component heading = AnswerParts.heading(title, aside);
    private final Div outage = new Div();
    /** The index's customer words for the verdicts, as last drawn. */
    private Map<String, String> labels = Map.of();
    /** The index as last drawn, for the lines the Lines column counts. */
    private @Nullable CasesIndex index;
    /** The followed lines each advisory still reaches, drawn only inside the internal shell, D-295. */
    private final Grid.Column<AdvisoryCatalogEntry> linesColumn;
    /** The columns the team can sort by, D-296. */
    private final List<Grid.Column<AdvisoryCatalogEntry>> sortable = new ArrayList<>();

    public AdvisoriesView(SecurityDataService data, DataRefreshSignal refresh, LookupState lookup) {
        this.data = data;
        this.lookup = lookup;
        addClassName("advisories-view");
        pills.addClassName("verdict-pills");
        pills.getElement().setAttribute("aria-label", getTranslation("advisories.pills.label"));
        originPills.addClassName("origin-pills");
        originPills.getElement().setAttribute("aria-label", getTranslation("advisories.origins.label"));
        total.addClassName("advisories-total");
        outage.addClassName("advisories-outage");
        configureSearch();
        linesColumn = configureGrid();
        configureMenu();
        // The prototype's heading, aside and tip as the answer's H2; the view's title stays the
        // trail's leaf and the document's title, D-191.
        title.setText(getTranslation("advisories.heading"));
        var tip = css(new Paragraph(getTranslation("advisories.tip")), "section-tip");
        getContent().add(heading, tip, outage, searchBox, pills, total, grid);

        var generatedAt = refresh.generatedAt();
        Signal<Loaded> loaded = Signal.computed(() -> {
            generatedAt.get();
            return load();
        });
        Signal.effect(this, () -> {
            path.get();
            draw(loaded.get(), verdict.get(), origin.get(), typed.get());
        });
    }

    /**
     * The search field and the verdict pills, moved out of the page into the
     * internal shell's left panel, D-282, D-285. The customer shell never asks,
     * so there they stay above the list. The heading row goes too, H2 and
     * aside, the Lines column comes in, D-295, and the columns sort, D-296.
     */
    @Override
    public Component drawerContent() {
        heading.setVisible(false);
        linesColumn.setVisible(true);
        sortable.forEach(column -> column.setSortable(true));
        team = true;
        grid.getDataProvider().refreshAll();
        return css(new Div(panelSection(getTranslation("advisories.panel.search"), searchBox),
                panelSection(getTranslation("advisories.panel.verdict"), pills),
                panelSection(getTranslation("advisories.panel.origin"), originPills)), "explorer-panel");
    }

    /** The grid of the list, for the tests that read its rows. */
    public Grid<AdvisoryCatalogEntry> grid() {
        return grid;
    }

    GridContextMenu<AdvisoryCatalogEntry> menu() {
        return menu;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        // The list is served at /advisories and, inside the internal shell, at /findings/advisories:
        // its own links keep the address it was opened at, so the team keeps its side panel, D-237.
        path.set(event.getLocation().getPath());
        // Flow keeps this view across the two addresses, so the filters the internal shell took
        // come back into the page at /advisories. Inside the shell they stay in its panel: a pill
        // followed there keeps the same layout, which is not asked for the panel again, D-282.
        // The heading row, the Lines column and the fixed order go back to the customer's list the same way,
        // D-295, D-296.
        if (!event.getLocation().getPath().startsWith("findings/")) {
            heading.setVisible(true);
            linesColumn.setVisible(false);
            sortable.forEach(column -> column.setSortable(false));
            grid.sort(null);
            team = false;
            for (Component filter : List.of(searchBox, pills)) {
                if (filter.getParent().filter(getContent()::equals).isEmpty()) {
                    getContent().addComponentAtIndex(getContent().indexOf(total), filter);
                }
            }
        }
        verdict.set(AdvisoryRules.verdict(Address.first(event.getLocation().getQueryParameters(),
                QueryFlag.VERDICT)));
        // The origin narrows the team's list only, D-297: the customer's ignores the flag.
        origin.set(event.getLocation().getPath().startsWith("findings/")
                ? AdvisoryRules.origin(Address.first(event.getLocation().getQueryParameters(), QueryFlag.ORIGIN))
                : Optional.empty());
        typed.set(Address.first(event.getLocation().getQueryParameters(), QueryFlag.Q).orElse(""));
        search.setValue(typed.peek());
    }

    private Loaded load() {
        try {
            CasesIndex index = data.index();
            return new Loaded(Optional.of(index), AdvisoryRules.ordered(index));
        } catch (DataUnreachableException unreachable) {
            return new Loaded(Optional.empty(), List.of());
        }
    }

    // Drawing

    private void draw(Loaded loaded, Optional<String> asked, Optional<String> from, String words) {
        outage.removeAll();
        pills.removeAll();
        originPills.removeAll();
        boolean reachable = loaded.index().isPresent();
        searchBox.setVisible(reachable);
        matching.setVisible(false);
        pills.setVisible(reachable);
        originPills.setVisible(reachable);
        total.setVisible(reachable);
        aside.setVisible(reachable);
        grid.setVisible(reachable);
        if (!reachable) {
            outage.add(new DataOutageNotice());
            grid.setItems(List.of());
            return;
        }
        CasesIndex index = loaded.index().get();
        List<AdvisoryCatalogEntry> all = loaded.ordered();
        // Each group counts the rows the other group leaves, D-297: the verdicts within the origin chosen,
        // the origins within the verdict chosen.
        List<AdvisoryCatalogEntry> byOrigin = AdvisoryRules.fromOrigin(all, from);
        Map<String, Integer> counts = AdvisoryRules.counts(byOrigin);
        // A verdict no advisory carries has no pill, so it cannot narrow the list either.
        Optional<String> shown = asked.filter(counts::containsKey);
        List<AdvisoryCatalogEntry> filtered = AdvisoryRules.filtered(byOrigin, shown);

        aside.setText(getTranslation("advisories.aside", all.size()));
        List<AdvisoryCatalogEntry> byVerdict = AdvisoryRules.filtered(all, shown);
        originPills.add(originPill(getTranslation("advisories.pill.all"), byVerdict.size(), Optional.empty(),
                from.isEmpty()));
        AdvisoryRules.originCounts(byVerdict).forEach((word, count) -> {
            var pill = originPill(getTranslation("advisories.origin." + word), count, Optional.of(word),
                    from.filter(word::equals).isPresent());
            // The short words complete "Arrives through"; the whole sentence is on hover, D-297.
            Tooltip.forComponent(pill).setText(getTranslation("advisories.origin." + word + ".tip"));
            originPills.add(pill);
        });
        pills.add(pill(getTranslation("advisories.pill.all"), byOrigin.size(), Optional.empty(), shown.isEmpty()));
        counts.forEach((word, count) -> {
            var pill = pill(pillWords(index, word), count, Optional.of(word), shown.filter(word::equals).isPresent());
            // A pill that shortens the label keeps it whole on hover, D-291.
            String full = verdictWords(index, word);
            if (!full.equals(pillWords(index, word))) {
                Tooltip.forComponent(pill).setText(full);
            }
            pills.add(pill);
        });

        // Rule 6.3.11: the total, and under a filter the shown count against it.
        List<String> narrowing = new ArrayList<>();
        shown.ifPresent(word -> narrowing.add(verdictWords(index, word)));
        from.ifPresent(word -> narrowing.add(getTranslation("advisories.origin." + word)));
        total.setText(narrowing.isEmpty() ? getTranslation("advisories.total", all.size())
                : getTranslation("advisories.shown", filtered.size(), all.size(), String.join(", ", narrowing)));

        // The words narrow the list only: the pills and the line above still count without them, D-285.
        List<AdvisoryCatalogEntry> rows = filtered.stream().filter(row -> AdvisoryRules.matches(row, words,
                AdvisoryRules.listed(row).map(word -> verdictWords(index, word)))).toList();
        if (!words.isBlank()) {
            matching.setText(rows.isEmpty() ? getTranslation("advisories.search.none", words.strip())
                    : getTranslation("advisories.search.matches", rows.size(), filtered.size(), words.strip()));
            matching.setVisible(true);
        }

        labels = index.labels();
        this.index = index;
        // Sorted by the column the team picked, D-296, else in the list's own order: the sort is stable.
        grid.setItems(query -> rows.stream().sorted(query.getSortingComparator().orElse((one, other) -> 0))
                .skip(query.getOffset()).limit(query.getLimit()), query -> rows.size());
    }

    /** A pill is a real link writing the flag, so it can be opened in a new tab and the back button undoes it. */
    private Component pill(String text, int count, Optional<String> word, boolean active) {
        var link = new RouterLink(text, AdvisoriesView.class);
        // The count in its own lighter span, as the prototype sets it; passed as text, not a quantity to group.
        link.add(css(new Span(String.valueOf(count)), "pill-count"));
        Address address = address(word, origin.peek(), typed.peek());
        link.setQueryParameters(address.query());
        link.getElement().setAttribute("href", address.href());
        link.addClassName("verdict-pill");
        word.ifPresent(value -> link.addClassName("verdict-" + value));
        if (active) {
            link.addClassName("active");
            link.getElement().setAttribute("aria-current", "true");
        }
        return link;
    }

    /** The list's address: the verdict chosen and the words typed, each left out when there is none. */
    private Address address(Optional<String> word, Optional<String> from, String words) {
        return Address.of(path.peek()).with(QueryFlag.VERDICT, word).with(QueryFlag.ORIGIN, from)
                .with(QueryFlag.Q, Optional.of(words.strip()).filter(text -> !text.isEmpty()));
    }

    /** An origin pill, D-297: a link writing {@code ?origin}, keeping the verdict and the words. */
    private Component originPill(String text, int count, Optional<String> word, boolean active) {
        var link = new RouterLink(text, AdvisoriesView.class);
        link.add(css(new Span(String.valueOf(count)), "pill-count"));
        Address address = address(verdict.peek(), word, typed.peek());
        link.setQueryParameters(address.query());
        link.getElement().setAttribute("href", address.href());
        link.addClassName("origin-pill");
        word.ifPresent(value -> link.addClassName("origin-" + value));
        if (active) {
            link.addClassName("active");
            link.getElement().setAttribute("aria-current", "true");
        }
        return link;
    }

    /** A pill's words: the label, or a shorter form of it where the label crowds the row, D-291. */
    private String pillWords(CasesIndex index, String word) {
        return "configuration".equals(word) ? getTranslation("advisories.pill.configuration") : verdictWords(index, word);
    }

    /** The customer's words for a verdict: the index's label, else our short word for it. */
    private String verdictWords(CasesIndex index, String word) {
        return AdvisoryRules.label(index, word, this::getTranslation).orElseGet(() -> getTranslation("verdict.short." + word));
    }

    // The search

    /**
     * It filters as the reader types, after a pause; the address follows
     * without a navigation, so nothing is redrawn under the caret and the
     * history keeps one entry, as the verdict queue's field does, D-280, D-285.
     */
    private void configureSearch() {
        searchBox.addClassName("advisories-search-box");
        search.addClassName("advisories-search");
        search.setAriaLabel(getTranslation("advisories.search.label"));
        search.setPlaceholder(getTranslation("advisories.search.placeholder"));
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(change -> {
            if (change.isFromClient()) {
                typed.set(change.getValue());
                UI.getCurrentOrThrow().getPage().getHistory()
                        .replaceState(null, address(verdict.peek(), origin.peek(), change.getValue()).href());
            }
        });
        matching.addClassName("advisories-matching");
    }

    // The grid

    private Grid.Column<AdvisoryCatalogEntry> configureGrid() {
        grid.addClassName("advisories-grid");
        // Long package names wrap rather than being cut at the column's width, D-194.
        grid.addThemeVariants(GridVariant.ROW_STRIPES, GridVariant.WRAP_CELL_CONTENT);
        sortable.add(grid.addComponentColumn(this::idCell).setHeader(getTranslation("advisories.col.id")).setKey("id")
                .setAutoWidth(true).setFlexGrow(0).setComparator(AdvisoryRules.BY_ID));
        sortable.add(grid.addComponentColumn(this::severityCell).setHeader(getTranslation("advisories.col.severity"))
                .setKey("severity").setAutoWidth(true).setFlexGrow(0).setComparator(AdvisoryRules.BY_SEVERITY));
        sortable.add(grid.addComponentColumn(this::ownerCell).setHeader(getTranslation("advisories.col.owner"))
                .setKey("owner").setAutoWidth(true).setFlexGrow(0).setComparator(AdvisoryRules.BY_OWNER));
        sortable.add(grid.addComponentColumn(this::packagesCell).setHeader(getTranslation("advisories.col.package"))
                .setKey("package").setFlexGrow(1).setComparator(AdvisoryRules.BY_PACKAGE));
        // Most lines first when sorted descending; a row with no document counts below one with none.
        var lines = grid.addComponentColumn(this::linesCell).setHeader(getTranslation("advisories.col.lines"))
                .setKey("lines").setAutoWidth(true).setFlexGrow(0)
                .setComparator(row -> linesReached(row).map(List::size).orElse(-1))
                .setTooltipGenerator(row -> linesReached(row).filter(reached -> !reached.isEmpty())
                        .map(reached -> String.join(", ", reached)).orElse(null));
        lines.setVisible(false);
        sortable.add(lines);
        sortable.add(grid.addComponentColumn(this::verdictCell).setHeader(getTranslation("advisories.col.verdict"))
                .setKey("verdict").setAutoWidth(true).setFlexGrow(0).setComparator(AdvisoryRules.BY_VERDICT));
        // Sorting is the team's, D-296: the customer's list keeps the prototype's fixed order.
        sortable.forEach(column -> column.setSortable(false));
        grid.addItemClickListener(click -> openCve(click.getItem().cve(), ""));
        return lines;
    }

    /**
     * How many followed lines the advisory still reaches, in a ball, its lines
     * listed on hover. None reached draws nothing, D-295, and neither does an
     * advisory with no document, rule 4.
     */
    private @Nullable Component linesCell(AdvisoryCatalogEntry row) {
        return linesReached(row).filter(reached -> !reached.isEmpty())
                .map(reached -> css(new Span(String.valueOf(reached.size())), "advisory-lines")).orElse(null);
    }

    private Optional<List<String>> linesReached(AdvisoryCatalogEntry row) {
        CasesIndex drawn = index;
        if (drawn == null) {
            return Optional.empty();
        }
        try {
            return data.cve(row.cve()).map(advisory -> CveRules.linesReached(drawn, advisory));
        } catch (DataUnreachableException unreachable) {
            return Optional.empty();
        }
    }

    private Component idCell(AdvisoryCatalogEntry row) {
        return css(new Span(row.cve()), "advisory-id");
    }

    /** Rule 4: no severity the index carries, no element in the cell, rather than an empty one. */
    private @Nullable Component severityCell(AdvisoryCatalogEntry row) {
        return AnswerParts.severity(this, row.severity()).orElse(null);
    }

    /** Whose fix it is, by the fix owner rule of the version screen, D-51: no chip for an owner nobody established. */
    private @Nullable Component ownerCell(AdvisoryCatalogEntry row) {
        return AnswerParts.ownerChip(this, row.fixOwner()).orElse(null);
    }

    /** Every package, one to a line, whole: none is cut at the column's width, D-194. */
    private @Nullable Component packagesCell(AdvisoryCatalogEntry row) {
        if (row.packages().isEmpty()) {
            return null;
        }
        var cell = css(new Div(), "advisory-packages");
        row.packages().forEach(name -> cell.add(new Span(name)));
        // Inside the internal shell, D-297: what the application's Spring Boot brings says so, in the
        // index's own words on hover.
        if (team && AdvisoryRules.from(row, "spring-boot")) {
            var mark = css(new Span(getTranslation("advisories.via.boot")), "advisory-via-boot");
            CasesIndex drawn = index;
            List<String> said = drawn == null ? List.of()
                    : row.origins().stream().map(drawn.originLabels()::get).filter(Objects::nonNull).toList();
            if (!said.isEmpty()) {
                Tooltip.forComponent(mark).setText(String.join(", ", said));
            }
            cell.add(mark);
        }
        return cell;
    }

    /**
     * The listed verdict, the risk one in the error badge and every other in
     * the plain one, then the row's chevron, as the prototype and the home
     * page's recent rows draw them, D-194.
     */
    private @Nullable Component verdictCell(AdvisoryCatalogEntry row) {
        return AdvisoryRules.listed(row).flatMap(word -> chipWords(word).map(words -> {
            var chip = css(new Badge(words), "verdict-chip", "verdict-" + word);
            if ("risk".equals(word)) {
                chip.addThemeVariants(BadgeVariant.ERROR);
            }
            Icon chevron = decorative(VaadinIcon.ANGLE_RIGHT.create(), "advisory-chevron");
            var cell = css(new Span(chip, chevron), "advisory-verdict");
            return (Component) cell;
        })).orElse(null);
    }

    /** The index's label for a verdict, else our short word for one of the closed vocabulary, else nothing. */
    private Optional<String> chipWords(String word) {
        return Optional.ofNullable(labels.get(word))
                .or(() -> "not_current".equals(word) ? Optional.of(getTranslation("verdict.label.not_current"))
                        : Optional.empty())
                .or(() -> AdvisoryRules.VERDICTS.contains(word)
                ? Optional.of(getTranslation("verdict.short." + word)) : Optional.empty());
    }

    // The context menu

    /**
     * Built again for the row it opens on, through the 25.4 dynamic content
     * provider: the record link and the id copied depend on the row, and the
     * clipboard action has to be armed before the click that runs it.
     */
    private void configureMenu() {
        menu.addClassName("advisories-menu");
        menu.setDynamicContentProvider(context -> {
            AdvisoryCatalogEntry row = context.item();
            if (row == null) {
                return false;
            }
            menu.removeAll();
            fill(row);
            return true;
        });
    }

    private void fill(AdvisoryCatalogEntry row) {
        String id = row.cve();
        GridMenuItem<AdvisoryCatalogEntry> copy = menu.addItem(getTranslation("advisories.menu.copy", id));
        copy.addClassName("menu-copy");
        copy.getElement().setAttribute("data-answer", id);
        Clipboard.onClick(copy).writeText(id,
                copied -> notice(getTranslation("advisories.copy.done", id), NotificationVariant.SUCCESS),
                failure -> notice(getTranslation("advisories.copy.failed"), NotificationVariant.ERROR));

        var record = new Anchor(CveRules.recordUrl(id),
                getTranslation("advisories.menu.record", AdvisoryRules.recordHost(id)));
        record.setTarget(AnchorTarget.BLANK);
        record.getElement().setAttribute("rel", "noopener");
        menu.addItem(record).addClassName("menu-record");

        String version = knownVersion();
        menu.addItem(version.isEmpty() ? getTranslation("advisories.menu.ask", id)
                : getTranslation("advisories.menu.askOnVersion", id), click -> openCve(id, version))
                .addClassName("menu-ask");
    }

    /** Opens the answer for the id on the side the list was opened from, the team's or the customer's. */
    private void openCve(String id, String version) {
        // The list's own address says where it was opened: under it, the answer opens the same way.
        String where = path.peek();
        String base = where.substring(0, Math.max(0, where.lastIndexOf("advisories"))) + "cve/";
        UI.getCurrent().navigate(base + id + (version.isEmpty() ? "" : "/" + version));
    }

    /** The version the reader already gave the lookup, beside ids or on its own, or nothing. */
    private String knownVersion() {
        String beside = LookupInput.cleanVersion(lookup.idsVersion().peek());
        return beside.isEmpty() ? LookupInput.cleanVersion(lookup.version().peek()) : beside;
    }
}
