package com.crystalgui.ui.service;

import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import org.joml.Vector2f;
import com.crystalgui.core.data.Transform2D;

/**
 * Places a <b>hosted</b> node next to an anchor — the useful subset of CSS Anchor Positioning
 * ({@code position-anchor} + {@code position-area} + {@code position-try-fallbacks: flip-block}).
 *
 * <p>Extracted from {@code Tooltip} at the point a second consumer appeared, and deliberately
 * <em>before</em> the second copy existed rather than after: the identical thing happened with the
 * boundary-event chains, where {@code forEachLeft}/{@code forEachEntered} were written twice and the
 * two subtly disagreed. Everything below is the part that is easy to get wrong twice.</p>
 *
 * <h3>Anchor geometry comes from the BOX's world matrix, not its layout rect</h3>
 *
 * <p>{@code box.x()}/{@code y()} are pure layout and know nothing about scrolling — a scroll container
 * offsets its children inside {@code localToWorld} instead, and an ancestor {@code transform:} lives
 * there too. Reading the layout rect pins a popup to where its anchor <em>would</em> be if nothing had
 * ever scrolled or been transformed, which was a real tooltip bug.</p>
 *
 * <p>On this engine that is one call rather than two matrix applications: {@link Box#worldX()} is
 * already the transformed, scrolled origin, because layout composes every box's matrix top-down in the
 * one pass. The old version had to apply the anchor's {@code localToWorld} and then the root's
 * {@code worldToLocal} by hand, which is the same arithmetic spelled out.</p>
 *
 * <h3>Flip on the main axis, clamp on the cross axis</h3>
 *
 * <p>{@link Side} picks the main axis. If the popup does not fit on the preferred side <em>and</em>
 * there is genuinely more room opposite, it flips; otherwise it stays put, because flipping into an
 * even smaller gap just moves the overflow to the other edge. The cross axis is only ever clamped — a
 * popup that jumped sides as the pointer crossed a midpoint would be far more distracting than one
 * that slides. That is also what {@code position-try-fallbacks: flip-block} does in practice.</p>
 *
 * <p><b>It LEFT-ALIGNS on the cross axis by default; it does not centre.</b> Correct for what it was
 * written for — a dropdown hangs from its button's left edge — and wrong for anything that is a label
 * for the thing it points at. {@link CrossAlign#CENTER} is the opt-in, and it is an argument rather
 * than a new default because every menu in the engine depends on the alignment staying as it is.</p>
 */
public final class AnchoredPlacement {

    private AnchoredPlacement() {
    }

    /**
     * Which side of the anchor the popup prefers.
     *
     * <p>Names are physical, not logical — this engine has no writing-mode concept, so
     * {@code block}/{@code inline} would be borrowed vocabulary with nothing behind it.</p>
     */
    public enum Side {
        BOTTOM, TOP, RIGHT, LEFT;

        /** Whether the popup is placed above or below rather than beside. */
        public boolean isVertical() {
            return this == BOTTOM || this == TOP;
        }

        Side opposite() {
            return switch (this) {
                case BOTTOM -> TOP;
                case TOP -> BOTTOM;
                case RIGHT -> LEFT;
                case LEFT -> RIGHT;
            };
        }
    }

    /**
     * An anchor's box in the document's coordinate space — what a hosted node's {@code left}/{@code top}
     * resolve against, since hosting moves its box under the top layer.
     */
    public record Rect(float x, float y, float width, float height) {
    }

    /**
     * What a placement did: the side the popup ended up on, flipped or not, and its anchor in the popup's own
     * coordinates, which is where something of the popup's points back at it.
     */
    public record Placed(Side side, Rect anchorInPopup) {
    }

    /**
     * Places {@code popup} beside {@code anchor} and writes {@code left}/{@code top}.
     *
     * <p>No-op when either node is detached, when they belong to different documents, or before either
     * has been laid out — a stale anchor is the normal state of a popup that has been hidden, not an
     * error.</p>
     */
    @Nullable
    public static Placed place(UIElement popup, @Nullable UIElement anchor, Side preferred, float gap) {
        return place(popup, anchor, preferred, gap, CrossAlign.START);
    }

    /** As {@link #place(UIElement, UIElement, Side, float)}, choosing how the cross axis lines up. */
    @Nullable
    public static Placed place(UIElement popup, @Nullable UIElement anchor, Side preferred, float gap,
                             CrossAlign cross) {
        UIDocument document = popup.document();
        if (anchor == null || document == null || anchor.document() != document) return null;
        Rect rect = anchorRectInRoot(anchor, document);
        return rect == null ? null : placeInRect(popup, rect, preferred, gap, cross);
    }

