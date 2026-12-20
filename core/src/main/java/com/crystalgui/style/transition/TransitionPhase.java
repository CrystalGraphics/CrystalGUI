package com.crystalgui.style.transition;

/** What a running {@code transition} just did. @see com.crystalgui.ui.dom.UIElement#onTransition */
public enum TransitionPhase {
    /** It was created: {@code transitionrun}, before its delay. */
    RUN,
    /** Its delay is over and it began to change the value: {@code transitionstart}. */
    START,
    /** It reached its end value: {@code transitionend}. */
    END,
    /** It was replaced, or its property stopped being transitioned, or its element left: {@code transitioncancel}. */
    CANCEL
}
