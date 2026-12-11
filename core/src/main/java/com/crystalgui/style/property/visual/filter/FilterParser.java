package com.crystalgui.style.property.visual.filter;

import com.crystalgui.render.image.MaterialArguments;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.CssAngle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.style.property.visual.shadow.ShadowGrammar;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.shadow.ShadowValue;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Reads and writes CSS {@code filter}: {@code none | <filter-function>+}.
 *
 * <p>Ported from Blink's {@code css_parsing_utils::ConsumeFilterFunction} (BSD-3-Clause, see THIRD-PARTY.md). One bad
 * function makes the whole value invalid, unlike {@code backdrop-filter}'s reader. There is no {@code calc()}, and
 * {@code url(#id)} names a {@code filter} of an {@code svg}, which only SVG shapes follow.</p>
 */
final class FilterParser {

    private static final Pattern AMOUNT = Pattern.compile("\\+?(?:\\d+|\\d*\\.\\d+)(?:e[+-]?\\d+)?%?");

    private FilterParser() {
    }

    /** One function as written: an amount, a blur's length, or a drop shadow. */
    private record Written(FilterFunction.Kind kind, float amount, boolean em, @Nullable ShadowValue shadow,
                           @Nullable CgUiImage material) {

        Written(FilterFunction.Kind kind, float amount, boolean em, @Nullable ShadowValue shadow) {
            this(kind, amount, em, shadow, null);
        }

        FilterFunction resolve(float fontSize) {
            if (kind == FilterFunction.Kind.REFERENCE) return FilterFunction.reference(((CgUiImage.Picture) material).path().substring(1));
            if (material != null) return FilterFunction.material(material);
            if (shadow == null) return FilterFunction.of(kind, em ? amount * fontSize : amount);
            ShadowList list = shadow.isFontRelative() ? shadow.resolveAgainst(fontSize) : shadow.compute();
            return FilterFunction.dropShadow(list.get(0));
        }
    }

    /** A parsed list whose {@code em} lengths are not yet pixels. */
    static final class Parsed {
        private final Written[] functions;

        private Parsed(Written[] functions) {
            this.functions = functions;
        }

        boolean isFontRelative() {
            for (Written f : functions) if (f.em || (f.shadow != null && f.shadow.isFontRelative())) return true;
            return false;
        }

        FilterList resolve(float fontSize) {
            FilterFunction[] out = new FilterFunction[functions.length];
            for (int i = 0; i < out.length; i++) out[i] = functions[i].resolve(fontSize);
            return FilterList.of(out);
        }
    }

    /** Null when {@code raw} is not a valid value. */
    @Nullable
    static Parsed parse(@Nullable String raw) {
        if (raw == null) return null;
        String value = raw.trim();
        if (value.equalsIgnoreCase("none")) return new Parsed(new Written[0]);
        List<String> tokens = CssParsingUtil.splitComponents(value);
        if (tokens.isEmpty()) return null;
        Written[] functions = new Written[tokens.size()];
        for (int i = 0; i < functions.length; i++) {
            functions[i] = function(tokens.get(i));
            if (functions[i] == null) return null;
        }
        return new Parsed(functions);
    }

    @Nullable
    private static Written function(String token) {
        int open = token.indexOf('(');
        if (open <= 0 || !token.endsWith(")")) return null;
        if (token.regionMatches(true, 0, "url(", 0, 4)) {
            String id = token.substring(4, token.length() - 1).trim().replace("\"", "").replace("'", "");
            return id.length() > 1 && id.startsWith("#") && id.chars().noneMatch(Character::isWhitespace)
                    ? new Written(FilterFunction.Kind.REFERENCE, 0f, false, null, CgUiImage.Picture.of(id)) : null;
        }
        FilterFunction.Kind kind = kind(token.substring(0, open).toLowerCase(Locale.ROOT));
        if (kind == null) return null;
        // The image grammar's material(), arguments and all
        if (kind == FilterFunction.Kind.MATERIAL) {
            return ImageValue.parse(token) instanceof CgUiImage.Material material
                    ? new Written(kind, 0f, false, null, material) : null;
        }
        String argument = token.substring(open + 1, token.length() - 1).trim();
        if (kind == FilterFunction.Kind.DROP_SHADOW) {
            ShadowValue shadow = new ShadowValue(argument, ShadowGrammar.DROP_SHADOW);
            return shadow.compute() == null ? null : new Written(kind, 0f, false, shadow);
        }
        if (argument.isEmpty()) {
            // Written empty, a function is the amount CSS gives it, not the one that changes nothing
            float amount = kind == FilterFunction.Kind.BLUR || kind == FilterFunction.Kind.HUE_ROTATE ? 0f : 1f;
            return new Written(kind, amount, false, null);
        }
        if (kind == FilterFunction.Kind.BLUR) {
            CssLength length = CssLength.parse(argument);
            if (length == null || length.unit() == CssLength.Unit.PERCENT || length.value() < 0f) return null;
            return finite(kind, length.value(), length.unit() == CssLength.Unit.EM);
        }
        if (kind == FilterFunction.Kind.HUE_ROTATE) {
            Float degrees = CssAngle.parseDegrees(argument);
            return degrees == null ? null : finite(kind, degrees, false);
        }
        String amount = argument.toLowerCase(Locale.ROOT);
        if (!AMOUNT.matcher(amount).matches()) return null;
        boolean percent = amount.endsWith("%");
        float number = Float.parseFloat(percent ? amount.substring(0, amount.length() - 1) : amount);
        return finite(kind, percent ? number / 100f : number, false);
    }

    @Nullable
    private static Written finite(FilterFunction.Kind kind, float amount, boolean em) {
        return Float.isFinite(amount) ? new Written(kind, amount, em, null) : null;
    }

    @Nullable
    private static FilterFunction.Kind kind(String name) {
        for (FilterFunction.Kind kind : FilterFunction.Kind.values()) if (kind.css().equals(name)) return kind;
        return null;
    }

    /** {@code none}, or each function as its computed value is written, a shadow's colour first. */
    static String write(FilterList list) {
        if (list.isNone()) return "none";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            FilterFunction f = list.get(i);
            if (i > 0) out.append(' ');
            if (f.referenceId() != null) {
                out.append("url(#").append(f.referenceId()).append(')');
                continue;
            } else if (f.material() != null) {
                out.append(MaterialArguments.nearer(f.material(), 0f).css());
                continue;
            }
            out.append(f.kind().css()).append('(');
            if (f.shadow() != null) out.append(ShadowList.of(f.shadow()));
            else out.append(number(f.amount()));
            if (f.kind() == FilterFunction.Kind.BLUR) out.append("px");
            else if (f.kind() == FilterFunction.Kind.HUE_ROTATE) out.append("deg");
            out.append(')');
        }
        return out.toString();
    }

    private static String number(float value) {
        return value == (long) value ? Long.toString((long) value) : Float.toString(value);
    }
}
