package com.vaadin.securitystatus.ui.common;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.HasElement;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.component.html.Table;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;

/**
 * The small builders every view reaches for. {@code addClassName} returns
 * nothing, so without these a component and its class take two lines each
 * time; with them, one.
 */
public final class Parts {

    private Parts() {
    }

    /** The component, carrying these classes. */
    public static <C extends HasStyle> C css(C component, String... classNames) {
        component.addClassNames(classNames);
        return component;
    }

    /** The component, carrying these classes and hidden from screen readers: a mark its words already say. */
    public static <C extends HasStyle & HasElement> C decorative(C component, String... classNames) {
        component.getElement().setAttribute("aria-hidden", "true");
        return css(component, classNames);
    }

    /** A notice shown for a moment, in the variant's colour. */
    public static Notification notice(String text, NotificationVariant variant) {
        var notice = Notification.show(text);
        notice.addThemeVariants(variant);
        return notice;
    }

    /** A paragraph of text with one class: the hints, leads and notes of every screen. */
    public static Paragraph paragraph(String className, String text) {
        return css(new Paragraph(text), className);
    }

    /** One titled group of a left panel's filters, D-282. */
    public static Section panelSection(String heading, Component... content) {
        var section = css(new Section(css(new H2(heading), "explorer-panel-heading")), "panel-section");
        section.add(content);
        return section;
    }

    /** A table of an answer, in the prototype's frame, with its header row. */
    public static Table answerTable(String... headers) {
        var table = css(new Table(), "answer-table", "vaadin-themed-html");
        table.addHeaderRow(headers);
        return table;
    }
}
