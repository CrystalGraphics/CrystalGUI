package com.crystalgui.ui.box;

import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.PositionTryRule;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.property.visual.anchor.PositionTry;
import com.crystalgui.style.property.visual.anchor.PositionVisibility;
import com.crystalgui.style.property.visual.anchor.TryOrder;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.TaffyPosition;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS anchor positioning: moves each absolutely positioned box that has a {@code position-area} to that region of its
 * anchor. Runs between layout and compose, so it follows a scroll with no relayout, and keeps the size layout gave
 * the box.
 *
 * <p>Positions are read from layout and scroll offsets, not transforms. The box fits if it lies inside its containing
 * block, the padding box of the box it is placed in; margins are the gap, and are flipped with a flipped area.</p>
 */
final class AnchorLayout {

    private final Set<Box> named = new LinkedHashSet<>();
    private final Set<Box> placed = new LinkedHashSet<>();

    /** Where a candidate area puts the box, kept to allocate nothing while something animates. */
    private float x, y;

    /** The containing block of the box being placed, in the space of {@link #x} and {@link #y}. */
    private float left, top, right, bottom;

    /** Notes what {@code box}'s style asks, as it is applied. */
    void styled(Box box, ComputedStyle style) {
        if (style.get(StylePropertyRegistry.ANCHOR_NAME).isEmpty()) named.remove(box);
        else named.add(box);
        boolean asks = !style.get(StylePropertyRegistry.POSITION_AREA).isNone()
                && (box.hostOverride != null || style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE);
        if (asks) {
            placed.add(box);
        } else if (placed.remove(box)) {
            // Back to where layout put it, which an unchanged node would not be read again for
            box.read = false;
            box.layoutHidden = false;
        }
    }

    boolean isEmpty() {
        return placed.isEmpty();
    }

    /** Forgets a box that is gone. */
    void removed(Box box) {
        named.remove(box);
        placed.remove(box);
    }

    void place(BoxTree tree) {
        for (Box box : placed) {
            Box host = box.placedIn();
            ComputedStyle style = box.node.computedStyle();
            Box anchor = anchorOf(box, style);
            if (host == null || anchor == null) {
                boolean hidden = anchor == null && style.get(StylePropertyRegistry.POSITION_VISIBILITY).anchorValid();
                if (hidden != box.layoutHidden) {
                    box.layoutHidden = hidden;
                    tree.transformsChanged(box);
                }
                continue;
            }
            place(tree, box, host, anchor, style);
        }
    }

    private void place(BoxTree tree, Box box, Box host, Box anchor, ComputedStyle style) {
        float ax = absoluteX(anchor), ay = absoluteY(anchor);
        float hostX = absoluteX(host), hostY = absoluteY(host);
        left = hostX + host.border.left;
        top = hostY + host.border.top;
        right = hostX + host.width - host.border.right;
        bottom = hostY + host.height - host.border.bottom;
        PositionArea own = style.get(StylePropertyRegistry.POSITION_AREA);
        List<PositionTry.Fallback> fallbacks = style.get(StylePropertyRegistry.POSITION_TRY_FALLBACKS).fallbacks();
        TryOrder order = style.get(StylePropertyRegistry.POSITION_TRY_ORDER);

        boolean fits = at(box, ax, ay, anchor, own, null, null);
        float atX = x, atY = y;
        // With an order, the roomiest candidate that fits; without one, the first
        float best = fits ? room(anchor, ax, ay, own, order) : -1f;
        for (int i = 0; i < fallbacks.size() && !(fits && order == TryOrder.NORMAL); i++) {
            PositionTry.Fallback fallback = fallbacks.get(i);
            PositionTryRule rule = null;
            if (fallback.name() != null) {
                StyleEngine styles = box.node.styleEngine();
                rule = styles == null ? null : styles.positionTry(fallback.name());
                if (rule == null) continue;
            }
            PositionArea area = fallback.from(rule == null || rule.area() == null ? own : rule.area());
            if (!at(box, ax, ay, anchor, area, fallback, rule)) continue;
            float roomy = room(anchor, ax, ay, area, order);
            if (!fits || roomy > best) {
                atX = x;
                atY = y;
                best = roomy;
                fits = true;
            }
        }
        float x = atX - hostX + (box.fixedIn != null ? 0f : host.scrollLeft() * host.zoom());
        float y = atY - hostY + (box.fixedIn != null ? 0f : host.scrollTop() * host.zoom());
        if (x != box.x || y != box.y) {
            box.x = x;
            box.y = y;
            tree.transformsChanged(box);
        }
        PositionVisibility visibility = style.get(StylePropertyRegistry.POSITION_VISIBILITY);
        boolean hidden = visibility.noOverflow() && !fits
                || visibility.anchorsVisible() && scrolledAway(anchor, ax, ay);
        if (hidden != box.layoutHidden) {
            box.layoutHidden = hidden;
            tree.transformsChanged(box);
        }
    }

