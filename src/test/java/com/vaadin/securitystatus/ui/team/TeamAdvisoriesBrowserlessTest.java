package com.vaadin.securitystatus.ui.team;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.SortDirection;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.securitystatus.customer.AdvisoryRules;
import com.vaadin.securitystatus.data.model.CasesIndex.AdvisoryCatalogEntry;
import com.vaadin.securitystatus.security.Roles;
import com.vaadin.securitystatus.ui.customer.AdvisoriesTesting;
import com.vaadin.securitystatus.ui.customer.AdvisoriesView;
import com.vaadin.securitystatus.ui.customer.CveView;

/** The advisories list inside the team's shell, at the address the team registers for it. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@WithMockUser(username = "team", roles = Roles.SECURITY)
class TeamAdvisoriesBrowserlessTest extends AdvisoriesTesting {

    // D-237: inside the internal shell the pills keep the internal address, so the side panel stays
    @Test
    void the_pills_keep_the_internal_address_inside_the_internal_shell() {
        navigate("findings/advisories", AdvisoriesView.class);

        assertThat(pills()).extracting(RouterLink::getHref).first().isEqualTo("findings/advisories");
        assertThat(pills()).extracting(RouterLink::getHref).contains("findings/advisories?verdict=risk");
    }

    // D-246: from the team's list, an answer opens inside the internal shell too
    @Test
    void ask_from_the_internal_list_opens_the_internal_answer() {
        var view = navigate("findings/advisories", AdvisoriesView.class);
        openMenu(view, 0).clickItem("Ask about CVE-2016-1000027");

        assertThat(getCurrentView()).isInstanceOf(CveView.class);
        assertThat(currentLocation()).isEqualTo("findings/cve/CVE-2016-1000027");
    }

    // D-282: inside the internal shell the verdicts sit in the left panel; at /advisories they stay in the page
    @Test
    void the_verdicts_move_to_the_left_panel_inside_the_internal_shell_only() {
        navigate("findings/advisories", AdvisoriesView.class);
        assertThat(inRoutePanel($(Nav.class).withClassName("verdict-pills").single())).isTrue();

        navigate("advisories", AdvisoriesView.class);
        assertThat(inRoutePanel($(Nav.class).withClassName("verdict-pills").single())).isFalse();
    }

    // D-285: the search field sits in the left panel too, and comes back into the page at /advisories
    @Test
    void the_search_moves_to_the_left_panel_inside_the_internal_shell_only() {
        navigate("findings/advisories?q=jackson", AdvisoriesView.class);
        TextField search = $(TextField.class).withClassName("advisories-search").single();
        assertThat(inRoutePanel(search)).isTrue();
        assertThat(search.getValue()).isEqualTo("jackson");
        assertThat(pills()).extracting(RouterLink::getHref).contains("findings/advisories?verdict=risk&q=jackson");

        navigate("advisories", AdvisoriesView.class);
        assertThat(inRoutePanel($(TextField.class).withClassName("advisories-search").single())).isFalse();
    }

    // D-282: a pill followed inside the internal shell keeps the pills in the left panel
    @Test
    void a_pill_followed_inside_the_internal_shell_keeps_the_verdicts_in_the_left_panel() {
        navigate("findings/advisories", AdvisoriesView.class);
        navigate("findings/advisories?verdict=risk", AdvisoriesView.class);

        Nav pills = $(Nav.class).withClassName("verdict-pills").single();
        assertThat(inRoutePanel(pills)).isTrue();
        assertThat(pills.getChildren()).isNotEmpty();
    }

    // ADV-07, D-295: the lines an advisory still reaches, counted and listed on hover, inside the internal shell only
    @Test
    void the_lines_column_counts_the_lines_the_answer_does_not_show_green() {
        var view = navigate("findings/advisories", AdvisoriesView.class);
        var grid = test(view.grid());
        var lines = grid.getColumn("lines");
        int spring = rowOf(view, "CVE-2016-1000027");
        int noDocument = rowOf(view, "CVE-2019-10202");
        int noLine = rowOf(view, "CVE-2019-25028");

        assertThat(lines.isVisible()).isTrue();
        assertThat(((Span) grid.getCellComponent(spring, "lines")).getText()).isEqualTo("2");
        assertThat(lines.getTooltipGenerator().apply(rows(view.grid()).get(spring))).isEqualTo("23.6, 14.14");
        assertThat(grid.getCellComponent(noDocument, "lines")).isNotInstanceOf(Span.class);
        assertThat(lines.getTooltipGenerator().apply(rows(view.grid()).get(noDocument))).isNull();
        assertThat(grid.getCellComponent(noLine, "lines")).isNotInstanceOf(Span.class);
        assertThat(lines.getTooltipGenerator().apply(rows(view.grid()).get(noLine))).isNull();

        var customer = navigate("advisories", AdvisoriesView.class);
        assertThat(customer.grid().getColumnByKey("lines").isVisible()).isFalse();
    }

    // ADV-08, D-296: the team's list sorts by its columns; the customer's keeps its fixed order
    @Test
    void the_team_sorts_the_list_by_its_columns() {
        var view = navigate("findings/advisories", AdvisoriesView.class);
        var grid = test(view.grid());

        grid.sortByColumn("lines", SortDirection.DESCENDING);
        assertThat(grid.getRow(0).cve()).isEqualTo("CVE-2026-45292");

        grid.sortByColumn("verdict", SortDirection.ASCENDING);
        assertThat(AdvisoryRules.listed(grid.getRow(0))).contains("risk");
        assertThat(AdvisoryRules.listed(grid.getRow(grid.size() - 1))).isNotEqualTo(Optional.of("risk"));

        grid.sortByColumn("id", SortDirection.ASCENDING);
        var ids = new ArrayList<String>();
        for (int row = 0; row < grid.size(); row++) {
            ids.add(grid.getRow(row).cve());
        }
        assertThat(ids.indexOf("CVE-2026-8763")).isLessThan(ids.indexOf("CVE-2026-45292"));
        assertThat(ids.getFirst()).startsWith("CVE-");
        assertThat(ids.getLast()).startsWith("GHSA-");

        var customer = navigate("advisories", AdvisoriesView.class);
        assertThat(customer.grid().getColumns()).noneMatch(column -> column.isSortable());
        assertThat(customer.grid().getSortOrder()).isEmpty();
    }

    // ADV-09, D-297: the team narrows the list by origin, and the rows Spring Boot brings say so
    @Test
    void the_origin_pills_narrow_the_team_list_to_what_spring_boot_brings() {
        var view = navigate("findings/advisories?origin=spring-boot", AdvisoriesView.class);
        assertThat(test(view.grid()).size()).isEqualTo(165);
        assertThat(pills()).extracting(RouterLink::getHref).contains("findings/advisories?verdict=risk&origin=spring-boot");
        assertThat($(RouterLink.class).withClassName("origin-pill").withClassName("active").single().getHref())
                .isEqualTo("findings/advisories?origin=spring-boot");
        assertThat(inRoutePanel($(Nav.class).withClassName("origin-pills").single())).isTrue();
        var grid = test(view.grid());
        assertThat(viaBoot((Component) grid.getCellComponent(rowOf(view, "CVE-2016-1000027"), "package"))).isTrue();

        view = navigate("findings/advisories?origin=spring-boot-only", AdvisoriesView.class);
        assertThat(test(view.grid()).size()).isEqualTo(124);

        view = navigate("findings/advisories?origin=vaadin-and-spring-boot", AdvisoriesView.class);
        assertThat(test(view.grid()).size()).isEqualTo(41);

        // D-298: the kits and the components, from the index's modules
        for (var expected : Map.of("kits", 178, "kits-only", 28, "components", 57, "components-only", 4)
                .entrySet()) {
            view = navigate("findings/advisories?origin=" + expected.getKey(), AdvisoriesView.class);
            assertThat(test(view.grid()).size()).as(expected.getKey()).isEqualTo(expected.getValue());
        }

        view = navigate("findings/advisories", AdvisoriesView.class);
        assertThat(viaBoot((Component) test(view.grid()).getCellComponent(rowOf(view, "CVE-2019-10202"), "package")))
                .isFalse();

        var customer = navigate("advisories?origin=spring-boot", AdvisoriesView.class);
        assertThat(test(customer.grid()).size()).isEqualTo(535);
        assertThat(viaBoot((Component) test(customer.grid()).getCellComponent(rowOf(customer, "CVE-2016-1000027"),
                "package"))).isFalse();
        assertThat($(Nav.class).withClassName("origin-pills").all()).isEmpty();
    }

    private static boolean viaBoot(Component cell) {
        return cell.getChildren().anyMatch(child -> child.hasClassName("advisory-via-boot"));
    }

    private static int rowOf(AdvisoriesView view, String id) {
        return rows(view.grid()).stream().map(AdvisoryCatalogEntry::cve).toList().indexOf(id);
    }

    private static boolean inRoutePanel(Component component) {
        for (Component at = component; at != null; at = at.getParent().orElse(null)) {
            if (at instanceof HasStyle styled && styled.hasClassName("internal-route-panel")) {
                return true;
            }
        }
        return false;
    }
}
