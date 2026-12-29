package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/animations/move-after-transition.html}. */
final class CssMoveAfter extends CssPage {

    CssMoveAfter() {
        super("css/css-transitions/animations/move-after-transition.html",
                "#container { position: relative; width: 400px; height: 100px } #box { position: absolute; width: 100px; height: 100px; background-color: green; transition: transform 300ms linear; transform: translateX(0) } #container.moved #box { transform: translateX(300px) }");
        css("Move after transition.", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement box = addTo(container);
            box.setId("box");
            frame(16);
            frame(16);
            container.addClass("moved");
            styleOf(box, "transform");
            assertEquals(1, document.getAnimations().size());
            assertStyle(box, "transform", "translateX(0px)");
            document.getAnimations().get(0).finish();
            assertStyle(box, "transform", "translateX(300px)");
            style(box, "transition-property", "none");
            style(box, "transform", "translateX(150px)");
            assertEquals(0, box.getAnimations().size());
            assertStyle(box, "transform", "translateX(150px)");
        });
    }
}
