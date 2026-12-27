package com.crystalgui.style.property.visual.text.font;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgraphics.api.text.CgFontFeature;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The OpenType features one font property asks for, and the CSS it was written as: the value of
 * {@code font-feature-settings}, {@code font-kerning} and the {@code font-variant-*} longhands.
 *
 * <pre>{@code
 * FontFeatures.numeric("tabular-nums slashed-zero").features();   // tnum, zero
 * FontFeatures.settings("\"ss01\", \"liga\" off").features();     // ss01=1, liga=0
 * }</pre>
 *
 * <p>Each parser answers null for what CSS refuses. A feature a font does not have is skipped by the shaper.</p>
 */
public record FontFeatures(String css, List<CgFontFeature> features) {

    public static final FontFeatures NORMAL = new FontFeatures("normal", List.of());
    /** {@code font-kerning: auto}, which kerns as {@code normal} does. */
    public static final FontFeatures AUTO = new FontFeatures("auto", List.of());

    @Override
    public String toString() {
        return css;
    }

    @Nullable
    public static FontFeatures kerning(String raw) {
        return switch (word(raw)) {
            case "auto" -> AUTO;
            case "normal" -> NORMAL;
            case "none" -> new FontFeatures("none", List.of(new CgFontFeature("kern", 0)));
            default -> null;
        };
    }

    private static final Pattern SETTING = Pattern.compile(
            "\\s*(?:\"((?:\\\\.|[^\"\\\\])*)\"|'((?:\\\\.|[^'\\\\])*)')\\s*(\\d+|on|off)?\\s*", Pattern.CASE_INSENSITIVE);
    private static final Pattern TAG = Pattern.compile("[\\x20-\\x7e]{4}");

    /** {@code font-feature-settings}: a list of four-letter tags, each with a number, {@code on} or {@code off}. */
    @Nullable
    public static FontFeatures settings(String raw) {
        if (word(raw).equals("normal")) return NORMAL;
        List<CgFontFeature> out = new ArrayList<>();
        StringBuilder css = new StringBuilder();
        Matcher found = SETTING.matcher(raw);
        int at = 0;
        while (found.region(at, raw.length()).lookingAt()) {
            String value = found.group(3) == null ? "on" : found.group(3).toLowerCase(Locale.ROOT);
            if (value.length() > 5 && !value.equals("off")) return null;
            int number = value.equals("on") ? 1 : value.equals("off") ? 0 : Integer.parseInt(value);
            String tag = CssParsingUtil.unescape(found.group(1) != null ? found.group(1) : found.group(2));
            if (!TAG.matcher(tag).matches()) return null;
            out.add(new CgFontFeature(tag, number));
            if (!css.isEmpty()) css.append(", ");
            css.append('"').append(tag.replace("\\", "\\\\").replace("\"", "\\\"")).append('"');
            if (number != 1) css.append(' ').append(number);
            at = found.end();
            if (at == raw.length()) return new FontFeatures(css.toString(), List.copyOf(out));
            if (raw.charAt(at) != ',') return null;
            at++;
        }
        return null;
    }

    // Each keyword with the features it turns on or off, grouped: one keyword of a group at most
    private static final String[][] LIGATURES = {
            {"common-ligatures liga=1 clig=1", "no-common-ligatures liga=0 clig=0"},
            {"discretionary-ligatures dlig=1", "no-discretionary-ligatures dlig=0"},
            {"historical-ligatures hlig=1", "no-historical-ligatures hlig=0"},
            {"contextual calt=1", "no-contextual calt=0"}};
    private static final String[][] NUMERIC = {
            {"lining-nums lnum=1", "oldstyle-nums onum=1"},
            {"proportional-nums pnum=1", "tabular-nums tnum=1"},
            {"diagonal-fractions frac=1", "stacked-fractions afrc=1"},
            {"ordinal ordn=1"},
            {"slashed-zero zero=1"}};
    private static final String[][] EAST_ASIAN = {
            {"jis78 jp78=1", "jis83 jp83=1", "jis90 jp90=1", "jis04 jp04=1", "simplified smpl=1", "traditional trad=1"},
            {"full-width fwid=1", "proportional-width pwid=1"},
            {"ruby ruby=1"}};

    private static final Map<String, String> CAPS = Map.of(
            "small-caps", "smcp=1", "all-small-caps", "smcp=1 c2sc=1", "petite-caps", "pcap=1",
            "all-petite-caps", "pcap=1 c2pc=1", "unicase", "unic=1", "titling-caps", "titl=1");

    @Nullable
    public static FontFeatures ligatures(String raw) {
        if (word(raw).equals("none")) {
            return new FontFeatures("none", parse("liga=0 clig=0 dlig=0 hlig=0 calt=0"));
        }
        return groups(raw, LIGATURES);
    }

    @Nullable
    public static FontFeatures numeric(String raw) {
        return groups(raw, NUMERIC);
    }

    @Nullable
    public static FontFeatures eastAsian(String raw) {
        return groups(raw, EAST_ASIAN);
    }

    @Nullable
    public static FontFeatures caps(String raw) {
        String word = word(raw);
        if (word.equals("normal")) return NORMAL;
        String features = CAPS.get(word);
        return features == null ? null : new FontFeatures(word, parse(features));
    }

    @Nullable
    public static FontFeatures position(String raw) {
        return switch (word(raw)) {
            case "normal" -> NORMAL;
            case "sub" -> new FontFeatures("sub", parse("subs=1"));
            case "super" -> new FontFeatures("super", parse("sups=1"));
            default -> null;
        };
    }

    /** {@code normal}, or one keyword from any of {@code groups}, in any order, written back in the groups' order. */
    @Nullable
    private static FontFeatures groups(String raw, String[][] groups) {
        String value = word(raw);
        if (value.equals("normal")) return NORMAL;
        String[] chosen = new String[groups.length];
        for (String word : value.split(" ")) {
            int group = -1;
            for (int g = 0; g < groups.length && group < 0; g++) {
                for (String entry : groups[g]) {
                    if (entry.startsWith(word + " ")) {
                        group = g;
                        if (chosen[g] != null) return null;
                        chosen[g] = entry;
                        break;
                    }
                }
            }
            if (group < 0) return null;
        }
        StringBuilder css = new StringBuilder();
        List<CgFontFeature> out = new ArrayList<>();
        for (String entry : chosen) {
            if (entry == null) continue;
            int space = entry.indexOf(' ');
            if (!css.isEmpty()) css.append(' ');
            css.append(entry, 0, space);
            out.addAll(parse(entry.substring(space + 1)));
        }
        return out.isEmpty() ? null : new FontFeatures(css.toString(), List.copyOf(out));
    }

    private static List<CgFontFeature> parse(String features) {
        List<CgFontFeature> out = new ArrayList<>();
        for (String each : features.split(" ")) {
            out.add(new CgFontFeature(each.substring(0, 4), each.charAt(5) - '0'));
        }
        return List.copyOf(out);
    }

    private static String word(String raw) {
        return raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
