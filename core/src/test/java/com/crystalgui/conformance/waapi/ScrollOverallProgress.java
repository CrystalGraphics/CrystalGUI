package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.animation.ScrollTimeline;

final class ScrollOverallProgress extends WaapiPage {

    ScrollOverallProgress() {
        super("web-animations/interfaces/Animation/scroll-timeline-overallProgress.tentative.html");
        test("animation.overallProgress reflects the progress of a scroll animation as a number between 0 and 1", () -> {
            UIElement scroller = scroller();
            Animation animation = linked(scroller);
            assertNull(animation.overallProgress());
            animation.play();
            ready(animation);
            assertEquals(0.0, animation.overallProgress(), 0.001);
            scroll(scroller, 0.4f);
            assertEquals(0.4, animation.overallProgress(), 0.01);
        });
        test("animation.overallProgress reflects the overall progress of a scroll with multiple iterations.", () -> {
            UIElement scroller = scroller();
            Animation animation = linked(scroller);
            animation.play();
            ready(animation);
            scroll(scroller, 0.4f);
            assertEquals(0.4, animation.overallProgress(), 0.01);
            animation.effect().updateTiming(EffectTiming.of(1000).iterations(2));
            frame(16);
            assertEquals(0.4, animation.overallProgress(), 0.01);
        });
    }

    private UIElement scroller() {
        UIElement scroller = createDiv();
        inline(scroller, "width", "100px");
        inline(scroller, "height", "100px");
        inline(scroller, "overflow", "scroll");
        UIElement contents = new UIElement();
        inline(contents, "height", "300px");
        inline(contents, "flex-shrink", "0");
        scroller.append(contents);
        frame(0);
        return scroller;
    }

    private Animation linked(UIElement scroller) {
        Animation animation = new Animation(new KeyframeEffect(createDiv(),
                Keyframe.indexed().values("opacity", "0", "1").build(), EffectTiming.of(1000)),
                new ScrollTimeline(scroller, AnimationTimeline.Axis.BLOCK));
        frame(0);
        return animation;
    }

    private void scroll(UIElement scroller, float share) {
        scroller.scrollTo(0f, share * scroller.box().maxScrollTop());
        frame(16);
        frame(16);
    }
}
