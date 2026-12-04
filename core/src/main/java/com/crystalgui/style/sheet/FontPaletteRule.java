package com.crystalgui.style.sheet;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgraphics.api.text.CgFontPalette;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.sheet.syntax.CssSyntax;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * One {@code @font-palette-values} rule: a palette of a colour font's, under a name {@code font-palette} takes.
 *
 * <pre>{@code
 * @font-palette-values --brand {
 *   font-family: "Quest Emoji";
 *   base-palette: dark;                        // light, dark, or a palette's number
 *   override-colors: 0 #e91e63, 3 #ffffff80;   // colour numbers of that palette, replaced
 * }
 * .badge { font-family: "Quest Emoji"; font-palette: --brand; }
 * }</pre>
 *
 * @param name     the dashed name, such as {@code --brand}
 * @param families the families it applies to
 * @param palette  what it makes of a font
 * @param place    where it is written
 */
public record FontPaletteRule(String name, List<String> families, CgFontPalette palette, SourcePlace place) {

    /** The rule the prelude and descriptors make, or empty with a warning naming what is wrong. */
    static Optional<FontPaletteRule> parse(String prelude, List<CssSyntax.Declaration> descriptors, SourcePlace place) {
        String name = prelude.trim();
        if (!name.startsWith("--") || name.length() < 3 || name.chars().anyMatch(Character::isWhitespace)) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping an @font-palette-values: its name is one dashed word, such as"
                    + " --brand, not '{}'", place.sheet(), place.line(), name);
            return Optional.empty();
        }
        List<String> families = new ArrayList<>();
        CgFontPalette base = CgFontPalette.NORMAL;
        List<int[]> overrides = new ArrayList<>();
        for (CssSyntax.Declaration each : descriptors) {
            String property = each.name().toLowerCase(Locale.ROOT);
            String value = each.value().trim();
            try {
                switch (property) {
                    case "font-family" -> {
                        for (String part : CssParsingUtil.splitTopLevelCommas(value)) {
                            families.add(FontFaceRule.familyName(part.trim()));
                        }
                    }
                    case "base-palette" -> base = switch (value.toLowerCase(Locale.ROOT)) {
                        case "light" -> CgFontPalette.LIGHT;
                        case "dark" -> CgFontPalette.DARK;
                        default -> CgFontPalette.base(Integer.parseInt(value));
                    };
                    case "override-colors" -> {
                        for (String part : CssParsingUtil.splitTopLevelCommas(value)) {
                            String[] pair = part.trim().split("\\s+", 2);
                            Integer argb = pair.length < 2 ? null : CgCssColors.parse(pair[1]);
                            if (argb == null) throw new IllegalArgumentException("a colour number then a colour");
                            overrides.add(new int[] {Integer.parseInt(pair[0]), argb});
                        }
                    }
                    default -> CrystalGuiCore.LOGGER.warn("{} is not an @font-palette-values descriptor — ignoring it",
                            place.of(property));
                }
            } catch (IllegalArgumentException wrong) {
                CrystalGuiCore.LOGGER.warn("{} is '{}', which @font-palette-values does not take ({}) — ignoring it",
                        place.of(property), value, wrong.getMessage());
            }
        }
        if (families.isEmpty()) {
            CrystalGuiCore.LOGGER.warn("{}:{} Skipping '@font-palette-values {}' with no font-family", place.sheet(),
                    place.line(), name);
            return Optional.empty();
        }
        // Applied after the base, whatever order they are written in
        CgFontPalette palette = base;
        for (int[] each : overrides) palette = palette.override(each[0], each[1]);
        return Optional.of(new FontPaletteRule(name, List.copyOf(families), palette, place));
    }
}