    /**
     * How the popup lines up on the axis it is NOT placed along.
     *
     * <p>{@link #START} hangs it from the anchor's leading edge, which is what a dropdown wants. {@link
     * #CENTER} centres it, which is what a LABEL wants: a tooltip beside a 20px rail button is taller
     * than the button, so a leading edge shared with it puts the words visibly low. {@link #END} shares the
     * far edge, for a panel that opens back from the side it belongs to.</p>
     */
    public enum CrossAlign { START, CENTER, END }

    /**
     * Places {@code popup} at a <b>point</b> in document space — a zero-sized anchor.
     *
     * <p>How a context menu is positioned, and the same primitive rather than a second one: the web
     * anchors a right-click menu to the pointer with exactly this degenerate rect.</p>
     */
    public static void placeAtPoint(UIElement popup, float rootX, float rootY, Side preferred, float gap) {
        placeInRect(popup, new Rect(rootX, rootY, 0f, 0f), preferred, gap);
    }

    /** As {@link #placeAtPoint}, fitting the popup to the room it opens into. @see #placeInRect(UIElement, Rect, Side, float, CrossAlign, boolean) */
    public static void placeAtPoint(UIElement popup, float rootX, float rootY, Side preferred, float gap, boolean fit) {
        placeInRect(popup, new Rect(rootX, rootY, 0f, 0f), preferred, gap, CrossAlign.START, fit);
    }

    /** Places {@code popup} against an explicit rect. The other two entry points funnel into this. */
    @Nullable
    public static Placed placeInRect(UIElement popup, Rect anchor, Side preferred, float gap) {
        return placeInRect(popup, anchor, preferred, gap, CrossAlign.START);
    }

    /** As {@link #placeInRect(UIElement, Rect, Side, float)}, choosing how the cross axis lines up. */
    @Nullable
    public static Placed placeInRect(UIElement popup, Rect anchor, Side preferred, float gap,
                                     CrossAlign cross) {
        return placeInRect(popup, anchor, preferred, gap, cross, false);
    }

    /**
     * As above; with {@code fit}, the popup never covers its anchor. It opens on the side with room, or the roomier one,
     * and its {@code max-height} ({@code max-width} beside) is written as that room, so content that scrolls fits it,
     * as a browser's {@code position-try} with {@code max-height: anchor-size()} or Floating UI's {@code size}.
     *
     * <pre>{@code
     * AnchoredPlacement.placeInRect(list, rect, Side.BOTTOM, 1f, CrossAlign.START, true);   // a suggestion list
     * }</pre>
     *
     * <ul>
     *   <li>Only for a popup whose content can shrink and scroll: one that cannot is cut off instead of moved.</li>
     *   <li>The written maximum outranks the sheet's on the popup itself: put a sheet's cap on its content.</li>
     * </ul>
     */
    @Nullable
    public static Placed placeInRect(UIElement popup, Rect anchor, Side preferred, float gap,
                                     CrossAlign cross, boolean fit) {
        UIDocument document = popup.document();
        if (document == null) return null;
        Box self = popup.box();
        Box root = document.box();
        if (self == null || root == null) return null;

        // THE ANCHOR AND THE ANSWER ARE IN THE DOCUMENT'S PIXELS; the popup's size, left, top and max are in its own, which
        // differ under a CSS zoom of its own (Popover.ignoresPageZoom)
        float scale = self.zoom() / root.zoom();
        float selfW = self.width() * scale, selfH = self.height() * scale;

        // WITHIN THE POPUP BOUNDS, the document's own box unless its host shows popups past it
        Rect bounds = document.popupBounds();
        float x0 = 0f, y0 = 0f, availableW = root.width(), availableH = root.height();
        if (bounds != null) {
            x0 = bounds.x();
            y0 = bounds.y();
            availableW = bounds.width();
            availableH = bounds.height();
        }
        Rect within = x0 == 0f && y0 == 0f ? anchor
                : new Rect(anchor.x() - x0, anchor.y() - y0, anchor.width(), anchor.height());

        Vector2f resolved;
        float room = -1f;
        if (fit) {
            float[] fitted = resolveFitting(within, selfW, selfH, availableW, availableH, preferred, gap, cross);
            resolved = new Vector2f(fitted[0], fitted[1]);
            room = fitted[2];
        } else {
            resolved = resolve(within, selfW, selfH, availableW, availableH, preferred, gap, cross);
        }

        if (bounds != null) {
            // AN AUTO WIDTH SHRINKS TO WHAT IS LEFT OF THE DOCUMENT past `left`, which past its edge is nothing: this
            // gives that room back, and moves nothing, `right` being auto
            final float give = -availableW / scale;
            StyleGroup.inlinePipeline(popup.getStyle().getLayoutGroup(), l -> l.marginRight(give));
        }
        // On whole screen pixels, as Floating UI's roundByDPR: layout is unrounded, and a clip edge between pixels
        // lets what it clips show through whatever is painted over that edge
        float zoom = root.zoom();
        // The side as resolve chose it: which of the anchor's edges the popup lies past
        Side side = preferred.isVertical()
                ? (resolved.y() + selfH / 2f >= within.y() + within.height() / 2f ? Side.BOTTOM : Side.TOP)
                : (resolved.x() + selfW / 2f >= within.x() + within.width() / 2f ? Side.RIGHT : Side.LEFT);
        // THE EDGE HELD TO THE ANCHOR IS THE ONE ROUNDED: a size easing through fractions would else move it to
        // and fro by the rounding of the other, and what hangs from it with it
        boolean fromRight = preferred.isVertical() ? cross == CrossAlign.END : side == Side.LEFT;
        boolean fromBottom = preferred.isVertical() ? side == Side.TOP : cross == CrossAlign.END;
        float wide = fromRight ? selfW : 0f, tall = fromBottom ? selfH : 0f;
        final float left = (Math.round((resolved.x() + x0 + wide) * zoom) / zoom - wide) / scale;
        final float top = (Math.round((resolved.y() + y0 + tall) * zoom) / zoom - tall) / scale;
        if (room >= 0f) {
            final float max = room / scale;
            if (preferred.isVertical()) StyleGroup.inlinePipeline(popup.getStyle().getLayoutGroup(), l -> l.maxHeight(max));
            else StyleGroup.inlinePipeline(popup.getStyle().getLayoutGroup(), l -> l.maxWidth(max));
        }
        // INLINE, not IMPORTANT. This is the ONE writer of a hosted popup's left/top -- anything else
        // writing them fights placement every frame -- so it needs only to outrank the sheet, which
        // INLINE does. The engine may not write at IMPORTANT at all: it sits above every author origin
        // including `!important`, and it is what made the old cascade the engine's only mutable box
        // model. replaceOrPutCandidate no-ops on an unchanged value, so a stationary popup stops
        // re-dirtying the tree after the first frame rather than forever.
        StyleGroup.inlinePipeline(popup.getStyle().getLayoutGroup(), l -> l.left(left).top(top));
        return new Placed(side, new Rect((within.x() - resolved.x()) / scale, (within.y() - resolved.y()) / scale,
                within.width() / scale, within.height() / scale));
    }

