package com.crystalgui.style.sheet;

import com.crystalgraphics.api.text.CgFontPalette;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every palette the parsed stylesheets declare with {@code @font-palette-values}, and what a {@code font-palette} value
 * means for a family stack.
 *
 * <pre>{@code
 * CgFontPalette palette = FontPalettes.resolve("--brand", computed.fontFamily());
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

    private FontPalettes() {
    }

    /** Puts {@code rules} in place of whatever the sheet {@code key} declared before; none removes them. */
    static synchronized void declare(Object key, List<FontPaletteRule> rules) {
        if (rules.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, List.copyOf(rules));
    }

    /** The palette {@code value} means for {@code families}: {@code normal}, {@code light}, {@code dark} or a name. */
    public static CgFontPalette resolve(String value, List<String> families) {
        if (value.equals("normal")) return CgFontPalette.NORMAL;
        if (value.equals("light")) return CgFontPalette.LIGHT;
        if (value.equals("dark")) return CgFontPalette.DARK;
        return named(value, families);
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
