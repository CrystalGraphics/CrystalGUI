package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.sheet.syntax.CssSyntax;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * CSS {@code @position-try}: a named place to try, for {@code position-try-fallbacks}.
 *
 * <pre>{@code
 * @position-try --under-with-room { position-area: bottom; margin-top: 8px; }
 * .tip { position-area: top; position-try-fallbacks: --under-with-room, flip-inline; }
 * }</pre>
 *
 * <ul>
 *   <li>It takes {@code position-area}, {@code margin} and its four sides, in pixels. A fallback never lays the box out
 *       again, so sizes and insets are not read.</li>
 *   <li>What it leaves out keeps the box's own.</li>
 * </ul>
 *
 * @param area   null to keep the box's own
 * @param margin top, right, bottom, left in logical pixels, {@code NaN} to keep the box's own
 */
public record PositionTryRule(String name, @Nullable PositionArea area, float[] margin) {

    private static final String[] SIDES = {"margin-top", "margin-right", "margin-bottom", "margin-left"};

    static Optional<PositionTryRule> parse(String name, List<CssSyntax.Declaration> declarations, SourcePlace place) {
        if (!name.startsWith("--") || name.matches("(?s).*[\\s,].*")) {
            CrystalGuiCore.LOGGER.warn("{} is skipped: its name starts with --", place.of("@position-try " + name));
            return Optional.empty();
        }
        PositionArea area = null;
        float[] margin = {Float.NaN, Float.NaN, Float.NaN, Float.NaN};
        for (CssSyntax.Declaration each : declarations) {
            String property = each.name().toLowerCase(Locale.ROOT);
            boolean read = false;
            if (property.equals("position-area")) {
                area = PositionArea.parse(each.value());
                read = area != null;
            } else if (property.equals("margin")) {
                String[] words = each.value().trim().split("\\s+");
                for (int side = 0; side < 4 && words.length <= 4; side++) {
                    // CSS's one to four values: top, right, bottom, left
                    int from = side < words.length ? side : side == 3 && words.length > 1 ? 1 : 0;
                    margin[side] = pixels(words[from]);
                    read = !Float.isNaN(margin[side]);
                }
            } else {
                for (int side = 0; side < 4; side++) {
                    if (!property.equals(SIDES[side])) continue;
                    margin[side] = pixels(each.value());
                    read = !Float.isNaN(margin[side]);
                }
            }
            if (!read) {
                CrystalGuiCore.LOGGER.warn("{}: '{}: {}' is not read there", place.of("@position-try " + name),
                        each.name(), each.value());
            }
        }
        return Optional.of(new PositionTryRule(name, area, margin));
    }

    private static float pixels(String word) {
        CssLength length = CssLength.parse(word.trim());
        if (length == null) return Float.NaN;
        return length.unit() == CssLength.Unit.PX || length.value() == 0f ? length.value() : Float.NaN;
    }
}
