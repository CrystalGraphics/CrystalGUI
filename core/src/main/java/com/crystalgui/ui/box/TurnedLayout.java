package com.crystalgui.ui.box;

import com.crystalgui.widget.display.UIImage;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.layout.TextOrientation;
import com.crystalgui.style.property.layout.WritingMode;
import dev.vfyjxf.taffy.geometry.FloatPoint;
import dev.vfyjxf.taffy.geometry.FloatRect;
import dev.vfyjxf.taffy.geometry.FloatSize;
import dev.vfyjxf.taffy.geometry.TaffyPoint;
import dev.vfyjxf.taffy.geometry.TaffyRect;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.AvailableSpace;
import dev.vfyjxf.taffy.style.BoxSizing;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.tree.Layout;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Vertical writing. Taffy only lays out horizontally, so a vertical box is given to it turned on its side, in the
 * box's logical space (width is the line's length, height is the way lines stack), and each rectangle is turned back
 * as it is read: {@link Box} stays physical.
 *
 * <p>A box whose lines run the other way from its host's is a Taffy root of its own, with a stand-in leaf in the host's
 * tree that measures what the root came to; the root is then laid out again at the size the host gave the leaf.</p>
 */
final class TurnedLayout {

    /** The boxes that are roots of their own, outermost first once sorted. */
    private final List<Box> roots = new ArrayList<>();

    boolean isEmpty() {
        return roots.isEmpty();
    }

    /**
     * The vertical writing mode {@code box} is laid out in; null for horizontal. A box whose CSS mode is its host's goes
     * the way its host does. So does one that cannot be turned on its own, whatever it says: a picture stays upright,
     * and a table's parts and a subgrid take their tracks from what holds them.
     */
    static @Nullable WritingMode writing(Box box, ComputedStyle computed) {
        WritingMode mode = computed.get(LayoutProperties.WRITING_MODE);
        Box host = box.naturalHost;
        // Nearly every box: nothing about it or its host is vertical
        if (!mode.isVertical() && (host == null || host.writing == null)) return null;
        if (host != null && host.appliedStyle != null) {
            TableDisplay table = computed.get(StylePropertyRegistry.TABLE_DISPLAY);
            boolean bound = box.node instanceof UIImage
                    || computed.get(LayoutProperties.GRID_TEMPLATE_ROWS).subgrid() != null
                    || computed.get(LayoutProperties.GRID_TEMPLATE_COLUMNS).subgrid() != null
                    || table != TableDisplay.NONE
                    && !isTable(table);
            // A host laid out on axes that are not its own mode's (a vertical subgrid) says nothing about its children
            WritingMode hosts = host.appliedStyle.get(LayoutProperties.WRITING_MODE);
            if (bound || mode == hosts && (host.writing != null) == hosts.isVertical()) return host.writing;
        }
        return mode.isVertical() ? mode : null;
    }

    /**
     * Whether {@code box} is a subgrid crossing its container's grid, vertical in a horizontal one or the reverse: it is
     * laid out on the container's axes, to share its tracks, so its rows are the engine's columns.
     */
    static boolean swapsGrid(Box box, ComputedStyle computed) {
        return computed.get(LayoutProperties.WRITING_MODE).isVertical()
                != (box.naturalHost != null && box.naturalHost.writing != null)
                && (computed.get(LayoutProperties.GRID_TEMPLATE_ROWS).subgrid() != null
                || computed.get(LayoutProperties.GRID_TEMPLATE_COLUMNS).subgrid() != null);
    }

    private static boolean isTable(TableDisplay role) {
        return role == TableDisplay.TABLE || role == TableDisplay.INLINE_TABLE;
    }

    /** The box whose Taffy node {@code box} is laid out under: its host, or for a held box what holds it. */
    static Box holder(Box box) {
        return box.fixedIn != null ? box.fixedIn : box.naturalHost;
    }

    /** Whether {@code box}'s lines run the other way from what lays it out. */
    static boolean orthogonal(Box box) {
        Box host = holder(box);
        return host != null && (host.writing == null) != (box.writing == null);
    }

