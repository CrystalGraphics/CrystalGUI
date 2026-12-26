package com.crystalgui.text;

import com.crystalgraphics.text.unicode.CgGraphemes;

/**
 * Where one character the reader sees begins and ends: a grapheme cluster, such as a letter and its accent, an emoji
 * with its skin tone, or a family emoji joined by zero-width joiners. Caret moves and deletes step by these, so a
 * caret never lands inside an emoji and Backspace never leaves half of one.
 *
 * <pre>{@code
 * int right = Graphemes.next(text, caret);          // Right arrow, Delete
 * int left = Graphemes.previous(text, caret);       // Left arrow
 * int from = Graphemes.leftDeleteOffset(text, caret);   // Backspace: delete [from, caret)
 * }</pre>
 *
 * <p>Clusters are UAX #29's, from {@link CgGraphemes}, so the caret steps by what layout draws whole.
 * {@link #leftDeleteOffset} is ported from VS Code's {@code src/vs/base/common/strings.ts} (MIT, Microsoft
 * Corporation).</p>
 *
 * <ul>
 *   <li>Offsets are UTF-16 indices into the text, as {@link String}'s are.</li>
 *   <li>{@link #leftDeleteOffset} is not {@link #previous}: on an emoji sequence it removes the last emoji and its joiner,
 *       as VS Code's Backspace does, and elsewhere one code point, so an accent goes before its letter.</li>
 *   <li>A carriage return and line feed are one grapheme.</li>
 * </ul>
 */
public final class Graphemes {

    private Graphemes() {
    }

    /** The offset after the grapheme that starts at {@code offset}; {@code text.length()} at the end. */
    public static int next(CharSequence text, int offset) {
        return CgGraphemes.next(text, offset);
    }

    /** The offset before the grapheme that ends at {@code offset}; 0 at the start. */
    public static int previous(CharSequence text, int offset) {
        return CgGraphemes.previous(text, offset);
    }

    /**
     * Where Backspace at {@code offset} deletes from: before the last emoji of an emoji sequence (its modifiers, its
     * keycap and its joiner with it), else before the last code point.
     */
    public static int leftDeleteOffset(CharSequence text, int offset) {
        if (offset <= 0) return 0;
        int emoji = beforeLastEmojiComponent(text, offset);
        if (emoji >= 0) return emoji;
        return offset - Character.charCount(Character.codePointBefore(text, offset));
    }

    private static int beforeLastEmojiComponent(CharSequence text, int offset) {
        int at = offset;
        int cp = Character.codePointBefore(text, at);
        at -= Character.charCount(cp);
        while (isEmojiModifier(cp) || cp == 0xFE0F || cp == 0x20E3) {
            if (at == 0) return -1;
            cp = Character.codePointBefore(text, at);
            at -= Character.charCount(cp);
        }
        if (!isEmojiImprecise(cp)) return -1;
        int result = at;
        if (result > 0) {
            int zwj = Character.codePointBefore(text, at);
            if (zwj == 0x200D) result = at - 1;
        }
        return result;
    }

    private static boolean isEmojiModifier(int cp) {
        return 0x1F3FB <= cp && cp <= 0x1F3FF;
    }

    private static boolean isEmojiImprecise(int x) {
        return (x >= 0x1F1E6 && x <= 0x1F1FF) || x == 8986 || x == 8987 || x == 9200
                || x == 9203 || (x >= 9728 && x <= 10175) || x == 11088 || x == 11093
                || (x >= 127744 && x <= 128591) || (x >= 128640 && x <= 128764)
                || (x >= 128992 && x <= 129008) || (x >= 129280 && x <= 129535)
                || (x >= 129648 && x <= 129782);
    }
}
