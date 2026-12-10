package com.crystalgui.core.cursor;

import java.util.EnumMap;
import java.util.Map;

import java.util.function.Supplier;

import javax.annotation.Nullable;

/**
 * Procedurally drawn cursor bitmaps, 32×32 ARGB.
 *
 * <p><b>It also owns the keyword table</b>: {@link #artFor} answers which picture a {@link Cursor} wants,
 * and that is the single copy. A platform adapter never enumerates keywords — it asks, caches the native
 * object it builds against the returned {@link CursorArt}, and therefore needs no edit when a cursor is
 * added. See {@link CursorArt} for what the copies-per-adapter arrangement cost.</p>
 *
 * <p>Adding a cursor is two edits and both are here: a {@link Cursor} constant, and a row in
 * {@link #artFor} pointing at either an existing {@link CursorArt} or a new one with its drawing.</p>
 *
 *
 * <p>Generated rather than shipped as PNGs. The shapes are a handful of arrows built from straight
 * runs and triangles — a few dozen lines of drawing code against binary assets that would need
 * authoring, packing, loading, and a hotspot table maintained alongside them. Doing it in code also
 * keeps the hotspot next to the geometry that defines it, which is the thing most likely to drift.</p>
 *
 * <p>Every shape is drawn as a <b>white body with a black outline</b>, for the same reason every OS
 * cursor is: a single-colour cursor disappears against a UI of that colour. The outline is generated
 * from the body rather than drawn separately, so the two can never disagree.</p>
 *
 * <p><b>Origin is top-left here.</b> LWJGL2 wants cursor images bottom-up with the hotspot measured
 * from the bottom, and that conversion happens once, in CrystalGraphics' {@code Lwjgl2CursorService} — not in these
 * functions, which would otherwise all have to be read upside-down.</p>
 */
public final class CursorBitmaps {

    public static final int SIZE = 32;
    /** Centre pixel — the hotspot for every symmetric shape here. */
    public static final int HOTSPOT = SIZE / 2;

    /**
     * The fingertip of {@link #pointingHand()}, which is <b>not</b> the centre.
     *
     * <p>Every other bitmap here is a symmetric arrow whose hotspot genuinely is its middle. A hand is not:
     * it points, and the click has to land where the finger does. Kept near the top so the two numbers that
     * must agree — where the finger is drawn and where the platform anchors the image — sit together.</p>
     */
    public static final int HAND_HOTSPOT_X = 10;
    public static final int HAND_HOTSPOT_Y = 4;

    private static final int TRANSPARENT = 0x00000000;
    private static final int BODY = 0xFFFFFFFF;
    private static final int OUTLINE = 0xFF000000;

    /** Where the arrow's tip is, the hotspot of every shape drawn beside one. */
    private static final int TIP_X = 5, TIP_Y = 4;
    /** The magnifier's centre. */
    private static final int GLASS = 13;

    private CursorBitmaps() {
    }

    // ── The keyword table ───────────────────────────────────────────────────
    //
    // THE SINGLE COPY. Every platform adapter reads it through artFor, so a cursor added to Cursor and
    // given a row here reaches every Minecraft host and the harness with none of them touched. Each art
    // is one shared instance, which is what lets an adapter cache one native object per PICTURE.

    private static final CursorArt HORIZONTAL_ARROW = CursorArt.centred("horizontal-arrow", CursorBitmaps::horizontalDoubleArrow);
    private static final CursorArt VERTICAL_ARROW   = CursorArt.centred("vertical-arrow",   CursorBitmaps::verticalDoubleArrow);
    private static final CursorArt DIAGONAL_NWSE    = CursorArt.centred("diagonal-nwse",    CursorBitmaps::diagonalNwseArrow);
    private static final CursorArt DIAGONAL_NESW    = CursorArt.centred("diagonal-nesw",    CursorBitmaps::diagonalNeswArrow);
    private static final CursorArt FOUR_WAY         = CursorArt.centred("four-way",         CursorBitmaps::fourWayArrow);
    private static final CursorArt TEXT_BEAM        = CursorArt.centred("text-beam",        CursorBitmaps::textBeam);
    private static final CursorArt SLIDE_ARROW      = CursorArt.centred("slide-arrow",      CursorBitmaps::slideArrow);
    private static final CursorArt OPEN_HAND        = CursorArt.centred("open-hand",        CursorBitmaps::openHand);
    private static final CursorArt CLOSED_HAND      = CursorArt.centred("closed-hand",      CursorBitmaps::closedHand);
    private static final CursorArt SKEW             = CursorArt.centred("skew",             CursorBitmaps::skew);
    private static final CursorArt PIVOT            = CursorArt.centred("pivot",            CursorBitmaps::pivot);

    /** The one asymmetric picture: a hand points, so the click lands on the fingertip. */
    private static final CursorArt POINTING_HAND = new CursorArt(
            "pointing-hand", CursorBitmaps::pointingHand, HAND_HOTSPOT_X, HAND_HOTSPOT_Y);

    /** A platform's own crosshair wins by name; LWJGL 2 has none, and draws this. */
    private static final CursorArt CROSSHAIR = CursorArt.centred("crosshair", CursorBitmaps::crosshair);

