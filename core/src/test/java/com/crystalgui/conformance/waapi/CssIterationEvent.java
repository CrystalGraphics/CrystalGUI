package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/animation-iteration-event-001.html}. */
final class CssIterationEvent extends CssPage {

    CssIterationEvent() {
        super("css/css-animations/animation-iteration-event-001.html",
                "@keyframes anim {}");
        css("Got the expected elapsedTime in the correct order", () -> {
            UIElement element = addDiv("animation", "1s -4s 7 anim paused");
            frame(16);
            frame(16);
            style(element, "animation-play-state", "running");
            for (int i = 0; i < 40; i++) frame(100);
            assertEquals(List.of(5.0, 6.0), elapsed(element, "anim"));
        });
    }

    private List<Double> elapsed(UIElement element, String name) {
        List<Double> out = new ArrayList<>();
        for (AnimationEvent each : heard(element)) {
            if (each.phase() == AnimationPhase.ITERATION && each.name().equals(name)) out.add(each.elapsedTime() / 1000);
        }
        return out;
    }
}
