package com.crystalgui.style.property.visual.text.font;

import com.crystalgraphics.api.text.CgFontFeature;
import com.crystalgui.style.property.visual.text.CssStrings;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.FontFeatureValues;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * CSS {@code font-variant-alternates}: a font's other forms, picked by names an {@code @font-feature-values} rule gives
 * to its numbers.
 *
 * <pre>{@code
 * @font-feature-values "Source Serif" {
 *     @styleset { open-digits: 1; }
 *     @swash { fancy: 2; }
 * }
 * h1 { font-variant-alternates: styleset(open-digits) swash(fancy) historical-forms; }
 * }</pre>
 *
 * <p>A name no rule gives for the element's font does nothing.</p>
 */
public record FontAlternates(String css, boolean historical, Map<String, List<String>> functions) {

    public static final FontAlternates NORMAL = new FontAlternates("normal", false, Map.of());

    // Each function, whether it takes several names, and the order it is written in
    private static final List<String> FUNCTIONS =
            List.of("stylistic", "styleset", "character-variant", "swash", "ornaments", "annotation");
    private static final Set<String> LISTS = Set.of("styleset", "character-variant");

    @Override
    public String toString() {
        return css;
    }

    @Nullable
    public static FontAlternates parse(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("normal")) return NORMAL;
        boolean historical = false;
        Map<String, List<String>> found = new LinkedHashMap<>();
        for (String word : CssParsingUtil.splitTopLevelSpaces(text)) {
            if (word.equalsIgnoreCase("historical-forms")) {
                if (historical) return null;
                historical = true;
                continue;
            }
            int open = word.indexOf('(');
            if (open < 0 || !word.endsWith(")")) return null;
            String name = word.substring(0, open).toLowerCase(Locale.ROOT);
            List<String> args = new ArrayList<>();
            for (String arg : CssParsingUtil.splitTopLevelCommas(word.substring(open + 1, word.length() - 1))) {
                String each = CssStrings.identifier(arg.trim());
                if (!each.matches("-?[A-Za-z_\\u0080-\\uffff][-\\w\\u0080-\\uffff]*")) return null;
                args.add(each);
            }
            if (!FUNCTIONS.contains(name) || args.isEmpty() || args.size() > 1 && !LISTS.contains(name)
                    || found.put(name, List.copyOf(args)) != null) return null;
        }
        if (!historical && found.isEmpty()) return null;
        StringBuilder css = new StringBuilder();
        for (String name : FUNCTIONS) {
            if (!found.containsKey(name)) continue;
            if (!css.isEmpty()) css.append(' ');
            css.append(name).append('(').append(String.join(", ", found.get(name))).append(')');
        }
        if (historical) css.append(css.isEmpty() ? "historical-forms" : " historical-forms");
        return new FontAlternates(css.toString(), historical, Map.copyOf(found));
    }

    /** The features these mean for a family stack, as its {@code @font-feature-values} rules say. */
    public List<CgFontFeature> features(List<String> families) {
        if (!historical && functions.isEmpty()) return List.of();
        List<CgFontFeature> out = new ArrayList<>();
        if (historical) out.add(CgFontFeature.enable("hist"));
        for (Map.Entry<String, List<String>> entry : functions.entrySet()) {
            for (String name : entry.getValue()) {
                int[] values = FontFeatureValues.of(families, entry.getKey(), name);
                if (values == null) continue;
                switch (entry.getKey()) {
                    case "stylistic" -> out.add(new CgFontFeature("salt", values[0]));
                    case "swash" -> {
                        out.add(new CgFontFeature("swsh", values[0]));
                        out.add(new CgFontFeature("cswh", values[0]));
                    }
                    case "ornaments" -> out.add(new CgFontFeature("ornm", values[0]));
                    case "annotation" -> out.add(new CgFontFeature("nalt", values[0]));
                    case "styleset" -> {
                        for (int set : values) numbered(out, "ss", set, 20, 1);
                    }
                    case "character-variant" -> numbered(out, "cv", values[0], 99, values.length > 1 ? values[1] : 1);
                    default -> {
                    }
                }
            }
        }
        return out;
    }

    private static void numbered(List<CgFontFeature> out, String prefix, int number, int most, int value) {
        if (number < 1 || number > most) return;
        out.add(new CgFontFeature(prefix + (number < 10 ? "0" : "") + number, value));
    }
}
