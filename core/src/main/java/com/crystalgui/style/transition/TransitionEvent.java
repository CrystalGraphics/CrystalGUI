package com.crystalgui.style.transition;

/** {@code property}, as CSS names it ({@code background-color}), has a transition that reached {@code phase}. */
public record TransitionEvent(String property, TransitionPhase phase) {
}
