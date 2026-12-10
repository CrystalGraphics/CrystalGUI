package com.crystalgui.style.property.visual.anchor;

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
 * <p>Each entry is flips of the box's own area ({@code flip-block}, {@code flip-inline}, {@code flip-start}, together
 * or alone) or another {@code position-area}. {@code @position-try} rules are not read.</p>
 */
public record PositionTry(List<Fallback> fallbacks) {

    public static final PositionTry NONE = new PositionTry(List.of());

    /** One thing to try: {@code area} as written, or the box's own area flipped. */
    public record Fallback(PositionArea area, boolean block, boolean inline, boolean start) {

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
            if (block) words.add("flip-block");
            if (inline) words.add("flip-inline");
            if (start) words.add("flip-start");
            return words.toString();
        }
    }

    /** A comma list, or {@code none}; null where an entry is neither flips nor an area. */
    @Nullable
    public static PositionTry parse(String raw) {
        if (raw.trim().equalsIgnoreCase("none")) return NONE;
        List<Fallback> out = new ArrayList<>();
        for (String entry : CssParsingUtil.splitTopLevelCommas(raw)) {
            boolean block = false, inline = false, start = false;
            String text = entry.trim().toLowerCase(java.util.Locale.ROOT);
            if (text.startsWith("flip-")) {
                for (String word : text.split("\\s+")) {
                    boolean had = switch (word) {
                        case "flip-block", "flip-y" -> block;
                        case "flip-inline", "flip-x" -> inline;
                        default -> start;
                    };
                    if (had) return null;
                    switch (word) {
                        case "flip-block", "flip-y" -> block = true;
                        case "flip-inline", "flip-x" -> inline = true;
                        case "flip-start" -> start = true;
                        default -> {
                            return null;
                        }
                    }
                }
                out.add(new Fallback(PositionArea.NONE, block, inline, start));
            } else {
                PositionArea area = PositionArea.parse(text);
                if (area == null || area.isNone()) return null;
                out.add(new Fallback(area, false, false, false));
            }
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
