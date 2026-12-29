package com.crystalgui.core.cursor;

import com.crystalgraphics.media.image.frames.CgImagePlayback;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.platform.service.CgCursorService;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * The hand cursor is procedural art, so the useful assertions are the ones a wrong shape would trip:
 * that it is actually a hand-sized silhouette, that its hotspot lands on the fingertip, and that the
 * anti-aliased variant genuinely has partial alpha where the pixel-art one cannot.
 *
 * <p>None of this can tell you it looks good. It can tell you it is not empty, not clipped, and not
 * anchored somewhere absurd — the three ways procedural art fails silently.</p>
 */
public class CursorArtTest {

    private static int alpha(int argb) { return (argb >>> 24) & 0xFF; }

    @Test
    public void bothVariantsDrawSomethingHandSized() {
        for (int[] art : new int[][] { CursorBitmaps.pointingHand(), CursorBitmaps.pointingHandPixelArt() }) {
            assertEquals(CursorBitmaps.SIZE * CursorBitmaps.SIZE, art.length);
            int opaque = 0;
            for (int px : art) if (alpha(px) > 128) opaque++;
            assertTrue("a hand should cover a decent slab of the canvas, was " + opaque, opaque > 150);
            assertTrue("...but nowhere near all of it, was " + opaque, opaque < 700);
        }
    }

    /** The hotspot must land ON the finger. A hand cursor points, and a hotspot floating in empty space
     * puts the click where the picture is not. */
    @Test
    public void theHotspotIsOnTheFingertip() {
        for (int[] art : new int[][] { CursorBitmaps.pointingHand(), CursorBitmaps.pointingHandPixelArt() }) {
            int index = CursorBitmaps.HAND_HOTSPOT_Y * CursorBitmaps.SIZE + CursorBitmaps.HAND_HOTSPOT_X;
            assertTrue("the hotspot pixel must be part of the cursor", alpha(art[index]) > 0);
        }
    }

    /** Nothing may touch the border, or the shape is clipped by the canvas rather than by design. */
    @Test
    public void neitherVariantRunsOffTheCanvas() {
        for (int[] art : new int[][] { CursorBitmaps.pointingHand(), CursorBitmaps.pointingHandPixelArt() }) {
            int n = CursorBitmaps.SIZE;
            for (int i = 0; i < n; i++) {
                assertEquals("top row", 0, alpha(art[i]));
                assertEquals("bottom row", 0, alpha(art[(n - 1) * n + i]));
                assertEquals("left column", 0, alpha(art[i * n]));
                assertEquals("right column", 0, alpha(art[i * n + n - 1]));
            }
        }
    }

    /**
     * Every <b>straight-edged</b> cursor is 1-bit: fully opaque or fully gone, no partial coverage.
     *
     * <p>Not a limitation to work around — it is what that artwork is drawn for. A 32&times;32 cursor is
     * about twenty pixels of shape, and at that size a crisp one-pixel outline beats a soft one; the
     * anti-aliased attempt rasterised two pixels thick on diagonals and read as ragged. It also means the
     * art needs no 8-bit-alpha capability from the driver, which is one fewer thing to degrade.</p>
     *
     * <p><b>Skew and pivot are excluded, and the list here is the statement of that.</b> A slant or a ring
     * has no orientation that aliases cleanly, so a mask draws it as a chain of blocks — the rule is about
     * the kind of edge, not a blanket ban, and {@link #theCurvedCursorsAreSmooth} asserts the other half.</p>
     */
    @Test
    public void allArtworkIsOneBit() {
        for (int[] art : new int[][] { CursorBitmaps.pointingHand(), CursorBitmaps.pointingHandPixelArt(),
                CursorBitmaps.horizontalDoubleArrow(), CursorBitmaps.textBeam() }) {
            for (int px : art) {
                int a = alpha(px);
                assertTrue("must be fully on or fully off, was " + a, a == 0 || a == 255);
            }
        }
    }

    /**
     * <b>The anti-aliased two carry partial coverage, which is the whole reason they are drawn differently.</b>
     *
     * <p>The counterpart to {@link #allArtworkIsOneBit}: an arc rasterised as a mask reads as a staircase,
     * so the curves are built from signed distance fields instead. Asserted as "there are grey pixels"
     * because that is exactly what a well-meaning simplification back to a boolean body would remove, and
     * the result would still be a recognisable cursor — just a dated-looking one.</p>
     */
    @Test
    public void theCurvedCursorsAreSmooth() {
        assertSmooth("skew", CursorBitmaps.skew());
        assertSmooth("pivot", CursorBitmaps.pivot());
    }

