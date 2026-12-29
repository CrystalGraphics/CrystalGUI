package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transition-delay-001.html}. */
final class CssTransitionDelays extends CssPage {

    CssTransitionDelays() {
        super("css/css-transitions/transition-delay-001.html",
                "");
        css("parse '10.2s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "10.2s");
            assertStyle(div, "transition-delay", "10.2s");
        });
        css("parse '1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "1s");
            assertStyle(div, "transition-delay", "1s");
        });
        css("parse '0.1s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0.1s");
            assertStyle(div, "transition-delay", "0.1s");
        });
        css("parse '0.01s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0.01s");
            assertStyle(div, "transition-delay", "0.01s");
        });
        css("parse '0.001s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0.001s");
            assertStyle(div, "transition-delay", "0.001s");
        });
        css("parse '0.009s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0.009s");
            assertStyle(div, "transition-delay", "0.009s");
        });
        css("parse '0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0s");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '.0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", ".0s");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '0.0s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0.0s");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '.3s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", ".3s");
            assertStyle(div, "transition-delay", "0.3s");
        });
        css("parse '-5s'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "-5s");
            assertStyle(div, "transition-delay", "-5s");
        });
        css("parse '10200ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "10200ms");
            assertStyle(div, "transition-delay", "10.2s");
        });
        css("parse '1000ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "1000ms");
            assertStyle(div, "transition-delay", "1s");
        });
        css("parse '100ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "100ms");
            assertStyle(div, "transition-delay", "0.1s");
        });
        css("parse '10ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "10ms");
            assertStyle(div, "transition-delay", "0.01s");
        });
        css("parse '9ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "9ms");
            assertStyle(div, "transition-delay", "0.009s");
        });
        css("parse '1ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "1ms");
            assertStyle(div, "transition-delay", "0.001s");
        });
        css("parse '0ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "0ms");
            assertStyle(div, "transition-delay", "0s");
        });
        css("parse '-500ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "-500ms");
            assertStyle(div, "transition-delay", "-0.5s");
        });
        css("parse '1s, 0.1s, 10ms'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "1s, 0.1s, 10ms");
            assertStyle(div, "transition-delay", "1s, 0.1s, 0.01s");
        });
        css("parse 'foobar'", () -> {
            UIElement div = addDiv();
            style(div, "transition-delay", "foobar");
            assertStyle(div, "transition-delay", "");
        });
    }
}
