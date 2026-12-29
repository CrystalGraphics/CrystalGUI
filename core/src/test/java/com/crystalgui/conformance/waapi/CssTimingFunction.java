package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/transition-timing-function.html}. */
final class CssTimingFunction extends CssPage {

    CssTimingFunction() {
        super("css/css-transitions/animations/transition-timing-function.html",
                ".box { position: relative; left: 0; height: 100px; width: 100px; margin: 10px; background-color: blue; transition: left 1s linear } .animating > .box { left: 400px }");
        css("Ensure that transition easing functions are properly applied.", () -> {
            UIElement container = addDiv();
            for (String each : List.of("linear", "ease", "ease-in", "ease-out", "ease-in-out", "linear(0, 1, 0)")) {
                UIElement box = addTo(container);
                box.addClass("box");
                style(box, "transition-timing-function", each);
            }
            frame(16);
            frame(16);
            container.addClass("animating");
            List<Animation> all = document.getAnimations();
            assertEquals(6, all.size());
            for (Animation each : all) {
                each.pause();
                each.currentTime(500);
            }
            frame(16);
            String[] expected = {"200px", "321px", "126px", "274px", "200px", "400px"};
            for (int i = 0; i < 6; i++) {
                double px = Double.parseDouble(styleOf(container.children().get(i), "left").replaceAll("[^0-9.]", ""));
                assertEquals(Double.parseDouble(expected[i].replace("px", "")), Math.round(px), 1);
            }
        });
    }
}
