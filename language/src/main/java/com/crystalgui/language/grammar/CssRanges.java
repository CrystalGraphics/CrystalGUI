package com.crystalgui.language.grammar;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The ranges of {@code @media} and {@code @container} in the older spelling that the CSS grammar can read, character for
 * character: {@code (width > 600px)} as {@code (width : 600px)}. Without it the whole block below one is an error.
 */
final class CssRanges {

    private static final Pattern PRELUDE = Pattern.compile("(?i)@(?:media|container)\\b[^{;]*");
    /** {@code 400px <=} before the name: a value the older spelling has no place for. */
    private static final Pattern BEFORE = Pattern.compile("(?<=\\()[^()<>=:]*\\d[^()<>=:]*[<>]=?(?=\\s*[a-zA-Z-]+)");
    private static final Pattern OPERATOR = Pattern.compile("[<>]=?|(?<![<>])=");

    private CssRanges() {
    }

    static String older(String css) {
        if (css.indexOf("@media") < 0 && css.indexOf("@container") < 0) return css;
        StringBuilder out = null;
        Matcher prelude = PRELUDE.matcher(css);
        while (prelude.find()) {
            String text = prelude.group();
            if (text.indexOf('<') < 0 && text.indexOf('>') < 0 && text.indexOf('=') < 0) continue;
            String older = BEFORE.matcher(text).replaceAll(each -> " ".repeat(each.group().length()));
            older = OPERATOR.matcher(older).replaceAll(each -> each.group().length() == 2 ? ": " : ":");
            if (out == null) out = new StringBuilder(css);
            out.replace(prelude.start(), prelude.end(), older);
        }
        return out == null ? css : out.toString();
    }
}
