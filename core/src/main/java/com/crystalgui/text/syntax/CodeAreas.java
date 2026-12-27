package com.crystalgui.text.syntax;

import java.util.List;

/**
 * Something a {@link SyntaxTokenizer} can also know: the blocks of a text to paint an area behind, such as the code in a
 * Markdown file. A text editor paints them, in the sheet's colours.
 *
 * <pre>{@code
 * CodeAreas areas = tokenizer.as(CodeAreas.class);      // null for a language with none
 * for (CodeAreas.Area each : areas.areasIn(from, to)) paint(each);
 * }</pre>
 */
public interface CodeAreas {

    enum Kind { CODE, QUOTE }

    /** From the column {@code from} is in to the editor's right edge, on every row to {@code to}'s. */
    record Area(int from, int to, Kind kind) {
    }

    /** Those with any of {@code from} to {@code to} in them, in order. */
    List<Area> areasIn(int from, int to);
}
