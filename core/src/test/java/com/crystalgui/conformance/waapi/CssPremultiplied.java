package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/color-transition-premultiplied.html}. */
final class CssPremultiplied extends CssPage {

    CssPremultiplied() {
        super("css/css-transitions/animations/color-transition-premultiplied.html",
                ".box { width: 100px; height: 100px; margin: 10px; border: 1px solid black; transition: background-color 1s linear } #one { background-color: transparent } #one.changed { background-color: green } #two { background-color: rgba(0, 255, 0, 0) } #two.changed { background-color: rgba(0, 0, 255, 1) }");
        css("Transition from transparent background", () -> {
            UIElement one = addDiv();
            one.setId("one");
            one.addClass("box");
            UIElement two = addDiv();
            two.setId("two");
            two.addClass("box");
            frame(16);
            frame(16);
            one.addClass("changed");
            two.addClass("changed");
            styleOf(one, "background-color");
            List<Animation> all = document.getAnimations();
            assertEquals(2, all.size());
            for (Animation each : all) {
                each.pause();
                each.currentTime(500);
            }
            assertStyle(one, "background-color", "rgba(0, 128, 0, 0.5)");
            assertStyle(two, "background-color", "rgba(0, 0, 255, 0.5)");
        });
    }
}
