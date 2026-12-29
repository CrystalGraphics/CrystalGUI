package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-property-001.html}. */
final class CssTransitionProperty extends CssPage {

    CssTransitionProperty() {
        super("css/css-transitions/transition-property-001.html",
                "");
        css("parse 'none'", () -> {
            UIElement div = addDiv();
            style(div, "transition-property", "none");
            assertStyle(div, "transition-property", "none");
        });
        css("parse 'all'", () -> {
            UIElement div = addDiv();
            style(div, "transition-property", "all");
            assertStyle(div, "transition-property", "all");
        });
        css("parse 'width'", () -> {
            UIElement div = addDiv();
            style(div, "transition-property", "width");
            assertStyle(div, "transition-property", "width");
        });
        css("parse 'all, width'", () -> {
            UIElement div = addDiv();
            style(div, "transition-property", "all, width");
            assertStyle(div, "transition-property", "all, width");
        });
        css("parse 'width, all'", () -> {
            UIElement div = addDiv();
            style(div, "transition-property", "width, all");
            assertStyle(div, "transition-property", "width, all");
        });
    }
}
