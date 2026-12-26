package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;

/**
 * CSS-facing {@code text-overflow} value — what to do with text too wide for its box.
 *
 * <p>A port of CSS UI 4. <b>Not inherited</b> (unlike {@code text-align} and {@code white-space}),
 * matching the spec — truncation is a property of the box that clips, not of the text flowing through
 * it.</p>
 *
 * <p><b>This is the web's answer to LDLib's marquee</b>, and the reason no marquee was ported:
 * {@code <marquee>} is obsolete and CSS never replaced it, because in a dense UI an ellipsis says
 * "there is more" without moving. Scrolling text, if ever wanted, is an animation layered on top of
 * this — not an alternative to it.</p>
 *
 * <p>Only meaningful alongside {@code white-space: nowrap}: wrapped text has no horizontal overflow
 * to trim.</p>
 *
 * <p><b>Set this on the {@code UIText} itself, never on a wrapper around it.</b> Because it does not
 * inherit, a declaration on an ancestor never arrives — and the mistake is easy to make and hard to see,
 * since {@code white-space} <em>does</em> inherit, so the nowrap half of the recipe reaches the label
 * from the wrapper while the truncation half silently does not. The result renders as plain
 * {@link #CLIP}. In CSS this property lives on the block container that owns the line; here that
 * container <em>is</em> the {@code UIText}, so a theme targets e.g. {@code dialog .dialog-title}, not
 * {@code dialog .dialog-title-bar}. {@code UIText.displayedText()} is how you check.</p>
 */
public record TextOverflow(@Nullable String marker) {

    /** Overflow spills (and is clipped by any ancestor `overflow`). The initial value. */
    public static final TextOverflow CLIP = new TextOverflow(null);
    /** Trim to the last glyph that fits alongside an ellipsis, and append one. */
    public static final TextOverflow ELLIPSIS = new TextOverflow("\u2026");

    /**
     * {@code [clip | ellipsis | <string>]{1,2}}. Of two the second is the end side's, which is the one drawn: text
     * here never starts off the edge.
     */
    @Nullable
    public static TextOverflow parse(String raw) {
        List<String> words = CssParsingUtil.splitTopLevelSpaces(raw.trim());
        if (words.isEmpty() || words.size() > 2) return null;
        TextOverflow last = null;
        for (String word : words) {
            String lower = word.toLowerCase(Locale.ROOT);
            if (lower.equals("clip")) {
                last = CLIP;
            } else if (lower.equals("ellipsis")) {
                last = ELLIPSIS;
            } else {
                String text = string(word);
                if (text == null) return null;
                last = new TextOverflow(text);
            }
        }
        return last;
    }

    /** A quoted CSS string's text, or null where {@code word} is not one. */
    @Nullable
    static String string(String word) {
        if (word.length() < 2 || word.charAt(0) != '"' && word.charAt(0) != '\'') return null;
        StringBuilder out = new StringBuilder();
        return CssStrings.read(word, 1, word.charAt(0), out) == word.length() ? out.toString() : null;
    }

    @Override
    public String toString() {
        return this == CLIP ? "clip" : this == ELLIPSIS ? "ellipsis" : CssStrings.write(marker);
    }
}
