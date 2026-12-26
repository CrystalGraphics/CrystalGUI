package com.crystalgui.style.property.visual.anchor;

import javax.annotation.Nullable;
import java.util.Locale;

/**
 * CSS {@code position-area}: which of the nine regions around an anchor a box goes in. The anchor's edges cut the
 * space into three columns and three rows; each way takes one of them or a run.
 *
 * <pre>{@code
 * .tip  { position-anchor: --button; position-area: top; }          // above, centred on the button
 * .menu { position-anchor: --button; position-area: bottom span-right; }   // below, left edges aligned
 * }</pre>
 *
 * <p>{@code x} and {@code y} are the run's first and last column or row: 0 before the anchor, 1 over it, 2 after.</p>
 */
public record PositionArea(int xFirst, int xLast, int yFirst, int yLast) {

    /** {@code none}: the box is placed by its insets as usual. */
    public static final PositionArea NONE = new PositionArea(-1, -1, -1, -1);

    public boolean isNone() {
        return xFirst < 0;
    }

    /** One keyword's run along one way. */
    private record Run(int first, int last) {
        static final Run ALL = new Run(0, 2), CENTER = new Run(1, 1);

        Run flipped() {
            return new Run(2 - last, 2 - first);
        }
    }

    /** This area mirrored across the anchor: {@code flip-block}. */
    public PositionArea flippedBlock() {
        Run y = new Run(yFirst, yLast).flipped();
        return new PositionArea(xFirst, xLast, y.first, y.last);
    }

    /** {@code flip-inline}. */
    public PositionArea flippedInline() {
        Run x = new Run(xFirst, xLast).flipped();
        return new PositionArea(x.first, x.last, yFirst, yLast);
    }

    /** {@code flip-start}: the two ways swapped, so below becomes right of. */
    public PositionArea flippedStart() {
        return new PositionArea(yFirst, yLast, xFirst, xLast);
    }

    /** One or two keywords, or {@code none}; null where {@code raw} is neither. */
    @Nullable
    public static PositionArea parse(String raw) {
        String[] words = raw.trim().toLowerCase(Locale.ROOT).split("\\s+");
        if (words.length == 1 && words[0].equals("none")) return NONE;
        if (words.length > 2) return null;
        if (words.length == 1) {
            // One keyword names its own way and spans the other; one that names neither is both ways
            Run x = run(words[0], true), y = run(words[0], false);
            if (x != null && y != null) return of(x, y);
            if (x != null) return of(x, Run.ALL);
            return y != null ? of(Run.ALL, y) : null;
        }
        // Either order, unless a word names neither way: then the first is down and the second across, as CSS has it
        Run x = run(words[0], true), y = run(words[1], false);
        boolean written = x != null && y != null;
        Run swappedX = run(words[1], true), swappedY = run(words[0], false);
        if (written && !(either(words[0]) && either(words[1]))) return of(x, y);
        return swappedX != null && swappedY != null ? of(swappedX, swappedY) : written ? of(x, y) : null;
    }

    private static PositionArea of(Run x, Run y) {
        return new PositionArea(x.first, x.last, y.first, y.last);
    }

    private static boolean either(String word) {
        return word.equals("center") || word.equals("span-all") || word.equals("start") || word.equals("end")
                || word.equals("span-start") || word.equals("span-end");
    }

    @Nullable
    private static Run run(String word, boolean across) {
        // Layout is left to right and top to bottom, so the logical and self- words are the physical ones
        word = word.replace("self-", "");
        String side = across
                ? word.replace("x-start", "left").replace("x-end", "right").replace("inline-start", "left").replace("inline-end", "right")
                : word.replace("y-start", "top").replace("y-end", "bottom").replace("block-start", "top").replace("block-end", "bottom");
        side = side.replace("start", across ? "left" : "top").replace("end", across ? "right" : "bottom");
        String low = across ? "left" : "top", high = across ? "right" : "bottom";
        if (side.equals("center")) return Run.CENTER;
        if (side.equals("span-all")) return Run.ALL;
        if (side.equals(low)) return new Run(0, 0);
        if (side.equals(high)) return new Run(2, 2);
        if (side.equals("span-" + low)) return new Run(0, 1);
        if (side.equals("span-" + high)) return new Run(1, 2);
        return null;
    }

    /** As CSS writes it, across then down. */
    public String css() {
        return isNone() ? "none" : word(xFirst, xLast, "left", "right") + " " + word(yFirst, yLast, "top", "bottom");
    }

    private static String word(int first, int last, String low, String high) {
        if (first == last) return first == 0 ? low : first == 2 ? high : "center";
        return first == 0 && last == 2 ? "span-all" : first == 0 ? "span-" + low : "span-" + high;
    }
}
