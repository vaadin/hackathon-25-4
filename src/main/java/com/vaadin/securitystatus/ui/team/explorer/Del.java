package com.vaadin.securitystatus.ui.team.explorer;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HtmlContainer;
import com.vaadin.flow.component.Tag;

/** The {@code <del>} element, for a route whose version lost to another, D-288. */
@Tag("del")
final class Del extends HtmlContainer {

    Del(Component... content) {
        add(content);
    }
}
