package com.crystalgui.style.property.visual.anchor;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.StringJoiner;

/**
 * CSS {@code position-visibility}: when a box placed against an anchor is not shown at all.
 *
 * <pre>{@code
 * .tip { position-visibility: anchors-visible no-overflow; }   // hidden for either reason
 * .tip { position-visibility: always; }                        // shown wherever it ends up
 * }</pre>
 *
 * @param anchorValid     hidden while {@code position-anchor} names no anchor
 * @param anchorsVisible  hidden while its anchor is scrolled out of sight
 * @param noOverflow      hidden while it does not fit even after its fallbacks
 */
public record PositionVisibility(boolean anchorValid, boolean anchorsVisible, boolean noOverflow) {

    public static final PositionVisibility ALWAYS = new PositionVisibility(false, false, false);
    /** The default, as in CSS. */
    public static final PositionVisibility ANCHORS_VISIBLE = new PositionVisibility(false, true, false);
    public static final PositionVisibility ANCHOR_VALID = new PositionVisibility(true, false, false);
    public static final PositionVisibility NO_OVERFLOW = new PositionVisibility(false, false, true);

    /** {@code always}, or one to three of the others; {@code anchor-visible} is the newer spelling. Null otherwise. */
    @Nullable
    public static PositionVisibility parse(String raw) {
        String text = raw.trim().toLowerCase(Locale.ROOT);
        if (text.equals("always")) return ALWAYS;
        boolean valid = false, visible = false, overflow = false;
        for (String word : text.split("\\s+")) {
            switch (word) {
                case "anchor-valid", "anchors-valid" -> {
                    if (valid) return null;
                    valid = true;
                }
                case "anchor-visible", "anchors-visible" -> {
                    if (visible) return null;
                    visible = true;
                }
                case "no-overflow" -> {
                    if (overflow) return null;
                    overflow = true;
                }
                default -> {
                    return null;
                }
            }
        }
        return new PositionVisibility(valid, visible, overflow);
    }

    public String css() {
        if (equals(ALWAYS)) return "always";
        StringJoiner out = new StringJoiner(" ");
        if (anchorValid) out.add("anchor-valid");
        if (anchorsVisible) out.add("anchors-visible");
        if (noOverflow) out.add("no-overflow");
        return out.toString();
    }
}