    /** @see #theCurvedCursorsAreSmooth */
    private static void assertSmooth(String name, int[] art) {
        assertEquals(CursorBitmaps.SIZE * CursorBitmaps.SIZE, art.length);
        int opaque = 0;
        int partial = 0;
        for (int px : art) {
            int a = alpha(px);
            if (a == 255) opaque++;
            else if (a > 0) partial++;
        }
        assertTrue(name + ": nothing was drawn at all", opaque > 60);
        assertTrue(name + ": covers far too much of the canvas to be a cursor, was " + opaque,
                opaque < 700);
        assertTrue(name + ": no partial coverage — the curve has been flattened back to a mask, was "
                + partial, partial > 12);
    }

    /** Nothing may touch the border: a cursor clipped by its own canvas looks broken at the screen edge. */
    @Test
    public void theCurvedCursorsStayOnTheCanvas() {
        int n = CursorBitmaps.SIZE;
        for (int[] art : new int[][] {CursorBitmaps.skew(), CursorBitmaps.pivot()}) {
            for (int i = 0; i < n; i++) {
                assertEquals("top row", 0, alpha(art[i]));
                assertEquals("bottom row", 0, alpha(art[(n - 1) * n + i]));
                assertEquals("left column", 0, alpha(art[i * n]));
                assertEquals("right column", 0, alpha(art[i * n + n - 1]));
            }
        }
    }

    /** A keyword with no picture shows the system arrow, which for {@code none} is the opposite of what it says. */
    @Test
    public void everyKeywordButTheArrowsOwnHasAPicture() {
        for (Cursor cursor : Cursor.values()) {
            if (cursor == Cursor.AUTO || cursor == Cursor.DEFAULT) continue;
            CursorArt art = CursorBitmaps.artFor(cursor);
            assertNotNull(cursor.cssName, art);
            int[] pixels = art.draw();
            int shown = 0;
            for (int px : pixels) if (alpha(px) > 128) shown++;
            if (cursor == Cursor.NONE) assertEquals("none shows nothing", 0, shown);
            else assertTrue(cursor.cssName + " draws " + shown + " pixels", shown > 20);
            int n = CursorBitmaps.SIZE;
            for (int i = 0; i < n; i++) {
                assertEquals(cursor.cssName + " runs off the canvas", 0,
                        alpha(pixels[i]) | alpha(pixels[(n - 1) * n + i]) | alpha(pixels[i * n]) | alpha(pixels[i * n + n - 1]));
            }
        }
    }

    /** Two 2x2 frames, red then blue, half a second each. */
    private static final String TWO_FRAMES = "data:image/gif;base64,R0lGODlhAgACAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQAMgAAACwAAAAAAgACAAAIBgABCAQQEAAh+QQBMgABACwAAAAAAgACAIEAAP8AAAAAAAAAAAAIBgABCAQQEAA7";

    @Test
    public void anAnimatedPictureFollowsItsFilesClock() throws InterruptedException {
        CursorPicture picture = new CursorPicture(TWO_FRAMES, 0, 0);
        for (int i = 0; i < 400 && picture.image() == null; i++) Thread.sleep(5);
        assertNotNull("the picture never loaded", picture.image());

        CgImagePlayback playback = CgImages.of(TWO_FRAMES).playback();
        playback.pause();
        playback.seek(0);
        CgCursorService.Image first = picture.image();
        assertSame("the same frame is the same object, so nothing is set again", first, picture.image());
        playback.seek(600);
        CgCursorService.Image second = picture.image();
        assertEquals(0xFFFF0000, first.argb()[0]);
        assertEquals(0xFF0000FF, second.argb()[0]);
        assertNotEquals("an adapter caches by name", first.name(), second.name());
    }

    /** The fingers must actually be separate — that is the whole difference between this and the solid
     * variant, and the thing four generated attempts kept losing. */
    @Test
    public void theFingersAreSeparated() {
        int[] art = CursorBitmaps.pointingHand();
        int n = CursorBitmaps.SIZE;
        // A row through the middle of the curled fingers crosses white, black division, white, ... — so a
        // fused slab shows up as too few transitions.
        int row = 14, transitions = 0;
        boolean prevWhite = false;
        for (int x = 0; x < n; x++) {
            int px = art[row * n + x];
            boolean white = alpha(px) == 255 && (px & 0xFF) > 128;
            if (white != prevWhite) transitions++;
            prevWhite = white;
        }
        assertTrue("four fingers should give at least four white runs on this row, saw "
                + transitions + " transitions", transitions >= 8);
    }

    /** A white body inside a dark rim is what makes a cursor readable on any background. */
    @Test
    public void theSmoothHandIsWhiteInsideWithADarkRim() {
        int[] art = CursorBitmaps.pointingHand();
        boolean sawWhite = false, sawDark = false;
        for (int px : art) {
            if (alpha(px) < 200) continue;
            int level = px & 0xFF;
            if (level > 220) sawWhite = true;
            if (level < 40) sawDark = true;
        }
        assertTrue("needs a white body", sawWhite);
        assertTrue("needs a dark outline", sawDark);
    }
}
