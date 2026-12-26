package com.crystalgui.ui.service;

import com.crystalgui.ui.dom.UIElement;

/**
 * An element whose text a player can drag over, as part of {@code document.selection()}. Offsets run from 0 to
 * {@link #textLength}: 0 is before the first character.
 *
 * <pre>{@code
 * final class Label extends UIElement implements SelectableText {
 *     public boolean selectsText() { return computedStyle().get(StylePropertyRegistry.USER_SELECT) != UserSelect.NONE; }
 *     public int textLength() { return text.length(); }
 *     public String textBetween(int from, int to) { return text.substring(from, to); }
 *     public int caretAt(float surfaceX, float surfaceY) { ... }   // nearest, never -1
 *     public void showSelection(int from, int to) { ... }          // to <= from shows none
 * }
 * // on a press of the left button
 * document.selection().press(this, event);
 * }</pre>
 */
public interface SelectableText {

    /** Whether a player may select it now, by its {@code user-select}. */
    boolean selectsText();

    int textLength();

    /** The caret nearest a point of the surface, wherever it is. */
    int caretAt(float surfaceX, float surfaceY);

    String textBetween(int from, int to);

    /** Draws {@code from} to {@code to} as selected; nothing where {@code to} is not past {@code from}. */
    void showSelection(int from, int to);

    /** {@code {from, to}} of the word round {@code offset}: what a double press takes. */
    default int[] wordAt(int offset) {
        int length = textLength(), from = Math.max(0, Math.min(offset, length - 1)), to = from;
        while (from > 0 && inWord(from - 1)) from--;
        while (to < length && inWord(to)) to++;
        return new int[] {from, to};
    }

    private boolean inWord(int at) {
        String c = textBetween(at, at + 1);
        return !c.isEmpty() && Character.isLetterOrDigit(c.codePointAt(0));
    }

    /** This, as the element it is. */
    default UIElement element() {
        return (UIElement) this;
    }
}
