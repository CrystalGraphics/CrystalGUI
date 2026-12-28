package com.crystalgui.ui.dom;

import java.util.ArrayList;
import java.util.List;

/**
 * A place in a document's content: between two characters of a text, or between two children of an element. What a
 * selection's ends are.
 *
 * <pre>{@code
 * TextPlace start = TextPlace.of(label, 0);                // before its first character
 * TextPlace end   = TextPlace.of(panel, panel.composedChildren().size());  // after all the panel holds
 * if (start.compareTo(end) <= 0) String copied = TextReader.read(start, end);
 * }</pre>
 *
 * <ul>
 *   <li>A text's offset counts in {@link Text#readText()}, not in the string it was given.</li>
 *   <li>Order is the composed tree's: what is drawn moved keeps the place it is written in.</li>
 * </ul>
 */
public record TextPlace(UIElement node, int offset) implements Comparable<TextPlace> {

    /** A node whose characters a place can be between. */
    public interface Text {
        /** Its characters as a reader takes them: transformed, its collapsible spaces one, those at its ends kept. */
        String readText();

        /** From {@code from} to {@code to} of {@link #readText()}, as copied. */
        default String textBetween(int from, int to) {
            return readText().substring(from, to);
        }

        /** Whether it stands as a block of its own, its text taken as it is: a drawing with text in it. */
        default boolean isBlock() {
            return false;
        }

        /** The two ends of the word at {@code offset}, for a block whose words are not told by its characters alone. */
        default int[] wordAt(int offset) {
            return null;
        }
    }

    public static TextPlace of(UIElement node, int offset) {
        return new TextPlace(node, offset);
    }

    @Override
    public int compareTo(TextPlace other) {
        if (node == other.node) return Integer.compare(offset, other.offset);
        List<UIElement> mine = chain(node), theirs = chain(other.node);
        int depth = 0;
        while (depth < mine.size() && depth < theirs.size() && mine.get(depth) == theirs.get(depth)) depth++;
        if (depth == 0) return 0;
        // One holds the other: the place in the outer one is before or after the child that leads in
        if (depth == mine.size()) return offset <= index(node, theirs.get(depth)) ? -1 : 1;
        if (depth == theirs.size()) return other.offset <= index(other.node, mine.get(depth)) ? 1 : -1;
        UIElement parent = mine.get(depth - 1);
        return Integer.compare(index(parent, mine.get(depth)), index(parent, theirs.get(depth)));
    }

    /** From the root down to {@code node}. */
    private static List<UIElement> chain(UIElement node) {
        List<UIElement> out = new ArrayList<>();
        for (UIElement at = node; at != null; at = at.composedParent()) out.add(0, at);
        return out;
    }

    private static int index(UIElement parent, UIElement child) {
        return parent.composedChildren().indexOf(child);
    }
}
