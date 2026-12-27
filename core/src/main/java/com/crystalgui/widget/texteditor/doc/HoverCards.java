package com.crystalgui.widget.texteditor.doc;

import com.crystalgui.text.Rope;
import com.crystalgui.ui.dom.UIElement;

import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

/**
 * What an editor shows for some of its text when the pointer rests on it, in place of a name's documentation.
 *
 * <pre>{@code
 * editor.setHoverCards((text, offset) -> {
 *     int[] at = colourNameAt(text, offset);                       // cheap: asked as the pointer moves
 *     return at == null ? null : new HoverCards.Card(at[0], ready -> ready.accept(swatchOf(text, at)));
 * });
 * }</pre>
 *
 * <ul>
 *   <li>{@code from} is what tells one card from another: the same for every offset in the text it is about.</li>
 *   <li>{@code ready} may be called later, on the frame thread, or never. Late answers for text the pointer has left are dropped.</li>
 *   <li>The element is new each time. It leaves the document when the card closes, which is where it lets go of what it holds.</li>
 * </ul>
 */
public interface HoverCards {

    /** @param from where the text it is about starts */
    record Card(int from, Consumer<Consumer<UIElement>> load) {
    }

    /** The card for what is at {@code offset}, or null for none. */
    @Nullable
    Card at(Rope text, int offset);
}
