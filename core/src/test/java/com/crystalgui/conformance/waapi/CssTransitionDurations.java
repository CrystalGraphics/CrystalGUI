package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-duration-001.html}. */
final class CssTransitionDurations extends CssPage {

    CssTransitionDurations() {
        super("css/css-transitions/transition-duration-001.html",
                "");
        css("parse '10.2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "10.2s");
            assertStyle(div, "transition-duration", "10.2s");
        });
        css("parse '1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "1s");
            assertStyle(div, "transition-duration", "1s");
        });
        css("parse '0.1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0.1s");
            assertStyle(div, "transition-duration", "0.1s");
        });
        css("parse '0.01s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0.01s");
            assertStyle(div, "transition-duration", "0.01s");
        });
        css("parse '0.001s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0.001s");
            assertStyle(div, "transition-duration", "0.001s");
        });
        css("parse '0.009s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0.009s");
            assertStyle(div, "transition-duration", "0.009s");
        });
        css("parse '0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0s");
            assertStyle(div, "transition-duration", "0s");
        });
        css("parse '.0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", ".0s");
            assertStyle(div, "transition-duration", "0s");
        });
        css("parse '0.0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0.0s");
            assertStyle(div, "transition-duration", "0s");
        });
        css("parse '.3s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", ".3s");
            assertStyle(div, "transition-duration", "0.3s");
        });
        css("parse '-5s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "-5s");
            assertStyle(div, "transition-duration", "");
        });
        css("parse '10200ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "10200ms");
            assertStyle(div, "transition-duration", "10.2s");
        });
        css("parse '1000ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "1000ms");
            assertStyle(div, "transition-duration", "1s");
        });
        css("parse '100ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "100ms");
            assertStyle(div, "transition-duration", "0.1s");
        });
        css("parse '10ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "10ms");
            assertStyle(div, "transition-duration", "0.01s");
        });
        css("parse '9ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "9ms");
            assertStyle(div, "transition-duration", "0.009s");
        });
        css("parse '1ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "1ms");
            assertStyle(div, "transition-duration", "0.001s");
        });
        css("parse '0ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "0ms");
            assertStyle(div, "transition-duration", "0s");
        });
        css("parse '-500ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "-500ms");
            assertStyle(div, "transition-duration", "");
        });
        css("parse '1s, 0.1s, 10ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "1s, 0.1s, 10ms");
            assertStyle(div, "transition-duration", "1s, 0.1s, 0.01s");
        });
        css("parse 'foobar'", () -> {
            UIElement div = addDiv();
            style(div, "transition-duration", "foobar");
            assertStyle(div, "transition-duration", "");
        });
    }
}
