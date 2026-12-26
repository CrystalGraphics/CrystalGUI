package com.crystalgui.style.animation;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

/**
 * A timeline that follows an element moving through its scroller's view, as the web's {@code ViewTimeline}.
 *
 * <pre>{@code
 * ViewTimeline seen = new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null);
 * card.animate(effect, seen);     // plays as the card crosses the view, 0 as it enters and 100 as it has left
 * }</pre>
 */
public final class ViewTimeline implements Timeline {

    private final Styleable subject;
    private final AnimationTimeline.Axis axis;
    @Nullable
    private final CssLength insetStart, insetEnd;

    /** @param insetStart how far the view is pulled in at its start, or null for none; likewise the end */
    public ViewTimeline(Styleable subject, AnimationTimeline.Axis axis, @Nullable CssLength insetStart,
                        @Nullable CssLength insetEnd) {
        this.subject = subject;
        this.axis = axis;
        this.insetStart = insetStart;
        this.insetEnd = insetEnd;
    }

    public Styleable subject() {
        return subject;
    }

    public AnimationTimeline.Axis axis() {
        return axis;
    }

    /** The scroll offset, in CSS pixels, where the subject starts to enter the view; null without a scroller. */
    @Nullable
    public Double startOffset() {
        double[] offsets = subject.viewOffsets(spec());
        return offsets == null ? null : offsets[0];
    }

    /** The scroll offset where the subject has left the view; null without a scroller. */
    @Nullable
    public Double endOffset() {
        double[] offsets = subject.viewOffsets(spec());
        return offsets == null ? null : offsets[1];
    }

    /** How far the subject is through the view, 0 to 100, or null while there is no scroller. */
    @Nullable
    @Override
    public Double currentTime() {
        double progress = subject.timelineProgress(spec(), AnimationRange.NORMAL);
        return Double.isNaN(progress) ? null : Math.max(0, Math.min(1, progress)) * 100d;
    }

    @Override
    public Double duration() {
        return 100d;
    }

    @Override
    public AnimationTimeline spec() {
        return new AnimationTimeline(AnimationTimeline.Kind.VIEW, "", AnimationTimeline.Scroller.NEAREST, axis, insetStart,
                insetEnd, subject);
    }
}