    /**
     * After {@code box}'s style was written to its bridge as physical: keeps what the stand-in takes from it, and turns
     * the box's own.
     */
    void styled(TaffyTree taffy, Box box, ComputedStyle computed) {
        boolean wanted = orthogonal(box);
        if (wanted) {
            if (box.proxy == null) {
                box.proxy = taffy.newLeaf(new TaffyStyle());
                taffy.setMeasureFunc(box.proxy, (known, available) -> {
                    // The stand-in is in its host's space, which may itself be turned
                    boolean swapped = holder(box).writing != null;
                    float width = swapped ? box.turnedHeight : box.turnedWidth;
                    float height = swapped ? box.turnedWidth : box.turnedHeight;
                    // A grid's min-content asks how short the lines can be, so that a row is not sized by one long one
                    if (inGrid(box)) {
                        boolean alongIsWidth = (box.writing != null) == swapped;
                        if (alongIsWidth && available.width.isMinContent()) width = box.turnedLeast;
                        if (!alongIsWidth && available.height.isMinContent()) height = box.turnedLeast;
                    }
                    return new FloatSize(Float.isNaN(known.width) ? width : known.width,
                            Float.isNaN(known.height) ? height : known.height);
                });
                roots.add(box);
            }
            TaffyStyle outer = box.bridge.style.copy();
            if (holder(box).writing != null) turn(outer, holder(box).writing);
            // A horizontal box in a vertical one has its lines across that one's columns, stacking from its start
            outer.blockStartsRight = box.writing != null && rightToLeft(box.writing);
            taffy.setStyle(box.proxy, outer);
        } else {
            remove(taffy, box);
        }
        box.bridge.style.centralBaseline = (box.writing == WritingMode.VERTICAL_RL || box.writing == WritingMode.VERTICAL_LR)
                && computed.get(LayoutProperties.TEXT_ORIENTATION) != TextOrientation.SIDEWAYS;
        if (box.writing != null) {
            turn(box.bridge.style, box.writing);
            box.bridge.turned(box.writing);
        }
        unpin(taffy, box);
        box.turnRoom = 0f;
    }

    private static boolean inGrid(Box box) {
        return holder(box).bridge.style.display == TaffyDisplay.GRID;
    }

    /**
     * Wraps each root to the grid area it was given where that is shorter than it was measured, as CSS sizes an
     * orthogonal grid item against its row or column. True where one has to be measured again.
     */
    boolean fitAreas(TaffyTree taffy) {
        boolean changed = false;
        for (int i = 0; i < roots.size(); i++) {
            Box box = roots.get(i);
            if (!inGrid(box)) continue;
            FloatSize given = taffy.getLayout(box.proxy).size();
            float along = (box.writing != null) != (holder(box).writing != null) ? given.height : given.width;
            boolean shorter = along < box.turnedAlong - 0.5f;
            boolean longer = box.turnRoom > 0f && along > box.turnRoom + 0.5f;
            if (along <= 0f || !shorter && !longer || Math.abs(along - box.turnRoom) <= 0.5f) continue;
            box.turnRoom = along;
            taffy.markDirty(box.taffyId);
            changed = true;
        }
        return changed;
    }

    void remove(TaffyTree taffy, Box box) {
        if (box.proxy == null) return;
        if (taffy.containsNode(box.proxy)) taffy.remove(box.proxy);
        box.proxy = null;
        roots.remove(box);
        if (taffy.containsNode(box.taffyId)) unpin(taffy, box);
    }

