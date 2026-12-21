package com.example.lobbyvariations;

import com.crystalgraphics.sequence.CgSequencePlayer;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.style.animation.SequenceTimeline;
import com.crystalgui.ui.dom.UIElement;

import java.util.Arrays;

/** Two subtitles keeping time with a sequence your mod plays: the Java of "Keep time with a sequence". */
public final class HudCue {

    private HudCue() {
    }

    public static SequenceTimeline subtitles(UIElement hud, CgSequencePlayer player, UIElement first, UIElement second) {
        SequenceEffect lines = new SequenceEffect(Arrays.asList(subtitle(first), subtitle(second)),
                EffectTiming.auto().delay(1200));

        SequenceTimeline cue = new SequenceTimeline(hud, player);
        cue.follow(new Animation(lines, AnimationTimeline.AUTO));
        return cue;
    }

    // Each line fades in, holds, and fades out over 1.6 seconds, with 0.2 seconds before the next
    private static KeyframeEffect subtitle(UIElement line) {
        return new KeyframeEffect(line, Arrays.asList(
                Keyframe.at(0).set("opacity", "0"), Keyframe.at(0.12).set("opacity", "1"),
                Keyframe.at(0.88).set("opacity", "1"), Keyframe.at(1).set("opacity", "0")),
                EffectTiming.of(1600).endDelay(200));
    }
}
