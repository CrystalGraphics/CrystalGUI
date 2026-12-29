package com.crystalgui.ui.box;

import org.jetbrains.annotations.Nullable;
import java.util.LinkedHashSet;
import java.util.Set;

import org.joml.Vector4f;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.ScrollbarColor;
import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.property.visual.ScrollbarWidth;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import dev.vfyjxf.taffy.style.TaffyDirection;
import dev.vfyjxf.taffy.tree.TaffyTree;

/**
 * A browser's own scrollbars, on the scroll containers of an app that chose the web's values ({@code css-defaults: web}).
 * They look like Chrome's and take room in layout as its do: the arrows step, the track pages and the thumb
 * drags.
 *
 * <pre>{@code
 * .log   { overflow: auto; }                      // a bar, and its room, once something overflows
 * .chat  { overflow-y: scroll; }                  // always
 * .list  { overflow: auto; scrollbar-gutter: stable; }   // the room kept before there is anything to scroll
 * .slim  { overflow: auto; scrollbar-width: thin; scrollbar-color: gold #1b140c; }
 * .clean { overflow: auto; scrollbar-width: none; }      // scrolls, with no bar and no room
 * }</pre>
 *
 * <p>Elsewhere nothing changes: no room is taken, and a {@code ScrollerView} draws bars of its own over its content,
 * in either kind of app. {@code scrollbar-gutter: both-edges} keeps one edge only.</p>
 */
public final class Scrollbars {

    /** Chrome's classic widths, in CSS pixels. */
    private static final float WIDTH = 15f, THIN = 10f;
    /** A press on an arrow. */
    private static final float STEP = 40f;
    /** Chrome's colours where {@code scrollbar-color} is {@code auto}: the thumb and arrows, then the track. */
    private static final int LIGHT_THUMB = 0xFF8B8B8B, LIGHT_TRACK = 0xFFFCFCFC;
    private static final int DARK_THUMB = 0xFF9F9F9F, DARK_TRACK = 0xFF2C2C2C;
    /** How much of the view a press on the track scrolls. */
    private static final float PAGE = 0.85f;

    private final Set<Box> boxes = new LinkedHashSet<>();

    /** As a box's style is applied, after {@link BoxStyle}. */
    void styled(Box box, ComputedStyle style) {
        Overflow x = style.get(StylePropertyRegistry.OVERFLOW_X), y = style.get(StylePropertyRegistry.OVERFLOW_Y);
        boolean on = style.webDefaults() && box.node.getStyle().webDefaultsInside() && !box.node.drawsOwnScrollbars()
                && (x.isScrollContainer() || y.isScrollContainer())
                && style.get(StylePropertyRegistry.SCROLLBAR_WIDTH) != ScrollbarWidth.NONE;
        if (on) {
            boxes.add(box);
            reserve(box, style);
        } else if (boxes.remove(box)) {
            box.barWidth = box.barHeight = 0f;
            box.autoBarX = box.autoBarY = false;
            box.bridge.setScrollbarWidth(0f, false);
        }
    }

    void removed(Box box) {
        boxes.remove(box);
    }

    boolean isEmpty() {
        return boxes.isEmpty();
    }

    /**
     * After a layout: gives an {@code auto} box the bars its content now asks for. True where one came or went and
     * another layout is needed. A bar goes only on the first pass, so one that makes its own content fit cannot flicker.
     */
    boolean apply(TaffyTree taffy, int pass) {
        boolean again = false;
        for (Box box : boxes) {
            ComputedStyle style = box.node.computedStyle();
            boolean x = style.get(StylePropertyRegistry.OVERFLOW_X) == Overflow.AUTO
                    && box.scrollWidth() - box.clientWidth() >= 0.5f;
            boolean y = style.get(StylePropertyRegistry.OVERFLOW_Y) == Overflow.AUTO
                    && box.scrollHeight() - box.clientHeight() >= 0.5f;
            if (pass > 0) {
                x |= box.autoBarX;
                y |= box.autoBarY;
            }
            if (x == box.autoBarX && y == box.autoBarY) continue;
            box.autoBarX = x;
            box.autoBarY = y;
            reserve(box, style);
            taffy.markDirty(box.taffyId);
            again = true;
        }
        return again;
    }

