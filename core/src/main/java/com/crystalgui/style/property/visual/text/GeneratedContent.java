package com.crystalgui.style.property.visual.text;

import java.util.function.Function;
import java.util.List;
import java.util.ArrayList;
import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/**
 * CSS {@code content} on {@code ::before} and {@code ::after}: strings and {@code attr()}s, joined; {@code none} and
 * {@code normal} generate nothing, and {@code ""} generates an empty string.
 *
 * <pre>{@code
 * text.coins::before { content: "$ "; color: gold; }
 * text.quote::after  { content: "\\201D"; }
 * text.loot::after   { content: " (" attr(rarity) ")"; }   // an attribute the element's Java declares
 * }</pre>
 *
 * Drawn by text elements. Counters and {@code url()} are not read.
 *
 * @param pieces what is generated, in order, or null for nothing
 */
public record GeneratedContent(@Nullable List<Piece> pieces) {

    /** A string, or the name of an attribute to read when {@code attribute}. */
    public record Piece(String value, boolean attribute) {
    }

    /** What is generated for an element whose attributes {@code attributes} reads; null for nothing. */
    @Nullable
    public String text(Function<String, String> attributes) {
        if (pieces == null) return null;
        StringBuilder out = new StringBuilder();
        for (Piece piece : pieces) {
            String value = piece.attribute() ? attributes.apply(piece.value()) : piece.value();
            if (value != null) out.append(value);
        }
        return out.toString();
    }

    public boolean readsAttributes() {
        if (pieces != null) {
            for (Piece piece : pieces) {
                if (piece.attribute()) return true;
            }
        }
        return false;
    }

    public static final GeneratedContent NONE = new GeneratedContent(null);

    /** The two pseudo-elements, as the names their styles are kept under: no {@code ::highlight()} can say them. */
    public static final String BEFORE = "::before", AFTER = "::after";

    @Nullable
    public static GeneratedContent parse(String raw) {
        String value = raw.trim();
        if (value.equalsIgnoreCase("none") || value.equalsIgnoreCase("normal")) return NONE;
        List<Piece> pieces = new ArrayList<>();
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (value.regionMatches(true, i, "attr(", 0, 5)) {
                int close = value.indexOf(')', i);
                String name = close < 0 ? "" : value.substring(i + 5, close).trim();
                if (name.isEmpty() || name.chars().anyMatch(each -> Character.isWhitespace(each) || each == ',')) return null;
                pieces.add(new Piece(name, true));
                i = close + 1;
                continue;
            }
            if (c != '"' && c != '\'') return null;
            StringBuilder out = new StringBuilder();
            i = string(value, i + 1, c, out);
            if (i < 0) return null;
            pieces.add(new Piece(out.toString(), false));
        }
        return pieces.isEmpty() ? null : new GeneratedContent(List.copyOf(pieces));
    }

    /** Reads to the closing {@code quote}, with CSS's escapes; the index after it, or -1 for an open string. */
    private static int string(String value, int from, char quote, StringBuilder out) {
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == quote) return i + 1;
            if (c != '\\' || i + 1 == value.length()) {
                out.append(c);
                continue;
            }
            int end = i + 1;
            while (end < value.length() && end <= i + 6 && Character.digit(value.charAt(end), 16) >= 0) end++;
            if (end == i + 1) {
                out.append(value.charAt(++i));
                continue;
            }
            out.appendCodePoint(Integer.parseInt(value.substring(i + 1, end), 16));
            // One space after a hex escape belongs to it
            i = end < value.length() && value.charAt(end) == ' ' ? end : end - 1;
        }
        return -1;
    }

    @Override
    public String toString() {
        if (pieces == null) return "none";
        StringBuilder out = new StringBuilder();
        for (Piece piece : pieces) {
            if (!out.isEmpty()) out.append(' ');
            if (piece.attribute()) out.append("attr(").append(piece.value()).append(')');
            else out.append('"').append(piece.value().replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
        }
        return out.toString();
    }

    public static final class Value extends StyleValue<GeneratedContent> {
        public Value(String raw) {
            super(raw);
        }

        @Override
        @Nullable
        protected GeneratedContent doCompute(String raw) {
            return GeneratedContent.parse(raw);
        }
    }
}
