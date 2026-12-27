package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The names {@code @font-feature-values} rules give to a font's numbered forms, for {@code font-variant-alternates}.
 *
 * <pre>{@code
 * @font-feature-values "Source Serif" {
 *     @styleset { open-digits: 1; tall: 2 4; }
 *     @character-variant { round-a: 11 2; }     // cv11, its second form
 * }
 * }</pre>
 *
 * <p>The last rule to give a name wins. Threads: any.</p>
 * <p>A name is seen by the documents its sheet is added to ({@link PageDeclarations}).</p>
 */
public final class FontFeatureValues {

    private FontFeatureValues() {
    }

    private static final Set<String> BLOCKS =
            Set.of("stylistic", "styleset", "character-variant", "swash", "ornaments", "annotation");

    /** One rule: the families it is for, and each block's names. */
    record Rule(List<String> families, Map<String, int[]> values) {
    }

    // Threads: guarded by FontFeatureValues.class
    private static final Map<Object, List<Rule>> BY_SHEET = new LinkedHashMap<>();

    static synchronized void declare(Object key, List<Rule> rules) {
        if (rules.isEmpty()) BY_SHEET.remove(key);
        else BY_SHEET.put(key, List.copyOf(rules));
    }

    /** What {@code name} stands for in {@code block} for one of these families, or null for nothing. */
    public static synchronized int[] of(List<String> families, String block, String name) {
        int[] found = null;
        for (Map.Entry<Object, List<Rule>> sheet : BY_SHEET.entrySet()) {
            for (Rule rule : sheet.getValue()) {
                int[] value = rule.values().get(block + ' ' + name);
                if (value != null && shares(rule.families(), families) && PageDeclarations.sees(sheet.getKey())) {
                    found = value;
                }
            }
        }
        return found;
    }

    private static boolean shares(List<String> a, List<String> b) {
        for (int i = 0; i < a.size(); i++) {
            for (int j = 0; j < b.size(); j++) {
                if (a.get(i).equalsIgnoreCase(b.get(j))) return true;
            }
        }
        return false;
    }

    /** @param text the whole rule, from its {@code @} to its closing brace */
    @Nullable
    static Rule parse(String text, SourcePlace place) {
        int open = text.indexOf('{'), close = text.lastIndexOf('}');
        List<String> families = new ArrayList<>();
        if (open > 0) {
            for (String part : CssParsingUtil.splitTopLevelCommas(text.substring("@font-feature-values".length(), open))) {
                if (!part.isBlank()) families.add(FontFaceRule.familyName(part.trim()));
            }
        }
        if (families.isEmpty()) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping an @font-feature-values with no font family", place.sheet(),
                    place.line());
            return null;
        }
        String body = text.substring(open + 1, close < open ? text.length() : close);
        Map<String, int[]> values = new HashMap<>();
        for (CssSyntax.Rule block : CssSyntax.rules(body)) {
            String name = block.atRule() == null ? "" : block.atRule().substring(1).toLowerCase(Locale.ROOT);
            if (!BLOCKS.contains(name)) continue;
            String whole = body.substring(block.start(), block.end());
            int from = whole.indexOf('{');
            if (from < 0) continue;
            // Its names read as an ordinary rule's declarations
            for (CssSyntax.Rule inner : CssSyntax.rules("x " + whole.substring(from))) {
                for (CssSyntax.Declaration each : inner.declarations()) {
                    int[] numbers = numbers(each.value());
                    if (numbers != null) values.put(name + ' ' + each.name(), numbers);
                }
            }
        }
        return new Rule(List.copyOf(families), Map.copyOf(values));
    }

    private static int[] numbers(String value) {
        String[] words = value.trim().split("\\s+");
        int[] out = new int[words.length];
        for (int i = 0; i < words.length; i++) {
            if (!words[i].matches("\\d{1,4}")) return null;
            out[i] = Integer.parseInt(words[i]);
        }
        return out;
    }
}
