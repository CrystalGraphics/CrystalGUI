package com.crystalgui.style.animation;

import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

/**
 * A timeline that follows how far an element is scrolled, as the web's {@code ScrollTimeline}.
 *
 * <pre>{@code
 * ScrollTimeline scroll = new ScrollTimeline(list, AnimationTimeline.Axis.BLOCK);
 * bar.animate(List.of(Keyframe.at(0).set("width", "0%"), Keyframe.at(1).set("width", "100%")), EffectTiming.of(1), scroll);
 * }</pre>
 */
public class ScrollTimeline implements Timeline {

    private final Styleable source;
    private final AnimationTimeline.Axis axis;

    public ScrollTimeline(Styleable source, AnimationTimeline.Axis axis) {
        this.source = source;
        this.axis = axis;
    }

    /** The scroller it follows. */
    public Styleable source() {
        return source;
    }

    public AnimationTimeline.Axis axis() {
        return axis;
    }

    /** How far the source is scrolled, 0 to 100, or null while it cannot scroll. */
    @Nullable
    @Override
    public Double currentTime() {
        double progress = source.timelineProgress(spec(), AnimationRange.NORMAL);
        return Double.isNaN(progress) ? null : Math.max(0, Math.min(1, progress)) * 100d;
    }

    @Override
    public Double duration() {
        return 100d;
    }

    @Override
    public AnimationTimeline spec() {
        return new AnimationTimeline(AnimationTimeline.Kind.SCROLL, "", AnimationTimeline.Scroller.SELF, axis, null, null, source);
    }
}
