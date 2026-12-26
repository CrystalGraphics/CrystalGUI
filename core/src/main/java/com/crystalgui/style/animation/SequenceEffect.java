package com.crystalgui.style.animation;

import java.util.List;

/**
 * Effects one after another as one animation: Web Animations Level 2's {@code SequenceEffect}. Each child starts where
 * the one before it ends, its end delay included, so a delay on one pushes back everything after it.
 *
 * <pre>{@code
 * SequenceEffect reward = new SequenceEffect(List.of(
 *         new KeyframeEffect(banner, dropIn, EffectTiming.of(350)),
 *         new KeyframeEffect(coins, count, EffectTiming.of(800)),
 *         new KeyframeEffect(banner, glow, EffectTiming.of(400).endDelay(1500))), EffectTiming.auto());
 * new Animation(reward, AnimationTimeline.AUTO).play();
 * }</pre>
 *
 * <ul>
 *   <li>Its {@link EffectTiming#auto()} duration is the sum of its children's lengths.</li>
 *   <li>A negative delay overlaps a child with the one before; a child that never ends leaves the rest unplayed.</li>
 *   <li>Everything {@link GroupEffect} says of timing, easing and the compositor holds here too.</li>
 * </ul>
 */
public class SequenceEffect extends GroupEffect {

    public SequenceEffect(List<? extends AnimationEffect> children, EffectTiming timing) {
        super(children, timing);
    }

    /** The end time of the child before it: the first starts at 0 (Level 2, §2.9.4.1). */
    @Override
    double startOf(AnimationEffect child) {
        double start = 0;
        for (AnimationEffect each : children) {
            if (each == child) return start;
            start += each.endTime();
        }
        return start;
    }

    /** Where a child added now would start, from 0 (Level 2, §2.9.4.2). */
    @Override
    double intrinsicDuration() {
        double end = 0;
        for (AnimationEffect each : children) end += each.endTime();
        return Math.max(0, end);
    }
}
