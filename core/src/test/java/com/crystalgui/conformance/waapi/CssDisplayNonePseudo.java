package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-dont-cancel-pseudo.tentative.html}. */
final class CssDisplayNonePseudo extends CssPage {

    CssDisplayNonePseudo() {
        super("css/css-animations/display-none-dont-cancel-pseudo.tentative.html",
                "@keyframes display-animation { from { margin-left: 100px; display: block } to { margin-left: 200px; display: none } } .target::after { content: ''; margin-left: 50px } .target.animated::after { animation: display-animation 1s forwards }");
        css("A CSS Animation on a pseudo-element animating to \"display: none\" with \"fill: forwards\" remains active after animation completion.", () -> {
            UIElement target = addDiv();
            target.addClass("target");
            UIElement after = after(target);
            assertEquals(0, target.getAnimations(true).size());
            assertStyle(after, "margin-left", "50px");
            target.addClass("animated");
            List<Animation> running = target.getAnimations(true);
            assertEquals(1, running.size());
            frame(0);
            assertStyle(after(target), "margin-left", "100px");
            assertStyle(after(target), "display", "block");
            running.get(0).finish();
            assertEquals(1, target.getAnimations(true).size());
            frame(0);
            assertStyle(after(target), "margin-left", "200px");
            assertStyle(after(target), "display", "none");
        });
    }

    private UIElement after(UIElement target) {
        frame(0);
        for (UIElement child : target.composedChildren()) {
            if (child.generatedFor() == target && child.generatedName().equals("::after")) return child;
        }
        throw new AssertionError("no ::after");
    }
}
