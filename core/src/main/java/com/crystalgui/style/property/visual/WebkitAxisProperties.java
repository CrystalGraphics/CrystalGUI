package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.border.LengthPercentProperty;
import com.crystalgui.style.property.visual.transform.TransformOriginShorthand;

/**
 * Chromium's one-axis longhands of pair properties: {@code -webkit-border-horizontal-spacing} and
 * {@code -webkit-border-vertical-spacing} for {@code border-spacing}, {@code -webkit-perspective-origin-x} and
 * {@code -y} for {@code perspective-origin}. A sheet that sets one replaces that axis of the pair, wherever the pair
 * came from; the reader of the pair asks {@code isSet} first, so a document with none reads what it did.
 *
 * <pre>{@code
 * table { border-spacing: 2px; -webkit-border-horizontal-spacing: 8px; }   // 8px across, 2px down
 * }</pre>
 */
public final class WebkitAxisProperties {

    public static final StyleProperty<CssLength> WEBKIT_BORDER_HORIZONTAL_SPACING = spacing("-webkit-border-horizontal-spacing");
    public static final StyleProperty<CssLength> WEBKIT_BORDER_VERTICAL_SPACING = spacing("-webkit-border-vertical-spacing");
    public static final StyleProperty<LengthPercent> WEBKIT_PERSPECTIVE_ORIGIN_X =
            StylePropertyRegistry.create(new LengthPercentProperty("-webkit-perspective-origin-x", TransformOriginShorthand.CENTER));
    public static final StyleProperty<LengthPercent> WEBKIT_PERSPECTIVE_ORIGIN_Y =
            StylePropertyRegistry.create(new LengthPercentProperty("-webkit-perspective-origin-y", TransformOriginShorthand.CENTER));

    private WebkitAxisProperties() {
    }

    /** Forces the class, so its properties register. */
    public static void init() {
    }

    private static StyleProperty<CssLength> spacing(String name) {
        return StylePropertyRegistry.create(name, CssLength.class, CssLength.parse("0"), raw -> {
            CssLength length = CssLength.parse(raw.trim());
            boolean refused = length == null || length.unit() == CssLength.Unit.PERCENT || length.value() < 0f;
            return StyleValue.of(raw, refused ? null : length);
        }).setInheritable(true);
    }
}
