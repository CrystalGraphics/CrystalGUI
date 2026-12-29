package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-iteration-count-010.html}. */
final class CssIterationCountCss extends CssPage {

    CssIterationCountCss() {
        super("css/css-animations/animation-iteration-count-010.html",
                "@keyframes keyframes { from { background: green } to { background: red } }");
        css("animation-iteration-count: 1;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "1");
            assertStyle(div, "background-color", "transparent");
        });
        css("animation-iteration-count: 2;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "2");
            assertStyle(div, "background-color", "transparent");
        });
        css("animation-iteration-count: 2.1;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "2.1");
            assertStyle(div, "background-color", "green");
        });
        css("animation-iteration-count: 3;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "3");
            assertStyle(div, "background-color", "green");
        });
        css("animation-iteration-count: 4;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "4");
            assertStyle(div, "background-color", "green");
        });
        css("animation-iteration-count: infinite;", () -> {
            UIElement div = addDiv("animation", "1s -2s infinite paused keyframes", "animation-iteration-count", "infinite");
            assertStyle(div, "background-color", "green");
        });
    }
}
