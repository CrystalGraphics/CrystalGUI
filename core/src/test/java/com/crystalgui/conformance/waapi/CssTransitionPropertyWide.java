package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-property-002.html}. */
final class CssTransitionPropertyWide extends CssPage {

    CssTransitionPropertyWide() {
        super("css/css-transitions/transition-property-002.html",
                "");
        css("parse 'none, all'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "none, all");
            assertStyle(div, "transition-property", "");
        });
        css("parse 'all, none'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "all, none");
            assertStyle(div, "transition-property", "");
        });
        css("parse 'foobar'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "foobar");
            assertStyle(div, "transition-property", "foobar");
        });
        css("parse 'all, foobar'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "all, foobar");
            assertStyle(div, "transition-property", "all, foobar");
        });
        css("parse 'foobar, all'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "foobar, all");
            assertStyle(div, "transition-property", "foobar, all");
        });
        css("parse 'inherit'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "inherit");
            assertStyle(div, "transition-property", "padding");
        });
        css("parse 'initial'", () -> {
            UIElement container = addDiv("transition-property", "padding");
            UIElement div = addTo(container, "transition-property", "initial");
            assertStyle(div, "transition-property", "");
        });
    }
}
