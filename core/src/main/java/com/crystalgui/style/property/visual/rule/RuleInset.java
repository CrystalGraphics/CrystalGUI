package com.crystalgui.style.property.visual.rule;

import com.crystalgui.style.property.visual.border.LengthPercent;

/**
 * One end of a gap rule pulled in (positive) or pushed out (negative) along its gap: a length, a percentage of the
 * crossing gap's width, a {@code calc()} of them, or {@code overlap-join}.
 *
 * <pre>{@code
 * column-rule-inset-cap-start: 8px;          // the rule starts 8px short of the container's edge
 * column-rule-inset-junction: overlap-join;  // it runs into the crossing rule, so the two meet cleanly
 * }</pre>
 *
 * @param length   what to inset by, {@code em} already in pixels; ignored when {@code overlapJoin}
 * @param overlapJoin extend half the crossing gap and half its rule's width into the junction; 0 at a cap
 */
public record RuleInset(LengthPercent length, boolean overlapJoin) {

    public static final RuleInset ZERO = new RuleInset(LengthPercent.ZERO, false);
    public static final RuleInset OVERLAP_JOIN = new RuleInset(LengthPercent.ZERO, true);

    /** {@code raw} read as an inset, or null where it is not one. */
    public static RuleInset parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("overlap-join")) return OVERLAP_JOIN;
        LengthPercent length = LengthPercent.parse(text);
        return length == null ? null : new RuleInset(length, false);
    }

    @Override
    public String toString() {
        return overlapJoin ? "overlap-join" : length.toString();
    }
}
