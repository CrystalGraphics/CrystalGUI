package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-iteration-event-002.html}. */
final class CssIterationEventPair extends CssPage {

    CssIterationEventPair() {
        super("css/css-animations/animation-iteration-event-002.html",
                "@keyframes anim1 {} @keyframes anim2 {}");
        css("By the time the finite animation ends, the infinite one had identical elapsedTime", () -> {
            UIElement element = addDiv("animation", "1s -4s 8 anim1 paused, 1s -4s infinite anim2 paused");
            frame(16);
            frame(16);
            style(element, "animation-play-state", "running");
            for (int i = 0; i < 100 && heard(element).stream().noneMatch(each -> each.phase() == AnimationPhase.END); i++) frame(100);
            assertFalse(elapsed(element, "anim1").isEmpty());
            assertEquals(elapsed(element, "anim1"), elapsed(element, "anim2"));
        });
    }

    private List<Double> elapsed(UIElement element, String name) {
        List<Double> out = new ArrayList<>();
        for (AnimationEvent each : heard(element)) {
            // The page stops listening at the end: what comes after it in the same frame is not heard
            if (each.phase() == AnimationPhase.END) break;
            if (each.phase() == AnimationPhase.ITERATION && each.name().equals(name)) out.add(each.elapsedTime() / 1000);
        }
        return out;
    }
}
