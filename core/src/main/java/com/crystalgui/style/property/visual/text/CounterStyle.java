package com.crystalgui.style.property.visual.text;

import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * CSS's predefined counter styles: how {@code counter(name, style)} writes a number.
 *
 * <pre>{@code
 * CounterStyle.UPPER_ROMAN.format(4);   // "IV"
 * CounterStyle.of("lower-alpha").format(27);   // "aa"
 * }</pre>
 *
 * A number a style cannot write, as a roman zero, is written in decimal. A sheet's own {@code @counter-style} is
 * {@link CounterStyleRule}, and {@link CounterStyles.Named} finds either by name.
 */
public enum CounterStyle implements CounterFormat {
    DECIMAL, DECIMAL_LEADING_ZERO, LOWER_ROMAN, UPPER_ROMAN, LOWER_ALPHA, UPPER_ALPHA, LOWER_GREEK, DISC, CIRCLE,
    SQUARE, DISCLOSURE_OPEN, DISCLOSURE_CLOSED;

    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz";
    private static final String GREEK = "αβγδεζηθικλμνξοπρστυφχψω";
    private static final String[] ROMAN = {"m", "cm", "d", "cd", "c", "xc", "l", "xl", "x", "ix", "v", "iv", "i"};
    private static final int[] ROMAN_VALUES = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};

    @Nullable
    public static CounterStyle of(String css) {
        String name = css.toLowerCase(Locale.ROOT);
        if (name.equals("lower-latin")) return LOWER_ALPHA;
        if (name.equals("upper-latin")) return UPPER_ALPHA;
        for (CounterStyle style : values()) {
            if (style.css().equals(name)) return style;
        }
        return null;
    }

    @Override
    public String css() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    @Override
    public String format(int value) {
        return switch (this) {
            case DECIMAL -> Integer.toString(value);
            case DECIMAL_LEADING_ZERO -> value > -10 && value < 10 ? (value < 0 ? "-0" : "0") + Math.abs(value)
                    : Integer.toString(value);
            case LOWER_ROMAN -> roman(value);
            case UPPER_ROMAN -> roman(value).toUpperCase(Locale.ROOT);
            case LOWER_ALPHA -> letters(value, ALPHABET);
            case UPPER_ALPHA -> letters(value, ALPHABET).toUpperCase(Locale.ROOT);
            case LOWER_GREEK -> letters(value, GREEK);
            case DISC -> "•";
            case CIRCLE -> "◦";
            case SQUARE -> "■";   // not CSS's ▪, which draws as a colour emoji
            case DISCLOSURE_OPEN -> "▾";
            case DISCLOSURE_CLOSED -> "▸";
        };
    }

    private static String roman(int value) {
        if (value < 1 || value > 3999) return Integer.toString(value);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < ROMAN.length; i++) {
            for (; value >= ROMAN_VALUES[i]; value -= ROMAN_VALUES[i]) out.append(ROMAN[i]);
        }
        return out.toString();
    }

    private static String letters(int value, String alphabet) {
        if (value < 1) return Integer.toString(value);
        StringBuilder out = new StringBuilder();
        for (; value > 0; value = (value - 1) / alphabet.length()) {
            out.append(alphabet.charAt((value - 1) % alphabet.length()));
        }
        return out.reverse().toString();
    }
}
