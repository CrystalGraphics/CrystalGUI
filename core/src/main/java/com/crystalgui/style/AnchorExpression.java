package com.crystalgui.style;

import com.crystalgui.style.property.FontRelative;
import dev.vfyjxf.taffy.style.CalcExpression;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A length written with {@code anchor()} or {@code anchor-size()}, alone or inside math, worked out once the anchor has
 * a box.
 *
 * <pre>{@code
 * AnchorExpression at = AnchorExpression.parse("calc(anchor(--menu bottom, 0px) + 4px)");
 * Float px = at.evaluate(function -> edgeOf(function), containingHeight);   // null: no anchor and no fallback
 * }</pre>
 *
 * <p>Until layout has placed the anchor it resolves to its fallbacks, and to 0 where there are none. After
 * Chromium's {@code AnchorEvaluatorImpl} (BSD-3-Clause).</p>
 */
public final class AnchorExpression implements CalcExpression {

    /** What measures one function, in CSS pixels; null where there is no such anchor, or no such side on this axis. */
    public interface Anchors {
        @Nullable
        Float measure(Function function);
    }

    /**
     * One {@code anchor()} or {@code anchor-size()}.
     *
     * @param size     whether it is {@code anchor-size()}
     * @param anchor   the anchor it names, or null for the box's {@code position-anchor}
     * @param keyword  the side or the dimension; null for a side written as a percentage, or a dimension left out
     * @param percent  the side as a fraction from the anchor's start, or NaN
     * @param fallback what it is where there is no anchor, or null
     */
    public record Function(boolean size, @Nullable String anchor, @Nullable String keyword, float percent,
                           @Nullable String fallback, int start, int end) {
    }

    private static final Set<String> SIDES = Set.of("inside", "outside", "top", "left", "right", "bottom", "start",
            "end", "self-start", "self-end", "center");
    private static final Set<String> SIZES = Set.of("width", "height", "block", "inline", "self-block", "self-inline");

    private static volatile boolean anyParsed;

    private final String text;
    private final List<Function> functions;

    private AnchorExpression(String text, List<Function> functions) {
        this.text = text;
        this.functions = functions;
    }

    /** Whether {@code raw} is written with either function, valid or not. */
    public static boolean mentions(String raw) {
        return next(raw, 0) >= 0;
    }

    /** Whether any value has been parsed, so that a document with none looks for none. */
    public static boolean anyParsed() {
        return anyParsed;
    }

    /** Null where {@code raw} has neither function or one is written wrong. */
    @Nullable
    public static AnchorExpression parse(String raw) {
        String text = raw.trim();
        List<Function> functions = new ArrayList<>();
        for (int at = next(text, 0); at >= 0; ) {
            int open = text.indexOf('(', at), close = closing(text, open);
            if (close < 0) return null;
            boolean size = open - at > "anchor".length();
            Function function = function(size, text.substring(open + 1, close), at, close + 1);
            if (function == null) return null;
            functions.add(function);
            at = next(text, close + 1);
        }
        if (functions.isEmpty()) return null;
        AnchorExpression out = new AnchorExpression(text, functions);
        if (out.evaluate(function -> 1f, 100f) == null) return null;
        anyParsed = true;
        return out;
    }

    /** Whether it is written with {@code anchor-size()} alone, which is all a size takes. */
    public boolean onlySizes() {
        for (Function function : functions) {
            if (!function.size()) return false;
            String fallback = function.fallback();
            if (fallback != null && mentions(fallback)) {
                AnchorExpression inner = parse(fallback);
                if (inner == null || !inner.onlySizes()) return false;
            }
        }
        return true;
    }

    /** In CSS pixels, percentages taken of {@code basis}; null where a function has no anchor and no fallback. */
    @Nullable
    public Float evaluate(Anchors anchors, float basis) {
        StringBuilder out = new StringBuilder();
        int from = 0;
        for (Function function : functions) {
            Float value = anchors.measure(function);
            if (value == null) value = fallback(function, anchors, basis);
            if (value == null) return null;
            out.append(text, from, function.start()).append(value.floatValue()).append("px");
            from = function.end();
        }
        return length(out.append(text.substring(from)).toString(), basis);
    }

