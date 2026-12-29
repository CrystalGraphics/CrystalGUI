package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-cascade.html}. */
final class CssStartingCascade extends CssPage {

    CssStartingCascade() {
        super("css/css-transitions/starting-style-cascade.html",
                ".hidden { display: none } .color-transition { transition: color 100s steps(2, start) } @starting-style { #t1 { color: red } } #t1 { color: green } @starting-style { #t2.color-transition { color: lime } } #t2 { color: green } #t3 { color: green } @starting-style { #t3 { color: red } } #t3 > * { color: green } #t4 { color: green } #t4.hidden { color: red } #t4 > * { color: lime } @starting-style { #t4 > * { color: inherit } } #t5 { color: green } @starting-style { #t5 { color: black } } #t5 > * { color: lime } @starting-style { #t5 > * { color: inherit } } #t6 { color: green } @starting-style { #t6 { color: black } } #t6 .color-transition { color: lime } @starting-style { #t6 .color-transition { color: inherit } }");
        css("Overridden @starting-style - order of appearance", () -> {
            UIElement t1 = addDiv();
            t1.setId("t1");
            t1.addClass("color-transition");
            t1.addClass("hidden");
            frame(16);
            frame(16);
            t1.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t1, "color", "rgb(0, 128, 0)");
        });
        css("@starting-style with higher specificity", () -> {
            UIElement t2 = addDiv();
            t2.setId("t2");
            t2.addClass("color-transition");
            t2.addClass("hidden");
            frame(16);
            frame(16);
            t2.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t2, "color", "rgb(0, 192, 0)");
        });
        css("Starting style does not inherit from parent starting style", () -> {
            UIElement t3 = addDiv();
            t3.setId("t3");
            t3.addClass("hidden");
            UIElement child = addTo(t3);
            child.addClass("color-transition");
            frame(16);
            frame(16);
            t3.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(child, "color", "rgb(0, 128, 0)");
        });
        css("Starting style inheriting from parent's after-change style", () -> {
            UIElement t4 = addDiv();
            t4.setId("t4");
            t4.addClass("hidden");
            UIElement child = addTo(t4);
            child.addClass("color-transition");
            assertStyle(t4, "color", "rgb(255, 0, 0)");
            t4.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t4, "color", "rgb(0, 128, 0)");
            assertStyle(child, "color", "rgb(0, 192, 0)");
        });
        css("Starting style inheriting from parent's after-change style while parent transitioning", () -> {
            UIElement t5 = addDiv();
            t5.setId("t5");
            t5.addClass("color-transition");
            t5.addClass("hidden");
            UIElement child = addTo(t5);
            child.addClass("color-transition");
            frame(16);
            frame(16);
            t5.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t5, "color", "rgb(0, 64, 0)");
            assertStyle(child, "color", "rgb(0, 192, 0)");
        });
        css("Starting style inheriting from parent's after-change style while ancestor is transitioning", () -> {
            UIElement t6 = addDiv();
            t6.setId("t6");
            t6.addClass("color-transition");
            t6.addClass("hidden");
            UIElement middle = addTo(t6);
            UIElement leaf = addTo(middle);
            leaf.addClass("color-transition");
            frame(16);
            frame(16);
            t6.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t6, "color", "rgb(0, 64, 0)");
            assertStyle(middle, "color", "rgb(0, 64, 0)");
            assertStyle(leaf, "color", "rgb(0, 192, 0)");
        });
    }
}
