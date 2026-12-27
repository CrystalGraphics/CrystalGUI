package com.crystalgui.style;

import com.crystalgui.style.property.layout.dimension.CalcSize;
import dev.vfyjxf.taffy.style.CalcExpression;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * CSS's math functions: {@code calc()}, {@code min()}, {@code max()}, {@code clamp()}, {@code round()}, {@code mod()},
 * {@code rem()}, {@code abs()}, {@code sign()}, the trigonometric and exponential ones, and {@code pi}, {@code e},
 * {@code infinity}.
 *
 * <p>What comes to one unit is worked out as the value is read, so no parser has to know of it:</p>
 *
 * <pre>{@code
 * CssMath.fold("rotate(calc(45deg * 2))");        // "rotate(90deg)"
 * CssMath.fold("calc(2 * 3)");                    // "6"
 * CssMath.fold("max(1em, 2em)");                  // "2em"
 * }</pre>
 *
 * <p>A mix of percentages and pixels only layout can add. It stays as written, and a length that can take one asks
 * for the expression:</p>
 *
 * <pre>{@code
 * CalcExpression width = CssMath.mixed("calc(100% - 8px)");
 * width.resolve(200f);                            // 192
 * }</pre>
 *
 * An {@code em} mixes with nothing until it is turned into pixels ({@code FontRelative.inPixels}).
 */
public final class CssMath {

    private static final Pattern NUMBER = Pattern.compile("[+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:e[+-]?\\d+)?([a-z]+|%)?");
    private static final Pattern FUNCTION = Pattern.compile(
            "(?:calc|min|max|clamp|round|mod|rem|abs|sign|sin|cos|tan|asin|acos|atan|atan2|pow|sqrt|hypot|log|exp|progress)\\(");

    private enum Type { NUMBER, PX, PERCENT, EM, ANGLE, TIME, MIXED }

    /** Pixels, given what a percentage is of, and what {@code calc-size()}'s {@code size} is. */
    private interface Basis {
        double at(float basis, float size);
    }

    /** A value of one unit, or with {@code mixed} set, one only a basis completes. */
    private record Term(Type type, double value, @Nullable Basis mixed) {
        Term(Type type, double value) {
            this(type, value, null);
        }

        double at(float basis, float size) {
            return type == Type.MIXED ? mixed.at(basis, size) : type == Type.PERCENT ? value * basis / 100d : value;
        }

        boolean lengthLike() {
            return type == Type.PX || type == Type.PERCENT || type == Type.MIXED;
        }
    }

    /** The word {@code size} inside {@code calc-size()}. */
    private static final Term SIZE = new Term(Type.MIXED, 0d, (basis, size) -> size);

    /** What {@code calc(infinity)} comes to: Blink's largest length. */
    private static final double HUGE = 33554400;

    private interface Op {
        double apply(double[] values);
    }

    /** An expression with a percentage and pixels in it; equal when written the same. */
    private record Mixed(String text, Term term) implements CalcExpression {
        @Override
        public float resolve(float basis) {
            return finish((float) term.at(basis, Float.NaN), basis);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Mixed mixed && mixed.text.equals(text);
        }

        @Override
        public int hashCode() {
            return text.hashCode();
        }

        @Override
        public String toString() {
            return text;
        }
    }

    /** CSS reads a NaN as 0, where there is a basis: without one the whole stays indefinite. */
    private static float finish(float value, float basis) {
        return Float.isNaN(value) && !Float.isNaN(basis) ? 0f : value;
    }

    private final String text;
    private int at;
    /** Whether the word {@code size} is a length here, as inside {@code calc-size()}. */
    private boolean sizes;

    private CssMath(String text) {
        this.text = text;
    }

    /** Whether {@code text}, lower case, is one math function. */
    public static boolean is(String text) {
        return FUNCTION.matcher(text).lookingAt();
    }