    /** Nothing at all, which is how {@code none} hides the pointer on every toolkit. */
    private static final CursorArt HIDDEN = new CursorArt("none", () -> new int[SIZE * SIZE], 0, 0);

    private static final CursorArt CELL          = CursorArt.centred("cell",          CursorBitmaps::cell);
    private static final CursorArt VERTICAL_BEAM = CursorArt.centred("vertical-text", CursorBitmaps::verticalTextBeam);
    private static final CursorArt WAIT          = CursorArt.centred("wait",          CursorBitmaps::hourglass);
    private static final CursorArt NOT_ALLOWED   = CursorArt.centred("not-allowed",   CursorBitmaps::notAllowed);

    private static final CursorArt CONTEXT_MENU  = onArrow("context-menu", CursorBitmaps::contextMenu);
    private static final CursorArt HELP          = onArrow("help",         CursorBitmaps::help);
    private static final CursorArt PROGRESS      = onArrow("progress",     CursorBitmaps::progress);
    private static final CursorArt ALIAS         = onArrow("alias",        CursorBitmaps::alias);
    private static final CursorArt COPY          = onArrow("copy",         CursorBitmaps::copy);
    private static final CursorArt NO_DROP       = onArrow("no-drop",      CursorBitmaps::noDrop);

    /** The glass is the hotspot, as it is what gets looked through. */
    private static final CursorArt ZOOM_IN  = new CursorArt("zoom-in",  CursorBitmaps::zoomIn, GLASS, GLASS);
    private static final CursorArt ZOOM_OUT = new CursorArt("zoom-out", CursorBitmaps::zoomOut, GLASS, GLASS);

    // Threads: filled once by the static initialiser, read-only after.
    private static final Map<Cursor, CursorArt> ART = new EnumMap<>(Cursor.class);

    static {
        art(HORIZONTAL_ARROW, Cursor.EW_RESIZE, Cursor.COL_RESIZE, Cursor.E_RESIZE, Cursor.W_RESIZE);
        art(VERTICAL_ARROW,   Cursor.NS_RESIZE, Cursor.ROW_RESIZE, Cursor.N_RESIZE, Cursor.S_RESIZE);
        art(DIAGONAL_NWSE,    Cursor.NWSE_RESIZE, Cursor.NW_RESIZE, Cursor.SE_RESIZE);
        art(DIAGONAL_NESW,    Cursor.NESW_RESIZE, Cursor.NE_RESIZE, Cursor.SW_RESIZE);
        art(FOUR_WAY,         Cursor.MOVE, Cursor.ALL_SCROLL);
        art(TEXT_BEAM,        Cursor.TEXT);
        art(CROSSHAIR,        Cursor.CROSSHAIR);
        // `pointer` is the most common cursor in any UI -- every button, link and menu row asks for it --
        // so it is the one keyword worth artwork beyond the resize set.
        art(POINTING_HAND,    Cursor.POINTER);
        // A HAND OPEN AND A HAND CLOSED, which is what these two keywords mean and what every application
        // that uses them draws. They borrowed from their neighbours before -- `grab` took the pointing
        // hand, which says "click this", and `grabbing` took the four-way move arrow, which says "this
        // travels in four directions" and is the largest picture here: it covered anything drawn near the
        // pointer, which is how it was found. @see com.crystalgui.ui.service.RotationCursor
        art(OPEN_HAND,        Cursor.GRAB);
        art(CLOSED_HAND,      Cursor.GRABBING);
        // Bare opposed triangles, NOT the horizontal arrow above. A node editor puts a scrubbable number
        // inside a resizable panel, so "this value slides" and "this edge moves" appear pixels apart and
        // have to be distinguishable.
        art(SLIDE_ARROW,      Cursor.SLIDE_ARROW);
        // The transform box's. Its rotate band has no cursor of its own: RotationCursor draws an arrow
        // that turns with the gesture, beside a grab hand.
        art(SKEW,             Cursor.SKEW);
        art(PIVOT,            Cursor.PIVOT);
        art(HIDDEN,           Cursor.NONE);
        art(CELL,             Cursor.CELL);
        art(VERTICAL_BEAM,    Cursor.VERTICAL_TEXT);
        art(WAIT,             Cursor.WAIT);
        art(PROGRESS,         Cursor.PROGRESS);
        art(NOT_ALLOWED,      Cursor.NOT_ALLOWED);
        art(NO_DROP,          Cursor.NO_DROP);
        art(CONTEXT_MENU,     Cursor.CONTEXT_MENU);
        art(HELP,             Cursor.HELP);
        art(ALIAS,            Cursor.ALIAS);
        art(COPY,             Cursor.COPY);
        art(ZOOM_IN,          Cursor.ZOOM_IN);
        art(ZOOM_OUT,         Cursor.ZOOM_OUT);
    }

    private static void art(CursorArt art, Cursor... keywords) {
        for (Cursor keyword : keywords) ART.put(keyword, art);
    }

