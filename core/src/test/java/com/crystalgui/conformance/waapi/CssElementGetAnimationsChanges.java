package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/Element-getAnimations-dynamic-changes.tentative.html}. */
final class CssElementGetAnimationsChanges extends CssPage {

    CssElementGetAnimationsChanges() {
        super("css/css-animations/Element-getAnimations-dynamic-changes.tentative.html",
                "@keyframes anim1 { to { left: 100px } } @keyframes anim2 { }");
        css("Animations preserve their startTime when changed", () -> {
            UIElement div = addDiv("animation", "anim1 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            double start = animation.startTime(), current = animation.currentTime();
            frame(16);
            style(div, "animation-duration", "200s");
            assertSame(animation, div.getAnimations().get(0));
            assertEquals(start, animation.startTime(), 0);
            assertNotEquals(current, animation.currentTime(), 0);
        });
        css("Updated Animations maintain their order in the list", () -> {
            UIElement div = addDiv("animation", "anim1 100s, anim1 100s");
            List<Animation> before = div.getAnimations();
            style(div, "animation-duration", "200s, 100s");
            assertEquals(before, div.getAnimations());
        });
        css("Only the startTimes of existing animations are preserved", () -> {
            UIElement div = addDiv("animation", "anim1 200s, anim1 100s");
            List<Animation> before = div.getAnimations();
            ready(before.get(0));
            frame(16);
            style(div, "animation", "anim1 100s, anim1 100s, anim1 200s");
            List<Animation> animations = div.getAnimations();
            assertNotSame(before.get(0), animations.get(0));
            assertNotSame(before.get(1), animations.get(0));
            assertSame(before.get(0), animations.get(1));
            assertSame(before.get(1), animations.get(2));
            assertEquals(animations.get(1).startTime(), animations.get(2).startTime());
            assertNull(animations.get(0).startTime());
            ready(animations.get(0));
            assertTrue(animations.get(0).startTime() > animations.get(1).startTime());
        });
        css("Animations are removed from the start of the list while preserving the state of existing Animations", () -> {
            UIElement div = addDiv("animation", "anim1 100s, anim1 100s");
            Animation second = div.getAnimations().get(1);
            ready(second);
            frame(16);
            style(div, "animation-name", "anim1");
            assertEquals(List.of(second), div.getAnimations());
            assertTrue(second.startTime() < timelineTime());
        });
        css("Animation state is preserved when interleaving animations in list", () -> {
            UIElement div = addDiv("animation", "anim1 100s");
            Animation first = div.getAnimations().get(0);
            ready(first);
            frame(16);
            style(div, "animation", "anim1 100s, anim1 100s");
            Animation second = div.getAnimations().get(0);
            ready(second);
            frame(16);
            style(div, "animation", "anim1 100s, anim2 100s, anim1 100s");
            List<Animation> animations = div.getAnimations();
            assertNotSame(first, second);
            assertSame(second, animations.get(0));
            assertSame(first, animations.get(2));
            ready(animations.get(1));
            assertTrue(animations.get(1).startTime() > animations.get(0).startTime());
            assertTrue(animations.get(0).startTime() > animations.get(2).startTime());
        });
    }
}
