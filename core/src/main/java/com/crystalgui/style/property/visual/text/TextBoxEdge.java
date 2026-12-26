package com.crystalgui.style.property.visual.text;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code text-box-edge}: where {@code text-box-trim} cuts.
 *
 * <pre>{@code
 * text-box-edge: cap alphabetic;   // the tops of capitals, and the baseline
 * text-box-edge: ex;               // the top of a small x; below, the font's descent
 * }</pre>
 *
 * @param over  {@code text}, {@code cap} or {@code ex}
 * @param under {@code text} or {@code alphabetic}
 */
public record TextBoxEdge(String over, String under) {

    public static final TextBoxEdge AUTO = new TextBoxEdge("text", "text");

    // The ideographic edges are read as the font's ascent and descent
    private static final List<String> OVER = List.of("text", "cap", "ex", "ideographic", "ideographic-ink"),
            UNDER = List.of("text", "alphabetic", "ideographic", "ideographic-ink");

    @Nullable
    public static TextBoxEdge parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1 && words[0].equals("auto")) return AUTO;
        if (words.length == 1 && words[0].equals("alphabetic")) return new TextBoxEdge("text", "alphabetic");
        if (words.length > 2 || !OVER.contains(words[0])) return null;
        // One word is both edges where it can be: `text`. `cap` and `ex` keep the descent below
        if (words.length == 1) return new TextBoxEdge(words[0], words[0].startsWith("ideographic") ? words[0] : "text");
        return UNDER.contains(words[1]) ? new TextBoxEdge(words[0], words[1]) : null;
    }

    @Override
    public String toString() {
        if (equals(AUTO)) return "auto";
        return under.equals("text") ? over : over + " " + under;
    }
}