    /**
     * Which picture a keyword wants, or {@code null} when nothing here draws it.
     *
     * <p>{@code null} is the answer for {@code default} (and {@code auto}, which never arrives): the system
     * arrow.</p>
     */
    public static @Nullable CursorArt artFor(Cursor cursor) {
        return ART.get(cursor);
    }

    /** ↔ — a horizontal double-headed arrow. {@code ew-resize}, and SplitView's divider. */
    public static int[] horizontalDoubleArrow() {
        boolean[] body = new boolean[SIZE * SIZE];
        shaft(body, true);
        arrowHead(body, 4, HOTSPOT, +1, true);
        arrowHead(body, SIZE - 5, HOTSPOT, -1, true);
        return outline(body);
    }

    /** ↕ — {@code ns-resize}. */
    public static int[] verticalDoubleArrow() {
        boolean[] body = new boolean[SIZE * SIZE];
        shaft(body, false);
        arrowHead(body, HOTSPOT, 4, +1, false);
        arrowHead(body, HOTSPOT, SIZE - 5, -1, false);
        return outline(body);
    }

    /** ↖↘ — {@code nwse-resize}. */
    public static int[] diagonalNwseArrow() {
        return diagonal(true);
    }

    /** ↗↙ — {@code nesw-resize}. */
    public static int[] diagonalNeswArrow() {
        return diagonal(false);
    }

    /** ✛ — a four-way arrow. {@code move}, for a dialog's title bar. */
    public static int[] fourWayArrow() {
        boolean[] body = new boolean[SIZE * SIZE];
        shaft(body, true);
        shaft(body, false);
        arrowHead(body, 4, HOTSPOT, +1, true);
        arrowHead(body, SIZE - 5, HOTSPOT, -1, true);
        arrowHead(body, HOTSPOT, 4, +1, false);
        arrowHead(body, HOTSPOT, SIZE - 5, -1, false);
        return outline(body);
    }

    /**
     * ◄ ► — two opposed triangles with a clear gap between them. {@link Cursor#SLIDE_ARROW}: this
     * value can be dragged sideways to change it.
     *
     * <h3>Deliberately no shaft, and that is the whole distinction</h3>
     * <p>{@link #horizontalDoubleArrow()} is the same two heads joined by a bar, and it means "this edge
     * moves" — a divider, a resize handle. Bare heads with a gap mean "this <em>value</em> moves". The two
     * gestures land on adjacent pixels in a node editor (a resizable panel containing scrubbable numbers),
     * so they have to be tellable apart at a glance, which a shared shape would not be.</p>
     *
     * <p>Kept off-centre from the middle by a wider gap than the arrow heads alone would give: the pointer
     * sits at the hotspot, in that gap, and a triangle drawn under the cursor tip reads as one wide blob
     * rather than as two directions.</p>
     */
    public static int[] slideArrow() {
        boolean[] body = new boolean[SIZE * SIZE];
        arrowHead(body, 7, HOTSPOT, +1, true);
        arrowHead(body, SIZE - 8, HOTSPOT, -1, true);
        return outline(body);
    }

    /** An I-beam. {@code text} — what {@code cursor: auto} resolves to over an editable element. */
    public static int[] textBeam() {
        boolean[] body = new boolean[SIZE * SIZE];
        for (int y = 6; y < SIZE - 6; y++) plot(body, HOTSPOT, y);
        for (int x = HOTSPOT - 3; x <= HOTSPOT + 3; x++) {
            plot(body, x, 6);
            plot(body, x, SIZE - 7);
        }
        return outline(body);
    }

    /**
     * A pointing hand drawn for <b>1-bit transparency</b> — blocks and a derived outline, no anti-aliasing.
     *
     * <p>Kept as the fallback for displays that cannot show cursor alpha, and kept <em>separately</em> rather
     * than being replaced, so the pixel-art look can be switched back to wholesale if it turns out to read
     * better in-game than {@link #pointingHand()} does. The two are the same shape; only the rasterisation
     * differs.</p>
     *
     * <p><b>Its hotspot is the fingertip, not the centre</b>, which every other bitmap here uses. That is
     * not a quirk of the drawing: a hand cursor points, and a user aims the fingertip. Centring it would put
     * the click point half a cursor below where the picture says it is. Hence {@link #HAND_HOTSPOT_X}/
     * {@link #HAND_HOTSPOT_Y} and a per-shape hotspot in the platform adapters.</p>
     *
     * <p>Built from blocks rather than an arrow-style outline pass, because a hand is a silhouette and not a
     * stroked shape. The index finger rises from a fist; the three folded fingers are bumps along the top so
     * the shape still reads as a hand at 1-bit transparency, where there is no shading to carry it.</p>
     */
    public static int[] pointingHandPixelArt() {
        boolean[] body = new boolean[SIZE * SIZE];

        final int tipX = HAND_HOTSPOT_X, tipY = HAND_HOTSPOT_Y;
        // Index finger: a 4px column from the tip down into the fist.
        block(body, tipX, tipY, 4, 13);
        // The fist, offset right so the finger sits on its left edge, as a real pointing hand does.
        block(body, tipX, tipY + 10, 13, 10);
        // Folded fingers: three bumps rising off the top of the fist, each a little shorter.
        block(body, tipX + 4, tipY + 7, 3, 4);
        block(body, tipX + 7, tipY + 8, 3, 3);
        block(body, tipX + 10, tipY + 9, 3, 2);
        // Thumb, on the left of the fist and below the finger.
        block(body, tipX - 3, tipY + 12, 3, 6);

        return outline(body);
    }

