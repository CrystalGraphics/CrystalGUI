package com.crystalgui.style.animation;

/** What a running {@code animation} just did. @see com.crystalgui.ui.dom.UIElement#onAnimation */
public enum AnimationPhase {
    /** Its delay is over and its first iteration started. */
    START,
    /** It started another iteration. */
    ITERATION,
    /** Its last iteration finished. */
    END,
    /** It was removed, or its element left the document, before it finished: {@code animationcancel}. */
    CANCEL
}
