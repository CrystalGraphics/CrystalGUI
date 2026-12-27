package com.crystalgui.style.property.visual.shadow;

import java.util.Arrays;
import com.crystalgraphics.api.paint.effect.CgContour;
import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.paint.PaintBlend;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reads and writes CSS shadow values for every {@link ShadowGrammar}.
 *
 * <p>Ported from Blink's {@code css_parsing_utils::ConsumeShadow} and {@code ParseSingleShadow}
 * (BSD-3-Clause, see THIRD-PARTY.md). The colour and {@code inset} may each come before or after the
 * lengths; the lengths are contiguous; a second colour or a second {@code inset} fails; and whatever a
 * shadow leaves unconsumed fails the whole list.</p>
 *
 * <p>Two deliberate differences from CSS: a number with no unit is a pixel length except in
 * {@code drop-shadow()} ({@link ShadowGrammar#bareNumbers}), and there is no {@code calc()}.</p>
 */
final class ShadowParser {

    private static final int X = 0, Y = 1, BLUR = 2, SPREAD = 3, DISTANCE = 4;

    private ShadowParser() {
    }

    /** A parsed list whose {@code em} lengths are not yet pixels. */
    static final class Parsed {
        private final float[][] lengths;   // per shadow: x, y, blur, spread, as authored numbers
        private final boolean[][] em;      // per shadow: which of those are em multiples
        private final int[] argb;
        /** The colour of an entry written in a modern syntax, or null. */
        private final StyleColor[] modern;
        private final boolean[] currentColor;
        private final boolean[] inset;
        private final boolean[] fromFill;
        private final PaintBlend[] blend;
        private final CgUiImage[] material;
        private final boolean[] colourGiven;
        private final CgContour[] contour;
        private final boolean[] antiAliased;
        private final float[] noise;
        private final boolean[] cast;
        private final float[] range, jitter;
        private final boolean[] precise, fromCentre, knockout;

        private Parsed(int count) {
            lengths = new float[count][5];
            em = new boolean[count][5];
            contour = new CgContour[count];
            antiAliased = new boolean[count];
            noise = new float[count];
            cast = new boolean[count];
            range = new float[count];
            Arrays.fill(range, 1f);
            jitter = new float[count];
            precise = new boolean[count];
            fromCentre = new boolean[count];
            knockout = new boolean[count];
            argb = new int[count];
            modern = new StyleColor[count];
            currentColor = new boolean[count];
            inset = new boolean[count];
            fromFill = new boolean[count];
            blend = new PaintBlend[count];
            material = new CgUiImage[count];
            colourGiven = new boolean[count];
        }

        boolean isFontRelative() {
            for (boolean[] row : em) for (boolean e : row) if (e) return true;
            return false;
        }

        ShadowList resolve(float fontSize) {
            int count = argb.length;
            if (count == 0) return ShadowList.NONE;
            Shadow[] out = new Shadow[count];
            for (int i = 0; i < count; i++) {
                float x = px(i, X, fontSize), y = px(i, Y, fontSize);
                float blur = px(i, BLUR, fontSize), spread = px(i, SPREAD, fontSize);
                StyleColor color = currentColor[i] ? StyleColor.CURRENT : modern[i] != null ? modern[i] : StyleColor.of(argb[i]);
                boolean plain = contour[i] == null && noise[i] == 0f && !cast[i] && range[i] == 1f && jitter[i] == 0f
                        && !precise[i] && !fromCentre[i] && !knockout[i];
                Shadow.Falloff falloff = plain ? null : new Shadow.Falloff(contour[i], antiAliased[i], noise[i],
                        cast[i] ? px(i, DISTANCE, fontSize) : Float.NaN, range[i], jitter[i], precise[i], fromCentre[i],
                        knockout[i]);
                out[i] = new Shadow(x, y, blur, spread, color, inset[i], fromFill[i],
                        blend[i] != null ? blend[i] : PaintBlend.NORMAL, material[i], falloff);
            }
            return ShadowList.of(out);
        }

        private float px(int shadow, int field, float fontSize) {
            float value = lengths[shadow][field];
            return em[shadow][field] ? value * fontSize : value;
        }
    }

    /** Null when {@code raw} is not a valid value for {@code grammar}. */
    @Nullable
    static Parsed parse(String raw, ShadowGrammar grammar) {
        if (raw == null) return null;
        String value = raw.trim();
        if (value.isEmpty()) return null;

        // ConsumeShadow: `none` alone, or a comma-separated list.
        if (value.equalsIgnoreCase("none")) return grammar.list ? new Parsed(0) : null;

        List<String> items = CssParsingUtil.splitTopLevelCommas(value);
        if (!grammar.list && items.size() != 1) return null;

        Parsed parsed = new Parsed(items.size());
        for (int i = 0; i < items.size(); i++) {
            List<String> tokens = new ArrayList<>(CssParsingUtil.splitComponents(items.get(i)));
            if (!takeTextPaint(tokens, grammar, parsed, i)) return null;
            if (tokens.isEmpty() || !parseSingle(tokens, grammar, parsed, i)) return null;
            if (parsed.material[i] != null && parsed.colourGiven[i]) return null;   // a material is the colour
        }
        return parsed;
    }

    /**
     * Takes our own words out of a shadow's tokens, wherever they stand, before Blink's grammar reads the rest:
     * {@code fill}, a blend mode and {@code material(...)}, each at most once and only where the grammar takes
     * it.
     */
    private static boolean takeTextPaint(List<String> tokens, ShadowGrammar grammar, Parsed out, int index) {
        for (int t = tokens.size() - 1; t >= 0; t--) {
            String token = tokens.get(t), lower = token.toLowerCase(Locale.ROOT);
            if (lower.equals("fill")) {
                if (!grammar.textPaint || out.fromFill[index]) return false;
                out.fromFill[index] = true;
            } else if (lower.startsWith("contour(") && lower.endsWith(")")) {
                if (!grammar.textPaint || out.contour[index] != null) return false;
                String inside = lower.substring("contour(".length(), lower.length() - 1).trim();
                if (inside.endsWith("anti-aliased")) {
                    out.antiAliased[index] = true;
                    inside = inside.substring(0, inside.length() - "anti-aliased".length()).trim();
                }
                out.contour[index] = CgContour.parse(inside);
                if (out.contour[index] == null) return false;
            } else if (lower.startsWith("noise(") && lower.endsWith(")")) {
                Float amount = amount(lower.substring("noise(".length(), lower.length() - 1).trim());
                if (!grammar.textPaint || out.noise[index] != 0f || amount == null) return false;
                out.noise[index] = amount;
            } else if (lower.startsWith("range(") && lower.endsWith(")")) {
                Float amount = amount(lower.substring("range(".length(), lower.length() - 1).trim());
                if (!grammar.textPaint || out.range[index] != 1f || amount == null || amount == 0f) return false;
                out.range[index] = amount;
            } else if (lower.startsWith("jitter(") && lower.endsWith(")")) {
                Float amount = amount(lower.substring("jitter(".length(), lower.length() - 1).trim());
                if (!grammar.textPaint || out.jitter[index] != 0f || amount == null) return false;
                out.jitter[index] = amount;
            } else if (lower.equals("precise")) {
                if (!grammar.textPaint || out.precise[index]) return false;
                out.precise[index] = true;
            } else if (lower.equals("from-center")) {
                if (!grammar.textPaint || out.fromCentre[index]) return false;
                out.fromCentre[index] = true;
            } else if (lower.equals("knockout")) {
                if (!grammar.textPaint || out.knockout[index]) return false;
                out.knockout[index] = true;
            } else if (lower.startsWith("light(") && lower.endsWith(")")) {
                CssLength distance = CssLength.parse(lower.substring("light(".length(), lower.length() - 1).trim());
                if (!grammar.textPaint || out.cast[index] || distance == null
                        || distance.unit() == CssLength.Unit.PERCENT) {
                    return false;
                }
                // Only where x and y would stand: no length before it
                for (int before = 0; before < t; before++) {
                    String other = tokens.get(before);
                    if (CssLength.parse(other) != null || CssLength.parse(other + "px") != null) return false;
                }
                out.cast[index] = true;
                out.lengths[index][DISTANCE] = distance.value();
                out.em[index][DISTANCE] = distance.unit() == CssLength.Unit.EM;
                // It stands where x and y do, which are then 0
                tokens.set(t, "0px");
                tokens.add(t, "0px");
                continue;
            } else if (PaintBlend.parse(lower) != null) {
                if (!grammar.textPaint || out.blend[index] != null) return false;
                out.blend[index] = PaintBlend.parse(lower);
            } else if (isPaint(lower) && token.endsWith(")")) {
                // A material anywhere one paints; a gradient or picture on text and pictures only
                boolean material = lower.startsWith("material(");
                if (!grammar.material || !material && !grammar.textPaint || out.material[index] != null) return false;
                CgUiImage paint = ImageValue.parse(token);
                if (paint == null || paint == CgUiImage.NONE) return false;
                out.material[index] = paint;
            } else {
                continue;
            }
            tokens.remove(t);
        }
        return true;
    }

    // A fraction of 0 to 1, as a number or a percentage
    @Nullable
    private static Float amount(String text) {
        float scale = 1f;
        if (text.endsWith("%")) {
            text = text.substring(0, text.length() - 1);
            scale = 0.01f;
        }
        try {
            float value = Float.parseFloat(text) * scale;
            return value >= 0f && value <= 1f ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isPaint(String lower) {
        return lower.startsWith("material(") || lower.startsWith("url(") || lower.startsWith("pattern(")
                || lower.startsWith("linear-gradient(") || lower.startsWith("radial-gradient(")
                || lower.startsWith("conic-gradient(") || lower.startsWith("reflected-gradient(")
                || lower.startsWith("diamond-gradient(") || lower.startsWith("distance-gradient(");
    }

    /** {@code ParseSingleShadow}, token for token. */
    private static boolean parseSingle(List<String> tokens, ShadowGrammar grammar, Parsed out, int index) {
        Cursor cursor = new Cursor(tokens);

        Color color = consumeColor(cursor);
        boolean inset = false;
        if (cursor.peekIs("inset")) {
            if (!grammar.insetAndSpread) return false;
            inset = true;
            cursor.advance();
            if (color == null) color = consumeColor(cursor);
        }

        if (!consumeLength(cursor, grammar, false, out, index, X)) return false;
        if (!consumeLength(cursor, grammar, false, out, index, Y)) return false;

        boolean blur = consumeLength(cursor, grammar, true, out, index, BLUR);
        if (blur && grammar.spread) {
            consumeLength(cursor, grammar, grammar.spreadNonNegative, out, index, SPREAD);
        }

        if (!cursor.atEnd()) {
            if (color == null) color = consumeColor(cursor);
            if (cursor.peekIs("inset")) {
                if (!grammar.insetAndSpread || inset) return false;
                inset = true;
                cursor.advance();
                if (color == null) color = consumeColor(cursor);
            }
        }
        // ConsumeCommaSeparatedList requires each item to be consumed up to its comma.
        if (!cursor.atEnd()) return false;

        // from-center is an inset one's, knockout an outer one's
        if (out.fromCentre[index] && !inset || out.knockout[index] && inset) return false;
        out.inset[index] = inset;
        out.colourGiven[index] = color != null;
        if (color == null || color.current) {
            out.currentColor[index] = true;
        } else {
            out.argb[index] = color.argb;
            if (color.css != null) out.modern[index] = StyleColor.written(color.css, color.argb);
        }
        return true;
    }

    private record Color(int argb, boolean current, @Nullable String css) {
    }

    /** {@code ConsumeColor}: a colour token, or nothing consumed. */
    @Nullable
    private static Color consumeColor(Cursor cursor) {
        if (cursor.atEnd()) return null;
        String token = cursor.peek();
        if (token.equalsIgnoreCase("currentcolor")) {
            cursor.advance();
            return new Color(0, true, null);
        }
        Integer argb = ColorValue.parseCssColor(token);
        if (argb == null) return null;
        cursor.advance();
        return new Color(argb, false, token);
    }

    /**
     * {@code ConsumeLength} with a value range: a length is consumed only when it is one and it is in
     * range, so {@code 10px 20px -30px} leaves the negative blur behind and fails as leftover input.
     */
    private static boolean consumeLength(Cursor cursor, ShadowGrammar grammar, boolean nonNegative, Parsed out,
                                         int index, int field) {
        if (cursor.atEnd()) return false;
        CssLength length = CssLength.parse(cursor.peek());
        if (length == null && grammar.bareNumbers) length = CssLength.parse(cursor.peek() + "px");
        if (length == null || length.unit() == CssLength.Unit.PERCENT) return false;
        if (!Float.isFinite(length.value()) || (nonNegative && length.value() < 0f)) return false;
        out.lengths[index][field] = length.value();
        out.em[index][field] = length.unit() == CssLength.Unit.EM;
        cursor.advance();
        return true;
    }

    private static final class Cursor {
        private final List<String> tokens;
        private int at;

        Cursor(List<String> tokens) {
            this.tokens = tokens;
        }

        boolean atEnd() {
            return at >= tokens.size();
        }

        String peek() {
            return tokens.get(at);
        }

        boolean peekIs(String keyword) {
            return !atEnd() && tokens.get(at).equalsIgnoreCase(keyword);
        }

        void advance() {
            at++;
        }
    }

    // ── Writing ──────────────────────────────────────────────────────────────────────────────────

    /**
     * {@code none}, or each shadow as {@code <color> <x> <y> <blur>}, then {@code <spread>} and
     * {@code inset} when present. The blur is always written, as a computed value is.
     *
     * <p>A colour mid-transition between a literal and {@code currentcolor} writes its literal part: no
     * spelling here holds the mix, and a transition is never what gets serialised.</p>
     */
    static String write(ShadowList list) {
        if (list.isEmpty()) return "none";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            Shadow s = list.get(i);
            if (i > 0) out.append(", ");
            out.append(s.material() != null ? s.material().css()
                    : s.color().isCurrentColor() ? "currentcolor" : s.color().css());
            Shadow.Falloff f = s.falloff();
            if (f != null && f.cast()) out.append(" light(").append(px(f.lightDistance())).append(')');
            else out.append(' ').append(px(s.x())).append(' ').append(px(s.y()));
            out.append(' ').append(px(s.blur()));
            if (s.spread() != 0f) out.append(' ').append(px(s.spread()));
            if (s.inset()) out.append(" inset");
            if (s.fromFill()) out.append(" fill");
            if (s.blend() != PaintBlend.NORMAL) out.append(' ').append(s.blend().css());
            if (f != null && f.contour() != null) {
                out.append(" contour(").append(f.contour().text()).append(f.antiAliased() ? " anti-aliased)" : ")");
            }
            if (f != null && f.noise() > 0f) out.append(" noise(").append(Math.round(f.noise() * 1000f) / 10f).append("%)");
            if (f != null && f.range() != 1f) out.append(" range(").append(Math.round(f.range() * 1000f) / 10f).append("%)");
            if (f != null && f.jitter() > 0f) out.append(" jitter(").append(Math.round(f.jitter() * 1000f) / 10f).append("%)");
            if (f != null && f.precise()) out.append(" precise");
            if (f != null && f.fromCentre()) out.append(" from-center");
            if (f != null && f.knockout()) out.append(" knockout");
        }
        return out.toString();
    }

    private static String px(float value) {
        if (value == (long) value) return (long) value + "px";
        return value + "px";
    }
}
