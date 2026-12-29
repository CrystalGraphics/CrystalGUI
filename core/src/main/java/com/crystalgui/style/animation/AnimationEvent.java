package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

/**
 * {@code name}, the {@code @keyframes} running, reached {@code phase}.
 *
 * <pre>{@code
 * card.onAnimation.connect(event -> {
 *     if (event.phase() == AnimationPhase.CANCEL) log(event.name() + " stopped after " + event.elapsedTime() + " ms");
 * });
 * }</pre>
 *
 * @param pseudoElement what animated, when it was not the element itself: {@code ::view-transition-group(card)}
 * @param elapsedTime   how far into the animation's active time the event is, in milliseconds, its delay left out:
 *                      0 as it starts, the whole length as it ends, and at a cancel where it had got to
 */
public record AnimationEvent(String name, AnimationPhase phase, @Nullable String pseudoElement, double elapsedTime) {

    public AnimationEvent(String name, AnimationPhase phase) {
        this(name, phase, null, 0);
    }
}
