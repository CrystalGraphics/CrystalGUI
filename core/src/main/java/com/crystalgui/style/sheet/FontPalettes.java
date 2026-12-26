package com.crystalgui.style.sheet;

import com.crystalgraphics.api.text.CgFontPalette;
import com.crystalgui.style.CssParsingUtil;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

/**
 * Every palette the parsed stylesheets declare with {@code @font-palette-values}, and what a {@code font-palette} value
 * means for a family stack.
 *
 * <pre>{@code
 * CgFontPalette palette = FontPalettes.resolve("--brand", computed.fontFamily());
 * boolean ok = FontPalettes.isValue("palette-mix(in oklab, light 30%, --brand)");
 * }</pre>
 *
 * <ul>
 *   <li>A name applies where its rule names one of the stack's families; the last declared wins. Otherwise
 *       {@code normal}.</li>
 *   <li>Ask each time a text is shaped: a sheet parsed again can change what a name means.</li>
 *   <li><b>Threads:</b> any; every method takes the class's lock.</li>
 * </ul>
 * <p>A name is seen by the documents its sheet is added to ({@link PageDeclarations}).</p>
 */
public final class FontPalettes {

    // Threads: guarded by FontPalettes.class
    private static final Map<Object, List<FontPaletteRule>> BY_SHEET = new LinkedHashMap<>();

    // Threads: guarded by FontPalettes.class; a mix is read once, as resolving must not allocate
    private static final Map<String, Map<List<String>, CgFontPalette>> MIXES = new HashMap<>();

    private FontPalettes() {
    }

    /** Puts {@code rules} in place of whatever the sheet {@code key} declared before; none removes them. */
    static synchronized void declare(Object key, List<FontPaletteRule> rules) {
        MIXES.clear();
        if (rules.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, List.copyOf(rules));
    }

    /**
     * Whether {@code value} is a {@code font-palette}: {@code normal}, {@code light}, {@code dark}, a {@code --name}
     * or a {@code palette-mix()} of those.
     */
    public static boolean isValue(String value) {
        String text = value.trim();
        if (isMix(text)) return mix(text, name -> CgFontPalette.NORMAL) != null;
        return keyword(text) != null || isName(text);
    }

    /** The palette a {@code font-palette} value means for {@code families}. */
    public static CgFontPalette resolve(String value, List<String> families) {
        if (value.equals("normal")) return CgFontPalette.NORMAL;
        if (value.equals("light")) return CgFontPalette.LIGHT;
        if (value.equals("dark")) return CgFontPalette.DARK;
        return isMix(value) ? mixed(value, families) : named(value, families);
    }

    private static synchronized CgFontPalette mixed(String value, List<String> families) {
        Map<List<String>, CgFontPalette> byFamilies = MIXES.get(value);
        CgFontPalette found = byFamilies == null ? null : byFamilies.get(families);
        if (found != null) return found;
        found = mix(value, name -> {
            CgFontPalette keyword = keyword(name);
            return keyword != null ? keyword : named(name, families);
        });
        if (found == null) found = CgFontPalette.NORMAL;
        MIXES.computeIfAbsent(value, v -> new HashMap<>()).put(List.copyOf(families), found);
        return found;
    }

    private static boolean isMix(String value) {
        return value.regionMatches(true, 0, "palette-mix(", 0, 12);
    }

    @Nullable
    private static CgFontPalette keyword(String word) {
        return switch (word.toLowerCase(Locale.ROOT)) {
            case "normal" -> CgFontPalette.NORMAL;
            case "light" -> CgFontPalette.LIGHT;
            case "dark" -> CgFontPalette.DARK;
            default -> null;
        };
    }

    private static boolean isName(String word) {
        return word.startsWith("--") && word.chars().noneMatch(Character::isWhitespace);
    }

    /** {@code palette-mix(in <space>, <palette> [<p>], <palette> [<p>])}, or null. */
    @Nullable
    private static CgFontPalette mix(String value, Function<String, CgFontPalette> palettes) {
        if (!value.endsWith(")")) return null;
        List<String> args = CssParsingUtil.splitTopLevelCommas(value.substring(12, value.length() - 1));
        if (args.size() != 3) return null;
        List<String> how = CssParsingUtil.splitTopLevelSpaces(args.get(0).trim());
        if (how.size() < 2 || !how.get(0).equalsIgnoreCase("in")) return null;
        CgFontPalette[] mixed = new CgFontPalette[2];
        float[] shares = {-1f, -1f};
        for (int i = 0; i < 2; i++) {
            for (String word : CssParsingUtil.splitTopLevelSpaces(args.get(i + 1).trim())) {
                if (word.endsWith("%") || word.endsWith("%)")) {
                    if (shares[i] >= 0f || (shares[i] = share(word)) < 0f) return null;
                } else if (mixed[i] == null && isMix(word)) {
                    if ((mixed[i] = mix(word, palettes)) == null) return null;
                } else if (mixed[i] == null && (keyword(word) != null || isName(word))) {
                    mixed[i] = palettes.apply(word);
                } else {
                    return null;
                }
            }
            if (mixed[i] == null) return null;
        }
        if (shares[0] < 0f) shares[0] = shares[1] < 0f ? 0.5f : 1f - shares[1];
        if (shares[1] < 0f) shares[1] = 1f - shares[0];
        try {
            return CgFontPalette.mix(mixed[0], mixed[1], String.join(" ", how.subList(1, how.size())), shares[0], shares[1]);
        } catch (IllegalArgumentException notASpace) {
            return null;
        }
    }

    /** {@code 30%} or a folded {@code calc(30%)} as 0 to 1, or -1. */
    private static float share(String word) {
        String text = word.startsWith("calc(") ? word.substring(5, word.length() - 1).trim() : word;
        try {
            float share = Float.parseFloat(text.substring(0, text.length() - 1)) / 100f;
            return share >= 0f && share <= 1f ? share : -1f;
        } catch (NumberFormatException notANumber) {
            return -1f;
        }
    }

    private static synchronized CgFontPalette named(String name, List<String> families) {
        CgFontPalette found = CgFontPalette.NORMAL;
        for (Map.Entry<Object, List<FontPaletteRule>> sheet : BY_SHEET.entrySet()) {
            for (FontPaletteRule rule : sheet.getValue()) {
                if (rule.name().equals(name) && shares(rule.families(), families)
                        && PageDeclarations.sees(sheet.getKey())) {
                    found = rule.palette();
                }
            }
        }
        return found;
    }

    // Indexed loops: asked as a text is shaped, which must not allocate
    private static boolean shares(List<String> a, List<String> b) {
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < b.size(); j++) {
                if (a.get(i).equalsIgnoreCase(b.get(j))) return true;
            }
        }
        return false;
    }
}
