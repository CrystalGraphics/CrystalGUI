package com.crystalgui.ui.service;

import org.junit.Test;

import static com.crystalgui.ui.service.AnchoredPlacement.Side;
import static org.junit.Assert.*;

/**
 * The placement geometry extracted out of {@code Tooltip} when {@code Popover} became its second consumer.
 *
 * <p>Pure maths, deliberately — no elements, no styles, no window. That is the whole point of extracting
 * it: flipping and clamping used to be observable only by looking at a rendered tooltip, and the bug that
 * prompted the extraction (reading the layout box instead of the transform chain) was found on screen.</p>
 */
public class AnchoredPlacementTest {

    private static final float W = 200f, H = 100f; // available space

    private static AnchoredPlacement.Rect anchor(float x, float y, float w, float h) {
        return new AnchoredPlacement.Rect(x, y, w, h);
    }

    // ── The preferred side ──────────────────────────────────────────────────

    @Test
    public void bottomPlacesBelowTheAnchorAndLeftAligned() {
        var at = AnchoredPlacement.resolve(anchor(20f, 30f, 50f, 10f), 40f, 20f, W, H, Side.BOTTOM, 0f);

        assertEquals("left edges line up", 20f, at.x(), 0.01f);
        assertEquals("directly under the anchor's bottom", 40f, at.y(), 0.01f);
    }

    @Test
    public void theOffsetOpensAGap() {
        var at = AnchoredPlacement.resolve(anchor(20f, 30f, 50f, 10f), 40f, 20f, W, H, Side.BOTTOM, 4f);
        assertEquals(44f, at.y(), 0.01f);
    }

    @Test
    public void rightPlacesBesideTheAnchorAndTopAligned() {
        var at = AnchoredPlacement.resolve(anchor(20f, 30f, 50f, 10f), 40f, 20f, W, H, Side.RIGHT, 0f);

        assertEquals("just past the anchor's right edge", 70f, at.x(), 0.01f);
        assertEquals("top edges line up", 30f, at.y(), 0.01f);
    }

    // ── Flipping ────────────────────────────────────────────────────────────

    @Test
    public void flipsAboveWhenThereIsNoRoomBelow() {
        // Anchor near the bottom: 100 - (80 + 10) = 10px below, but the popup needs 30.
        var at = AnchoredPlacement.resolve(anchor(20f, 80f, 50f, 10f), 40f, 30f, W, H, Side.BOTTOM, 0f);

        assertEquals("flipped to sit above the anchor", 50f, at.y(), 0.01f);
    }

    @Test
    public void flipsLeftWhenThereIsNoRoomRight() {
        var at = AnchoredPlacement.resolve(anchor(170f, 20f, 20f, 10f), 60f, 20f, W, H, Side.RIGHT, 0f);

        assertEquals("flipped to the anchor's left", 110f, at.x(), 0.01f);
    }

    /**
     * The half of the rule that is easy to omit: flipping is only worth it when the opposite side is
     * <em>roomier</em>. A popup taller than the whole viewport fits nowhere, and a naive "does it fit?"
     * check would flip it every frame, moving the overflow from one edge to the other forever.
     */
    @Test
    public void doesNotFlipWhenTheOppositeSideIsNoBetter() {
        // 10px above, 60px below. Popup needs 80 — fits neither, but below is clearly the lesser evil.
        var at = AnchoredPlacement.resolve(anchor(20f, 10f, 30f, 30f), 40f, 80f, W, H, Side.BOTTOM, 0f);

        assertEquals("stayed below, then clamped", 20f, at.y(), 0.01f);
    }

    @Test
    public void topFlipsDownwardsWhenCramped() {
        var at = AnchoredPlacement.resolve(anchor(20f, 5f, 30f, 10f), 40f, 30f, W, H, Side.TOP, 0f);

        assertEquals("flipped below", 15f, at.y(), 0.01f);
    }

    // ── Clamping ────────────────────────────────────────────────────────────

    /** The cross axis is only ever clamped, never flipped — a popup that jumped sides as the pointer
     * crossed a midpoint would be far more distracting than one that slides. */
    @Test
    public void theCrossAxisSlidesRatherThanFlipping() {
        var at = AnchoredPlacement.resolve(anchor(180f, 20f, 10f, 10f), 60f, 20f, W, H, Side.BOTTOM, 0f);

        assertEquals("slid left to fit, still below the anchor", 140f, at.x(), 0.01f);
        assertEquals(30f, at.y(), 0.01f);
    }

