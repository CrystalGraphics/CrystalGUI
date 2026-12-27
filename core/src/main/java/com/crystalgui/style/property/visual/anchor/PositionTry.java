package com.crystalgui.style.property.visual.anchor;

import java.util.Set;
import java.util.HashSet;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/**
 * CSS {@code position-try-fallbacks}: other places to try, in order, when a box placed by {@code position-area} does
 * not fit.
 *
 * <pre>{@code
 * .tip { position-area: top; position-try-fallbacks: flip-block, right, left; }
 * }</pre>
 *
 * <p>Each entry is another {@code position-area}, or flips ({@code flip-block}, {@code flip-inline},
 * {@code flip-start}, together or alone), a {@code @position-try} rule's {@code --name}, or both: the rule, then
 * flipped. A name no rule has is passed over.</p>
 */
public record PositionTry(List<Fallback> fallbacks) {

    public static final PositionTry NONE = new PositionTry(List.of());

    /** One thing to try: {@code area} as written, or a rule's or the box's own area flipped. */
    public record Fallback(PositionArea area, boolean block, boolean inline, boolean start, @Nullable String name) {

        /** The area this tries, given the box's own. */
        public PositionArea from(PositionArea own) {
            if (!area.isNone()) return area;
            PositionArea out = own;
            if (block) out = out.flippedBlock();
            if (inline) out = out.flippedInline();
            if (start) out = out.flippedStart();
            return out;
        }

        String css() {
            if (!area.isNone()) return area.css();
            StringJoiner words = new StringJoiner(" ");
            if (name != null) words.add(name);
            if (block) words.add("flip-block");
            if (inline) words.add("flip-inline");
            if (start) words.add("flip-start");
            return words.length() == 0 ? "flip-block flip-y" : words.toString();
        }
    }

    /** A comma list, or {@code none}; null where an entry is none of the three. */
    @Nullable
    public static PositionTry parse(String raw) {
        if (raw.trim().equalsIgnoreCase("none")) return NONE;
        List<Fallback> out = new ArrayList<>();
        for (String entry : CssParsingUtil.splitTopLevelCommas(raw)) {
            String text = entry.trim();
            String lower = text.toLowerCase(java.util.Locale.ROOT);
            if (!lower.startsWith("flip-") && !lower.contains("--")) {
                PositionArea area = PositionArea.parse(lower);
                if (area == null || area.isNone()) return null;
                out.add(new Fallback(area, false, false, false, null));
                continue;
            }
            boolean block = false, inline = false, start = false;
            String name = null;
            String[] words = text.split("\\s+");
            // flip-x and flip-y turn the same way as the logical two, so one of each undoes the other
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < words.length; i++) {
                String word = words[i];
                if (word.startsWith("--")) {
                    // Before the flips or after them, never between two
                    if (name != null || i > 0 && i < words.length - 1) return null;
                    name = word;
                    continue;
                }
                if (!seen.add(word.toLowerCase(java.util.Locale.ROOT))) return null;
                switch (word.toLowerCase(java.util.Locale.ROOT)) {
                    case "flip-block", "flip-y" -> block = !block;
                    case "flip-inline", "flip-x" -> inline = !inline;
                    case "flip-start" -> {
                        if (start) return null;
                        start = true;
                    }
                    default -> {
                        return null;
                    }
                }
            }
            out.add(new Fallback(PositionArea.NONE, block, inline, start, name));
        }
        return new PositionTry(List.copyOf(out));
    }

    public String css() {
        if (fallbacks.isEmpty()) return "none";
        StringJoiner out = new StringJoiner(", ");
        for (Fallback fallback : fallbacks) out.add(fallback.css());
        return out.toString();
    }
}
