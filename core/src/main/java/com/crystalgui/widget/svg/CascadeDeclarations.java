package com.crystalgui.widget.svg;

import java.util.List;

import com.crystalgui.style.StyleOrigin;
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
    static void apply(UIElement element, com.crystalgraphics.svg.SvgNode node) {
        for (com.crystalgraphics.svg.SvgNode.Presentation each : node.presentations()) presentation(element, each.property(), each.css());
        if (!node.inlineStyle().isEmpty()) inline(element, node.inlineStyle());
    }

    /** {@code property: css} as the node's presentation attribute. */
    static void presentation(UIElement node, String property, String css) {
        declare(node, DeclarationParser.parseBlock(property + ": " + css), StyleOrigin.STYLESHEET, -1);
    }

    /** The declarations of a {@code style} attribute. */
    static void inline(UIElement node, String block) {
        declare(node, DeclarationParser.parseBlock(block), StyleOrigin.INLINE, 0);
    }

    @SuppressWarnings("unchecked")
    private static void declare(UIElement node, List<StyleRule.Declaration> declarations, StyleOrigin origin, long order) {
        for (StyleRule.Declaration each : declarations) {
            StyleValue<?> value = each.value();
            Object computed = value.compute();
            if (computed == null) continue;
            StyleProperty<Object> property = (StyleProperty<Object>) each.property();
            node.getStyle().replaceOrPutCandidate(property, StyleSlot.of(property, origin, each.important() ? 1 : 0, order, computed));
        }
    }
}
