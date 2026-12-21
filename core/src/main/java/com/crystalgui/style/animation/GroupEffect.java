package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Effects timed together, each on its own element, as one animation: Web Animations Level 2's {@code GroupEffect}.
 * Its children all start with it, each from its own delay, and its timing (delay, iterations, direction, easing, rate)
 * moves them all, so one {@code play()}, {@code pause()} or {@code reverse()} drives a whole entrance.
 *
 * <pre>{@code
 * GroupEffect entrance = new GroupEffect(List.of(
 *         new KeyframeEffect(title, fadeIn, EffectTiming.of(300)),
 *         new KeyframeEffect(card, slideUp, EffectTiming.of(400).delay(100)),
 *         new KeyframeEffect(button, popIn, EffectTiming.of(250).delay(300))), EffectTiming.auto());
 * Animation shown = new Animation(entrance, AnimationTimeline.AUTO);
 * shown.play();                                  // the three as one
 * shown.reverse();                               // later: all three back, the last one first
 * }</pre>
 *
 * One after another is a {@link SequenceEffect}. Groups nest: a child can be a group of its own.
 *
 * <ul>
 *   <li>{@link EffectTiming#auto()} lasts until its last child ends. A shorter duration cuts the children off there.</li>
 *   <li>The group's {@code fill} holds only children still playing when it ends. One that has ended by then, even
 *       with the group, needs a {@code forwards} fill of its own to stay at its end.</li>
 *   <li>Each child's time is the group's, eased by the group: an easing that overshoots, such as a {@code spring()},
 *       runs its children's time past their ends and back, so one ending with the group shows its after phase for
 *       that while, nothing with {@code fill: none}.</li>
 *   <li>A child plays on the compositor only while every group above it moves time evenly (no easing, one iteration,
 *       forwards) and fills each side the child fills. Otherwise its own thread plays it.</li>
 *   <li>Its children are fixed once it plays: a child added after that plays from the next {@code play()}.</li>
 * </ul>
 */
public class GroupEffect extends AnimationEffect {

    final List<AnimationEffect> children = new ArrayList<>();

    public GroupEffect(List<? extends AnimationEffect> children, EffectTiming timing) {
        super(timing);
        for (AnimationEffect child : children) adopt(child, this.children.size());
    }

    /** Its children, in order. */
    public List<AnimationEffect> children() {
        return Collections.unmodifiableList(children);
    }

    @Nullable
    public AnimationEffect firstChild() {
        return children.isEmpty() ? null : children.get(0);
    }

    @Nullable
    public AnimationEffect lastChild() {
        return children.isEmpty() ? null : children.get(children.size() - 1);
    }

    /** Adds {@code effects} after its children, each taken out of any group it was in. */
    public GroupEffect append(AnimationEffect... effects) {
        for (AnimationEffect each : effects) adopt(each, children.size());
        fireChanged();
        return this;
    }

    /** Adds {@code effects} before its children, in the order given. */
    public GroupEffect prepend(AnimationEffect... effects) {
        List<AnimationEffect> list = Arrays.asList(effects);
        for (int i = list.size() - 1; i >= 0; i--) adopt(list.get(i), 0);
        fireChanged();
        return this;
    }

    private void adopt(AnimationEffect child, int at) {
        for (GroupEffect above = this; above != null; above = above.parent) {
            if (above == child) throw new IllegalArgumentException("a group cannot hold itself");
        }
        if (child.parent != null) child.parent.children.remove(child);
        child.parent = this;
        children.add(Math.min(at, children.size()), child);
    }

    /**
     * Where {@code child} starts in the group's own time, in milliseconds: 0 for every child of a group (Level 2,
     * §2.9.2).
     */
    double startOf(AnimationEffect child) {
        return 0;
    }

    /** The largest end time among its children, from 0 (Level 2, §2.9.3). */
    @Override
    double intrinsicDuration() {
        double end = 0;
        for (AnimationEffect child : children) end = Math.max(end, startOf(child) + child.endTime());
        return end;
    }
}
