package com.crystalgui.style.sheet;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.variable.VarText;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code color-scheme}: which side of {@code light-dark()} an element and what is inside it take, whatever theme
 * they are in. It travels as the variables do, under the name {@link VarText#SCHEME}.
 *
 * <pre>
 * .parchment { color-scheme: light; }       // light-dark() takes its first colour in here
 * </pre>
 *
 * {@code normal} and {@code light dark} give the theme's side back.
 */
final class ColorSchemes {

    static final String NAME = "color-scheme";

    private ColorSchemes() {
    }

    /** Adds what {@code declared} sets to {@code variables}, and answers whether it was a scheme list. */
    static boolean declare(CssSyntax.Declaration declared, SourcePlace place, List<StyleRule.Variable> variables) {
        List<String> words = List.of(declared.value().trim().toLowerCase(Locale.ROOT).split("\\s+"));
        boolean light = words.contains("light"), dark = words.contains("dark");
        for (String word : words) {
            // Other words are scheme names of an author's own, which CSS takes and no theme has
            if (!word.matches("[a-z][a-z-]*") || words.size() > 1 && word.equals("normal")) {
                CrystalGuiCore.LOGGER.warn("{}: '{}' is no colour scheme", place.of(NAME), declared.value());
                return false;
            }
        }
        String side = light && dark ? "either" : light ? "light" : dark ? "dark" : "theme";
        variables.add(new StyleRule.Variable(VarText.SCHEME, VarText.parse(side), declared.important()));
        return true;
    }
}
