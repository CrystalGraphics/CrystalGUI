package com.crystalgui.style.animation;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.property.FontRelative;
import dev.vfyjxf.taffy.style.CalcExpression;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code animation-range}: the part of a timeline an animation runs over.
 *
 * <pre>{@code
 * animation-range: entry;                 // while the element comes into view
 * animation-range: contain 25% contain 75%;
 * animation-range: 0 200px;               // the first 200px of a scroll() timeline
 * }</pre>
 */
public record AnimationRange(Edge start, Edge end) {

    /** The named parts of a view timeline. {@code NORMAL} is the whole timeline. */
    public enum Phase { NORMAL, COVER, CONTAIN, ENTRY, EXIT, ENTRY_CROSSING, EXIT_CROSSING }

    /** {@code offset} into {@code phase}; null for the phase's own start or end. */
    public record Edge(Phase phase, @Nullable CssLength offset, @Nullable CalcExpression calc) {
        static final Edge NORMAL = new Edge(Phase.NORMAL, null);

        public Edge(Phase phase, @Nullable CssLength offset) {
            this(phase, offset, null);
        }

        /** Whether an offset is written. */
        public boolean hasOffset() {
            return offset != null || calc != null;
        }

        /** The offset in pixels, where {@code of} is what a percentage is of. */
        public double offsetPixels(double of) {
            if (calc != null) return calc.resolve((float) of);
            if (offset == null) return 0;
            return offset.unit() == CssLength.Unit.PERCENT ? of * offset.value() / 100d : offset.value();
        }

        private record Offset(@Nullable CssLength length, @Nullable CalcExpression calc) {
        }

        /** A length, or a {@code calc()} that is one of them or mixes percentages with pixels; null for neither. */
        @Nullable
        private static Offset offset(String word) {
            CssLength length = CssLength.parse(word);
            if (length != null) return new Offset(length, null);
            if (!CssMath.is(word)) return null;
            // An em is the reference size's here: a range reads no element
            java.util.regex.Matcher ems = java.util.regex.Pattern.compile("(\\d*\\.?\\d+)em\\b").matcher(word);
            String pixels = ems.replaceAll(found -> (Float.parseFloat(found.group(1)) * FontRelative.REFERENCE_FONT_SIZE) + "px");
            CssLength folded = CssLength.parse(CssMath.fold(pixels));
            if (folded != null) return new Offset(folded, null);
            CalcExpression mixed = CssMath.mixed(pixels);
            return mixed == null ? null : new Offset(null, mixed);
        }
        private static final Map<String, Edge> READ = new ConcurrentHashMap<>();

        /** One {@code animation-range-start} or {@code -end} item, or null where it is none. */
        @Nullable
        public static Edge parse(String item) {
            Edge had = READ.get(item);
            if (had != null) return had;
            Edge read = read(item);
            if (read != null) READ.put(item, read);
            return read;
        }

        @Nullable
        private static Edge read(String item) {
            List<String> words = AnimationList.split(item.trim().toLowerCase(Locale.ROOT), ' ');
            if (words.isEmpty() || words.size() > 2) return null;
            Phase phase = named(words.get(0));
            Offset offset = phase == null ? offset(words.get(0)) : null;
            if (words.size() == 1) {
                if (phase != null) return new Edge(phase, null);
                return offset == null ? null : new Edge(Phase.NORMAL, offset.length(), offset.calc());
            }
            offset = offset(words.get(1));
            return phase == null || phase == Phase.NORMAL || offset == null ? null
                    : new Edge(phase, offset.length(), offset.calc());
        }
    }

    /**
     * {@code entry}, {@code cover 25% cover 75%} or {@code 100px 300px}: a range as {@code animation-range} writes it.
     *
     * @throws IllegalArgumentException when it is none
     */
    public static AnimationRange parse(String text) {
        List<String> words = AnimationList.split(text.trim().toLowerCase(Locale.ROOT), ' ');
        if (words.isEmpty()) throw new IllegalArgumentException("empty range");
        Edge start = null, end = null;
        // One edge may be a phase with an offset: split where the second one starts
        for (int split = 1; split <= words.size() && end == null; split++) {
            Edge first = Edge.parse(String.join(" ", words.subList(0, split)));
            if (first == null) continue;
            if (split == words.size()) {
                start = first;
                end = first.phase() != Phase.NORMAL && first.offset() == null ? first : Edge.NORMAL;
                break;
            }
            Edge second = Edge.parse(String.join(" ", words.subList(split, words.size())));
            if (second != null) {
                start = first;
                end = second;
            }
        }
        if (start == null || end == null) throw new IllegalArgumentException("'" + text + "' is no animation range");
        return new AnimationRange(start, end);
    }

    public static final AnimationRange NORMAL = new AnimationRange(Edge.NORMAL, Edge.NORMAL);

    /** A range name that can place a keyframe: {@code normal} cannot. */
    @Nullable
    public static Phase phase(String word) {
        Phase phase = named(word);
        return phase == Phase.NORMAL ? null : phase;
    }

    @Nullable
    static Phase named(String word) {
        return switch (word) {
            case "normal" -> Phase.NORMAL;
            case "cover" -> Phase.COVER;
            case "contain" -> Phase.CONTAIN;
            case "entry" -> Phase.ENTRY;
            case "exit" -> Phase.EXIT;
            case "entry-crossing" -> Phase.ENTRY_CROSSING;
            case "exit-crossing" -> Phase.EXIT_CROSSING;
            default -> null;
        };
    }
}
