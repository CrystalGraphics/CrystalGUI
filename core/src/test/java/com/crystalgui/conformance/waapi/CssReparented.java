package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertNotEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-reparented.html}. */
final class CssReparented extends CssPage {

    CssReparented() {
        super("css/css-transitions/transition-reparented.html",
                ".animated-div { margin-left: 100px; transition: margin-left 10s -5s linear }");
        css("When an element is reparented, any CSS Transition on it should be cancelled", () -> {
            UIElement one = addDiv();
            UIElement two = addDiv();
            UIElement target = addTo(one);
            target.addClass("animated-div");
            assertStyle(target, "margin-left", "100px");
            style(target, "margin-left", "200px");
            assertNotEquals("100.0px", styleOf(target, "margin-left"));
            assertNotEquals("200.0px", styleOf(target, "margin-left"));
            two.append(target);
            assertStyle(target, "margin-left", "200px");
        });
    }
}