    /**
     * A pointing hand — {@code cursor: pointer}, by far the most-used keyword in any UI.
     *
     * <h3>Authored as pixel art, after four attempts at generating it</h3>
     * <p>Earlier versions built this from a signed distance field: tapered cones for the fingers, a rounded
     * box for the palm, smooth-unioned together. It was the wrong tool, and the reasons are worth keeping:</p>
     * <ul>
     *   <li>A 32&times;32 cursor is <b>about twenty pixels of usable shape</b>. At that size every native
     *       pointer is axis-aligned pixel art with a uniform one-pixel outline, because anything else turns
     *       to mush. An SDF rim follows a curve and rasterises two pixels thick on the diagonals against one
     *       on the flats, which reads as a ragged edge rather than a crisp one.</li>
     *   <li>Fingers have to <b>separate near their tips and merge into the palm</b>. That is one number per
     *       block to say here, and a blend radius to coax out of an SDF — the generated versions either
     *       fused the fingers into a slab or split them into detached sticks, with too narrow a band
     *       between those to hit reliably.</li>
     * </ul>
     *
     * <p>So the shape is declared directly and {@link #outline} derives the border, exactly as the arrows
     * do. The blocks below <em>are</em> the drawing: move a number and the shape moves, with no interaction
     * between parts to reason about.</p>
     */
    public static int[] pointingHand() {
        boolean[] body = new boolean[SIZE * SIZE];

        // The raised index finger, and three curled ones stepping down behind it. Each is separated from
        // its neighbour by a single empty column, which outline() then fills as a one-pixel black division
        // — precisely how the classic pointer draws them.
        block(body, 8, 4, 4, 12);    // index: tallest, and a pixel wider, being the one that points
        block(body, 13, 9, 3, 7);
        block(body, 17, 11, 3, 5);
        block(body, 21, 13, 3, 3);

        // The palm. Its top edge is where the fingers stop being separate, so the divisions above it are
        // short — running them to the bottom of the hand is what made an earlier version read as four
        // loose sticks rather than one hand.
        block(body, 8, 15, 16, 11);

        // Thumb: a step out to the left rather than a taper. At this size it is three pixels of silhouette.
        block(body, 5, 17, 3, 5);

        return outline(body);
    }

    /**
     * An open hand — {@code cursor: grab}, "you can pick this up".
     *
     * <p>Blocks and a derived outline like {@link #pointingHand}, and for its reasons: at twenty usable
     * pixels a hand is a silhouette with a one-pixel rim, and the gaps between the fingers are single
     * empty columns that {@link #outline} fills as the black divisions between them.</p>
     *
     * <p>Centred rather than tipped. A pointing hand is aimed with its fingertip, so its hotspot is
     * there; an open hand is aimed with its palm, and centring puts the grab point under the middle of
     * the picture where a user reads it.</p>
     */
    public static int[] openHand() {
        boolean[] body = new boolean[SIZE * SIZE];

        // Four fingers, the middle one tallest, each separated by one empty column.
        block(body, 10, 6, 3, 11);
        block(body, 14, 4, 3, 13);
        block(body, 18, 6, 3, 11);
        block(body, 22, 9, 3, 8);

        block(body, 10, 15, 15, 10);   // the palm, spanning exactly what the fingers stand on
        block(body, 6, 15, 4, 6);      // the thumb, stepped out to the left

        return outline(body);
    }

    /**
     * A closed fist — {@code cursor: grabbing}, "you have hold of it".
     *
     * <p>{@link #openHand} with the fingers curled: the same palm and thumb, and four bumps along the top
     * where four raised fingers were. Keeping the two that close means the change between them reads as
     * one hand closing rather than as two unrelated pictures, which is the whole signal a press gives.</p>
     */
    public static int[] closedHand() {
        boolean[] body = new boolean[SIZE * SIZE];

        // The curled fingers: the same columns, cut down to knuckles.
        block(body, 10, 11, 3, 5);
        block(body, 14, 10, 3, 6);
        block(body, 18, 11, 3, 5);
        block(body, 22, 12, 3, 4);

        block(body, 10, 15, 15, 10);   // the same palm as the open hand
        block(body, 6, 16, 4, 5);      // and the same thumb, a pixel lower across the front

        return outline(body);
    }

    // ── Beside an arrow ─────────────────────────────────────────────────────

    private static CursorArt onArrow(String name, Supplier<int[]> art) {
        return new CursorArt(name, art, TIP_X, TIP_Y);
    }

