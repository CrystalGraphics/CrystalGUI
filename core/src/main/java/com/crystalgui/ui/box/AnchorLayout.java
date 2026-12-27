package com.crystalgui.ui.box;

import dev.vfyjxf.taffy.style.AlignItems;
import com.crystalgui.style.AnchorExpression;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.TaffyBridge;
import com.crystalgui.style.sheet.PositionTryRule;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.anchor.PositionArea;
import com.crystalgui.style.property.visual.anchor.PositionTry;
import com.crystalgui.style.property.visual.anchor.PositionVisibility;
import com.crystalgui.style.property.visual.anchor.TryOrder;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * CSS anchor positioning. {@link #place} moves each absolutely positioned box that has a {@code position-area} to that
 * region of its anchor: between layout and compose, so it follows a scroll with no relayout, keeping the size layout
 * gave it. {@link #apply} works out {@code anchor()} and {@code anchor-size()} after a layout and writes them for
 * another one; until that next layout, {@code place} moves a box with an {@code anchor()} inset as far as its anchor has
 * moved since.
 *
 * <p>Positions are read from layout and scroll offsets, not transforms. The box fits if it lies inside its containing
 * block, the padding box of the box it is placed in; margins are the gap, and are flipped with a flipped area.</p>
 */
final class AnchorLayout {

    private final Set<Box> named = new LinkedHashSet<>();
    private final Set<Box> placed = new LinkedHashSet<>();
    /** Boxes with an {@code anchor()} or {@code anchor-size()}. */
    private final Map<Box, Measured> measured = new LinkedHashMap<>();

    private static final Edge[] EDGES = Edge.values();
    private static final Size[] SIZES = Size.values();

    private static final class Measured {
        /** What was last written for each property. */
        final float[] written = new float[EDGES.length + SIZES.length];
        /** Each way's anchor, where it was from the containing block then, and how far the box was moved since. */
        Box anchorX, anchorY;
        float fromX, fromY, shiftX, shiftY;
    }

    /** Where a candidate area puts the box, kept to allocate nothing while something animates. */
    private float x, y;

    /** The containing block of the box being placed, in the space of {@link #x} and {@link #y}. */
    private float left, top, right, bottom;

    /** Notes what {@code box}'s style asks, as it is applied. */
    void styled(Box box, ComputedStyle style) {
        if (style.get(StylePropertyRegistry.ANCHOR_NAME).isEmpty()) named.remove(box);
        else named.add(box);
        if (AnchorExpression.anyParsed() && measures(style)) {
            // The style has just overwritten whatever was written, so all of it is written again
            Measured fresh = new Measured();
            Arrays.fill(fresh.written, Float.NEGATIVE_INFINITY);
            unshift(box, measured.put(box, fresh));
        } else {
            unshift(box, measured.remove(box));
        }
        boolean asks = (!style.get(StylePropertyRegistry.POSITION_AREA).isNone() || centredAcross(style) || centredDown(style))
                && (box.hostOverride != null || style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE);
        if (asks) {
            placed.add(box);
        } else if (placed.remove(box)) {
            // Back to where layout put it, which an unchanged node would not be read again for
            box.read = false;
            box.layoutHidden = false;
        }
    }

    /** Whether {@link #place} has nothing to move. */
    boolean isEmpty() {
        return placed.isEmpty() && measured.isEmpty();
    }

    /** Has layout read a moved box again; true if it had been moved. */
    private static boolean unshift(Box box, @Nullable Measured was) {
        if (was == null || was.shiftX == 0f && was.shiftY == 0f) return false;
        was.shiftX = was.shiftY = 0f;
        box.read = false;
        return true;
    }

    boolean measuresNothing() {
        return measured.isEmpty();
    }

    /** Forgets a box that is gone. */
    void removed(Box box) {
        named.remove(box);
        placed.remove(box);
        measured.remove(box);
    }

    /** After a layout. True where a value moved and another layout is needed. */
    boolean apply(TaffyTree taffy) {
        boolean again = false;
        for (Map.Entry<Box, Measured> entry : measured.entrySet()) {
            Box box = entry.getKey();
            ComputedStyle style = box.node.computedStyle();
            Measured state = entry.getValue();
            float[] written = state.written;
            float zoom = box.zoom();
            boolean moved = unshift(box, state);
            state.anchorX = state.anchorY = null;
            for (Edge edge : EDGES) {
                AnchorExpression expression = expression(style.get(edge.property));
                if (expression == null) continue;
                float value = evaluate(box, style, expression, edge.horizontal, edge.inset, edge.fromEnd, state);
                if (Float.compare(value, written[edge.ordinal()]) == 0) continue;
                written[edge.ordinal()] = value;
                edge.write.accept(box.bridge, !Float.isNaN(value) ? LengthPercentageAuto.length(value * zoom)
                        : edge.inset ? LengthPercentageAuto.auto() : LengthPercentageAuto.length(0f));
                moved = true;
            }
            for (Size size : SIZES) {
                AnchorExpression expression = expression(style.get(size.property));
                if (expression == null) continue;
                float value = evaluate(box, style, expression, size.horizontal, false, false, state);
                int at = EDGES.length + size.ordinal();
                if (Float.compare(value, written[at]) == 0) continue;
                written[at] = value;
                size.write.accept(box.bridge,
                        Float.isNaN(value) ? TaffyDimension.AUTO : TaffyDimension.length(value * zoom));
                moved = true;
            }
            if (moved) {
                taffy.markDirty(box.taffyId);
                again = true;
            }
        }
        return again;
    }

    /** In CSS pixels against {@code box}'s containing block, or NaN where it has no anchor and no fallback. */
    private float evaluate(Box box, ComputedStyle style, AnchorExpression expression, boolean horizontal,
                           boolean inset, boolean fromEnd, Measured state) {
        Box host = box.placedIn();
        if (host == null) return Float.NaN;
        float zoom = box.zoom();
        float width = (host.width - host.border.left - host.border.right) / zoom;
        float height = (host.height - host.border.top - host.border.bottom) / zoom;
        boolean absolute = box.hostOverride != null || style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
        Float value = expression.evaluate(function -> {
            Box anchor = absolute ? anchorOf(box, function.anchor() != null ? function.anchor() : anchorName(box, style))
                    : null;
            if (anchor == null) return null;
            if (function.size()) {
                boolean wide = function.keyword() == null ? horizontal
                        : function.keyword().equals("width") || function.keyword().endsWith("inline");
                return (wide ? anchor.width : anchor.height) / zoom;
            }
            float side = inset ? side(function, horizontal, fromEnd) : Float.NaN;
            if (Float.isNaN(side)) return null;
            float from = from(box, host, anchor, horizontal);
            if (horizontal && state.anchorX == null) {
                state.anchorX = anchor;
                state.fromX = from;
            } else if (!horizontal && state.anchorY == null) {
                state.anchorY = anchor;
                state.fromY = from;
            }
            float coordinate = (from + side * (horizontal ? anchor.width : anchor.height)) / zoom;
            return fromEnd ? (horizontal ? width : height) - coordinate : coordinate;
        }, horizontal || !inset ? width : height);
        return value == null ? Float.NaN : value;
    }

    /** Where {@code anchor} is from the containing block's padding edge; a fixed box does not move with what scrolls. */
    private static float from(Box box, Box host, Box anchor, boolean horizontal) {
        return horizontal
                ? absoluteX(anchor) - absoluteX(host) - host.border.left
                + (box.screenFixed ? 0f : host.scrollLeft() * host.zoom())
                : absoluteY(anchor) - absoluteY(host) - host.border.top
                + (box.screenFixed ? 0f : host.scrollTop() * host.zoom());
    }

    /** The side as a fraction from the anchor's start, or NaN for one of the other axis. */
    private static float side(AnchorExpression.Function function, boolean horizontal, boolean fromEnd) {
        if (function.keyword() == null) return function.percent();
        return switch (function.keyword()) {
            case "left" -> horizontal ? 0f : Float.NaN;
            case "right" -> horizontal ? 1f : Float.NaN;
            case "top" -> horizontal ? Float.NaN : 0f;
            case "bottom" -> horizontal ? Float.NaN : 1f;
            case "center" -> 0.5f;
            case "inside" -> fromEnd ? 1f : 0f;
            case "outside" -> fromEnd ? 0f : 1f;
            case "end", "self-end" -> 1f;
            default -> 0f;
        };
    }

    private static boolean measures(ComputedStyle style) {
        for (Edge edge : EDGES) {
            if (expression(style.get(edge.property)) != null) return true;
        }
        for (Size size : SIZES) {
            if (expression(style.get(size.property)) != null) return true;
        }
        return false;
    }

    @Nullable
    private static AnchorExpression expression(@Nullable LengthPercentageAuto value) {
        return value != null && value.isCalc() && value.getCalcExpression() instanceof AnchorExpression found ? found : null;
    }

    @Nullable
    private static AnchorExpression expression(@Nullable TaffyDimension value) {
        return value != null && value.isCalc() && value.getCalcExpression() instanceof AnchorExpression found ? found : null;
    }

    private enum Edge {
        LEFT(LayoutProperties.LEFT, true, true, false, TaffyBridge::setLeft),
        TOP(LayoutProperties.TOP, false, true, false, TaffyBridge::setTop),
        RIGHT(LayoutProperties.RIGHT, true, true, true, TaffyBridge::setRight),
        BOTTOM(LayoutProperties.BOTTOM, false, true, true, TaffyBridge::setBottom),
        MARGIN_LEFT(LayoutProperties.MARGIN_LEFT, true, false, false, TaffyBridge::setMarginLeft),
        MARGIN_TOP(LayoutProperties.MARGIN_TOP, false, false, false, TaffyBridge::setMarginTop),
        MARGIN_RIGHT(LayoutProperties.MARGIN_RIGHT, true, false, false, TaffyBridge::setMarginRight),
        MARGIN_BOTTOM(LayoutProperties.MARGIN_BOTTOM, false, false, false, TaffyBridge::setMarginBottom);

        final StyleProperty<LengthPercentageAuto> property;
        final boolean horizontal, inset, fromEnd;
        final BiConsumer<TaffyBridge, LengthPercentageAuto> write;

        Edge(StyleProperty<LengthPercentageAuto> property, boolean horizontal, boolean inset, boolean fromEnd,
             BiConsumer<TaffyBridge, LengthPercentageAuto> write) {
            this.property = property;
            this.horizontal = horizontal;
            this.inset = inset;
            this.fromEnd = fromEnd;
            this.write = write;
        }
    }

    private enum Size {
        WIDTH(LayoutProperties.WIDTH, true, TaffyBridge::setWidth),
        HEIGHT(LayoutProperties.HEIGHT, false, TaffyBridge::setHeight),
        MIN_WIDTH(LayoutProperties.MIN_WIDTH, true, TaffyBridge::setMinWidth),
        MIN_HEIGHT(LayoutProperties.MIN_HEIGHT, false, TaffyBridge::setMinHeight),
        MAX_WIDTH(LayoutProperties.MAX_WIDTH, true, TaffyBridge::setMaxWidth),
        MAX_HEIGHT(LayoutProperties.MAX_HEIGHT, false, TaffyBridge::setMaxHeight);

        final StyleProperty<TaffyDimension> property;
        final boolean horizontal;
        final BiConsumer<TaffyBridge, TaffyDimension> write;

        Size(StyleProperty<TaffyDimension> property, boolean horizontal, BiConsumer<TaffyBridge, TaffyDimension> write) {
            this.property = property;
            this.horizontal = horizontal;
            this.write = write;
        }
    }

    void place(BoxTree tree) {
        for (Map.Entry<Box, Measured> entry : measured.entrySet()) follow(tree, entry.getKey(), entry.getValue());
        for (Box box : placed) {
            Box host = box.placedIn();
            ComputedStyle style = box.node.computedStyle();
            Box anchor = anchorOf(box, anchorName(box, style));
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

    private static void follow(BoxTree tree, Box box, Measured state) {
        Box host = box.placedIn();
        if (host == null) return;
        float x = state.anchorX == null ? 0f : from(box, host, state.anchorX, true) - state.fromX;
        float y = state.anchorY == null ? 0f : from(box, host, state.anchorY, false) - state.fromY;
        if (x == state.shiftX && y == state.shiftY) return;
        box.x += x - state.shiftX;
        box.y += y - state.shiftY;
        state.shiftX = x;
        state.shiftY = y;
        tree.transformsChanged(box);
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
        if (own.isNone()) {
            // Only `anchor-center`: one way on the anchor, the other where layout put it
            float centreX = ax + (anchor.width - box.width + box.margin.left - box.margin.right) / 2f - hostX
                    + (box.screenFixed ? 0f : host.scrollLeft() * host.zoom());
            float centreY = ay + (anchor.height - box.height + box.margin.top - box.margin.bottom) / 2f - hostY
                    + (box.screenFixed ? 0f : host.scrollTop() * host.zoom());
            move(tree, box, centredAcross(style) ? centreX : box.x, centredDown(style) ? centreY : box.y);
            return;
        }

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
        float x = atX - hostX + (box.screenFixed ? 0f : host.scrollLeft() * host.zoom());
        float y = atY - hostY + (box.screenFixed ? 0f : host.scrollTop() * host.zoom());
        move(tree, box, x, y);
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
        ComputedStyle style = box.node.computedStyle();
        x = centredAcross(style) ? along(0, 2, ax, anchor.width, box.width, ml, mr)
                : along(area.xFirst(), area.xLast(), ax, anchor.width, box.width, ml, mr);
        y = centredDown(style) ? along(0, 2, ay, anchor.height, box.height, mt, mb)
                : along(area.yFirst(), area.yLast(), ay, anchor.height, box.height, mt, mb);
        return x - ml >= left - 0.5f && y - mt >= top - 0.5f
                && x + box.width + mr <= right + 0.5f && y + box.height + mb <= bottom + 0.5f;
    }

    private static boolean centredAcross(ComputedStyle style) {
        return style.get(LayoutProperties.JUSTIFY_SELF) == AlignItems.ANCHOR_CENTER;
    }

    private static boolean centredDown(ComputedStyle style) {
        return style.get(LayoutProperties.ALIGN_SELF) == AlignItems.ANCHOR_CENTER;
    }

    private static void move(BoxTree tree, Box box, float x, float y) {
        if (x == box.x && y == box.y) return;
        box.x = x;
        box.y = y;
        tree.transformsChanged(box);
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
            x += at.x - (host == null || at.screenFixed ? 0f : host.scrollLeft() * host.zoom());
        }
        return x;
    }

    private static float absoluteY(Box box) {
        float y = 0f;
        for (Box at = box; at != null; at = at.placedIn()) {
            Box host = at.placedIn();
            // A fixed box does not move with what scrolls what it is fixed to
            y += at.y - (host == null || at.screenFixed ? 0f : host.scrollTop() * host.zoom());
        }
        return y;
    }

    /** {@code position-anchor}, as written here or above. */
    private static String anchorName(Box box, ComputedStyle style) {
        String name = style.get(StylePropertyRegistry.POSITION_ANCHOR);
        // `match-parent` takes the parent's own name, up as far as one is written
        for (UIElement at = box.node.parentElement(); name.equals("match-parent") && at != null; at = at.parentElement()) {
            name = at.computedStyle().get(StylePropertyRegistry.POSITION_ANCHOR);
        }
        return name;
    }

    /** The box {@code name} means: the last in tree order with that name in reach. */
    @Nullable
    private Box anchorOf(Box box, String name) {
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