    /** Sets {@link #x} and {@link #y} to the box in {@code area}, in device pixels; whether it fits there. */
    private boolean at(Box box, float ax, float ay, Box anchor, PositionArea area,
                       @Nullable PositionTry.Fallback flipped, @Nullable PositionTryRule rule) {
        float ml = box.margin.left, mr = box.margin.right, mt = box.margin.top, mb = box.margin.bottom;
        if (rule != null) {
            float[] own = rule.margin();
            if (!Float.isNaN(own[0])) mt = own[0] * box.zoom();
            if (!Float.isNaN(own[1])) mr = own[1] * box.zoom();
            if (!Float.isNaN(own[2])) mb = own[2] * box.zoom();
            if (!Float.isNaN(own[3])) ml = own[3] * box.zoom();
        }
        if (flipped != null) {
            if (flipped.inline()) {
                float swap = ml;
                ml = mr;
                mr = swap;
            }
            if (flipped.block()) {
                float swap = mt;
                mt = mb;
                mb = swap;
            }
        }
        x = along(area.xFirst(), area.xLast(), ax, anchor.width, box.width, ml, mr);
        y = along(area.yFirst(), area.yLast(), ay, anchor.height, box.height, mt, mb);
        return x - ml >= left - 0.5f && y - mt >= top - 0.5f
                && x + box.width + mr <= right + 0.5f && y + box.height + mb <= bottom + 0.5f;
    }

    /** Where along one way: pushed against the anchor from a region beside it, centred on it from one over it. */
    private static float along(int first, int last, float anchorAt, float anchorSize, float size,
                               float before, float after) {
        if (last == 0) return anchorAt - size - after;                          // wholly before
        if (first == 2) return anchorAt + anchorSize + before;                  // wholly after
        if (first == 0 && last == 1) return anchorAt + anchorSize - size - after;   // far edges line up
        if (first == 1 && last == 2) return anchorAt + before;                  // near edges line up
        return anchorAt + (anchorSize - size) / 2f + (before - after) / 2f;     // centred on it
    }

    private float room(Box anchor, float ax, float ay, PositionArea area, TryOrder order) {
        return switch (order) {
            case NORMAL -> 0f;
            case MOST_WIDTH, MOST_INLINE_SIZE -> extent(area.xFirst(), area.xLast(), left, right, ax, anchor.width);
            case MOST_HEIGHT, MOST_BLOCK_SIZE -> extent(area.yFirst(), area.yLast(), top, bottom, ay, anchor.height);
        };
    }

    private static float extent(int first, int last, float start, float end, float anchorAt, float anchorSize) {
        float[] lines = {Math.min(start, anchorAt), anchorAt, anchorAt + anchorSize, Math.max(end, anchorAt + anchorSize)};
        return lines[last + 1] - lines[first];
    }

    private static boolean scrolledAway(Box anchor, float ax, float ay) {
        for (Box at = anchor.host(); at != null; at = at.host()) {
            if (!at.clips()) continue;
            float x = absoluteX(at), y = absoluteY(at);
            if (ax + anchor.width <= x || ay + anchor.height <= y || ax >= x + at.width || ay >= y + at.height) return true;
        }
        return false;
    }

    private static float absoluteX(Box box) {
        float x = 0f;
        for (Box at = box; at != null; at = at.placedIn()) {
            Box host = at.placedIn();
            // A fixed box does not move with what scrolls what it is fixed to
            x += at.x - (host == null || at.fixedIn != null ? 0f : host.scrollLeft() * host.zoom());
        }
        return x;
    }

    private static float absoluteY(Box box) {
        float y = 0f;
        for (Box at = box; at != null; at = at.placedIn()) {
            Box host = at.placedIn();
            // A fixed box does not move with what scrolls what it is fixed to
            y += at.y - (host == null || at.fixedIn != null ? 0f : host.scrollTop() * host.zoom());
        }
        return y;
    }

    /** The box {@code position-anchor} names: the last in tree order whose name is in reach. */
    @Nullable
    private Box anchorOf(Box box, ComputedStyle style) {
        String name = style.get(StylePropertyRegistry.POSITION_ANCHOR);
        // `match-parent` takes the parent's own name, up as far as one is written
        for (UIElement at = box.node.parentElement(); name.equals("match-parent") && at != null; at = at.parentElement()) {
            name = at.computedStyle().get(StylePropertyRegistry.POSITION_ANCHOR);
        }
        if (!name.startsWith("--")) return null;
        Box found = null;
        for (Box candidate : named) {
            if (candidate == box || !candidate.node.computedStyle().get(StylePropertyRegistry.ANCHOR_NAME).contains(name)
                    || inside(candidate.node, box.node) || !inScope(candidate.node, box.node, name)) {
                continue;
            }
            if (found == null || precedes(found.node, candidate.node)) found = candidate;
        }
        return found;
    }

    /** Whether no {@code anchor-scope} above the anchor keeps its name from the box. */
    private static boolean inScope(UIElement anchor, UIElement box, String name) {
        for (UIElement at = anchor; at != null; at = at.parentElement()) {
            List<String> scope = at.computedStyle().get(StylePropertyRegistry.ANCHOR_SCOPE);
            if ((scope.contains("all") || scope.contains(name)) && !inside(box, at)) return false;
        }
        return true;
    }

    private static boolean inside(UIElement element, UIElement ancestor) {
        for (UIElement at = element; at != null; at = at.parentElement()) {
            if (at == ancestor) return true;
        }
        return false;
    }

    private static boolean precedes(UIElement a, UIElement b) {
        List<UIElement> pathA = path(a), pathB = path(b);
        int shared = 0;
        while (shared < pathA.size() && shared < pathB.size() && pathA.get(shared) == pathB.get(shared)) shared++;
        if (shared == pathA.size()) return true;
        if (shared == pathB.size() || shared == 0) return false;
        List<?> siblings = pathA.get(shared - 1).children();
        return siblings.indexOf(pathA.get(shared)) < siblings.indexOf(pathB.get(shared));
    }

    private static List<UIElement> path(UIElement element) {
        List<UIElement> out = new ArrayList<>();
        for (UIElement at = element; at != null; at = at.parentElement()) out.add(0, at);
        return out;
    }
}