    @Test
    public void nothingIsEverPlacedOffTheTopOrLeft() {
        var at = AnchoredPlacement.resolve(anchor(-50f, -50f, 10f, 10f), 40f, 20f, W, H, Side.TOP, 0f);

        assertTrue("x must not be negative, was " + at.x(), at.x() >= 0f);
        assertTrue("y must not be negative, was " + at.y(), at.y() >= 0f);
    }

    /** With nowhere to fit at all, the popup is still on screen. The far edge is the lesser evil, and it
     * beats the alternative of drawing something the user cannot reach. */
    @Test
    public void anOversizedPopupIsPinnedRatherThanLost() {
        var at = AnchoredPlacement.resolve(anchor(100f, 50f, 10f, 10f), 500f, 500f, W, H, Side.BOTTOM, 0f);

        assertEquals(0f, at.x(), 0.01f);
        assertEquals(0f, at.y(), 0.01f);
    }

    // ── Point anchoring ─────────────────────────────────────────────────────

    /** A context menu is the same primitive with a zero-sized anchor, not a second one. */
    @Test
    public void aZeroSizedAnchorPlacesAtThePoint() {
        var at = AnchoredPlacement.resolve(anchor(70f, 40f, 0f, 0f), 30f, 20f, W, H, Side.BOTTOM, 0f);

        assertEquals(70f, at.x(), 0.01f);
        assertEquals(40f, at.y(), 0.01f);
    }

    // ── Cross-axis alignment ────────────────────────────────────────────────

    /**
     * <b>CENTER centres on the axis the popup is NOT placed along.</b>
     *
     * <p>What a tooltip beside a rail button needs: the tip is taller than the 20px button, so the
     * default shared top edge puts the words below the icon they name.</p>
     */
    @Test
    public void centringASideAnchoredPopupSplitsTheDifference() {
        var at = AnchoredPlacement.resolve(anchor(10f, 40f, 20f, 20f), 60f, 24f, W, H,
                Side.RIGHT, 4f, AnchoredPlacement.CrossAlign.CENTER);

        assertEquals("beside it, past the gap", 34f, at.x(), 0.01f);
        assertEquals("and centred on it: 40 + (20 - 24) / 2", 38f, at.y(), 0.01f);
    }

    /** And START is untouched, which every menu in the engine depends on. */
    @Test
    public void theDefaultStillHangsFromTheLeadingEdge() {
        var at = AnchoredPlacement.resolve(anchor(10f, 40f, 20f, 20f), 60f, 24f, W, H, Side.RIGHT, 4f);

        assertEquals(34f, at.x(), 0.01f);
        assertEquals("the anchor's own top", 40f, at.y(), 0.01f);
    }

    // ── Fitting the room: a list never covers its field ─────────────────────

    private static float[] fit(AnchoredPlacement.Rect a, float selfH) {
        return AnchoredPlacement.resolveFitting(a, 40f, selfH, W, H, Side.BOTTOM, 1f, AnchoredPlacement.CrossAlign.START);
    }

    @Test
    public void aListThatFitsOpensBelowUntouched() {
        float[] at = fit(anchor(20f, 30f, 50f, 10f), 20f);
        assertEquals("a pixel under the field", 41f, at[1], 0.01f);
        assertEquals("its room below", 59f, at[2], 0.01f);
    }

    /** The bug: taller than both sides, it flipped up and was clamped to the top, over its own field. */
    @Test
    public void aListTallerThanBothSidesShrinksIntoTheRoomierOneAndNeverCoversTheField() {
        float[] up = fit(anchor(20f, 60f, 50f, 10f), 300f);
        assertEquals("the room above, less the gap", 59f, up[2], 0.01f);
        assertEquals("from the top, ending a pixel above the field", 0f, up[1], 0.01f);
        assertTrue("never over the field", up[1] + Math.min(300f, up[2]) <= 60f - 1f + 0.01f);

        float[] down = fit(anchor(20f, 20f, 50f, 10f), 300f);
        assertEquals("below is roomier: it stays there", 31f, down[1], 0.01f);
        assertEquals(69f, down[2], 0.01f);
    }

    @Test
    public void onceShrunkItStaysOnItsSide() {
        AnchoredPlacement.Rect field = anchor(20f, 60f, 50f, 10f);
        float[] first = fit(field, 300f);
        float[] settled = fit(field, first[2]);
        assertEquals("laid out at its new max-height, it does not flip back", first[1], settled[1], 0.01f);
    }
}