    /** Writes which bars {@code box} has, and tells layout to keep their room. */
    private static void reserve(Box box, ComputedStyle style) {
        Overflow x = style.get(StylePropertyRegistry.OVERFLOW_X), y = style.get(StylePropertyRegistry.OVERFLOW_Y);
        // A stable gutter is the bar of the block axis, which lies along the bottom in vertical writing
        boolean vertical = box.writing != null, stable = style.get(StylePropertyRegistry.SCROLLBAR_GUTTER).stable();
        boolean across = x == Overflow.SCROLL || x == Overflow.AUTO && box.autoBarX
                || vertical && stable && x.isScrollContainer();
        boolean down = y == Overflow.SCROLL || y == Overflow.AUTO && box.autoBarY
                || !vertical && stable && y.isScrollContainer();
        float thick = (style.get(StylePropertyRegistry.SCROLLBAR_WIDTH) == ScrollbarWidth.THIN ? THIN : WIDTH) * box.zoom;
        box.barWidth = down ? thick : 0f;
        box.barHeight = across ? thick : 0f;
        // Chrome's vertical bar is on the right, which is where a vertical-rl box's lines start
        box.bridge.setScrollbarWidth(thick, box.writing == WritingMode.VERTICAL_RL || box.writing == WritingMode.SIDEWAYS_RL);
        dev.vfyjxf.taffy.style.Overflow inX = taffy(x, across), inY = taffy(y, down);
        // A box turned for vertical writing has its axes the other way round in layout
        box.bridge.setOverflow(vertical ? inY : inX, vertical ? inX : inY);
    }

