package com.crystalgui.ui.event;

/**
 * The web's {@code cut}: text is about to be copied and removed. Sent to the element cutting, and bubbles.
 *
 * <pre>{@code
 * page.events.getGroup(CutEvent.class).connect(event -> event.preventDefault());   // nothing is copied or removed
 * }</pre>
 */
public final class CutEvent extends UIEvent {

    private String text;

    public CutEvent(EventTarget target, String text) {
        super(target, true);
        this.text = text;
    }

    /** What will be copied. */
    public String text() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
