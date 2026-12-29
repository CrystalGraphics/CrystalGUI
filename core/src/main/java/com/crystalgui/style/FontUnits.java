package com.crystalgui.style;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgui.render.text.ElementFont;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.font.FontSizeAdjust;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CSS {@code ex}, {@code ch} and {@code lh}: the x-height and the width of a {@code 0} in an element's own font, as
 * multiples of its font size, and the height of its line. A value in one is rewritten in {@code em} for the element
 * that has it, then resolved as any {@code em} is.
 *
 * <pre>{@code
 * long units = FontUnits.of(element);
 * FontUnits.inEm("calc(10ch + 1ex)", units, 0f); // calc(6em + 0.53em), in a font whose 0 is 0.6em wide
 * FontUnits.inEm("2lh", 0L, 1.5f);               // 3.0em, where the line is 1.5 of the font size
 * }</pre>
 *
 * <p>{@code ex} and {@code ch} are half an {@code em}, CSS's fallback, where no font can be read, as on a server. A
 * {@code normal} line is 1.2 of the font size.</p>
 */
public final class FontUnits {

    private static final Pattern WRITTEN = Pattern.compile("(?<![\\w.])([+-]?(?:\\d+(?:\\.\\d+)?|\\.\\d+))(ex|ch|lh)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final long FALLBACK = pack(0.5f, 0.5f);
    /** The size the font is measured at: large, so hinting does not show in the ratio. */
    private static final int MEASURED_AT = 64;

    /** Measured once for each font stack and adjustment: a resolution asks again for every element it is shared by. */
    private static final Map<Object, Map<FontSizeAdjust, Long>> MEASURED = new ConcurrentHashMap<>();
    private static volatile int generation;
    private static final Map<Object, Map<String, Float>> RATIOS = new ConcurrentHashMap<>();

    private FontUnits() {
    }

    /**
     * Whether {@code raw} has a unit measured on an element: {@code ex}, {@code ch} or {@code lh}.
     *
     * <pre>{@code FontUnits.measured("calc(2ch + 1px)"); // true}</pre>
     */
    public static boolean measured(String raw) {
        return (raw.indexOf('h') >= 0 || raw.indexOf('H') >= 0 || raw.indexOf('x') >= 0 || raw.indexOf('X') >= 0)
                && WRITTEN.matcher(raw).find();
    }

    /** Whether {@code raw} has a unit of the font's own measures: {@code ex} or {@code ch}. */
    static boolean ofGlyphs(String raw) {
        return has(raw, false);
    }

    /** Whether {@code raw} has an {@code lh}. */
    static boolean ofLines(String raw) {
        return has(raw, true);
    }

    private static boolean has(String raw, boolean lines) {
        Matcher found = WRITTEN.matcher(raw);
        while (found.find()) {
            if (found.group(2).equalsIgnoreCase("lh") == lines) return true;
        }
        return false;
    }

    /** Both ratios of {@code element}'s font, as one number, never 0. */
    static long of(@Nullable Styleable element) {
        if (element == null) return FALLBACK;
        List<String> stack = element.getStyle().getGeneralGroup().fontFamily();
        FontSizeAdjust adjust = (FontSizeAdjust) element.getStyle().getComputed(StylePropertyRegistry.FONT_SIZE_ADJUST);
        if (adjust == null) adjust = FontSizeAdjust.NONE;
        current();
        Map<FontSizeAdjust, Long> sizes = MEASURED.computeIfAbsent(FontFamilyCache.measureKey(stack), k -> new ConcurrentHashMap<>(1));
        Long known = sizes.get(adjust);
        if (known != null) return known;
        long made = measure(stack, adjust);
        sizes.put(adjust, made);
        return made;
    }

    /**
     * A {@code font-size-adjust} measure of {@code element}'s first font as a fraction of the font size, or NaN where no
     * font can be read.
     */
    static float ratio(Styleable element, String metric) {
        List<String> stack = element.getStyle().getGeneralGroup().fontFamily();
        current();
        return RATIOS.computeIfAbsent(FontFamilyCache.measureKey(stack), k -> new ConcurrentHashMap<>(1)).computeIfAbsent(metric, k -> {
            try {
                float measure = ElementFont.measure(stack, MEASURED_AT, metric);
                return measure > 0f ? measure / MEASURED_AT : Float.NaN;
            } catch (RuntimeException | LinkageError unreadable) {
                return Float.NaN;
            }
        });
    }

    /** Forgets what was measured once a face has loaded or changed. */
    private static void current() {
        int faces = FontFamilyCache.generation();
        if (faces != generation) {
            MEASURED.clear();
            RATIOS.clear();
            generation = faces;
        }
    }

    private static long measure(List<String> stack, FontSizeAdjust adjust) {
        try {
            CgFontFamily font = FontFamilyCache.resolve(stack, MEASURED_AT);
            // `font-size-adjust` draws the font at another size, which these follow and `em` does not
            float scale = ElementFont.adjusted(stack, MEASURED_AT, adjust) / MEASURED_AT;
            float ex = scale * font.getLayoutMetrics().getXHeight() / MEASURED_AT;
            float ch = scale * CgTextLayout.of("0", font).build().totalWidth() / MEASURED_AT;
            return ex > 0f && ch > 0f ? pack(ex, ch) : FALLBACK;
        } catch (RuntimeException | LinkageError unreadable) {
            return FALLBACK;
        }
    }

    /** {@code raw} with each unit in {@code em}: {@code units} from {@link #of}, and {@code line} an {@code lh} of them. */
    static String inEm(String raw, long units, float line) {
        float ex = Float.intBitsToFloat((int) (units >>> 32)), ch = Float.intBitsToFloat((int) units);
        Matcher found = WRITTEN.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            String unit = found.group(2);
            float ratio = unit.equalsIgnoreCase("ex") ? ex : unit.equalsIgnoreCase("ch") ? ch : line;
            found.appendReplacement(out, Float.parseFloat(found.group(1)) * ratio + "em");
        }
        found.appendTail(out);
        return out.toString();
    }

    private static long pack(float ex, float ch) {
        return (long) Float.floatToIntBits(ex) << 32 | Float.floatToIntBits(ch) & 0xFFFFFFFFL;
    }
}
