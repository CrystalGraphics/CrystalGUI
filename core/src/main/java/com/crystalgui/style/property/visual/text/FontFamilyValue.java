package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Parses a {@code font-family} value: a comma-separated preference stack of family names (declared with
 * {@code @font-face} or installed) and generic families, quoted or not —
 * {@code font-family: "JetBrains Mono", "Cascadia Code", monospace;}.
 * {@code FontFamilyCache} turns the list into a {@code CgFontFamily}; this class only splits and unquotes.
 *
 * <p>Uses {@link CssParsingUtil#splitTopLevelCommas} — the same comma-splitting helper
 * {@code sprite()}/{@code asset()} already use in {@code ImageValue} — even though there's no
 * function-call wrapper here (unlike {@code image(...)}/{@code sprite(...)}), since a bare
 * comma-separated value list is real CSS's own actual {@code font-family:} grammar.</p>
 */
public class FontFamilyValue extends StyleValue<List<String>> {

    public FontFamilyValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected @Nullable List<String> doCompute(String rawValue) {
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) return null;

        List<String> paths = new ArrayList<>();
        for (String part : CssParsingUtil.splitTopLevelCommas(trimmed)) {
            String entry = part.trim();
            String path = unquote(entry);
            if (path.equals(entry)) {
                path = CssStrings.identifier(entry);
                if (!unquotedName(path)) return null;
            }
            if (path.isEmpty()) return null;
            paths.add(path);
        }
        return paths.isEmpty() ? null : paths;
    }

    private static final Set<String> GENERIC = Set.of("serif", "sans-serif", "monospace", "cursive", "fantasy",
            "system-ui", "emoji", "math", "fangsong", "ui-serif", "ui-sans-serif", "ui-monospace", "ui-rounded");

    private static final Set<String> CSS_WIDE = Set.of("inherit", "initial", "unset", "revert", "revert-layer", "revert-rule", "default");

    /** CSS's unquoted name, words that are identifiers, or this engine's resource path. */
    private static boolean unquotedName(String entry) {
        if (entry.indexOf('"') >= 0 || entry.indexOf('\'') >= 0) return false;
        if (CSS_WIDE.contains(entry.toLowerCase(Locale.ROOT))) return false;
        if (entry.indexOf(':') >= 0 || entry.matches("(?i).*\\.(ttf|otf|ttc|woff2?)")) return true;
        String[] words = entry.split("\\s+");
        for (String word : words) {
            if (!word.matches("-?[A-Za-z_\\u0080-\\uffff][-\\w\\u0080-\\uffff]*")) return false;
            if (words.length > 1 && GENERIC.contains(word.toLowerCase(Locale.ROOT))) return false;
        }
        return true;
    }

    private static String unquote(String s) {
        if (s.length() >= 2 && (s.charAt(0) == '"' || s.charAt(0) == '\'') && s.charAt(s.length() - 1) == s.charAt(0)) {
            return s.substring(1, s.length() - 1);
        }
        return s;
    }
}
