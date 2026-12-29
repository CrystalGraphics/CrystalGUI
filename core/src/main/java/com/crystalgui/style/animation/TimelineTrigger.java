package com.crystalgui.style.animation;

import com.crystalgui.style.Styleable;

import java.util.ArrayList;
import java.util.List;

/**
 * A trigger made from Java: what a {@code timeline-trigger} is in CSS. It is active while its timeline is in a range, and
 * the animations added to it play, pause or reset as it activates and deactivates.
 *
 * <pre>{@code
 * TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, Axis.BLOCK, null, null),
 *         AnimationRange.parse("contain"), AnimationRange.parse("cover"));
 * Animation rise = card.animate(effect);
 * seen.addAnimation(rise, AnimationTrigger.Action.PLAY_FORWARDS, AnimationTrigger.Action.PLAY_BACKWARDS);
 * }</pre>
 *
 * <p>The animation is held until the trigger first activates. {@link #activeRange} decides when it stops: with the same
 * range as the activation, it deactivates where it activated.</p>
 */
public final class TimelineTrigger {

    private final Timeline source;
    private final AnimationRange activation, active;
    private final List<Animation> animations = new ArrayList<>();

    /**
     * @param source     what it watches: a scroll, view or document timeline
     * @param activation the range of that timeline that activates it
     * @param active     the range it stays active in once it was; {@link AnimationRange#NORMAL} means the activation range
     */
    public TimelineTrigger(Timeline source, AnimationRange activation, AnimationRange active) {
        this.source = source;
        this.activation = activation;
        this.active = active;
    }

    public Timeline source() {
        return source;
    }

    public AnimationRange activationRange() {
        return activation;
    }

    /** The range it stays active in: the activation range where none of its own was given. */
    public AnimationRange activeRange() {
        return active.equals(AnimationRange.NORMAL) ? activation : active;
    }

    /** The animation does {@code in} as the trigger activates, and {@code out} as it deactivates. */
    public void addAnimation(Animation animation, AnimationTrigger.Action in, AnimationTrigger.Action out) {
        if (!animations.contains(animation)) animations.add(animation);
        animation.trigger(new AnimationTrigger("", in, out, this));
    }

    public void removeAnimation(Animation animation) {
        if (animations.remove(animation)) animation.trigger(null);
    }

    /** The animations it plays. */
    public List<Animation> getAnimations() {
        return List.copyOf(animations);
    }

    /** 1 while active, 0 while not, -1 where the timeline has nothing to say. {@code reference} is the animation's element. */
    int state(boolean wasActive, Styleable reference) {
        AnimationTimeline timeline = source.spec();
        if (timeline.kind() == AnimationTimeline.Kind.AUTO) return 1;
        AnimationRange range = wasActive && !active.equals(AnimationRange.NORMAL) ? active : activation;
        Styleable at = timeline.source() != null ? timeline.source() : reference;
        double progress = at.timelineProgress(timeline, range);
        return Double.isNaN(progress) ? -1 : progress >= 0 && progress <= 1 ? 1 : 0;
    }
}