    /** Before the host lays out: each changed root at the size its content wants, for its stand-in to answer with. */
    void measure(TaffyTree taffy, float viewportWidth, float viewportHeight) {
        if (roots.isEmpty()) return;
        roots.sort(Comparator.comparingInt(TurnedLayout::depth));
        // The innermost first: a root is as big as the roots inside it measure
        for (int i = roots.size() - 1; i >= 0; i--) {
            Box box = roots.get(i);
            if (!taffy.isDirty(box.taffyId)) continue;
            unpin(taffy, box);
            // A line is as long as its containing block is that way, else the screen
            Box host = holder(box);
            float room = box.turnRoom > 0f ? box.turnRoom : room(host, box.writing != null, viewportWidth, viewportHeight);
            if (inGrid(box)) {
                taffy.computeLayout(box.taffyId, TaffySize.of(AvailableSpace.minContent(), AvailableSpace.maxContent()));
                box.turnedLeast = taffy.getLayout(box.taffyId).size().width;
            }
            // fit-content: Taffy would stretch a root to any definite width it is offered
            taffy.computeLayout(box.taffyId, TaffySize.of(AvailableSpace.maxContent(), AvailableSpace.maxContent()));
            Layout own = taffy.getLayout(box.taffyId);
            if (own.size().width > room) {
                taffy.computeLayout(box.taffyId, TaffySize.of(AvailableSpace.definite(room), AvailableSpace.maxContent()));
                own = taffy.getLayout(box.taffyId);
            }
            // A pass may have sized the box since its stand-in was styled; the two are always a quarter turn apart
            TaffyStyle sized = taffy.getStyle(box.proxy).copy();
            sized.size = swap(box.bridge.style.size);
            sized.minSize = swap(box.bridge.style.minSize);
            sized.maxSize = swap(box.bridge.style.maxSize);
            baselines(taffy, box, own.size().height, sized);
            taffy.setStyle(box.proxy, sized);
            // What the stand-in measures is its content box, as a leaf's measure is, in screen terms
            box.turnedAlong = own.size().width;
            boolean swapped = box.writing != null;
            float width = swapped ? own.size().height : own.size().width;
            float height = swapped ? own.size().width : own.size().height;
            box.turnedWidth = Math.max(0f, width - edges(own, !swapped));
            box.turnedHeight = Math.max(0f, height - edges(own, swapped));
            // A table is never narrower than its content at its narrowest, whatever it declares
            if (isTable(box.appliedStyle.get(StylePropertyRegistry.TABLE_DISPLAY))) {
                TaffyStyle declared = taffy.getStyle(box.taffyId);
                TaffyStyle free = declared.copy();
                free.size = TaffySize.of(TaffyDimension.AUTO, TaffyDimension.AUTO);
                taffy.setStyle(box.taffyId, free);
                taffy.computeLayout(box.taffyId, TaffySize.of(AvailableSpace.minContent(), AvailableSpace.maxContent()));
                Layout least = taffy.getLayout(box.taffyId);
                width = swapped ? least.size().height : least.size().width;
                height = swapped ? least.size().width : least.size().height;
                TaffyStyle outer = taffy.getStyle(box.proxy).copy();
                boolean turnedHost = host.writing != null;
                outer.minSize = TaffySize.of(TaffyDimension.length(turnedHost ? height : width),
                        TaffyDimension.length(turnedHost ? width : height));
                taffy.setStyle(box.proxy, outer);
                // Left dirty, for the pinned layout that follows
                taffy.setStyle(box.taffyId, declared);
            }
            taffy.markDirty(box.proxy);
        }
    }

    /**
     * How long a line may be in {@code host}, along its height for a vertical box and its width for a horizontal one.
     * A host sized by its content gives no length of its own: its {@code max-height} or the screen, as CSS has it.
     */
    private static float room(Box host, boolean vertical, float viewportWidth, float viewportHeight) {
        float screen = vertical ? viewportHeight : viewportWidth;
        // The host's block axis either way: it runs the other way from the box
        if (!contentSized(host)) {
            float held = vertical ? host.height : host.width;
            return held > 0f ? held : screen;
        }
        TaffyDimension max = host.bridge.style.maxSize.height;
        return max.isLength() ? Math.min(screen, max.getValue()) : screen;
    }

    /** Whether {@code host} is as tall as what it holds: an auto height nothing around it stretches or grows. */
    private static boolean contentSized(Box host) {
        TaffyStyle style = host.bridge.style;
        Box outer = host.naturalHost;
        if (outer == null || !style.size.height.isAuto() || style.flexGrow > 0f
                || style.position == TaffyPosition.ABSOLUTE) return false;
        TaffyStyle around = outer.bridge.style;
        if (around.display == TaffyDisplay.GRID) return false;
        return around.display != TaffyDisplay.FLEX || around.flexDirection == FlexDirection.COLUMN
                || around.flexDirection == FlexDirection.COLUMN_REVERSE;
    }

    /** Gives a root's node back the style the box writes, after it was held at the size its stand-in was given. */
    private static void unpin(TaffyTree taffy, Box box) {
        if (!box.pinnedTurn) return;
        box.pinnedTurn = false;
        taffy.setStyle(box.taffyId, box.bridge.style);
    }

