package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class Timelines extends WaapiPage {

    Timelines() {
        super("web-animations/timing-model/timelines/timelines.html");
        test("Timeline time increases once per animation frame", () -> {
            double start = timelineTime();
            assertTime(start, timelineTime());
            frame(16);
            assertTrue("increases between frames", timelineTime() > start);
        });
        test("Runs finished promise before animation events", () -> {
            document.styles().addStylesheet(StyleSheet.parse(
                    "@keyframes opacity-animation { from { opacity: 0 } to { opacity: 1 } } .a { animation: opacity-animation 1ms }"));
            UIElement div = createDiv();
            div.addClass("a");
            List<String> heard = new ArrayList<>();
            div.onAnimation.connect(event -> {
                Animation anim = div.getAnimations().isEmpty() ? null : div.getAnimations().get(0);
                boolean before = anim == null || done(event.phase() == AnimationPhase.START ? anim.ready() : anim.finished());
                heard.add(event.phase() + (before ? " after its promise" : " before its promise"));
            });
            frames(4);
            assertEquals(List.of("START after its promise", "END after its promise"), heard);
        });
        leaveOut("Timeline time increases once per animation frame in an iframe");
        leaveOut("Timeline time should be the same for all RAF callbacks in an animation frame");
        leaveOut("Performs a microtask checkpoint after updating timelines");
    }
}
