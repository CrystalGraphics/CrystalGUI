package com.crystalgui.widget.svg;

import java.util.regex.Matcher;
import com.crystalgraphics.svg.SvgNode;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.List;

import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.ui.dom.UIElement;

/**
 * Writes an SVG node's presentation attributes and {@code style=""} into the cascade as declarations, from CSS text: the
 * one way SVG code puts a value into a node's style.
 *
 * <pre>{@code
 * CascadeDeclarations.presentation(circle, "r", "40px");          // <circle r="40">: specificity 0, before every rule
 * CascadeDeclarations.inline(circle, "fill: red; stroke: none");  // style="..."
 * }</pre>
 *
 * <ul>
 *   <li>A presentation attribute is origin {@code STYLESHEET}, specificity 0, order -1: every sheet rule beats it, the
 *       built-in styles do not.</li>
 *   <li>{@code style=""} is origin {@code INLINE}.</li>
 *   <li>A declaration the cascade does not read is dropped, as a sheet's is.</li>
 * </ul>
 */
final class CascadeDeclarations {

    private CascadeDeclarations() {
    }

    /** Writes what {@code node} carries onto its element: its presentation attributes, then its {@code style}. */
    static void apply(UIElement element, SvgNode node) {
        for (SvgNode.Presentation each : node.presentations()) presentation(element, each.property(), each.css());
        if (!node.inlineStyle().isEmpty()) inline(element, node.inlineStyle());
    }

    /** {@code property: css} as the node's presentation attribute. */
    static void presentation(UIElement node, String property, String css) {
        List<StyleRule.Declaration> declarations = DeclarationParser.parseBlock(property + ": " + spaced(property, css));
        // An attribute cannot say !important: one that does is invalid, and sets nothing
        for (StyleRule.Declaration each : declarations) if (each.important()) return;
        declare(node, declarations, StyleOrigin.STYLESHEET, -1);
    }

    /** The declarations of a {@code style} attribute. */
    static void inline(UIElement node, String block) {
        declare(node, inlineBlock(block), StyleOrigin.INLINE, 0);
    }

    private static List<StyleRule.Declaration> inlineBlock(String block) {
        return DeclarationParser.parseBlock(lengths(PAINT_FALLBACK.matcher(block).replaceAll(m -> m.group(1) + ": " + m.group(2) + ", " + fallback(m.group(3)))));
    }

    /** Takes back what {@link #inline} or {@link #presentation} wrote from {@code block}. */
    static void undeclare(UIElement node, String block, boolean inline) {
        int colon = block.indexOf(':');
        List<StyleRule.Declaration> declarations = inline ? inlineBlock(block)
                : DeclarationParser.parseBlock(block.substring(0, colon) + ": " + spaced(block.substring(0, colon), block.substring(colon + 1).trim()));
        for (StyleRule.Declaration each : declarations) {
            node.getStyle().removeCandidates((StyleProperty<?>) each.property(), slot -> inline ? slot.origin() == StyleOrigin.INLINE
                    : slot.origin() == StyleOrigin.STYLESHEET && slot.sourceOrder() == -1);
        }
    }

    /** SVG writes a paint's fallback after a space, {@code url(#g) none}; CSS Fill and Stroke after a comma. */
    private static final Pattern PAINT_FALLBACK = Pattern.compile(
            "\\b(fill|stroke)\\s*:\\s*(url\\([^)]*\\))\\s+([^;,]+)");

    private static String fallback(String value) {
        return value.trim().equalsIgnoreCase("none") ? "transparent" : value.trim();
    }

    /** Properties SVG lets be written as a bare number, which CSS reads as pixels. */
    private static final Set<String> BARE_LENGTHS = Set.of("stroke-width", "stroke-dashoffset",
            "stroke-dasharray", "cx", "cy", "r", "rx", "ry", "x", "y", "width", "height");
    /** A whole math function, whose numbers are numbers, or else a bare number (group 1). */
    private static final Pattern BARE_NUMBER = Pattern.compile(
            "(?i:calc|min|max|clamp)\\((?:[^()]|\\((?:[^()]|\\([^()]*\\))*\\))*\\)"
                    + "|(?<![\\w.#-])([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?)(?![\\w.%])");

    /** Whether {@code property} may be written as bare numbers. */
    static boolean takesBare(String property) {
        return BARE_LENGTHS.contains(property) || property.equals("font-size") || property.endsWith("-spacing");
    }

    /** What makes a math function a length already: a unit, a percentage, or a variable that may hold one. */
    private static final Pattern HAS_UNIT = Pattern.compile("(?i)%|var\\(|\\d\\.?(?!e[+-]?\\d)[a-z]");

    /**
     * {@code value} with its bare numbers given {@code px}. A math function is one number where it has no unit, so
     * {@code calc(100 - 40)} is 60 pixels and {@code calc(5 * 5%)} keeps its 5.
     */
    static String bare(String value) {
        return BARE_NUMBER.matcher(value).replaceAll(m -> {
            String found = m.group();
            if (m.group(1) == null) {
                if (!HAS_UNIT.matcher(found).find()) found = "calc(" + found + " * 1px)";
            } else if (!found.matches("[+-]?0+(\\.0*)?")) {
                found += "px";
            }
            return Matcher.quoteReplacement(found);
        });
    }

    /** A declaration of one of {@link #BARE_LENGTHS}: in a sheet it ends at a brace as well as at a semicolon. */
    private static final Pattern BARE_DECLARATION =
            Pattern.compile("((?:^|[;{}])\\s*(?:" + String.join("|", BARE_LENGTHS) + ")\\s*:)([^;{}]*)");

    /** A {@code style} block or a sheet with the bare numbers of {@link #BARE_LENGTHS} given their unit. */
    static String lengths(String css) {
        return BARE_DECLARATION.matcher(css).replaceAll(m -> Matcher.quoteReplacement(m.group(1) + bare(m.group(2))));
    }

    private static String spaced(String property, String css) {
        if (BARE_LENGTHS.contains(property) || property.equals("transform-origin")) return bare(css);
        if (!property.equals("fill") && !property.equals("stroke")) return css;
        return PAINT_FALLBACK.matcher(property + ": " + css).replaceAll(m -> m.group(2) + ", " + fallback(m.group(3))).replaceFirst("^" + property + ": ", "");
    }

    /** {@code inherit}, {@code initial} and the rest: the candidate a sheet's rule makes of one. */
    private static StyleSlot<Object> keyword(StyleProperty<Object> property, CssWide keyword, StyleOrigin origin, long order) {
        if (keyword == CssWide.INITIAL && property.initialValue != null) {
            return StyleSlot.of(property, origin, 0, order, property.initialValue);
        }
        StyleSlot<Object> unset = StyleSlot.unset(property, origin, 0, 0, StyleSlot.UNSCOPED, order);
        return keyword == CssWide.INHERIT || keyword == CssWide.REVERT ? unset.written(keyword) : unset;
    }

    @SuppressWarnings("unchecked")
    private static void declare(UIElement node, List<StyleRule.Declaration> declarations, StyleOrigin origin, long order) {
        for (StyleRule.Declaration each : declarations) {
            StyleValue<?> value = each.value();
            StyleProperty<Object> property = (StyleProperty<Object>) each.property();
            if (value instanceof CssWideValue<?> wide) {
                node.getStyle().replaceOrPutCandidate(property, keyword(property, wide.keyword(), origin, order));
                continue;
            }
            Object computed = value.compute();
            if (computed == null) continue;
            node.getStyle().replaceOrPutCandidate(property, StyleSlot.of(property, origin, each.important() ? 1 : 0, order, computed));
        }
    }
}
