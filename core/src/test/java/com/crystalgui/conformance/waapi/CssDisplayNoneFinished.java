package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/display-none-animation-finished.html}. */
final class CssDisplayNoneFinished extends CssPage {

    CssDisplayNoneFinished() {
        super("css/css-animations/display-none-animation-finished.html",
                "@keyframes fade-out { from { display: block; opacity: 1 } to { display: block; opacity: 0 } } .target { display: block } .target.closing { display: none; animation: fade-out var(--dur) }");
        css("CSS animation keeping display:none element visible finishes without canceling", () -> {
            UIElement target = addDiv("--dur", "50ms");
            target.addClass("target");
            List<String> ran = new ArrayList<>();
            frame(16);
            frame(16);
            target.addClass("closing");
            Animation anim = target.getAnimations().get(0);
            assertEquals("fade-out", anim.animationName());
            anim.finished().whenComplete((done, failed) -> ran.add(failed == null ? "finish" : "cancel"));
            frame(16);
            frame(100);
            assertEquals("NONE", styleOf(target, "display").toUpperCase());
            frame(16);
            frame(16);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertEquals(List.of("finish"), ran);
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.END).count());
            assertEquals(0, heard(target).stream().filter(each -> each.phase() == AnimationPhase.CANCEL).count());
        });
        css("On-demand style flush to display:none after CSS animation reaches end does not cancel it", () -> {
            UIElement target = addDiv("--dur", "100s");
            target.addClass("target");
            List<String> ran = new ArrayList<>();
            frame(16);
            frame(16);
            target.addClass("closing");
            Animation anim = target.getAnimations().get(0);
            assertEquals("fade-out", anim.animationName());
            anim.finished().whenComplete((done, failed) -> ran.add(failed == null ? "finish" : "cancel"));
            ready(anim);
            frame(16);
            anim.currentTime(100000);
            assertEquals("NONE", styleOf(target, "display").toUpperCase());
            frame(16);
            frame(16);
            assertEquals(PlayState.FINISHED, anim.playState());
            assertEquals(List.of("finish"), ran);
            assertEquals(1, heard(target).stream().filter(each -> each.phase() == AnimationPhase.END).count());
            assertEquals(0, heard(target).stream().filter(each -> each.phase() == AnimationPhase.CANCEL).count());
        });
    }
}
