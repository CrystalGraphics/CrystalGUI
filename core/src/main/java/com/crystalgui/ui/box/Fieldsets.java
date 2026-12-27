package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.text.TextAlign;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.style.TaffyStyle.Legend;
import org.jetbrains.annotations.Nullable;

/** HTML's {@code <fieldset>} and the {@code <legend>} on its border. */
final class Fieldsets {

    private static final String FIELDSET = "fieldset", LEGEND = "legend";

    private Fieldsets() {
    }

    static void style(Box box, @Nullable Box host, ComputedStyle computed) {
        TaffyStyle style = box.bridge.style;
        String name = computed.webDefaults() ? box.node.name().local() : "";
        style.holdsLegend = name.equals(FIELDSET);
        style.legend = host != null && name.equals(LEGEND) && host.node.name().local().equals(FIELDSET) ? side(computed) : null;
    }

    /** Blink's {@code ComputeLegendBlockAlignment}: automatic margins, or else {@code text-align}. */
    private static Legend side(ComputedStyle style) {
        boolean start = style.get(LayoutProperties.MARGIN_LEFT).isAuto(), end = style.get(LayoutProperties.MARGIN_RIGHT).isAuto();
        if (start || end) return start && end ? Legend.CENTER : start ? Legend.END : Legend.START;
        TextAlign align = style.get(StylePropertyRegistry.TEXT_ALIGN);
        return align == TextAlign.CENTER ? Legend.CENTER : align == TextAlign.RIGHT || align == TextAlign.END ? Legend.END : Legend.START;
    }

    /** The legend that is on {@code box}'s border, or null. */
    @Nullable
    static Box legend(Box box) {
        if (!box.bridge.style.holdsLegend) return null;
        for (Box each : box.hosted) if (each.bridge.style.legend != null) return each;
        return null;
    }
}
