package com.crystalgui.style;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code calc()}, {@code min()}, {@code max()} and {@code clamp()} where the terms come to one unit, worked out as the
 * value is read: {@code calc(16px * 2)}, {@code calc(100% / 3)}, {@code max(1em, 2em)}, {@code clamp(4px, 3pt, 9px)}.
 *
 * <p>A mix of units that only layout could add, such as {@code calc(100% - 8px)}, is no length: {@link #of} answers
 * null and the declaration is dropped.</p>
 */
final class CssMath {

    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:e[+-]?\\d+)?([a-z]+|%)?");

    private final String text;
    private int at;

    private CssMath(String text) {
        this.text = text;
    }

    /** A term: a plain number ({@code unit} null) or a length. */
    private record Term(float value, @Nullable CssLength.Unit unit) {
    }

    static boolean is(String text) {
        return text.startsWith("calc(") || text.startsWith("min(") || text.startsWith("max(") || text.startsWith("clamp(");
    }

    /** The length {@code text}, lower case, comes to, or null. */
    @Nullable
    static CssLength of(String text) {
        CssMath math = new CssMath(text);
        Term result = math.factor();
        math.blank();
        if (result == null || math.at != text.length() || result.unit() == null || !Float.isFinite(result.value())) {
            return null;
        }
        return new CssLength(result.value(), result.unit());
    }

    private boolean blank() {
        boolean any = false;
        while (at < text.length() && Character.isWhitespace(text.charAt(at))) {
            at++;
            any = true;
        }
        return any;
    }

    private boolean take(String what) {
        if (!text.startsWith(what, at)) return false;
        at += what.length();
        return true;
    }

    @Nullable
    private Term sum() {
        Term left = product();
        while (left != null) {
            int before = at;
            // `+` and `-` need space on both sides, as in CSS, or they are a number's sign
            if (!blank() || at + 1 >= text.length() || "+-".indexOf(text.charAt(at)) < 0
                    || !Character.isWhitespace(text.charAt(at + 1))) {
                at = before;
                return left;
            }
            float sign = text.charAt(at++) == '+' ? 1f : -1f;
            Term right = product();
            if (right == null || right.unit() != left.unit()) return null;
            left = new Term(left.value() + sign * right.value(), left.unit());
        }
        return null;
    }

    @Nullable
    private Term product() {
        Term left = factor();
        while (left != null) {
            int before = at;
            blank();
            if (take("*")) {
                Term right = factor();
                if (right == null || left.unit() != null && right.unit() != null) return null;
                left = new Term(left.value() * right.value(), left.unit() != null ? left.unit() : right.unit());
            } else if (take("/")) {
                Term right = factor();
                if (right == null || right.unit() != null || right.value() == 0f) return null;
                left = new Term(left.value() / right.value(), left.unit());
            } else {
                // what follows may be a `+`, which needs the space before it
                at = before;
                return left;
            }
        }
        return null;
    }

    @Nullable
    private Term factor() {
        blank();
        if (take("calc(") || take("(")) {
            Term inside = sum();
            blank();
            return take(")") ? inside : null;
        }
        if (take("min(")) return pick(list(), -1);
        if (take("max(")) return pick(list(), 1);
        if (take("clamp(")) {
            List<Term> three = list();
            if (three == null || three.size() != 3) return null;
            float value = Math.max(three.get(0).value(), Math.min(three.get(1).value(), three.get(2).value()));
            return new Term(value, three.get(0).unit());
        }
        Matcher number = NUMBER.matcher(text).region(at, text.length());
        if (!number.lookingAt()) return null;
        at = number.end();
        String unit = number.group(1);
        float value = Float.parseFloat(unit == null ? number.group() : number.group().substring(0, number.group().length() - unit.length()));
        if (unit == null) return new Term(value, null);
        CssLength length = CssLength.of(value, unit);
        return length == null ? null : new Term(length.value(), length.unit());
    }

    /** Comma-separated sums of one unit, up to and past the closing bracket. */
    @Nullable
    private List<Term> list() {
        List<Term> out = new ArrayList<>();
        while (true) {
            Term next = sum();
            if (next == null || !out.isEmpty() && next.unit() != out.get(0).unit()) return null;
            out.add(next);
            blank();
            if (take(")")) return out;
            if (!take(",")) return null;
        }
    }

    @Nullable
    private static Term pick(@Nullable List<Term> terms, int sign) {
        if (terms == null) return null;
        Term best = terms.get(0);
        for (Term each : terms) {
            if (sign * Float.compare(each.value(), best.value()) > 0) best = each;
        }
        return best;
    }
}
