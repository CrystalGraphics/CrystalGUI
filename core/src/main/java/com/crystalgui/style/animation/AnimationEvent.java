package com.crystalgui.style.animation;

import org.jetbrains.annotations.Nullable;

/**
 * {@code name}, the {@code @keyframes} running, reached {@code phase}.
 *
 * @param pseudoElement what animated, when it was not the element itself: {@code ::view-transition-group(card)}
 */
public record AnimationEvent(String name, AnimationPhase phase, @Nullable String pseudoElement) {

    public AnimationEvent(String name, AnimationPhase phase) {
        this(name, phase, null);
    }
}
