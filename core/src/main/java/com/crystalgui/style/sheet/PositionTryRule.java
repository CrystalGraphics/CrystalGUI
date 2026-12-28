package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.sheet.syntax.CssSyntax;

import dev.vfyjxf.taffy.style.LengthPercentageAuto;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * CSS {@code @position-try}: a named place to try, for {@code position-try-fallbacks}.
 *
 * <pre>{@code
 * @position-try --under-with-room { position-area: bottom; margin-top: 8px; }
 * @position-try --narrow-above { top: auto; bottom: anchor(top); width: 120px; }
 * .tip { position-area: top; position-try-fallbacks: --under-with-room, flip-inline; }
 * }</pre>
 *
 * <ul>
 *   <li>It takes {@code position-area}, the insets, the sizes, the margins, {@code align-self} and
 *       {@code justify-self}; lengths in pixels or percent, and {@code anchor()}.</li>
 *   <li>An inset or a size is tried by laying the box out with it, so it costs a layout for each one tried.</li>
 *   <li>What it leaves out keeps the box's own.</li>
 * </ul>
 *
 * @param area   null to keep the box's own
 * @param margin top, right, bottom, left in logical pixels, {@code NaN} to keep the box's own
 * @param values the other declarations, computed, by their longhand
 */
public record PositionTryRule(String name, @Nullable PositionArea area, float[] margin,
                              Map<StyleProperty<?>, Object> values) {

    private static final List<StyleProperty<LengthPercentageAuto>> MARGINS = List.of(LayoutProperties.MARGIN_TOP,
            LayoutProperties.MARGIN_RIGHT, LayoutProperties.MARGIN_BOTTOM, LayoutProperties.MARGIN_LEFT);

    private static final Set<StyleProperty<?>> TAKEN = Set.of(LayoutProperties.TOP, LayoutProperties.RIGHT,
            LayoutProperties.BOTTOM, LayoutProperties.LEFT, LayoutProperties.WIDTH, LayoutProperties.HEIGHT,
            LayoutProperties.MIN_WIDTH, LayoutProperties.MIN_HEIGHT, LayoutProperties.MAX_WIDTH,
            LayoutProperties.MAX_HEIGHT, LayoutProperties.ALIGN_SELF, LayoutProperties.JUSTIFY_SELF,
            LayoutProperties.MARGIN_TOP, LayoutProperties.MARGIN_RIGHT, LayoutProperties.MARGIN_BOTTOM,
            LayoutProperties.MARGIN_LEFT);

    /** Whether trying it takes a layout: it says more than where the box goes and what margins it has. */
    public boolean laysOut() {
        for (StyleProperty<?> property : values.keySet()) {
            if (!MARGINS.contains(property)) return true;
        }
        return false;
    }

    static Optional<PositionTryRule> parse(String name, List<CssSyntax.Declaration> declarations, SourcePlace place) {
        if (!name.startsWith("--") || name.matches("(?s).*[\\s,].*")) {
            CrystalGuiCore.LOGGER.warn("{} is skipped: its name starts with --", place.of("@position-try " + name));
            return Optional.empty();
        }
        PositionArea area = null;
        Map<StyleProperty<?>, Object> values = new LinkedHashMap<>();
        for (CssSyntax.Declaration each : declarations) {
            boolean read = false;
            if (each.name().equalsIgnoreCase("position-area")) {
                area = PositionArea.parse(each.value());
                read = area != null;
            } else if (!each.isCustom()) {
                List<StyleRule.Declaration> parsed = new ArrayList<>();
                DeclarationParser.parse(parsed, each, place);
                read = !parsed.isEmpty();
                for (StyleRule.Declaration one : parsed) {
                    Object value = TAKEN.contains(one.property()) ? one.value().compute() : null;
                    if (value != null) values.put(one.property(), value);
                    else read = false;
                }
            }
            if (!read) {
                CrystalGuiCore.LOGGER.warn("{}: '{}: {}' is not read there", place.of("@position-try " + name),
                        each.name(), each.value());
            }
        }
        float[] margin = new float[4];
        for (int side = 0; side < 4; side++) {
            margin[side] = values.get(MARGINS.get(side)) instanceof LengthPercentageAuto length && length.isLength()
                    ? length.getValue() : Float.NaN;
        }
        return Optional.of(new PositionTryRule(name, area, margin, values));
    }
}
