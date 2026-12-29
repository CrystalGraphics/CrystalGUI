package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-transitions/transitions-retarget.html}. */
final class CssRetarget extends CssPage {

    CssRetarget() {
        super("css/css-transitions/transitions-retarget.html",
                "#element { transition: transform 2000ms; transition-timing-function: linear }");
        css("Retargeting a transition should cause the old transition to be cancelled", () -> {
            UIElement element = addDiv();
            element.setId("element");
            styleOf(element, "transform");
            style(element, "transform", "rotateX(180deg)");
            assertEquals(1, element.getAnimations().size());
            Animation animation = element.getAnimations().get(0);
            ready(animation);
            assertEquals(1, element.getAnimations().size());
            assertSame(animation, element.getAnimations().get(0));
            style(element, "transform", "rotateX(360deg)");
            assertEquals(1, element.getAnimations().size());
            assertNotSame(animation, element.getAnimations().get(0));
        });
    }
}
