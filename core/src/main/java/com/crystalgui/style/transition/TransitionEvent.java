package com.crystalgui.style.transition;

import org.jetbrains.annotations.Nullable;

/**
 * {@code property}, as CSS names it ({@code background-color}), has a transition that reached {@code phase}.
 *
 * <pre>{@code
 * card.onTransition.connect(event -> {
 *     if (event.phase() == TransitionPhase.CANCEL) log(event.property() + " stopped after " + event.elapsedTime() + " ms");
 * });
 * }</pre>
 *
 * @param pseudoElement {@code ::before}, {@code ::after} or {@code ::marker} when it was one of the element's, else null
 * @param elapsedTime   how far into the transition's duration the event is, in milliseconds, its delay left out:
 *                      0 as it starts, the whole duration as it ends, and at a cancel where it had got to
 */
public record TransitionEvent(String property, TransitionPhase phase, @Nullable String pseudoElement, double elapsedTime) {

    public TransitionEvent(String property, TransitionPhase phase) {
        this(property, phase, null, 0);
    }
}