    /** The arrow, its tip at {@code TIP_X, TIP_Y}: what the badge shapes are drawn beside. */
    private static boolean[] arrow() {
        boolean[] body = new boolean[SIZE * SIZE];
        for (int row = 0; row < 12; row++) block(body, TIP_X, TIP_Y + row, row + 1, 1);
        block(body, TIP_X, TIP_Y + 12, 7, 1);
        block(body, TIP_X, TIP_Y + 13, 3, 1);
        block(body, TIP_X, TIP_Y + 14, 2, 1);
        block(body, TIP_X, TIP_Y + 15, 1, 1);
        block(body, TIP_X + 4, TIP_Y + 13, 3, 2);
        block(body, TIP_X + 5, TIP_Y + 15, 3, 2);
        return body;
    }

    /** ➤≡ — {@code context-menu}. */
    public static int[] contextMenu() {
        boolean[] body = arrow();
        block(body, 17, 16, 11, 13);
        int[] art = outline(body);
        for (int row = 19; row <= 25; row += 3) ink(art, 19, row, 7, 1);
        return art;
    }

    /** ➤? — {@code help}. */
    public static int[] help() {
        boolean[] body = arrow();
        block(body, 18, 13, 7, 3);
        block(body, 17, 15, 3, 2);
        block(body, 23, 15, 3, 5);
        block(body, 20, 19, 4, 3);
        block(body, 20, 21, 3, 3);
        block(body, 20, 26, 3, 3);
        return outline(body);
    }

    /** ➤⧗ — {@code progress}: busy, and still listening. */
    public static int[] progress() {
        boolean[] body = arrow();
        hourglass(body, 22, 14, 4);
        return outline(body);
    }

    /** ➤↷ — {@code alias}: a shortcut will be made. */
    public static int[] alias() {
        boolean[] body = arrow();
        block(body, 17, 16, 13, 13);
        int[] art = outline(body);
        ink(art, 20, 24, 2, 3);
        ink(art, 21, 22, 2, 2);
        ink(art, 22, 21, 4, 2);
        ink(art, 24, 19, 2, 6);
        ink(art, 26, 20, 1, 4);
        ink(art, 27, 21, 1, 2);
        return art;
    }

    /** ➤+ — {@code copy}. */
    public static int[] copy() {
        boolean[] body = arrow();
        block(body, 17, 16, 13, 13);
        int[] art = outline(body);
        ink(art, 20, 21, 7, 3);
        ink(art, 22, 19, 3, 7);
        return art;
    }

    /** ➤⊘ — {@code no-drop}. */
    public static int[] noDrop() {
        int[] art = outline(arrow());
        int[] badge = rasterise((x, y) -> min(
                sdRing(x, y, 21.8f, 21.8f, 6f, 1.4f),
                sdSegment(x, y, 17.8f, 17.8f, 25.8f, 25.8f, 1.3f)), 1.15f);
        for (int i = 0; i < art.length; i++) {
            if (badge[i] != TRANSPARENT) art[i] = badge[i];
        }
        return art;
    }

    // ── On their own ────────────────────────────────────────────────────────

    /** ⊘ — {@code not-allowed}. */
    public static int[] notAllowed() {
        return rasterise((x, y) -> min(
                sdRing(x, y, 16f, 16f, 9f, 1.9f),
                sdSegment(x, y, 10f, 10f, 22f, 22f, 1.8f)), 1.15f);
    }

    /** ⧗ — {@code wait}. */
    public static int[] hourglass() {
        boolean[] body = new boolean[SIZE * SIZE];
        hourglass(body, HOTSPOT, 6, 7);
        return outline(body);
    }

    private static void hourglass(boolean[] body, int centreX, int top, int half) {
        block(body, centreX - half - 1, top, half * 2 + 2, 2);
        for (int row = 0; row < half; row++) {
            block(body, centreX - half + row, top + 2 + row, (half - row) * 2, 1);
            block(body, centreX - row - 1, top + 2 + half + row, row * 2 + 2, 1);
        }
        block(body, centreX - half - 1, top + 2 + half * 2, half * 2 + 2, 2);
    }

    /** ✚ — {@code cell}, a spreadsheet's fat cross. */
    public static int[] cell() {
        boolean[] body = new boolean[SIZE * SIZE];
        block(body, 13, 7, 6, 18);
        block(body, 7, 13, 18, 6);
        return outline(body);
    }

    /** ┼ — {@code crosshair}, where the platform has none of its own. */
    public static int[] crosshair() {
        boolean[] body = new boolean[SIZE * SIZE];
        block(body, HOTSPOT, 5, 1, 23);
        block(body, 5, HOTSPOT, 23, 1);
        return outline(body);
    }

    /** The I-beam on its side — {@code vertical-text}. */
    public static int[] verticalTextBeam() {
        boolean[] body = new boolean[SIZE * SIZE];
        block(body, 6, HOTSPOT, SIZE - 12, 1);
        block(body, 6, HOTSPOT - 3, 1, 7);
        block(body, SIZE - 7, HOTSPOT - 3, 1, 7);
        return outline(body);
    }

    /** {@code zoom-in}. */
    public static int[] zoomIn() {
        int[] art = magnifier();
        ink(art, GLASS - 4, GLASS - 1, 9, 2);
        ink(art, GLASS - 1, GLASS - 4, 2, 9);
        return art;
    }