    /** A root layout's padding and border along its own width, or its height. */
    private static float edges(Layout own, boolean across) {
        FloatRect padding = own.padding(), border = own.border();
        return across ? padding.left + padding.right + border.left + border.right
                : padding.top + padding.bottom + border.top + border.bottom;
    }

    /** After a layout: each root again at the size its stand-in was given, and read. */
    void apply(TaffyTree taffy, Consumer<Box> read) {
        for (int i = 0; i < roots.size(); i++) {
            Box box = roots.get(i);
            Layout stood = taffy.getLayout(box.proxy);
            FloatSize given = stood.size();
            // A root is placed where its stand-in is, so one that only moved is read again too
            if (stood.location().x != box.givenX || stood.location().y != box.givenY) {
                box.givenX = stood.location().x;
                box.givenY = stood.location().y;
                box.read = false;
            }
            if (!box.pinnedTurn || given.width != box.givenWidth || given.height != box.givenHeight
                    || taffy.isDirty(box.taffyId)) {
                box.pinnedTurn = true;
                box.givenWidth = given.width;
                box.givenHeight = given.height;
                TaffyStyle pinned = box.bridge.style.copy();
                boolean turnedHost = holder(box).writing != null;
                float width = turnedHost ? given.height : given.width;
                float height = turnedHost ? given.width : given.height;
                float along = box.writing != null ? height : width;
                float stack = box.writing != null ? width : height;
                // Float sums in the host can lose a sliver, which would wrap the last thing off the line
                if (Math.abs(along - box.turnedAlong) < 0.01f) along = box.turnedAlong;
                pinned.size = TaffySize.of(TaffyDimension.length(along), TaffyDimension.length(stack));
                // A percentage here is of the host's width, which this root's own layout can't see
                FloatRect padding = physical(taffy.getLayout(box.proxy).padding(), holder(box).writing);
                pinned.padding = new TaffyRect<>(LengthPercentage.length(padding.left), LengthPercentage.length(padding.right),
                        LengthPercentage.length(padding.top), LengthPercentage.length(padding.bottom));
                if (box.writing != null) pinned.padding = logical(pinned.padding, box.writing);
                pinned.minSize = TaffySize.of(TaffyDimension.AUTO, TaffyDimension.AUTO);
                pinned.maxSize = TaffySize.of(TaffyDimension.AUTO, TaffyDimension.AUTO);
                pinned.margin = TaffyRect.all(LengthPercentageAuto.ZERO);
                pinned.boxSizing = BoxSizing.BORDER_BOX;
                pinned.aspectRatio = Float.NaN;
                taffy.setStyle(box.taffyId, pinned);
                taffy.computeLayout(box.taffyId,
                        TaffySize.of(AvailableSpace.definite(along), AvailableSpace.definite(stack)));
                box.read = false;
            }
            read.accept(box);
        }
    }

    private static int depth(Box box) {
        int depth = 0;
        for (Box up = box.naturalHost; up != null; up = up.naturalHost) depth++;
        return depth;
    }

    /** {@code wanted}, with each root's stand-in where the root was, of the boxes laid out here. */
    static NodeId[] withProxies(List<Box> under, NodeId[] wanted) {
        for (int i = 0; i < under.size(); i++) {
            Box child = under.get(i);
            if (child.proxy == null) continue;
            for (int j = 0; j < wanted.length; j++) {
                if (wanted[j].equals(child.taffyId)) wanted[j] = child.proxy;
            }
        }
        return wanted;
    }

    // ── Turning ───────────────────────────────────────────────────────────────

    /** Writes a physical style into the logical space of {@code mode}. */
    /** A grid or a column flex box lines vertical boxes up by the middles of their first and last lines. */
    private static void baselines(TaffyTree taffy, Box box, float across, TaffyStyle stand) {
        stand.blockBaseline = lineMiddle(taffy, box, false);
        stand.lastBlockBaseline = across - lineMiddle(taffy, box, true);
    }

