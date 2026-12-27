package com.crystalgui.style.property;

import java.util.Locale;
import java.util.function.Predicate;

import com.crystalgui.style.CssMath;

/** What CSS's grammars refuse, for {@link StyleProperty#refusing}. */
public final class CssRefusals {

    /** Any part written below zero: {@code -2px}, {@code 4px -1px}. A math function's result is clamped, not refused. */
    public static final Predicate<String> NEGATIVE = raw -> {
        for (int i = raw.indexOf('-'); i >= 0 && i + 1 < raw.length(); i = raw.indexOf('-', i + 1)) {
            boolean starts = i == 0 || " \t\n/(,".indexOf(raw.charAt(i - 1)) >= 0;
            char next = raw.charAt(i + 1);
            if (starts && (next >= '0' && next <= '9' || next == '.') && !isZero(raw, i + 1) && !inMath(raw, i)) return true;
        }
        return false;
    };

    /** Whether the number at {@code at} is zero: {@code -0} is not negative. */
    private static boolean isZero(String raw, int at) {
        for (int i = at; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (c >= '1' && c <= '9') return false;
            if (c != '0' && c != '.') break;
        }
        return true;
    }

    /** Whether {@code at} is between the brackets of a math function. */
    private static boolean inMath(String raw, int at) {
        int depth = 0;
        for (int i = at - 1; i >= 0; i--) {
            char c = raw.charAt(i);
            if (c == ')') depth++;
            else if (c != '(') continue;
            else if (depth > 0) depth--;
            else {
                int start = i;
                while (start > 0 && (Character.isLetterOrDigit(raw.charAt(start - 1)) || raw.charAt(start - 1) == '-')) start--;
                String name = raw.substring(start, i + 1).toLowerCase(Locale.ROOT);
                if (CssMath.is(name) || name.equals("calc-size(")) return true;
                // A bare bracket inside a function, or another function such as minmax(): look further out
            }
        }
        return false;
    }

    /** The keyword {@code auto} in any part. */
    public static final Predicate<String> AUTO = raw -> {
        for (String part : raw.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (part.equals("auto")) return true;
        }
        return false;
    };

    /** A percentage, where CSS takes a length alone. */
    public static final Predicate<String> PERCENT = raw -> raw.indexOf('%') >= 0;

    private CssRefusals() {
    }
}
