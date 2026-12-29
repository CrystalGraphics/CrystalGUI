package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animationevent-types.html}. */
final class CssEventTypes extends CssPage {

    CssEventTypes() {
        super("css/css-animations/animationevent-types.html",
                "@keyframes sample { from { left: 150px } to { left: 0px } }");
        css("animationstart event is instanceof AnimationEvent", () -> {
            UIElement div = addDiv("animation", "sample 2s -1s 2 forwards");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            frame(16);
            frame(16);
            for (AnimationEvent event : heard(div)) {
                if (event.phase() != AnimationPhase.START) continue;
                assertEquals("sample", event.name());
                assertEquals(1 * SEC, event.elapsedTime(), 0);
                assertNull(event.pseudoElement());
                return;
            }
            throw new AssertionError("no START in " + heard(div));
        });
        css("animationend event is instanceof AnimationEvent", () -> {
            UIElement div = addDiv("animation", "sample 2s -1s 2 forwards");
            Animation animation = div.getAnimations().get(0);
            animation.finish();
            frame(16);
            frame(16);
            for (AnimationEvent event : heard(div)) {
                if (event.phase() != AnimationPhase.END) continue;
                assertEquals("sample", event.name());
                assertEquals(4 * SEC, event.elapsedTime(), 0);
                assertNull(event.pseudoElement());
                return;
            }
            throw new AssertionError("no END in " + heard(div));
        });
        css("animationiteration event is instanceof AnimationEvent", () -> {
            UIElement div = addDiv("animation", "sample 2s -1s 2 forwards");
            frame(16);
            frame(1100);
            frame(16);
            AnimationEvent iteration = heard(div).stream().filter(each -> each.phase() == AnimationPhase.ITERATION).findFirst().get();
            assertEquals("sample", iteration.name());
            assertEquals(2 * SEC, iteration.elapsedTime(), 0);
        });
    }
}
