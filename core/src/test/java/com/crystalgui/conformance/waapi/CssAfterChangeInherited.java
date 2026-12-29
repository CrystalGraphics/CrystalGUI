package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/after-change-style-inherited.html}. */
final class CssAfterChangeInherited extends CssPage {

    CssAfterChangeInherited() {
        super("css/css-transitions/after-change-style-inherited.html",
                "#t1 :is(.outer, .inner) { transition: color 1000s steps(2, start) } #t1 .outer { color: red } #t1 .inner { color: black } #t1 .outer.green { color: lime } #t1 .outer.green .inner { color: unset } #t2 :is(.outer, .inner) { transition: background-color 1000s steps(2, start) } #t2 .outer { background-color: red } #t2 .inner { background-color: black } #t2 .outer.green { background-color: lime } #t2 .outer.green * { background-color: inherit } #t3 .trans { transition: 1000s steps(2, start); transition-property: color, word-spacing } #t3 .a2 { color: red } #t3 .a3 { color: black } #t3 .a2.green { color: lime } #t3 .a2.green .a3 { color: unset } #t3 .a1 { word-spacing: 17px } #t3 .a3 { word-spacing: 0px } #t3 .a1.wide { word-spacing: 100px } #t3 .a1.wide .a3 { word-spacing: unset } #t4 :is(.outer, .inner) { transition: color 1000s steps(2, start) } #t4 .outer { color: red } #t4 .inner { color: black } #t4 .outer.green { color: lime } #t4 .outer.green .inner { color: unset } @starting-style { #t4 .outer.green { color: pink } } #t5 :is(.outer, .inner) { transition: color 1000s steps(2, start) } #t5 .outer { color: red } #t5 .inner { color: black } #t5 .outer.green { color: lime } #t5 .container { container-type: inline-size } @container (width < 100000px) { #t5 .outer.green .inner { color: unset } }");
        css("Start .inner transition based on inherited after-change color from .outer (lime)", () -> {
            UIElement root = addDiv();
            root.setId("t1");
            UIElement outer = addTo(root);
            outer.addClass("outer");
            UIElement middle = addTo(outer);
            UIElement inner = addTo(middle);
            inner.addClass("inner");
            assertStyle(outer, "color", "rgb(255, 0, 0)");
            assertStyle(inner, "color", "rgb(0, 0, 0)");
            outer.addClass("green");
            assertStyle(outer, "color", "rgb(128, 128, 0)");
            assertStyle(inner, "color", "rgb(0, 128, 0)");
        });
        css("Start .inner transition based on inherited after-change background-color from .outer (lime)", () -> {
            UIElement root = addDiv();
            root.setId("t2");
            UIElement outer = addTo(root);
            outer.addClass("outer");
            UIElement middle = addTo(outer);
            UIElement inner = addTo(middle);
            inner.addClass("inner");
            assertStyle(outer, "background-color", "rgb(255, 0, 0)");
            assertStyle(inner, "background-color", "rgb(0, 0, 0)");
            outer.addClass("green");
            assertStyle(outer, "background-color", "rgb(128, 128, 0)");
            assertStyle(inner, "background-color", "rgb(0, 128, 0)");
        });
        css("Initial computed styles", () -> {
            UIElement root = addDiv();
            root.setId("t3");
            UIElement a1 = addTo(root);
            a1.addClass("trans");
            a1.addClass("a1");
            UIElement pink = addTo(a1);
            style(pink, "color", "pink");
            UIElement a2 = addTo(pink);
            a2.addClass("trans");
            a2.addClass("a2");
            UIElement a3 = addTo(a2);
            a3.addClass("trans");
            a3.addClass("a3");
            assertStyle(a3, "color", "rgb(0, 0, 0)");
            assertStyle(a3, "word-spacing", "0px");
        });
        css("Start inner transitions based on inherited after-change color and word-spacing from two different ancestors", () -> {
            UIElement root = addDiv();
            root.setId("t3");
            UIElement a1 = addTo(root);
            a1.addClass("trans");
            a1.addClass("a1");
            UIElement pink = addTo(a1);
            style(pink, "color", "pink");
            UIElement a2 = addTo(pink);
            a2.addClass("trans");
            a2.addClass("a2");
            UIElement a3 = addTo(a2);
            a3.addClass("trans");
            a3.addClass("a3");
            assertStyle(a3, "color", "rgb(0, 0, 0)");
            assertStyle(a3, "word-spacing", "0px");
            a1.addClass("wide");
            a2.addClass("green");
            assertStyle(a3, "color", "rgb(0, 128, 0)");
            assertStyle(a3, "word-spacing", "50px");
        });
        css("@starting-style rules should not apply to after-change style", () -> {
            UIElement root = addDiv();
            root.setId("t4");
            UIElement outer = addTo(root);
            outer.addClass("outer");
            UIElement middle = addTo(outer);
            UIElement inner = addTo(middle);
            inner.addClass("inner");
            assertStyle(outer, "color", "rgb(255, 0, 0)");
            assertStyle(inner, "color", "rgb(0, 0, 0)");
            outer.addClass("green");
            assertStyle(outer, "color", "rgb(128, 128, 0)");
            assertStyle(inner, "color", "rgb(0, 128, 0)");
        });
        css("@container rules apply to after-change style", () -> {
            UIElement root = addDiv();
            root.setId("t5");
            UIElement outer = addTo(root);
            outer.addClass("outer");
            UIElement middle = addTo(outer);
            middle.addClass("container");
            UIElement inner = addTo(middle);
            inner.addClass("inner");
            assertStyle(outer, "color", "rgb(255, 0, 0)");
            assertStyle(inner, "color", "rgb(0, 0, 0)");
            outer.addClass("green");
            assertStyle(outer, "color", "rgb(128, 128, 0)");
            assertStyle(inner, "color", "rgb(0, 128, 0)");
        });
    }
}