    /**
     * The pure geometry, with no node and no style involvement — which is what makes flipping and
     * clamping testable headlessly rather than only through a rendered popup.
     */
    public static Vector2f resolve(Rect anchor, float selfW, float selfH,
                                   float availableW, float availableH, Side preferred, float gap) {
        return resolve(anchor, selfW, selfH, availableW, availableH, preferred, gap, CrossAlign.START);
    }

    /** As above, choosing how the cross axis lines up. @see CrossAlign */
    public static Vector2f resolve(Rect anchor, float selfW, float selfH,
                                   float availableW, float availableH, Side preferred, float gap,
                                   CrossAlign cross) {
        float x;
        float y;
        if (preferred.isVertical()) {
            // Room on each PHYSICAL side, then mapped onto preferred/opposite -- not assumed.
            // Hardcoding "preferred room is the room below" is correct for BOTTOM and silently
            // backwards for TOP, which makes a TOP-preferring popup refuse to flip and then clamp to
            // the top edge instead.
            float roomBelow = availableH - (anchor.y() + anchor.height());
            float roomAbove = anchor.y();
            boolean preferBottom = preferred == Side.BOTTOM;
            Side side = chooseSide(preferred, selfH + gap,
                    preferBottom ? roomBelow : roomAbove,
                    preferBottom ? roomAbove : roomBelow);
            y = side == Side.BOTTOM
                    ? anchor.y() + anchor.height() + gap
                    : anchor.y() - selfH - gap;
            x = cross == CrossAlign.CENTER ? anchor.x() + (anchor.width() - selfW) / 2f
                    : cross == CrossAlign.END ? anchor.x() + anchor.width() - selfW : anchor.x();
        } else {
            float roomRight = availableW - (anchor.x() + anchor.width());
            float roomLeft = anchor.x();
            boolean preferRight = preferred == Side.RIGHT;
            Side side = chooseSide(preferred, selfW + gap,
                    preferRight ? roomRight : roomLeft,
                    preferRight ? roomLeft : roomRight);
            x = side == Side.RIGHT
                    ? anchor.x() + anchor.width() + gap
                    : anchor.x() - selfW - gap;
            y = cross == CrossAlign.CENTER ? anchor.y() + (anchor.height() - selfH) / 2f
                    : cross == CrossAlign.END ? anchor.y() + anchor.height() - selfH : anchor.y();
        }

        // Clamp both axes into the containing block. The main axis is clamped too, AFTER flipping: if
        // neither side fits the popup must still be on screen, and the far edge is the lesser evil.
        if (x + selfW > availableW) x = availableW - selfW;
        if (y + selfH > availableH) y = availableH - selfH;
        if (x < 0f) x = 0f;
        if (y < 0f) y = 0f;
        return new Vector2f(x, y);
    }

