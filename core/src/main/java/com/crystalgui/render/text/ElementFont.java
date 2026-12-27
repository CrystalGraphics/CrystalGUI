package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgraphics.api.font.CgFontSettings;
import com.crystalgraphics.api.text.CgFontFeature;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.font.FontAlternates;
import com.crystalgui.style.property.visual.text.font.FontFeatures;
import com.crystalgui.style.property.visual.text.font.FontOpticalSizing;
import com.crystalgui.style.property.visual.text.font.FontSizeAdjust;
import com.crystalgui.style.property.visual.text.font.FontSynthesis;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The font an element's computed style asks for: its family and size, and every {@code font-*} property that changes
 * what is shaped. A widget that draws text holds one.
 *
 * <pre>{@code
 * private final ElementFont font = new ElementFont();
 *
 * CgTextLayout.of(text, font.face(this)).build();                    // one weight and style throughout
 * CgTextLayout.of(new CgStyledText(text, spans), font.group(this));  // spans with their own
 *
 * public void computedChanged(StyleProperty<?> property, Object before, Object after) {
 *     if (ElementFont.shapes(property)) reshape();
 * }
 * }</pre>
 *
 * <p>The same answers come back, as the same instances, until the style or the loaded fonts change. Frame thread.</p>
 */
public final class ElementFont {

    private static final List<StyleProperty<?>> PROPERTIES = List.of(
            StylePropertyRegistry.FONT_FAMILY, StylePropertyRegistry.FONT_SIZE, StylePropertyRegistry.FONT_WEIGHT,
            StylePropertyRegistry.FONT_STYLE, StylePropertyRegistry.FONT_WIDTH, StylePropertyRegistry.FONT_SIZE_ADJUST,
            StylePropertyRegistry.FONT_OPTICAL_SIZING, StylePropertyRegistry.FONT_VARIATION_SETTINGS,
            StylePropertyRegistry.FONT_LANGUAGE_OVERRIDE, StylePropertyRegistry.FONT_VARIANT_CAPS,
            StylePropertyRegistry.FONT_VARIANT_LIGATURES, StylePropertyRegistry.FONT_VARIANT_NUMERIC,
            StylePropertyRegistry.FONT_VARIANT_EAST_ASIAN, StylePropertyRegistry.FONT_VARIANT_POSITION,
            StylePropertyRegistry.FONT_VARIANT_ALTERNATES, StylePropertyRegistry.FONT_KERNING,
            StylePropertyRegistry.FONT_FEATURE_SETTINGS, StylePropertyRegistry.FONT_SYNTHESIS_WEIGHT,
            StylePropertyRegistry.FONT_SYNTHESIS_STYLE, StylePropertyRegistry.FONT_SYNTHESIS_SMALL_CAPS,
            StylePropertyRegistry.FONT_SYNTHESIS_POSITION, StylePropertyRegistry.LETTER_SPACING);

    /** Off under {@code letter-spacing}, as in Blink's {@code FontFeatures}: joined letters can't be spread. */
    private static final List<CgFontFeature> UNJOINED = List.of(
            new CgFontFeature("liga", 0), new CgFontFeature("clig", 0), new CgFontFeature("calt", 0));

    /** Whether a change of {@code property} changes the font. */
    public static boolean shapes(StyleProperty<?> property) {
        return PROPERTIES.contains(property);
    }

    private final Object[] seen = new Object[PROPERTIES.size()];
    private int generation = -1;
    private String lang = "";
    private float px;

    /**
     * Fonts are kept at every size for good, so a size that keeps moving, as an animated one or one in {@code vw} under a
     * dragged window, takes whole pixels until it has held still this long.
     */
    private static final long STILL_NANOS = 250_000_000L;
    private static final int MOVING_AFTER = 4;
    private float lastSize = Float.NaN;
    private long movedAt;
    private int moves;
    private boolean moving;
    private CgFontSettings settings = CgFontSettings.NONE;
    private Map<String, Float> axes = Map.of();
    @Nullable
    private CgFontFamily family, face;
    @Nullable
    private CgFontFamilyGroup group;

