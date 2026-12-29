package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

final class PseudoToDisplayNone extends WaapiPage {

    PseudoToDisplayNone() {
        super("web-animations/responsive/animation-on-pseudo-to-display-none.html");
        test("display:none via a CSS animation on a pseudo-element does not cancel the animation.", () -> {
            document.styles().addStylesheet(StyleSheet.parse(
                    "@keyframes vanish { to { opacity: 0; display: none; } }"
                    + " .target { width: 100px; height: 100px; } .target::before { content: \"hello\"; }"
                    + " .target.vanish::before { animation: vanish 1s forwards steps(1, jump-end); }"
                    + " .target.label::before { content: \"world\"; } .target.hide::before { display: none; }"));
            UIElement target = createDiv();
            target.addClass("target");
            frame(0);
            target.addClass("vanish");
            frame(0);
            Animation anim = target.getAnimations(true).get(0);
            assertEquals("vanish", anim.animationName());
            anim.finish();
            assertEquals("opacity when finished", 0f, opacity(anim), 0f);
            assertSame("same animation is still running", anim, document.getAnimations().get(0));
            target.addClass("label");
            frame(0);
            assertEquals("animation alive after style update", 1, document.getAnimations().size());
            assertEquals("opacity after style update", 0f, opacity(anim), 0f);
            target.addClass("hide");
            frame(0);
            assertEquals("display: none on the base style cancels it", 0, document.getAnimations().size());
            target.removeClass("label");
            target.removeClass("hide");
            frame(0);
            assertEquals("removing it restarts the animation", 1, document.getAnimations().size());
            anim = document.getAnimations().get(0);
            assertEquals("vanish", anim.animationName());
            assertEquals("opacity after restart", 1f, opacity(anim), 0f);
            anim.finish();
            assertEquals("opacity after restart and finish", 0f, opacity(anim), 0f);
            anim.cancel();
            frame(0);
            assertEquals("opacity after cancel", 1f, opacity(anim), 0f);
        });
    }

    /** The {@code ::before}'s opacity, as {@code anim} targets it. */
    private float opacity(Animation anim) {
        frame(0);
        return ((UIElement) anim.target()).computedStyle().get(StylePropertyRegistry.OPACITY);
    }
}