    /** {@code zoom-out}. */
    public static int[] zoomOut() {
        int[] art = magnifier();
        ink(art, GLASS - 4, GLASS - 1, 9, 2);
        return art;
    }

    private static int[] magnifier() {
        return rasterise((x, y) -> min(
                sdDisc(x, y, GLASS, GLASS, 8.5f),
                sdSegment(x, y, 19f, 19f, 26f, 26f, 2.4f)), 1.6f);
    }

    /** Black marks on a shape's white body. */
    private static void ink(int[] art, int x, int y, int width, int height) {
        for (int dy = 0; dy < height; dy++) {
            for (int dx = 0; dx < width; dx++) art[(y + dy) * SIZE + x + dx] = OUTLINE;
        }
    }

    // ── Drawing primitives ──────────────────────────────────────────────────

    /** A filled rectangle, clipped by {@link #plot}. */
    private static void block(boolean[] body, int x, int y, int width, int height) {
        for (int dy = 0; dy < height; dy++) {
            for (int dx = 0; dx < width; dx++) plot(body, x + dx, y + dy);
        }
    }

    /** A 2px-thick run through the centre, along one axis. */
    private static void shaft(boolean[] body, boolean horizontal) {
        for (int i = 5; i < SIZE - 5; i++) {
            if (horizontal) {
                plot(body, i, HOTSPOT - 1);
                plot(body, i, HOTSPOT);
            } else {
                plot(body, HOTSPOT - 1, i);
                plot(body, HOTSPOT, i);
            }
        }
    }

    /**
     * A solid triangular head at {@code (tipX, tipY)} opening in {@code dir} along one axis.
     *
     * <p>Widening by one pixel per step back from the tip is what gives the stepped, pixel-art look
     * of the shapes it imitates — no anti-aliasing, which a 1-bit-transparency cursor could not
     * display anyway.</p>
     */
    private static void arrowHead(boolean[] body, int tipX, int tipY, int dir, boolean horizontal) {
        // Five steps, not six: even widths add a pixel at every level, so keeping the old step count made
        // the head visibly fatter instead of just moving it. 5 steps of even width tops out at 10px against
        // the old 11 — the same head, re-centred.
        for (int step = 0; step < 5; step++) {
            // EVEN widths, spanning [-step-1, step] rather than the symmetric [-step, step].
            //
            // The shaft is two pixels wide, so its centre line falls between HOTSPOT-1 and HOTSPOT — at
            // x.5. An odd-width head is centred ON a pixel, half a pixel to the right of that, and the
            // arrow looked subtly lopsided with the shaft hugging the left of each head. Even widths put
            // the head's centre on the same half-pixel the shaft already uses, so the two line up exactly.
            for (int spread = -step - 1; spread <= step; spread++) {
                if (horizontal) plot(body, tipX + dir * step, tipY + spread);
                else plot(body, tipX + spread, tipY + dir * step);
            }
        }
    }

    /** A double-headed arrow along one of the two diagonals. */
    private static int[] diagonal(boolean nwse) {
        boolean[] body = new boolean[SIZE * SIZE];
        // THREE pixels wide, not two. On a 45-degree line the perpendicular thickness is the horizontal
        // run divided by root two, so a 2px run is only ~1.4px thick and the diagonal arrows came out
        // visibly thinner than the axis-aligned ones sitting next to them. Three gives ~2.1px, matching
        // the 2px shafts of the horizontal and vertical arrows.
        for (int i = -7; i <= 7; i++) {
            int x = HOTSPOT + i;
            int y = nwse ? HOTSPOT + i : HOTSPOT - i;
            plot(body, x - 1, y);
            plot(body, x, y);
            plot(body, x + 1, y);
        }
        if (nwse) {
            diagonalHead(body, HOTSPOT - 8, HOTSPOT - 8, -1, -1);
            diagonalHead(body, HOTSPOT + 8, HOTSPOT + 8, +1, +1);
        } else {
            diagonalHead(body, HOTSPOT + 8, HOTSPOT - 8, +1, -1);
            diagonalHead(body, HOTSPOT - 8, HOTSPOT + 8, -1, +1);
        }
        fillLatticeGaps(body);
        return outline(body);
    }

