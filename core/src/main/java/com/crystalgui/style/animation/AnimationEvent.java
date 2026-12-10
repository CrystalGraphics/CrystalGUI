package com.crystalgui.style.animation;

/** {@code name}, the {@code @keyframes} running, reached {@code phase}. */
public record AnimationEvent(String name, AnimationPhase phase) {
}
