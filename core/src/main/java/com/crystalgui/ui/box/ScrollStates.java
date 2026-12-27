package com.crystalgui.ui.box;

import java.util.Locale;

import com.crystalgui.ui.dom.UIElement;

/**
 * What {@code @container scroll-state(...)} asks of an element (CSS Conditional Rules 5): which way it can still
 * scroll, which way it last scrolled, whether it is stuck to an edge, and whether it is the snap point its scroller
 * rests on.
 *
 * <pre>{@code
 * .strip { container-type: scroll-state; overflow: auto; }
 * @container scroll-state(scrollable: right) { .fade-right { opacity: 1; } }
 * @container scroll-state(scrolled: bottom) and scroll-state(scrollable: top) { .back-to-top { display: block; } }
 * .header { position: sticky; top: 0; container-type: scroll-state; }
 * @container scroll-state(stuck: top) { .title { font-size: 12px; } }
 * }</pre>
 *
 * <ul>
 *   <li>{@code scrollable: top|bottom|left|right|x|y|block|inline|none}: the element is a scroll container with
 *       content left to scroll that way; {@code block} is {@code y} and {@code inline} {@code x}.</li>
 *   <li>{@code scrolled: top|bottom|left|right|x|y|block|inline|none}: the way its last scroll went, {@code top}
 *       being towards the top.</li>
 *   <li>{@code stuck: top|bottom|left|right|none}: a {@code position: sticky} element held off its place by that edge.</li>
 *   <li>{@code snapped: x|y|block|inline|both|none}: the element is where its scroller's {@code scroll-snap-type}
 *       rests, along those axes.</li>
 * </ul>
 */
public final class ScrollStates {

    /** The features, in the order {@link #signature} keeps their answers. */
    private static final String[][] ASKED = {
            {"scrollable", "top", "bottom", "left", "right", "x", "y"},
            {"scrolled", "top", "bottom", "left", "right", "x", "y"},
            {"stuck", "top", "bottom", "left", "right"},
            {"snapped", "x", "y", "both"}};

    private ScrollStates() {
    }

    /** Whether {@code feature: value} holds of {@code element}; false for what is not a feature. */
    public static boolean holds(UIElement element, String feature, String value) {
        String f = feature.trim().toLowerCase(Locale.ROOT), v = canonical(value.trim().toLowerCase(Locale.ROOT));
        Box box = element.box();
        switch (f) {
            case "scrollable": {
                if (box == null) return v.equals("none");
                boolean top = box.isScrollContainer() && element.scrollTop() > 0.5f;
                boolean bottom = box.isScrollContainer() && element.scrollTop() < box.maxScrollTop() - 0.5f;
                boolean left = box.isScrollContainer() && element.scrollLeft() > box.minScrollLeft() + 0.5f;
                boolean right = box.isScrollContainer() && element.scrollLeft() < box.maxScrollLeft() - 0.5f;
                return direction(v, top, bottom, left, right);
            }
            case "scrolled": {
                float dx = element.lastScrolledX(), dy = element.lastScrolledY();
                return direction(v, dy < 0f, dy > 0f, dx < 0f, dx > 0f);
            }
            case "stuck": {
                if (box == null) return v.equals("none");
                return direction(v, box.stickyY() > 0.5f, box.stickyY() < -0.5f, box.stickyX() > 0.5f, box.stickyX() < -0.5f);
            }
            case "snapped": {
                boolean x = false, y = false;
                for (UIElement at = element.composedParent(); at != null; at = at.composedParent()) {
                    Box scroller = at.box();
                    if (scroller != null && scroller.isScrollContainer()) {
                        x = at.scrollState().restsOnAcross(element);
                        y = at.scrollState().restsOnDown(element);
                        break;
                    }
                }
                return switch (v) {
                    case "x" -> x;
                    case "y" -> y;
                    case "both" -> x && y;
                    case "none" -> !x && !y;
                    default -> false;
                };
            }
            default:
                return false;
        }
    }

    /** {@code block} and {@code inline} as the physical axes they are in a left-to-right, top-to-bottom document. */
    private static String canonical(String value) {
        return value.equals("block") ? "y" : value.equals("inline") ? "x" : value;
    }

    private static boolean direction(String value, boolean top, boolean bottom, boolean left, boolean right) {
        return switch (value) {
            case "top" -> top;
            case "bottom" -> bottom;
            case "left" -> left;
            case "right" -> right;
            case "x" -> left || right;
            case "y" -> top || bottom;
            case "none" -> !top && !bottom && !left && !right;
            default -> false;
        };
    }

    /** Every answer {@link #holds} can give for {@code element}, as bits: what moves when a container must be matched again. */
    public static long signature(UIElement element) {
        long bits = 0L;
        int at = 0;
        for (String[] feature : ASKED) {
            for (int i = 1; i < feature.length; i++, at++) {
                if (holds(element, feature[0], feature[i])) bits |= 1L << at;
            }
        }
        return bits;
    }
}