    private static final MathContext AXIS_DIGITS = new MathContext(3);

    /** The family at the element's size, without its weight and style. */
    public CgFontFamily family(UIElement element) {
        refresh(element);
        if (family == null) {
            family = FontFamilyCache.inLanguage(FontFamilyCache.resolve(stack(), px, width()).withAxes(axes).withSettings(settings), lang);
        }
        return family;
    }

    /** The faces of the family, for spans that choose their own weight and style. */
    public CgFontFamilyGroup group(UIElement element) {
        refresh(element);
        if (group == null) {
            Object slant = value(StylePropertyRegistry.FONT_SYNTHESIS_STYLE);
            group = FontFamilyCache.resolveGroup(stack(), px, width()).with(settings, axes,
                    value(StylePropertyRegistry.FONT_SYNTHESIS_WEIGHT) == FontSynthesis.AUTO,
                    slant == FontSynthesis.AUTO || slant == FontSynthesis.OBLIQUE_ONLY
                            && !((FontStyle) value(StylePropertyRegistry.FONT_STYLE)).italic());
        }
        return group;
    }

    /** Whether the element's text is drawn invisible now, a {@code font-display: block} face of it being awaited. */
    public boolean hidesText(UIElement element) {
        refresh(element);
        return FontFamilyCache.blocksText(stack());
    }

    /** One family at the element's weight and style, for text drawn without spans. */
    public CgFontFamily face(UIElement element) {
        refresh(element);
        if (face == null) {
            FontWeight weight = (FontWeight) value(StylePropertyRegistry.FONT_WEIGHT);
            FontStyle style = (FontStyle) value(StylePropertyRegistry.FONT_STYLE);
            face = weight.equals(FontWeight.NORMAL) && !style.isSlanted() ? family(element)
                    : FontFamilyCache.inLanguage(group(element).face(weight.value(), style.italic(), style.angle()), lang);
        }
        return face;
    }

    private void refresh(UIElement element) {
        var computed = element.computedStyle();
        String content = element.contentLanguage();
        boolean same = generation == FontFamilyCache.generation() && content.equals(lang);
        lang = content;
        for (int i = 0; i < seen.length; i++) {
            Object now = computed.get(PROPERTIES.get(i));
            // Only whether text is spaced reaches the font, so an animated spacing keeps it
            if (PROPERTIES.get(i) == StylePropertyRegistry.LETTER_SPACING) now = ((Number) now).floatValue() != 0f;
            // Values are the cascade's own objects, so a number alone needs comparing by value
            if (now != seen[i] && !(now instanceof Number && Objects.equals(now, seen[i]))) {
                seen[i] = now;
                same = false;
            }
        }
        if (same && !(moving && System.nanoTime() - movedAt > STILL_NANOS)) return;
        generation = FontFamilyCache.generation();
        family = face = null;
        group = null;

        List<CgFontFeature> features = new ArrayList<>();
        features.addAll(features(StylePropertyRegistry.FONT_VARIANT_CAPS));
        features.addAll(features(StylePropertyRegistry.FONT_VARIANT_LIGATURES));
        features.addAll(features(StylePropertyRegistry.FONT_VARIANT_NUMERIC));
        features.addAll(features(StylePropertyRegistry.FONT_VARIANT_EAST_ASIAN));
        features.addAll(features(StylePropertyRegistry.FONT_VARIANT_POSITION));
        features.addAll(((FontAlternates) value(StylePropertyRegistry.FONT_VARIANT_ALTERNATES)).features(stack()));
        features.addAll(features(StylePropertyRegistry.FONT_KERNING));
        if (computed.get(StylePropertyRegistry.LETTER_SPACING) != 0f) features.addAll(UNJOINED);
        features.addAll(features(StylePropertyRegistry.FONT_FEATURE_SETTINGS));   // last, so it wins

        String override = (String) value(StylePropertyRegistry.FONT_LANGUAGE_OVERRIDE);
        // An OpenType tag by name, else the language the content says it is in
        String language = !override.equals("normal") ? "x-hbot" + override.trim() : content.isEmpty() ? null : content;
        settings = CgFontSettings.builder()
                .features(features)
                .language(language)
                .synthesizeSmallCaps(!computed.get(StylePropertyRegistry.FONT_VARIANT_CAPS).features().isEmpty()
                        && value(StylePropertyRegistry.FONT_SYNTHESIS_SMALL_CAPS) == FontSynthesis.AUTO)
                .synthesizePosition(!computed.get(StylePropertyRegistry.FONT_VARIANT_POSITION).features().isEmpty()
                        && value(StylePropertyRegistry.FONT_SYNTHESIS_POSITION) == FontSynthesis.AUTO)
                .build();

        float size = computed.get(StylePropertyRegistry.FONT_SIZE);
        float wantedPx = Math.max(1f, adjusted(stack(), size, computed.get(StylePropertyRegistry.FONT_SIZE_ADJUST)));
        px = moves(wantedPx) ? Math.round(wantedPx) : wantedPx;

        Map<String, Float> wanted = new LinkedHashMap<>();
        float width = computed.get(StylePropertyRegistry.FONT_WIDTH);
        if (width != 100f) wanted.put("wdth", width);
        if (value(StylePropertyRegistry.FONT_OPTICAL_SIZING) == FontOpticalSizing.AUTO) wanted.put("opsz", size);
        wanted.putAll(computed.get(StylePropertyRegistry.FONT_VARIATION_SETTINGS).axes());
        // A face is made and kept for every distinct value, so an animated axis is stepped
        wanted.replaceAll((tag, value) -> new BigDecimal(value, AXIS_DIGITS).floatValue());
        axes = wanted;
    }