    /** {@code value} with every math function that comes to one unit written as that literal. */
    public static String fold(String value) {
        if (value.indexOf('(') < 0) return value;
        String lower = value.toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();
        int copied = 0;
        Matcher found = FUNCTION.matcher(lower);
        int mixedUntil = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"' || c == '\'') {
                int end = value.indexOf(c, i + 1);
                if (end < 0) break;
                i = end;
                continue;
            }
            // A URL is not CSS, and may well say `max(`
            if (lower.startsWith("url(", i)) {
                int end = value.indexOf(')', i);
                if (end < 0) break;
                i = end;
                continue;
            }
            if (i > 0 && (Character.isLetterOrDigit(value.charAt(i - 1)) || value.charAt(i - 1) == '-'
                    || value.charAt(i - 1) == '_')) continue;
            if (!found.region(i, value.length()).lookingAt()) continue;
            int end = closing(value, i);
            if (end < 0) break;
            String written = literal(lower.substring(i, end + 1), i < mixedUntil);
            if (written == null) mixedUntil = Math.max(mixedUntil, end);
            if (written != null) {
                out.append(value, copied, i).append(written);
                copied = end + 1;
                i = end;
            }
        }
        return copied == 0 ? value : out.append(value.substring(copied)).toString();
    }

    private static int closing(String value, int from) {
        int depth = 0;
        for (int i = from; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth == 0) return i;
        }
        return -1;
    }

    @Nullable
    private static Term whole(String text) {
        CssMath math = new CssMath(text);
        Term result = math.factor();
        math.blank();
        return result == null || math.at != text.length() ? null : result;
    }

    @Nullable
    private static String literal(String function, boolean insideMix) {
        Term term = whole(function);
        if (term == null || term.type == Type.MIXED) return null;
        // A colour channel reads its own, where an infinite hue is 0
        // Nor inside a sum only layout can add, where infinity less infinity is not the two largest lengths apart
        if ((term.type == Type.NUMBER || insideMix) && Double.isInfinite(term.value)) return null;
        // As CSS computes it at the top of an expression: NaN is 0, and infinity is as far as a browser goes
        float value = Double.isNaN(term.value) ? 0f : (float) Math.max(-HUGE, Math.min(HUGE, term.value));
        String number = value == Math.rint(value) && Math.abs(value) < 1e9f ? String.valueOf((long) value)
                : String.valueOf(value);
        return number + switch (term.type) {
            case NUMBER -> "";
            case PX -> "px";
            case PERCENT -> "%";
            case EM -> "em";
            case ANGLE -> "deg";
            case TIME -> "ms";
            case MIXED -> "";
        };
    }

    /** The length {@code text}, lower case, comes to, or null. */
    @Nullable
    static CssLength of(String text) {
        Term result = whole(text);
        if (result == null || !Double.isFinite(result.value)) return null;
        CssLength.Unit unit = switch (result.type) {
            case PX -> CssLength.Unit.PX;
            case PERCENT -> CssLength.Unit.PERCENT;
            case EM -> CssLength.Unit.EM;
            default -> null;
        };
        return unit == null ? null : new CssLength((float) result.value, unit);
    }

    /** The expression {@code text} is where it mixes percentages and pixels, or null. */
    @Nullable
    public static CalcExpression mixed(String text) {
        String lower = text.trim().toLowerCase(Locale.ROOT);
        if (!is(lower)) return null;
        Term result = whole(lower);
        return result == null || result.type != Type.MIXED ? null : new Mixed(lower, result);
    }

    /**
     * {@code text}, the calculation of a {@code calc-size()}, lower case: {@code calc(size * 2 + 10% + 4px)} answers
     * {@code 2 * size + 0.1 * container + 4}. Null unless it comes to a length.
     */
    @Nullable
    public static CalcSize.Calculation ofSize(String text) {
        if (!is(text)) return null;
        CssMath math = new CssMath(text);
        math.sizes = true;
        Term result = math.factor();
        math.blank();
        if (result == null || math.at != text.length() || !result.lengthLike()) return null;
        return (size, container) -> finish((float) result.at(container, size), container);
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

    /** {@code op} over {@code terms} of one unit, or of percentages and pixels together; null for any other mix. */
    @Nullable
    private static Term combine(Op op, Term... terms) {
        Type type = terms[0].type;
        boolean same = true;
        boolean lengths = true;
        for (Term each : terms) {
            same &= each.type == type;
            lengths &= each.lengthLike();
        }
        if (same && type != Type.MIXED) {
            double[] values = new double[terms.length];
            for (int i = 0; i < terms.length; i++) values[i] = terms[i].value;
            return new Term(type, op.apply(values));
        }
        if (!lengths) return null;
        return new Term(Type.MIXED, 0d, (basis, size) -> {
            double[] values = new double[terms.length];
            for (int i = 0; i < terms.length; i++) values[i] = terms[i].at(basis, size);
            return op.apply(values);
        });
    }

    /** {@code term} times {@code factor}, keeping its unit. */
    private static Term scaled(Term term, double factor) {
        return term.type == Type.MIXED ? new Term(Type.MIXED, 0d, (basis, size) -> term.mixed.at(basis, size) * factor)
                : new Term(term.type, term.value * factor);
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
            boolean plus = text.charAt(at++) == '+';
            Term right = product();
            if (right == null) return null;
            left = combine(v -> plus ? v[0] + v[1] : v[0] - v[1], left, right);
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
                if (right == null) return null;
                if (right.type == Type.NUMBER) left = scaled(left, right.value);
                else if (left.type == Type.NUMBER) left = scaled(right, left.value);
                else return null;
            } else if (take("/")) {
                Term right = factor();
                if (right == null) return null;
                if (right.type == Type.NUMBER) left = scaled(left, 1d / right.value);
                // One length, angle or time over another of its kind is a number: `calc(1em / 1px)`
                else if (right.type == left.type && left.type != Type.PERCENT && left.type != Type.MIXED) {
                    left = new Term(Type.NUMBER, left.value / right.value);
                } else return null;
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
        if (take("(")) return closed(sum());
        Matcher number = NUMBER.matcher(text).region(at, text.length());
        if (number.lookingAt()) {
            at = number.end();
            String unit = number.group(1);
            double value = Double.parseDouble(unit == null ? number.group()
                    : number.group().substring(0, number.group().length() - unit.length()));
            return unit == null ? new Term(Type.NUMBER, value) : dimension(value, unit);
        }
        int start = at;
        while (at < text.length() && (Character.isLetterOrDigit(text.charAt(at)) || text.charAt(at) == '-')) at++;
        String word = text.substring(start, at);
        if (!take("(")) {
            return switch (word) {
                case "size" -> sizes ? SIZE : null;
                case "pi" -> new Term(Type.NUMBER, Math.PI);
                case "e" -> new Term(Type.NUMBER, Math.E);
                case "infinity" -> new Term(Type.NUMBER, Double.POSITIVE_INFINITY);
                case "-infinity" -> new Term(Type.NUMBER, Double.NEGATIVE_INFINITY);
                case "nan" -> new Term(Type.NUMBER, Double.NaN);
                default -> null;
            };
        }
        return function(word);
    }

    @Nullable
    private static Term dimension(double value, String unit) {
        switch (unit) {
            case "deg": return new Term(Type.ANGLE, value);
            case "grad": return new Term(Type.ANGLE, value * 0.9d);
            case "rad": return new Term(Type.ANGLE, Math.toDegrees(value));
            case "turn": return new Term(Type.ANGLE, value * 360d);
            case "ms": return new Term(Type.TIME, value);
            case "s": return new Term(Type.TIME, value * 1000d);
            default:
        }
        CssLength length = CssLength.of((float) value, unit);
        if (length == null) return null;
        return new Term(switch (length.unit()) {
            case PX -> Type.PX;
            case PERCENT -> Type.PERCENT;
            case EM -> Type.EM;
        }, length.value());
    }

    @Nullable
    private Term closed(@Nullable Term inside) {
        blank();
        return take(")") ? inside : null;
    }

    /** {@code clamp(<min> | none, <value>, <max> | none)}, past the closing bracket. */
    @Nullable
    private Term clamp() {
        Term[] bounds = new Term[3];
        for (int i = 0; i < 3; i++) {
            blank();
            if (i != 1 && take("none")) {
                blank();
            } else {
                bounds[i] = sum();
                if (bounds[i] == null) return null;
                blank();
            }
            if (!take(i < 2 ? "," : ")")) return null;
        }
        Term value = bounds[1];
        if (bounds[2] != null) value = combine(v -> Math.min(v[0], v[1]), value, bounds[2]);
        if (value != null && bounds[0] != null) value = combine(v -> Math.max(v[0], v[1]), bounds[0], value);
        return value;
    }

    /** Comma-separated sums, up to and past the closing bracket. */
    @Nullable
    private List<Term> arguments() {
        List<Term> out = new ArrayList<>();
        while (true) {
            Term next = sum();
            if (next == null) return null;
            out.add(next);
            blank();
            if (take(")")) return out;
            if (!take(",")) return null;
        }
    }

    @Nullable
    private Term function(String name) {
        if (name.equals("calc")) return closed(sum());
        // `round(up, 10px, 3px)`: how it rounds comes first
        String strategy = "nearest";
        if (name.equals("round")) {
            blank();
            for (String each : new String[] {"nearest", "up", "down", "to-zero"}) {
                int before = at;
                if (take(each)) {
                    blank();
                    if (take(",")) {
                        strategy = each;
                        break;
                    }
                    at = before;
                }
            }
        }
        if (name.equals("clamp")) return clamp();
        // `progress(no-clamp 150px, 0px, 100px)` is 1.5; without the word, 1
        boolean unclamped = false;
        if (name.equals("progress")) {
            blank();
            unclamped = take("no-clamp");
        }
        List<Term> args = arguments();
        if (args == null) return null;
        int count = args.size();
        Term[] terms = args.toArray(new Term[0]);
        switch (name) {
            case "min": return combine(v -> {
                double best = v[0];
                for (double each : v) best = Math.min(best, each);
                return best;
            }, terms);
            case "max": return combine(v -> {
                double best = v[0];
                for (double each : v) best = Math.max(best, each);
                return best;
            }, terms);
            case "hypot": return combine(v -> {
                double squares = 0d;
                for (double each : v) squares += each * each;
                return Math.sqrt(squares);
            }, terms);
            case "abs": return count != 1 ? null : combine(v -> Math.abs(v[0]), terms);
            case "mod": return count != 2 ? null : combine(v -> v[0] - v[1] * Math.floor(v[0] / v[1]), terms);
            case "rem": return count != 2 ? null : combine(v -> v[0] % v[1], terms);
            case "round": {
                // A step of 1 may be left out of a number
                if (count == 1 && terms[0].type == Type.NUMBER) {
                    terms = new Term[] {terms[0], new Term(Type.NUMBER, 1d)};
                } else if (count != 2) {
                    return null;
                }
                String how = strategy;
                return combine(v -> {
                    double steps = v[0] / v[1];
                    double whole = switch (how) {
                        case "up" -> Math.ceil(steps);
                        case "down" -> Math.floor(steps);
                        case "to-zero" -> steps < 0 ? Math.ceil(steps) : Math.floor(steps);
                        default -> Math.floor(steps + 0.5d);
                    };
                    return whole * v[1];
                }, terms);
            }
            default:
        }
        // A size is never negative
        if (name.equals("sign") && count == 1 && terms[0] == SIZE) return new Term(Type.NUMBER, 1d);
        // The rest take one unit's number, and answer a number or an angle
        for (Term each : terms) {
            if (each.type == Type.MIXED || each.type != terms[0].type) return null;
        }
        Term a = terms[0];
        double radians = a.type == Type.ANGLE ? Math.toRadians(a.value) : a.value;
        return switch (name) {
            case "progress" -> {
                if (count != 3) yield null;
                double progress = terms[2].value == terms[1].value ? 0 : (a.value - terms[1].value) / (terms[2].value - terms[1].value);
                yield new Term(Type.NUMBER, unclamped ? progress : Math.max(0, Math.min(1, progress)));
            }
            case "sign" -> count != 1 ? null : new Term(Type.NUMBER, Math.signum(a.value));
            case "sin" -> trig(a, count, Math.sin(radians));
            case "cos" -> trig(a, count, Math.cos(radians));
            case "tan" -> trig(a, count, Math.tan(radians));
            case "asin" -> number(a, count, 1) ? new Term(Type.ANGLE, Math.toDegrees(Math.asin(a.value))) : null;
            case "acos" -> number(a, count, 1) ? new Term(Type.ANGLE, Math.toDegrees(Math.acos(a.value))) : null;
            case "atan" -> number(a, count, 1) ? new Term(Type.ANGLE, Math.toDegrees(Math.atan(a.value))) : null;
            case "atan2" -> count != 2 ? null
                    : new Term(Type.ANGLE, Math.toDegrees(Math.atan2(a.value, terms[1].value)));
            case "sqrt" -> number(a, count, 1) ? new Term(Type.NUMBER, Math.sqrt(a.value)) : null;
            case "exp" -> number(a, count, 1) ? new Term(Type.NUMBER, Math.exp(a.value)) : null;
            case "pow" -> number(a, count, 2) ? new Term(Type.NUMBER, Math.pow(a.value, terms[1].value)) : null;
            case "log" -> a.type != Type.NUMBER || count > 2 ? null : new Term(Type.NUMBER,
                    count == 1 ? Math.log(a.value) : Math.log(a.value) / Math.log(terms[1].value));
            default -> null;
        };
    }

    private static boolean number(Term a, int count, int wanted) {
        return count == wanted && a.type == Type.NUMBER;
    }

    @Nullable
    private static Term trig(Term a, int count, double result) {
        return count == 1 && (a.type == Type.NUMBER || a.type == Type.ANGLE) ? new Term(Type.NUMBER, result) : null;
    }
}
