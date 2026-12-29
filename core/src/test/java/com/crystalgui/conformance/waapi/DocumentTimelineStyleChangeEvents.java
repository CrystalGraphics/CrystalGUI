package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class DocumentTimelineStyleChangeEvents extends WaapiPage {

    DocumentTimelineStyleChangeEvents() {
        super("web-animations/interfaces/DocumentTimeline/style-change-events.html");
        test("DocumentTimeline.currentTime does NOT trigger a style change event", () -> noChange(() -> document.timeline().currentTime()));
        test("DocumentTimeline constructor does NOT trigger a style change event", () -> noChange(() -> new DocumentTimeline()));
    }

    /** A covering animation, played after {@code call}: a style change during it would have started a transition. */
    private void noChange(Runnable call) {
        document.styles().addStylesheet(StyleSheet.parse(".a { transition: opacity 100s } .b { opacity: 0.5 }"));
        UIElement div = createDiv();
        div.addClass("a");
        Animation covering = idle(div, EffectTiming.of(100 * SEC));
        ((KeyframeEffect) covering.effect()).keyframes(List.of(Keyframe.of().set("opacity", "0"),
                Keyframe.of().set("opacity", "1")));
        frame(0);
        div.addClass("b");
        call.run();
        covering.play();
        frames(2);
        assertEquals(List.of(covering), div.getAnimations());
    }
}
