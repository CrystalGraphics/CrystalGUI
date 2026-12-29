package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-contents-animates.html}. */
final class CssDisplayContents extends CssPage {

    CssDisplayContents() {
        super("css/css-animations/display-contents-animates.html",
                "@keyframes display1 { 0% { visibility: visible } 100% { visibility: hidden } } .animate1 { animation: display1 1s infinite }");
        css("Animations inside of display:contents should work properly.", () -> {
            UIElement outer = addDiv("visibility", "hidden", "display", "contents");
            UIElement inner = addTo(outer);
            frame(16);
            outer.addClass("animate1");
            frame(16);
            frame(16);
            assertStyle(inner, "visibility", "visible");
            assertEquals(1, heard(outer).stream().filter(each -> each.phase() == AnimationPhase.START).count());
        });
    }
}