    /**
     * {@link #resolve} for a popup that fits the room it opens into: {@code {x, y, room}}, where {@code room} is its most on
     * the main axis. On the main axis it starts off the anchor's edge and never overlaps it; the cross axis is clamped as
     * {@link #resolve}'s.
     */
    public static float[] resolveFitting(Rect anchor, float selfW, float selfH, float availableW, float availableH,
                                         Side preferred, float gap, CrossAlign cross) {
        Vector2f plain = resolve(anchor, selfW, selfH, availableW, availableH, preferred, gap, cross);
        if (preferred.isVertical()) {
            float below = availableH - (anchor.y() + anchor.height()) - gap;
            float above = anchor.y() - gap;
            boolean preferBottom = preferred == Side.BOTTOM;
            Side side = chooseSide(preferred, selfH, preferBottom ? below : above, preferBottom ? above : below);
            float room = Math.max(0f, side == Side.BOTTOM ? below : above);
            float height = Math.min(selfH, room);
            float y = side == Side.BOTTOM ? anchor.y() + anchor.height() + gap : anchor.y() - height - gap;
            return new float[] {plain.x(), y, room};
        }
        float right = availableW - (anchor.x() + anchor.width()) - gap;
        float left = anchor.x() - gap;
        boolean preferRight = preferred == Side.RIGHT;
        Side side = chooseSide(preferred, selfW, preferRight ? right : left, preferRight ? left : right);
        float room = Math.max(0f, side == Side.RIGHT ? right : left);
        float width = Math.min(selfW, room);
        float x = side == Side.RIGHT ? anchor.x() + anchor.width() + gap : anchor.x() - width - gap;
        return new float[] {x, plain.y(), room};
    }

    /**
     * Flips only when it actually helps: the popup must not fit on the preferred side <em>and</em> the
     * opposite side must have more room. Without the second half a popup taller than the whole viewport
     * would flip on every frame and never settle anywhere.
     */
    private static Side chooseSide(Side preferred, float needed, float roomPreferred, float roomOpposite) {
        boolean fits = needed <= roomPreferred;
        return (!fits && roomOpposite > roomPreferred) ? preferred.opposite() : preferred;
    }

    /**
     * An anchor's box in document space, or null before either has been laid out.
     *
     * <p>See the class javadoc for why this reads the world matrix rather than the layout rect.</p>
     */
    @Nullable
    public static Rect anchorRectInRoot(UIElement anchor, UIDocument document) {
        return anchorRectIn(anchor, document.box());
    }

    /**
     * An anchor's box in {@code container}'s space — the containing block a popup's {@code left}/{@code top}
     * resolve against, which for an owned dialog is its frame rather than the document.
     *
     * <pre>{@code
     * Rect rect = AnchoredPlacement.anchorRectIn(row, dialog.box().host());
     * }</pre>
     */
    @Nullable
    public static Rect anchorRectIn(UIElement anchor, @Nullable Box root) {
        Box box = anchor.box();
        if (box == null || root == null) return null;
        // THROUGH THE ROOT'S INVERSE, not by subtracting its origin.
        //
        // `worldX()` is in SURFACE pixels with the root transform baked in -- uiScale included --
        // while `left`/`top` are LOGICAL and are scaled again on the way back out. Subtracting the
        // root's own origin cancels its translation and leaves its SCALE, so every popup was placed
        // at uiScale times its anchor's distance down the page: a popover anchored halfway down
        // landed off the bottom of the screen. The old engine records the same trap from the other
        // side -- position a popup from the layout chain, never from `localToWorld` -- and the
        // resolution here is neither: convert THROUGH the containing block's inverse, which undoes
        // the scale and every ancestor transform and scroll in one step, and is the only reading that
        // stays right at any uiScale.
        Vector2f inRoot = Transform2D.apply(root.worldToLocal(), box.worldX(), box.worldY());
        float scale = box.zoom() / root.zoom();
        return new Rect(inRoot.x(), inRoot.y(), box.width() * scale, box.height() * scale);
    }

    /** Converts a pointer position (surface px, as input reports it) into document space. */
    public static Vector2f pointerToRoot(UIDocument document, float pointerX, float pointerY) {
        Box root = document.box();
        if (root == null) return new Vector2f(pointerX, pointerY);
        return Transform2D.apply(root.worldToLocal(), pointerX, pointerY);
    }
}