    /** Taffy keeps a bar's room for {@code SCROLL} alone. */
    private static dev.vfyjxf.taffy.style.Overflow taffy(Overflow overflow, boolean bar) {
        return bar ? dev.vfyjxf.taffy.style.Overflow.SCROLL
                : overflow == Overflow.SCROLL || overflow == Overflow.AUTO ? dev.vfyjxf.taffy.style.Overflow.HIDDEN
                : StylePropertyRegistry.toTaffyOverflow(overflow);
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    /** {@code box}'s bars, in its own space. */
    static void paint(Box box, ComputedStyle style, CgCanvas canvas) {
        ScrollbarColor chosen = style.get(StylePropertyRegistry.SCROLLBAR_COLOR);
        boolean dark = box.node.getStyle().environment().darkScheme();
        int color = style.get(StylePropertyRegistry.COLOR);
        int thumb = chosen.auto() ? dark ? DARK_THUMB : LIGHT_THUMB : chosen.thumb().resolve(color);
        int track = chosen.auto() ? dark ? DARK_TRACK : LIGHT_TRACK : chosen.track().resolve(color);
        Bar down = bar(box, false), across = bar(box, true);
        if (down != null) down.paint(canvas, thumb, track);
        if (across != null) across.paint(canvas, thumb, track);
        if (down != null && across != null && track >>> 24 != 0) {
            canvas.fill(down.x, across.y, down.width, across.height, track);
        }
    }

    /**
     * One bar's place in the box, in CSS pixels, and its thumb's along it: {@code at} from the bar's start,
     * {@code length} 0 with nothing to scroll or no room for one.
     */
    private record Bar(boolean across, float x, float y, float width, float height, float at, float length) {

        float thick() {
            return across ? height : width;
        }

        float run() {
            return across ? width : height;
        }

        /** How long each arrow's button is. */
        float arrow() {
            return Math.min(thick(), run() / 2f);
        }

        /** The room left around the thumb, at its sides and its ends. */
        float gap() {
            return thick() > THIN ? 3f : 2f;
        }

        /** How far the thumb can travel: the run less the buttons and the gaps. */
        float room() {
            return Math.max(0f, run() - 2f * (arrow() + gap()));
        }

        void paint(CgCanvas canvas, int thumb, int track) {
            if (track >>> 24 != 0) canvas.fill(x, y, width, height, track);
            if (thumb >>> 24 == 0) return;
            if (arrow() >= thick()) {
                // Chrome's arrows: 5 rows of pixels (3 in a thin bar), placed a pixel apart across and down
                boolean thin = thick() <= THIN;
                int rows = thin ? 3 : 5;
                float near = (thin ? 4f : 6f) - (across ? 1f : 0f), far = run() - arrow() + (across ? 4f : 3f);
                triangle(canvas, near, 1f, rows, thumb);
                triangle(canvas, far + rows - 1f, -1f, rows, thumb);
            }
            if (length <= 0f) return;
            float breadth = thick() - 2f * gap();
            canvas.fill(CgVectorPath.builder().addRoundRect(across ? x + at : x + gap(), across ? y + gap() : y + at,
                    across ? length : breadth, across ? breadth : length, CgCornerRadii.of(breadth / 2f)).build(), thumb);
        }

        /** An arrow whose tip is the row at {@code tip} along the bar, widening toward {@code toward}. */
        private void triangle(CgCanvas canvas, float tip, float toward, int rows, int argb) {
            float middle = thick() / 2f;
            for (int i = 0; i < rows; i++) {
                float half = i + (rows == 3 ? 1f : 0.5f), along = tip + toward * i;
                if (across) canvas.fill(x + along, y + middle - half, 1f, 2f * half, argb);
                else canvas.fill(x + middle - half, y + along, 2f * half, 1f, argb);
            }
        }

        boolean holds(float px, float py) {
            return px >= x && py >= y && px < x + width && py < y + height;
        }
    }

    private static Bar bar(Box box, boolean across) {
        float zoom = box.zoom;
        float wide = box.barWidth / zoom, tall = box.barHeight / zoom;
        if (across ? tall <= 0f : wide <= 0f) return null;
        boolean left = box.node.computedStyle().get(LayoutProperties.DIRECTION) == TaffyDirection.RTL;
        float l = box.border().left / zoom, t = box.border().top / zoom;
        float inside = box.width() - l - box.border().right / zoom, high = box.height() - t - box.border().bottom / zoom;
        float x = across ? l + (left ? wide : 0f) : left ? l : l + inside - wide;
        float y = across ? t + high - tall : t;
        float w = across ? Math.max(0f, inside - wide) : wide, h = across ? tall : Math.max(0f, high - tall);
        Bar empty = new Bar(across, x, y, w, h, 0f, 0f);
        float client = across ? box.clientWidth() : box.clientHeight();
        float content = across ? box.scrollWidth() : box.scrollHeight();
        float min = across ? box.minScrollLeft() : 0f, max = across ? box.maxScrollLeft() : box.maxScrollTop();
        float room = empty.room(), shortest = empty.thick() > THIN ? 17f : 12f;
        if (max <= min || room < shortest) return empty;
        float length = Math.max(shortest, room * client / content);
        float scrolled = across ? box.node.scrollLeft() : box.node.scrollTop();
        float at = empty.arrow() + empty.gap() + (room - length) * (scrolled - min) / (max - min);
        return new Bar(across, x, y, w, h, at, length);
    }

    // ── The pointer ──────────────────────────────────────────────────────────

    /**
     * A press on one of {@code target}'s bars, at surface {@code (x, y)}: an arrow steps, the thumb drags, and the
     * track scrolls a page toward the press. False where the press is on no bar, and then nothing happened.
     */
    public static boolean press(@Nullable UIElement target, float x, float y, int button) {
        if (target == null) return false;
        Box box = target.box();
        if (button != CgMouseCodes.LEFT_BUTTON || box == null || box.barWidth <= 0f && box.barHeight <= 0f) return false;
        Vector4f point = new Vector4f(x, y, 0f, 1f);
        if (!Transform2D.flat(box.worldToLocal().transform(point))) return false;
        for (boolean across : new boolean[] {false, true}) {
            Bar bar = bar(box, across);
            if (bar == null || !bar.holds(point.x, point.y)) continue;
            grab(target, bar, x, y, point);
            return true;
        }
        return false;
    }

    private static void grab(UIElement target, Bar bar, float x, float y, Vector4f point) {
        Box box = target.box();
        boolean across = bar.across;
        float along = across ? point.x - bar.x : point.y - bar.y;
        float left = target.scrollLeft(), top = target.scrollTop();
        float by;
        if (along < bar.arrow()) {
            by = -STEP;
        } else if (along >= bar.run() - bar.arrow()) {
            by = STEP;
        } else if (bar.length <= 0f) {
            return;
        } else if (along < bar.at || along >= bar.at + bar.length) {
            by = (along < bar.at ? -PAGE : PAGE) * (across ? box.clientWidth() : box.clientHeight());
        } else {
            drag(target, bar, x, y);
            return;
        }
        box.setScroll(across ? left + by : left, across ? top : top + by);
    }

    private static void drag(UIElement target, Bar bar, float x, float y) {
        Box box = target.box();
        boolean across = bar.across;
        float left = target.scrollLeft(), top = target.scrollTop();
        float range = across ? box.maxScrollLeft() - box.minScrollLeft() : box.maxScrollTop();
        float ratio = range / Math.max(1f, bar.room() - bar.length);
        Drag.start(target, x, y, (dx, dy, startX, startY, deltaX, deltaY) -> {
            Box now = target.box();
            if (now != null) now.setScroll(across ? left + deltaX * ratio : left, across ? top : top + deltaY * ratio);
        });
    }
}
