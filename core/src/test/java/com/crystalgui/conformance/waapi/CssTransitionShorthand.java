package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-001.html}. */
final class CssTransitionShorthand extends CssPage {

    CssTransitionShorthand() {
        super("css/css-transitions/transition-001.html",
                "");
        css("parse '1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s");
            assertStyle(div, "transition-property", "all");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '1s 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s 2s");
            assertStyle(div, "transition-property", "all");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse '1s 2s ease-in'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s 2s ease-in");
            assertStyle(div, "transition-property", "all");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse '1s ease-in 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s ease-in 2s");
            assertStyle(div, "transition-property", "all");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse 'ease-in 1s 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "ease-in 1s 2s");
            assertStyle(div, "transition-property", "all");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse '1s width'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s width");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse 'width 1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "width 1s");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '1s width 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s width 2s");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse '1s 2s width ease-in'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s 2s width ease-in");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse '1s ease-in 2s width'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s ease-in 2s width");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse 'width ease-in 1s 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "width ease-in 1s 2s");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "2s");
        });
        css("parse 'width .1s ease-in .2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "width .1s ease-in .2s");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "0.1s");
            assertStyle(div, "transition-timing-function", "ease-in");
            assertStyle(div, "transition-delay", "0.2s");
        });
        css("parse '1s width linear(0, .5 10% 20%, 1, .5 50%, 1) 2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition", "1s width linear(0, .5 10% 20%, 1, .5 50%, 1) 2s");
            assertStyle(div, "transition-property", "width");
            assertStyle(div, "transition-duration", "1s");
            assertStyle(div, "transition-timing-function", "linear(0 0%, 0.5 10%, 0.5 20%, 1 35%, 0.5 50%, 1 100%)");
            assertStyle(div, "transition-delay", "2s");
        });
    }
}
