package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

import java.util.Arrays;

/** The page's lines on hearing an animation end, compiled so that they stay true. */
final class Endings {

    private Endings() {
    }

    static void hear(Animation fade, UIElement note, Animation next) {
        fade.onFinish.connect(a -> note.removeSelf());       // each time it reaches its end
        fade.onCancel.connect(a -> note.removeSelf());       // when it's cancelled instead
        fade.finished().thenAccept(a -> next.play());        // once, as a CompletionStage<Animation>
    }

    static void leave(UIElement note) {
        note.animate(Arrays.asList(Keyframe.at(1).set("opacity", "0")),
                EffectTiming.of(300).fill(EffectTiming.Fill.FORWARDS));
        note.removeSelf();
    }
}