    /**
     * Where the middle of {@code box}'s first line, or its last, comes down from its top while it is still unturned; NaN
     * with nothing in it. An empty element stands for a line by its own middle.
     */
    private static float lineMiddle(TaffyTree taffy, Box box, boolean last) {
        List<NodeId> children = taffy.getChildren(box.taffyId);
        for (int i = 0; i < children.size(); i++) {
            NodeId child = children.get(last ? children.size() - 1 - i : i);
            if (taffy.getStyle(child).position == TaffyPosition.ABSOLUTE) continue;
            Layout at = taffy.getLayout(child);
            float top = at.location().y, height = at.size().height;
            Box own = hosted(box, child);
            if (own == null) {
                float line = InlineLayout.lineThickness(box, child, at.size().width, last);
                if (Float.isNaN(line)) return top + height / 2f;
                return last ? top + height - line / 2f : top + line / 2f;
            }
            float inner = lineMiddle(taffy, own, last);
            return top + (Float.isNaN(inner) ? height / 2f : inner);
        }
        return Float.NaN;
    }

    private static Box hosted(Box box, NodeId node) {
        for (Box child : box.hosted) {
            if (node.equals(child.taffyId)) return child;
        }
        return null;
    }

    static void turn(TaffyStyle style, WritingMode mode) {
        style.size = swap(style.size);
        style.minSize = swap(style.minSize);
        style.maxSize = swap(style.maxSize);
        style.margin = logical(style.margin, mode);
        style.padding = logical(style.padding, mode);
        style.border = logical(style.border, mode);
        style.inset = logical(style.inset, mode);
        style.overflow = new TaffyPoint<>(style.overflow.y, style.overflow.x);
        if (!Float.isNaN(style.aspectRatio)) style.aspectRatio = 1f / style.aspectRatio;
    }

    private static <T> TaffySize<T> swap(TaffySize<T> size) {
        return TaffySize.of(size.height, size.width);
    }

    static boolean rightToLeft(WritingMode mode) {
        return mode == WritingMode.VERTICAL_RL || mode == WritingMode.SIDEWAYS_RL;
    }

    private static <T> TaffyRect<T> logical(TaffyRect<T> p, WritingMode mode) {
        T start = mode == WritingMode.SIDEWAYS_LR ? p.bottom : p.top;
        T end = mode == WritingMode.SIDEWAYS_LR ? p.top : p.bottom;
        return rightToLeft(mode) ? new TaffyRect<>(start, end, p.right, p.left)
                : new TaffyRect<>(start, end, p.left, p.right);
    }

    /** A style's edges in the logical space of {@code mode}, back on the screen. */
    private static <T> TaffyRect<T> physical(TaffyRect<T> l, WritingMode mode) {
        T left = rightToLeft(mode) ? l.bottom : l.top, right = rightToLeft(mode) ? l.top : l.bottom;
        T top = mode == WritingMode.SIDEWAYS_LR ? l.right : l.left;
        T bottom = mode == WritingMode.SIDEWAYS_LR ? l.left : l.right;
        return new TaffyRect<>(left, right, top, bottom);
    }

    /** A margin written for a box in {@code from}, for a node in the space of {@code to}. */
    static <T> TaffyRect<T> returned(TaffyRect<T> margin, @Nullable WritingMode from, @Nullable WritingMode to) {
        if (from != null) margin = physical(margin, from);
        return to == null ? margin : logical(margin, to);
    }

    /** A rectangle's edges as Taffy said them, back on the screen. */
    static FloatRect physical(FloatRect l, @Nullable WritingMode mode) {
        if (mode == null) return l;
        float left = rightToLeft(mode) ? l.bottom : l.top, right = rightToLeft(mode) ? l.top : l.bottom;
        float top = mode == WritingMode.SIDEWAYS_LR ? l.right : l.left;
        float bottom = mode == WritingMode.SIDEWAYS_LR ? l.left : l.right;
        return new FloatRect(left, right, top, bottom);
    }

    /** Where a box at {@code at}, {@code size} in {@code host}'s logical space is on the screen, in the host. */
    static FloatPoint place(Box host, FloatPoint at, FloatSize size) {
        WritingMode mode = host.writing;
        float x = rightToLeft(mode) ? host.width - at.y - size.height : at.y;
        float y = mode == WritingMode.SIDEWAYS_LR ? host.height - at.x - size.width : at.x;
        return new FloatPoint(x, y);
    }
}
