package com.vaadin.securitystatus.ui.team;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.html.Nav;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.RouterLink;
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

    private static boolean inRoutePanel(Component component) {
        for (Component at = component; at != null; at = at.getParent().orElse(null)) {
            if (at instanceof HasStyle styled && styled.hasClassName("internal-route-panel")) {
                return true;
            }
        }
        return false;
    }
}
