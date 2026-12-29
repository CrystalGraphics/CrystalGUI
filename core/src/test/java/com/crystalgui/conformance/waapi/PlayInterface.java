package com.crystalgui.conformance.waapi;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;

final class PlayInterface extends WaapiPage {

    PlayInterface() {
        super("web-animations/interfaces/Animation/play.html");
        test("play() throws when seeking an infinite-duration animation played in reverse", () -> {
            Animation animation = animate(createDiv(), EffectTiming.of(100 * SEC).iterations(Double.POSITIVE_INFINITY),
                    Keyframe.at(0).set("transform", "none"), Keyframe.at(1).set("transform", "translate(10px)"));
            ready(animation);
            animation.currentTime(-5 * SEC);
            animation.playbackRate(-1);
            assertInvalidState(animation::play);
        });
    }
}
