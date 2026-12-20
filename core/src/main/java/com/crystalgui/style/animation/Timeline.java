package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

/**
 * What an animation's progress follows: the document's clock, or a scroll position. The web's {@code AnimationTimeline}.
 *
 * <pre>{@code
 * ScrollTimeline list = new ScrollTimeline(scroller, AnimationTimeline.Axis.BLOCK);
 * Animation bar = progress.animate(effect, list);        // grows as the list scrolls
 * Double percent = list.currentTime();                   // 0 to 100, null while the list cannot scroll
 * }</pre>
 */
public interface Timeline {

    /** Milliseconds for the document's clock, a percentage (0 to 100) for a scroll or view timeline; null when inactive. */
    @Nullable
    Double currentTime();

    /** Null for the document's clock, 100 for the others. */
    @Nullable
    Double duration();

    /** What the engine reads. */
    AnimationTimeline spec();
}