    /**
     * A solid triangular head on the diagonal, pointing along {@code (dirX, dirY)}.
     *
     * <p>These used to be hollow L-brackets — two thin arms meeting at the corner — on the reasoning that a
     * rotated triangle would rasterise lumpily at this size. It does not, and the cost of believing it was
     * that the diagonal cursors read as line art while every other arrow here is a solid wedge. Sitting
     * next to each other on the same resize handles, the mismatch is the first thing you notice.</p>
     */
    /**
     * A solid triangular head on the diagonal, pointing along {@code (dirX, dirY)}.
     *
     * <p>Marched in the rotated basis — step back along the diagonal, spread along the perpendicular —
     * which gives the same stepped wedge {@link #arrowHead} produces head-on. It leaves <b>one-pixel holes
     * through the interior</b>, because both of those moves change {@code x + y} by an even amount and so
     * only ever land on pixels of the tip's parity; {@link #fillLatticeGaps} closes them afterwards.</p>
     *
     * <p>Filling by region test instead was tried and abandoned: it needs a half-angle, and at the 45
     * degrees the straight arrows use, a rotated wedge has axis-aligned edges and renders as a square
     * block. Narrowing it far enough to look like an arrow made the head a lozenge merging into the shaft.
     * Marching keeps the silhouette the straight arrows have; the holes are a lattice artifact, not a
     * shape problem, and are better fixed as one.</p>
     */
    private static void diagonalHead(boolean[] body, int tipX, int tipY, int dirX, int dirY) {
        final int perpX = dirY, perpY = -dirX;
        // FOUR steps, against the straight heads' five. Every unit here is a root-two pixel, so marching
        // the same count made the diagonal head half again as deep and wide as the ones it sits beside —
        // obvious as the cursor swapped between an edge handle and a corner one. 4 * root-two is about 5.7px,
        // which lands next to the straight head's 5.
        for (int step = 0; step < 4; step++) {
            for (int spread = -step; spread <= step; spread++) {
                plot(body, tipX - dirX * step + perpX * spread, tipY - dirY * step + perpY * spread);
            }
        }
    }

    /**
     * Fills pixels that are enclosed left-and-right or above-and-below — the holes a diagonal lattice walk
     * leaves behind.
     *
     * <p>Deliberately a hole fill rather than a thicker brush: it can only ever add a pixel that already
     * has body on both sides, so the <b>silhouette cannot move</b>. Painting a 2&times;2 block per step
     * would also close the holes, and would grow the shape by a pixel on two sides while doing it.</p>
     */
    private static void fillLatticeGaps(boolean[] body) {
        boolean[] before = body.clone();
        for (int y = 1; y < SIZE - 1; y++) {
            for (int x = 1; x < SIZE - 1; x++) {
                int i = y * SIZE + x;
                if (before[i]) continue;
                boolean horizontallyEnclosed = before[i - 1] && before[i + 1];
                boolean verticallyEnclosed = before[i - SIZE] && before[i + SIZE];
                if (horizontallyEnclosed || verticallyEnclosed) body[i] = true;
            }
        }
    }