    private boolean moves(float size) {
        long now = System.nanoTime();
        boolean lately = now - movedAt < STILL_NANOS;
        if (size != lastSize) {
            moves = lately ? moves + 1 : 0;
            movedAt = now;
            lastSize = size;
        }
        return moving = lately && moves >= MOVING_AFTER;
    }

    /** {@code font-stretch} as a fraction, which chooses among a declared family's faces. */
    private float width() {
        return ((Number) value(StylePropertyRegistry.FONT_WIDTH)).floatValue() / 100f;
    }

    private Object value(StyleProperty<?> property) {
        return seen[PROPERTIES.indexOf(property)];
    }

    @SuppressWarnings("unchecked")
    private List<String> stack() {
        return (List<String>) value(StylePropertyRegistry.FONT_FAMILY);
    }

    private List<CgFontFeature> features(StyleProperty<?> property) {
        return ((FontFeatures) value(property)).features();
    }

    /**
     * The size {@code stack} is drawn at under {@code font-size-adjust}: the one giving its first font's metric the
     * share of {@code size} that {@code adjust} names.
     *
     * <pre>{@code
     * ElementFont.adjusted(stack, 20f, FontSizeAdjust.parse("0.8"));   // 16/x in a font whose x-height is x
     * }</pre>
     */
    public static float adjusted(List<String> stack, float size, FontSizeAdjust adjust) {
        if (Float.isNaN(adjust.value())) return size;
        int at = Math.max(1, Math.round(size));
        float measure = measure(stack, at, adjust.metric());
        return measure <= 0f ? size : size * adjust.value() / (measure / at);
    }

    /** One of {@code font-size-adjust}'s measures of {@code stack}'s first font, in pixels at {@code at}. */
    public static float measure(List<String> stack, int at, String metric) {
        CgFontFamily plain = FontFamilyCache.resolve(stack, at);
        CgFontMetrics metrics = plain.getPrimaryFont().getMetrics();
        return switch (metric) {
            case "cap-height" -> metrics.getCapHeight();
            case "ch-width" -> CgTextLayout.of("0", plain).build().totalWidth();
            case "ic-width", "ic-height" -> CgTextLayout.of("\u6C34", plain).build().totalWidth();
            default -> metrics.getXHeight();
        };
    }
}