    @Override
    public float resolve(float basis) {
        Float value = evaluate(function -> null, basis);
        return value == null ? 0f : value;
    }

    @Override
    public String toString() {
        return text;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof AnchorExpression expression && expression.text.equals(text);
    }

    @Override
    public int hashCode() {
        return text.hashCode();
    }

    @Nullable
    private static Float fallback(Function function, Anchors anchors, float basis) {
        String fallback = function.fallback();
        if (fallback == null) return null;
        if (!mentions(fallback)) return length(fallback, basis);
        AnchorExpression inner = parse(fallback);
        return inner == null ? null : inner.evaluate(anchors, basis);
    }

    @Nullable
    private static Float length(String text, float basis) {
        if (FontRelative.mentionsEm(text)) text = FontRelative.inPixels(text, FontRelative.REFERENCE_FONT_SIZE);
        String folded = CssMath.fold(text);
        CssLength length = CssLength.parse(folded);
        if (length != null) return length.unit() == CssLength.Unit.PERCENT ? length.fraction() * basis : length.value();
        CalcExpression mixed = CssMath.mixed(folded);
        return mixed == null ? null : mixed.resolve(basis);
    }

    /** Where the next function starts, from {@code from}, or -1. */
    private static int next(String text, int from) {
        for (int i = from; i + 7 <= text.length(); i++) {
            if (!text.regionMatches(true, i, "anchor", 0, 6) || i > 0 && ident(text.charAt(i - 1))) continue;
            if (text.startsWith("(", i + 6) || text.regionMatches(true, i + 6, "-size(", 0, 6)) return i;
        }
        return -1;
    }

    private static boolean ident(char c) {
        return Character.isLetterOrDigit(c) || c == '-' || c == '_';
    }

    private static int closing(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth == 0) return i;
        }
        return -1;
    }

    /** {@code <name>? && <side>, <fallback>?}, or {@code [<name> || <size>]?, <fallback>?}. */
    @Nullable
    private static Function function(boolean size, String inside, int start, int end) {
        List<String> parts = inside.isBlank() ? List.of() : CssParsingUtil.splitTopLevelCommas(inside);
        if (parts.size() > 2) return null;
        String head = parts.isEmpty() ? "" : parts.get(0).trim();
        String fallback = parts.size() == 2 ? parts.get(1).trim() : null;
        // A comma stands only between two parts
        if (parts.size() == 2 && head.isEmpty()) return null;
        // A size's first part may be left out whole, and its comma with it
        if (size && parts.size() == 1 && length(head, 100f) != null) {
            fallback = head;
            head = "";
        }
        if (fallback != null && (fallback.isEmpty()
                || !mentions(fallback) && length(fallback, 100f) == null
                || mentions(fallback) && parse(fallback) == null)) {
            return null;
        }
        String anchor = null, keyword = null;
        float percent = Float.NaN;
        for (String token : head.isEmpty() ? List.<String>of() : CssParsingUtil.splitComponents(head)) {
            String lower = token.toLowerCase(Locale.ROOT);
            if (token.startsWith("--")) {
                if (anchor != null) return null;
                anchor = token;
            } else if (keyword != null || !Float.isNaN(percent)) {
                return null;
            } else if ((size ? SIZES : SIDES).contains(lower)) {
                keyword = lower;
            } else {
                CssLength written = size ? null : CssLength.parse(CssMath.fold(token));
                if (written == null || written.unit() != CssLength.Unit.PERCENT) return null;
                percent = written.fraction();
            }
        }
        if (!size && keyword == null && Float.isNaN(percent)) return null;
        return new Function(size, anchor, keyword, percent, fallback, start, end);
    }
}
