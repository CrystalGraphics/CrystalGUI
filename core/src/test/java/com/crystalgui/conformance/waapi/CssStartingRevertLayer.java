package com.crystalgui.conformance.waapi;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/starting-style-revert-layer-cascade.html}. */
final class CssStartingRevertLayer extends CssPage {

    CssStartingRevertLayer() {
        super("css/css-transitions/starting-style-revert-layer-cascade.html",
                ".hidden { display: none } .color-transition { transition: color 100s steps(2, start) } @layer t1-base, t1-override; @layer t1-base { @starting-style { #t1 { color: rgb(0, 0, 255) } } } @layer t1-override { #t1 { color: rgb(0, 128, 0) } @starting-style { #t1 { color: revert-layer } } } @layer t2-base, t2-mid, t2-top; @layer t2-base { @starting-style { #t2 { color: rgb(0, 0, 255) } } } @layer t2-mid { @starting-style { #t2 { color: revert-layer } } } @layer t2-top { #t2 { color: rgb(0, 128, 0) } @starting-style { #t2 { color: revert-layer } } }");
        css("revert-layer inside @starting-style rolls back to a lower layer's @starting-style declaration", () -> {
            UIElement t1 = addDiv();
            t1.setId("t1");
            t1.addClass("color-transition");
            t1.addClass("hidden");
            frame(16);
            frame(16);
            t1.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t1, "color", "rgb(0, 64, 128)");
        });
        css("Chained revert-layer inside @starting-style rolls back through layers to an @starting-style declaration", () -> {
            UIElement t2 = addDiv();
            t2.setId("t2");
            t2.addClass("color-transition");
            t2.addClass("hidden");
            frame(16);
            frame(16);
            t2.removeClass("hidden");
            frame(16);
            frame(16);
            assertStyle(t2, "color", "rgb(0, 64, 128)");
        });
    }
}
