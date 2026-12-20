package com.crystalgui.style.animation;

import com.crystalgui.style.transition.TransitionEngine;
import org.jetbrains.annotations.Nullable;

/**
 * The document's clock, as the web's {@code DocumentTimeline}: milliseconds since its origin.
 *
 * <pre>{@code
 * DocumentTimeline late = new DocumentTimeline(500);       // its time is the clock's, less 500 ms
 * }</pre>
 */
public final class DocumentTimeline implements Timeline {

    private final double originMs;

    public DocumentTimeline() {
        this(0);
    }

    /** One whose time zero is {@code originTime} ms of the clock. */
    public DocumentTimeline(double originTime) {
        this.originMs = originTime;
    }

    @Override
    public Double currentTime() {
        return TransitionEngine.now() / 1e6 - originMs;
    }

    @Nullable
    @Override
    public Double duration() {
        return null;
    }

    @Override
    public AnimationTimeline spec() {
        return AnimationTimeline.AUTO;
    }
}
