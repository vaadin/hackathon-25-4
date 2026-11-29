package com.vaadin.securitystatus.ui.common;

import com.vaadin.flow.component.Component;

/**
 * A route that has something for the left panel of a shell with one. The
 * explorer puts its filter and its products there, as the prototype does, and
 * the verdict queue and the advisory list their filters, D-282. Only the
 * internal shell asks: under the customer shell the filters stay in the page.
 * A route that does not implement this gets no left panel and no toggle.
 */
public interface DrawerContent {

    /** What the left panel holds while this route is shown. */
    Component drawerContent();
}
