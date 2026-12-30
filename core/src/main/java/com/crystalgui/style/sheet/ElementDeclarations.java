package com.crystalgui.style.sheet;

import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.variable.DeferredValue;

import java.util.List;

/**
 * Writes what an element's own markup says of its style into the cascade: an attribute such as SVG's {@code fill} or
 * HTML's {@code bgcolor}, and a {@code style} attribute.
 *
 * <pre>{@code
 * ElementDeclarations.hint(cell, DeclarationParser.parseBlock("background-color: #ff0000"));
 * ElementDeclarations.inline(cell, DeclarationParser.parseBlock("color: white; padding: 4px"));
 * }</pre>
 *
 * <ul>
 *   <li>A hint is origin {@code STYLESHEET}, specificity 0, order -1: every rule of a sheet beats it, and the built-in
 *       styles do not.</li>
 *   <li>A declaration the cascade does not read is dropped, as a sheet's is.</li>
 *   <li>A hint that depends on the element ({@code em}, {@code var()}, {@code vw}) is worked out with its rules, at the
 *       next style pass.</li>
 * </ul>
 */
public final class ElementDeclarations {

    private static final long HINT = -1;

    private ElementDeclarations() {
    }

    public static void hint(Styleable element, List<StyleRule.Declaration> declarations) {
        declare(element, declarations, StyleOrigin.STYLESHEET, HINT);
    }

    /** Takes back every hint. */
    public static void clearHints(Styleable element) {
        element.getStyle().removeCandidates(slot -> slot.origin() == StyleOrigin.STYLESHEET && slot.sourceOrder() == HINT);
        element.getStyle().setHinted(null);
    }

    public static void inline(Styleable element, List<StyleRule.Declaration> declarations) {
        declare(element, declarations, StyleOrigin.INLINE, 0);
    }

    /** Whether what {@code value} comes to is the element's to say. */
    private static boolean ofElement(StyleValue<?> value) {
        return value instanceof DeferredValue<?> || value instanceof ViewportValue<?>
                || value instanceof FontRelative<?> relative && relative.isFontRelative();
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
    private static void declare(Styleable element, List<StyleRule.Declaration> declarations, StyleOrigin origin, long order) {
        ElementStyle style = element.getStyle();
        for (StyleRule.Declaration each : declarations) {
            StyleValue<?> value = each.value();
            StyleProperty<Object> property = (StyleProperty<Object>) each.property();
            if (value instanceof CssWideValue<?> wide) {
                style.replaceOrPutCandidate(property, keyword(property, wide.keyword(), origin, order));
                continue;
            }
            if (value instanceof DeferredValue<?> deferred && origin == StyleOrigin.INLINE) {
                style.putInlineDeferred(property, (DeferredValue<Object>) deferred, deferred.toString());
                continue;
            }
            if (origin == StyleOrigin.STYLESHEET) {
                if (ofElement(value)) {
                    // What an earlier write left is not under this one
                    style.removeCandidates((StyleProperty<?>) property,
                            slot -> slot.origin() == StyleOrigin.STYLESHEET && slot.sourceOrder() == HINT);
                    style.addHinted(each);
                    continue;
                }
                style.removeHinted(property);
            } else if (value instanceof ViewportValue<?>) {
                style.removeCandidates((StyleProperty<?>) property, slot -> slot.origin() == StyleOrigin.INLINE);
                style.addDeclared(each);
                continue;
            } else {
                style.removeDeclared(property);
            }
            Object computed = value.compute();
            if (computed == null) continue;
            style.replaceOrPutCandidate(property, StyleSlot.of(property, origin, each.important() ? 1 : 0, order, computed));
        }
    }
}
