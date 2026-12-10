package com.crystalgui.style.property;

import java.util.Locale;
import java.util.function.Predicate;

/** What CSS's grammars refuse, for {@link StyleProperty#refusing}. */
public final class CssRefusals {

    /** Any part below zero: {@code -2px}, {@code 4px -1px}. */
    public static final Predicate<String> NEGATIVE = raw -> {
        for (int i = raw.indexOf('-'); i >= 0 && i + 1 < raw.length(); i = raw.indexOf('-', i + 1)) {
            boolean starts = i == 0 || " \t\n/(,".indexOf(raw.charAt(i - 1)) >= 0;
            char next = raw.charAt(i + 1);
            if (starts && (next >= '0' && next <= '9' || next == '.')) return true;
        }
        return false;
    };

    /** The keyword {@code auto} in any part. */
    public static final Predicate<String> AUTO = raw -> {
        for (String part : raw.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (part.equals("auto")) return true;
        }
        return false;
    };

    private CssRefusals() {
    }
}
