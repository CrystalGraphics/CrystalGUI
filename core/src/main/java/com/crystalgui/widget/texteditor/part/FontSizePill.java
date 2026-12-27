package com.crystalgui.widget.texteditor.part;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;

/**
 * The size of some text while it is being changed, with a way back: "Font size: 14px   Reset to 12px". It goes by itself.
 *
 * <pre>{@code
 * FontSizePill pill = new FontSizePill(() -> setSize(12));
 * frame.append(pill);                 // frame: position relative; its sheet places .editor-zoom in it
 * pill.show(14f, 12f);                // after each change
 * }</pre>
 */
public final class FontSizePill extends UIElement {

    private final UIText label = new UIText("");
    private final Button reset = new Button("");
    private float holdSeconds = 4f;
    private Connection holding = Connection.DISCONNECTED;

    /** @param back puts the text back to its usual size, and shows this again */
    public FontSizePill(Runnable back) {
        addClass(TextEditor.ZOOM_INDICATOR_CLASS);
        setHitTest(false);
        label.addClass(TextEditor.ZOOM_LABEL_CLASS);
        label.setHitTest(false);
        reset.addClass(TextEditor.ZOOM_RESET_CLASS);
        // The next key is for the text, not for this
        reset.setFocusPolicy(FocusPolicy.NONE);
        reset.attachListener(back);
        append(label).append(reset);
    }

    /** How long it stays after the last change, about IntelliJ's. How long it takes to fade is the sheet's. */
    public void setHoldSeconds(float seconds) {
        holdSeconds = Math.max(0f, seconds);
    }

    public void show(float size, float usual) {
        show("Font size: " + Math.round(size) + "px", "Reset to " + Math.round(usual) + "px");
    }

    /** With words of your own: {@code show("Zoom: 125%", "Reset")}. */
    public void show(String size, String back) {
        holding.disconnect();
        UIDocument document = document();
        if (document != null) holding = document.scheduler().after(this, holdSeconds, () -> shown(false));
        label.setText(size);
        reset.setText(back);
        shown(true);
    }

    public boolean isShown() {
        return hasState(TextEditor.SHOWN_STATE);
    }

    /** Both of its texts, which say how wide it is. */
    String words() {
        return label.getText() + ' ' + reset.getText();
    }

    UIText label() {
        return label;
    }

    Button reset() {
        return reset;
    }

    // One that has faded is still there, so it must not take a click
    private void shown(boolean on) {
        setState(TextEditor.SHOWN_STATE, on);
        setHitTest(on);
    }
}
