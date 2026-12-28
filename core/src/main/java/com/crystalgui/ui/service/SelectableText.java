package com.crystalgui.ui.service;

import com.crystalgui.ui.dom.TextPlace;

/**
 * Text a document's selection can cover: it says its characters ({@link TextPlace.Text}), where they are
 * ({@code ui.box.TextLine.Lines}, or as part of its container's paragraph), and draws what is selected of them.
 *
 * <pre>{@code
 * final class Label extends UIElement implements SelectableText, TextLine.Lines {
 *     public String readText() { return text; }
 *     public void showSelection(int from, int to) { ... }   // to <= from shows none
 *     public void textLines(Box box, Consumer<TextHit> out) { ... }
 * }
 * }</pre>
 */
public interface SelectableText extends TextPlace.Text {

    /** Draws {@code from} to {@code to} of {@link #readText()} as selected; none where {@code to <= from}. */
    void showSelection(int from, int to);
}
