package com.crystalgui.style.property.visual.text;

import javax.annotation.Nullable;
import java.util.Locale;

/** The values of CSS {@code text-autospace}, {@code text-spacing-trim} and {@code hanging-punctuation}. */
public final class CjkValues {

    private CjkValues() {
    }

    /** {@code text-spacing-trim}. */
    public enum SpacingTrim { SPACE_ALL, NORMAL, SPACE_FIRST, TRIM_START }

    /**
     * {@code text-autospace: normal | no-autospace | auto | [ideograph-alpha || ideograph-numeric || punctuation]
     * [insert | replace]?}. {@code punctuation} is French spacing, and {@code replace} swaps typed spaces; neither is
     * drawn.
     */
    public record Autospace(boolean alpha, boolean numeric) {

        public static final Autospace NONE = new Autospace(false, false);
        public static final Autospace BOTH = new Autospace(true, true);

        @Nullable
        public static Autospace parse(String raw) {
            String text = raw.trim().toLowerCase(Locale.ROOT);
            if (text.equals("no-autospace")) return NONE;
            if (text.equals("normal") || text.equals("auto")) return BOTH;
            boolean alpha = false, numeric = false, punctuation = false, mode = false;
            for (String word : text.split("\\s+")) {
                if (word.equals("ideograph-alpha") && !alpha) alpha = true;
                else if (word.equals("ideograph-numeric") && !numeric) numeric = true;
                else if (word.equals("punctuation") && !punctuation) punctuation = true;
                else if ((word.equals("insert") || word.equals("replace")) && !mode) mode = true;
                else return null;
            }
            return alpha || numeric || punctuation ? new Autospace(alpha, numeric) : null;
        }

        @Override
        public String toString() {
            if (alpha && numeric) return "normal";
            return alpha ? "ideograph-alpha" : numeric ? "ideograph-numeric" : "no-autospace";
        }
    }

    /** {@code hanging-punctuation: none | [first || [force-end | allow-end] || last]}. */
    public record Hanging(boolean first, boolean forceEnd, boolean allowEnd, boolean last) {

        public static final Hanging NONE = new Hanging(false, false, false, false);

        @Nullable
        public static Hanging parse(String raw) {
            String text = raw.trim().toLowerCase(Locale.ROOT);
            if (text.equals("none")) return NONE;
            boolean first = false, force = false, allow = false, last = false;
            for (String word : text.split("\\s+")) {
                if (word.equals("first") && !first) first = true;
                else if (word.equals("last") && !last) last = true;
                else if (word.equals("force-end") && !force && !allow) force = true;
                else if (word.equals("allow-end") && !force && !allow) allow = true;
                else return null;
            }
            return new Hanging(first, force, allow, last);
        }

        @Override
        public String toString() {
            String out = (first ? " first" : "") + (forceEnd ? " force-end" : "") + (allowEnd ? " allow-end" : "")
                    + (last ? " last" : "");
            return out.isEmpty() ? "none" : out.substring(1);
        }
    }
}