    private static void plot(boolean[] body, int x, int y) {
        if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) return;
        body[y * SIZE + x] = true;
    }

    /**
     * Turns a boolean body mask into ARGB, adding a black outline in every pixel adjacent to the body.
     *
     * <p>Deriving the outline from the body is the point: hand-drawing both would let them fall out of
     * step the first time a shape changed, and the failure mode — a cursor with a gap in its
     * silhouette — is subtle enough to survive review.</p>
     */
    private static int[] outline(boolean[] body) {
        int[] argb = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int i = y * SIZE + x;
                if (body[i]) {
                    argb[i] = BODY;
                } else if (adjacentToBody(body, x, y)) {
                    argb[i] = OUTLINE;
                } else {
                    argb[i] = TRANSPARENT;
                }
            }
        }
        return argb;
    }

    private static boolean adjacentToBody(boolean[] body, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= SIZE || ny >= SIZE) continue;
                if (body[ny * SIZE + nx]) return true;
            }
        }
        return false;
    }

    // ── Anti-aliased shapes ─────────────────────────────────────────────────
    //
    // The arrows above are 1-bit masks: a boolean body, an outline generated from it, every edge hard.
    // That is right for an arrow, whose edges are axis-aligned or exactly diagonal and so alias into
    // clean stair-steps. It is wrong for a slant or a curve, which a mask draws as a chain of blocks. So
    // the two below are rasterised from signed distance fields, with the outline dilated from the same
    // field. Same white-body-black-outline convention, same 32x32, smooth edges.

    /**
     * Two opposed arrows on parallel rails: <b>drag to lean this edge.</b>
     *
     * <p>Deliberately not {@link #horizontalDoubleArrow()}: a skew slides one edge PAST the other, and
     * one shaft with two heads says the whole thing travels. Two offset rails going opposite ways is the
     * shear itself, drawn.</p>
     */
    public static int[] skew() {
        float[] upper = head(23f, 11f, 1f, 0f, 5f, 3.4f, 1.2f);
        float[] lower = head(9f, 21f, -1f, 0f, 5f, 3.4f, 1.2f);
        return rasterise((x, y) -> min(
                sdSegment(x, y, 9f, 11f, 23f, 11f, 1.3f),
                sdSegment(x, y, 9f, 21f, 23f, 21f, 1.3f),
                sdTriangle(x, y, upper),
                sdTriangle(x, y, lower)), 1.15f);
    }

    /**
     * A ring inside a crosshair: <b>this is the point everything else turns about.</b>
     *
     * <p>After Effects' anchor-point tool, and the same mark the transform box draws for its pivot, so
     * the cursor and the thing under it agree.</p>
     */
    public static int[] pivot() {
        return rasterise((x, y) -> min(
                sdRing(x, y, 16f, 16f, 5.5f, 1.2f),
                sdSegment(x, y, 16f, 3.5f, 16f, 9f, 1.1f),
                sdSegment(x, y, 16f, 23f, 16f, 28.5f, 1.1f),
                sdSegment(x, y, 3.5f, 16f, 9f, 16f, 1.1f),
                sdSegment(x, y, 23f, 16f, 28.5f, 16f, 1.1f),
                sdDisc(x, y, 16f, 16f, 1.3f)), 1.1f);
    }

    /** A signed distance in pixels, negative inside the shape. */
    private interface Sdf {
        float at(float x, float y);
    }

    /**
     * Paints a field into ARGB, black outline under white body.
     *
     * <p>Composited rather than thresholded twice: the outline is the same field dilated, so the two can
     * no more disagree than the mask-based pair above can. White over black gives
     * {@code alpha = body + outline*(1-body)} and a grey level of {@code body/alpha}, which is the only
     * arithmetic here and is what keeps a curve smooth instead of stepped.</p>
     */
    private static int[] rasterise(Sdf shape, float outlineWidth) {
        int[] pixels = new int[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                float distance = shape.at(x + 0.5f, y + 0.5f);
                float body = coverage(distance);
                float outline = coverage(distance - outlineWidth);
                float alpha = body + outline * (1f - body);
                if (alpha <= 0.004f) {
                    pixels[y * SIZE + x] = TRANSPARENT;
                    continue;
                }
                int level = Math.round(255f * clamp(body / alpha));
                pixels[y * SIZE + x] = (Math.round(255f * clamp(alpha)) << 24)
                        | (level << 16) | (level << 8) | level;
            }
        }
        return pixels;
    }

    /** One pixel of linear ramp across the edge, which is as sharp as a curve gets without stepping. */
    private static float coverage(float distance) {
        return clamp(0.5f - distance);
    }

    private static float clamp(float value) {
        return value < 0f ? 0f : (value > 1f ? 1f : value);
    }

    private static float min(float... values) {
        float best = values[0];
        for (float value : values) best = Math.min(best, value);
        return best;
    }

    /** The unit tangent at an angle, with {@code sign} choosing which way round. */
    private static float[] tangent(float degrees, float sign) {
        double radians = Math.toRadians(degrees);
        return new float[]{sign * -(float) Math.sin(radians), sign * (float) Math.cos(radians)};
    }

    /**
     * An arrowhead at a point aimed along a direction, as {tipX, tipY, ax, ay, bx, by}.
     *
     * <p>{@code backset} pulls the base BACK along whatever the head caps, and it has to be enough to
     * bury the join: on a curve the stroke falls away from the base line on both sides, leaving a pixel
     * that is inside neither shape but inside both outlines — a black notch in the middle of the mark.
     * Sized against the thing being capped, not against the head.</p>
     */
    private static float[] head(float x, float y, float dx, float dy,
                                float length, float width, float backset) {
        float baseX = x - dx * backset;
        float baseY = y - dy * backset;
        return new float[]{x + dx * length, y + dy * length,
                baseX - dy * width, baseY + dx * width,
                baseX + dy * width, baseY - dx * width};
    }

    private static float sdDisc(float x, float y, float cx, float cy, float radius) {
        return length(x - cx, y - cy) - radius;
    }

    private static float sdRing(float x, float y, float cx, float cy, float radius, float half) {
        return Math.abs(length(x - cx, y - cy) - radius) - half;
    }

    /** A capsule: the distance to a segment, less its half-width. */
    private static float sdSegment(float x, float y, float x0, float y0, float x1, float y1, float half) {
        float ex = x1 - x0;
        float ey = y1 - y0;
        float t = ((x - x0) * ex + (y - y0) * ey) / Math.max(1e-6f, ex * ex + ey * ey);
        t = clamp(t);
        return length(x - (x0 + ex * t), y - (y0 + ey * t)) - half;
    }

    /**
     * A triangle, as the farthest of its three edge half-planes.
     *
     * <p>Exact in sign and close enough in magnitude near an edge, which is all a one-pixel coverage ramp
     * reads. Outward normals are taken from the centroid, so the winding never has to be stated.</p>
     */
    private static float sdTriangle(float x, float y, float[] triangle) {
        float gx = (triangle[0] + triangle[2] + triangle[4]) / 3f;
        float gy = (triangle[1] + triangle[3] + triangle[5]) / 3f;
        return Math.max(edge(x, y, triangle, 0, 2, gx, gy),
                Math.max(edge(x, y, triangle, 2, 4, gx, gy), edge(x, y, triangle, 4, 0, gx, gy)));
    }

    private static float edge(float x, float y, float[] t, int a, int b, float gx, float gy) {
        float x0 = t[a];
        float y0 = t[a + 1];
        float nx = -(t[b + 1] - y0);
        float ny = t[b] - x0;
        float len = length(nx, ny);
        if (len < 1e-6f) return -1e9f;
        nx /= len;
        ny /= len;
        if ((gx - x0) * nx + (gy - y0) * ny > 0f) {
            nx = -nx;
            ny = -ny;
        }
        return (x - x0) * nx + (y - y0) * ny;
    }

    private static float length(float x, float y) {
        return (float) Math.sqrt(x * x + y * y);
    }
}
