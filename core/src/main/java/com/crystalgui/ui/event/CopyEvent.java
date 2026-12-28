package com.crystalgui.ui.event;

/**
 * The web's {@code copy}: selected text is about to be copied. Sent to the element the selection starts in, and bubbles.
 *
 * <pre>{@code
 * page.events.getGroup(CopyEvent.class).connect(event -> event.setText(event.text() + "\n\nFrom the wiki"));
 * page.events.getGroup(CopyEvent.class).connect(event -> event.preventDefault());   // nothing is copied
 * }</pre>
 */
public final class CopyEvent extends UIEvent {

    private String text;

    public CopyEvent(EventTarget target, String text) {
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
