package com.crystalgui.style.animation;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import com.crystalgui.style.CssLength;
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
    public record Edge(Phase phase, @Nullable CssLength offset) {
        static final Edge NORMAL = new Edge(Phase.NORMAL, null);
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
            CssLength offset = phase == null ? CssLength.parse(words.get(0)) : null;
            if (words.size() == 1) {
                if (phase != null) return new Edge(phase, null);
                return offset == null ? null : new Edge(Phase.NORMAL, offset);
            }
            offset = CssLength.parse(words.get(1));
            return phase == null || phase == Phase.NORMAL || offset == null ? null : new Edge(phase, offset);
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
