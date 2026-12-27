package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.sheet.syntax.CssSyntax;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code accent-color} in a stylesheet: the theme's accent variables, and the ones checkboxes, switches, sliders
 * and progress bars are filled with, set on what the rule chooses. Variables reach what is inside, so it inherits as in
 * CSS.
 *
 * <pre>
 *   .options { accent-color: #e0a030; }     // its checkboxes, switches and sliders turn gold
 * </pre>
 *
 * <p>{@code auto}, {@code initial} and {@code revert} put the theme's own back; {@code currentcolor},
 * {@code inherit} and {@code unset} set nothing. The hover and soft shades are mixed from a colour written out; from a
 * {@code var()} they are the colour itself.</p>
 */
final class AccentColor {

    static final String NAME = "accent-color";

    /** The built-in controls' own fills, which a theme sets apart from its accent. */
    private static final List<String> CONTROL_FILLS = List.of("--checkbox-checked-bg", "--switch-checked-bg",
            "--slider-fill", "--config-slider-fill", "--progress-fill-bg");

    private AccentColor() {
    }

    /** Adds what {@code declared} sets to {@code variables}; false when it is no colour. */
    static boolean declare(CssSyntax.Declaration declared, SourcePlace place, List<StyleRule.Variable> variables) {
        String value = declared.value().trim();
        CssWide keyword = CssWide.of(value);
        // currentcolor names no one colour to shade, so the controls keep theirs
        if (value.equalsIgnoreCase("currentcolor") || keyword == CssWide.INHERIT || keyword == CssWide.UNSET) return true;
        if (value.equalsIgnoreCase("auto") || keyword != null) value = "revert";
        String hover = value, soft = value;
        if (!value.equals("revert") && !value.toLowerCase(Locale.ROOT).startsWith("var(")) {
            Integer argb = ColorValue.parseCssColor(value);
            if (argb == null) {
                CrystalGuiCore.LOGGER.warn("{}: '{}' is no colour", place.of(NAME), value);
                return false;
            }
            int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
            hover = rgba(r + (255 - r) * 15 / 100, g + (255 - g) * 15 / 100, b + (255 - b) * 15 / 100, a);
            // See-through, so it sits as quietly on a light panel as on a dark one
            soft = rgba(r, g, b, a * 45 / 100);
        }
        add(variables, declared, place, "--accent", value);
        add(variables, declared, place, "--accent-hover", hover);
        add(variables, declared, place, "--accent-soft", soft);
        for (String fill : CONTROL_FILLS) add(variables, declared, place, fill, value);
        return true;
    }

    private static String rgba(int r, int g, int b, int a) {
        return "rgba(" + r + ", " + g + ", " + b + ", " + a / 255f + ")";
    }

    private static void add(List<StyleRule.Variable> variables, CssSyntax.Declaration declared, SourcePlace place,
                            String name, String value) {
        StyleRule.Variable made = DeclarationParser.variable(new CssSyntax.Declaration(name, value, declared.important(),
                declared.start(), declared.end(), declared.nameStart(), declared.nameEnd(), declared.valueStart(),
                declared.valueEnd(), declared.valueLimit()), place);
        if (made != null) variables.add(made);
    }
}
