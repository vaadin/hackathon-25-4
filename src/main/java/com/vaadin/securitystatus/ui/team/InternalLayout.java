package com.vaadin.securitystatus.ui.team;

import static com.vaadin.securitystatus.ui.common.Parts.css;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.securitystatus.data.DataRefreshSignal;
import com.vaadin.securitystatus.security.Roles;
import com.vaadin.securitystatus.ui.common.AppBar;
import com.vaadin.securitystatus.ui.common.DrawerContent;
import com.vaadin.securitystatus.ui.common.ViewHeading;

import jakarta.annotation.security.RolesAllowed;

/**
 * The shell of the internal routes: a left panel with the destinations, the
 * customer's page first, and under them what the route gives it, the
 * explorer's filter and products, D-237 and D-245; and a bar over the content
 * with the drawer toggle, the page's H1, the trail, the measured chip, the
 * scheme choice and Sign out.
 */
@RolesAllowed(Roles.SECURITY)
public final class InternalLayout extends AppLayout {

    private final Div routeHolder = new Div();
    private final Div drawer = new Div();
    private final Div routePanel = new Div();
    private final DrawerToggle toggle = new DrawerToggle();

    InternalLayout(DataRefreshSignal dataRefresh, AuthenticationContext authentication) {
        addClassName("internal-shell");
        setPrimarySection(Section.DRAWER);

        toggle.setAriaLabel(getTranslation("shell.drawer.toggle"));
        var heading = new ViewHeading();

        var nav = new TeamNavigation();

        var appBar = new AppBar(dataRefresh, authentication);
        addToNavbar(toggle, heading, appBar);

        routePanel.addClassName("internal-route-panel");
        drawer.addClassName("internal-drawer");
        var brand = css(new Div(AppBar.icon(), new Span(getTranslation("shell.brand"))), "internal-brand");
        drawer.add(brand, nav, routePanel);
        addToDrawer(drawer);

        routeHolder.addClassName("internal-route");
        var frame = css(new Div(routeHolder), "internal-frame");
        setContent(frame);
    }

    @Override
    public void showRouterLayoutContent(HasElement content) {
        routeHolder.getElement().removeAllChildren();
        if (content != null) {
            routeHolder.getElement().appendChild(content.getElement());
        }
        routePanel.removeAll();
        if (content instanceof DrawerContent giving) {
            Component panel = giving.drawerContent();
            routePanel.add(panel);
        }
        routePanel.setVisible(routePanel.getComponentCount() > 0);
    }

    @Override
    public void removeRouterLayoutContent(HasElement oldContent) {
        if (oldContent != null) {
            oldContent.getElement().removeFromParent();
        }
    }
}
