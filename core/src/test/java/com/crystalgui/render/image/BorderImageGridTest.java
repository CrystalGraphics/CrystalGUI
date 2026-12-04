package com.crystalgui.render.image;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.Test;

import com.crystalgui.style.property.visual.border.image.BorderImageRepeat;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;

/** The nine pieces of a {@code border-image}: each tile as {@code x y w h <- sx sy sw sh}. */
public class BorderImageGridTest {

    /** A 30 x 30 image cut 10 in, over a box with 5px borders. */
    private static List<String> tiles(String slice, String widths, String repeat, float w, float h) {
        List<String> out = new ArrayList<>();
        new BorderImageGrid()
                .cut(BorderImageSlice.parse(slice), BorderImageSides.parse(widths, false), BorderImageRepeat.parse(repeat),
                        30, 30)
                .over(0, 0, w, h, 5, 5, 5, 5)
                .pieces((x, y, tw, th, sx, sy, sw, sh) -> out.add(at(x, y, tw, th) + " <- " + at(sx, sy, sw, sh)));
        return out;
    }

    private static String at(float x, float y, float w, float h) {
        return String.format(Locale.ROOT, "%s %s %s %s", n(x), n(y), n(w), n(h));
    }

    private static String n(float v) {
        float r = Math.round(v * 100f) / 100f;
        return r == Math.rint(r) ? Integer.toString((int) r) : Float.toString(r);
    }

    private static List<String> topEdge(List<String> tiles) {
        List<String> out = new ArrayList<>();
        // The top edge's source starts at (10, 0)
        for (String t : tiles) if (t.matches("\\S+ 0 \\S+ 5 <- 1\\d(\\.\\d+)? 0 \\S+ 10")) out.add(t);
        return out;
    }

    @Test
    public void stretchedTheNinePiecesMeet() {
        assertEquals(List.of(
                "0 0 5 5 <- 0 0 10 10",
                "95 0 5 5 <- 20 0 10 10",
                "0 55 5 5 <- 0 20 10 10",
                "95 55 5 5 <- 20 20 10 10",
                "5 0 90 5 <- 10 0 10 10",
                "5 55 90 5 <- 10 20 10 10",
                "0 5 5 50 <- 0 10 10 10",
                "95 5 5 50 <- 20 10 10 10"), tiles("10", "1", "stretch", 100, 60));
    }

    @Test
    public void theMiddleDrawsOnlyWithFill() {
        List<String> filled = tiles("10 fill", "1", "stretch", 100, 60);
        assertEquals(9, filled.size());
        assertEquals("5 5 90 50 <- 10 10 10 10", filled.get(8));
    }

    @Test
    public void roundFitsWholeTiles() {
        // The edge tile is 10 x 5/10 = 5 long; 22 of space round to 4 tiles of 5.5
        List<String> top = topEdge(tiles("10", "1", "round", 32, 60));
        assertEquals(List.of("5 0 5.5 5 <- 10 0 10 10", "10.5 0 5.5 5 <- 10 0 10 10",
                "16 0 5.5 5 <- 10 0 10 10", "21.5 0 5.5 5 <- 10 0 10 10"), top);
    }

    @Test
    public void repeatCentresATileAndCutsTheEnds() {
        // 22 of space, tiles of 5: one centred at 8.5, one each side whole, and 3.5 cut off at each end
        List<String> top = topEdge(tiles("10", "1", "repeat", 32, 60));
        assertEquals(List.of("5 0 3.5 5 <- 13 0 7 10", "8.5 0 5 5 <- 10 0 10 10", "13.5 0 5 5 <- 10 0 10 10",
                "18.5 0 5 5 <- 10 0 10 10", "23.5 0 3.5 5 <- 10 0 7 10"), top);
    }

    @Test
    public void spacePutsTheLeftoverBetweenAndAtTheEnds() {
        // 22 of space, 4 tiles of 5, and 2 over 5 gaps
        List<String> top = topEdge(tiles("10", "1", "space", 32, 60));
        assertEquals(List.of("5.4 0 5 5 <- 10 0 10 10", "10.8 0 5 5 <- 10 0 10 10", "16.2 0 5 5 <- 10 0 10 10",
                "21.6 0 5 5 <- 10 0 10 10"), top);
        // No room for one whole tile: the edge is left out
        assertTrue(topEdge(tiles("10", "1", "space", 14, 60)).isEmpty());
    }

    @Test
    public void widthsThatOverlapShrinkTogether() {
        // 40 + 40 across a box 40 wide: both halve, and so do top and bottom
        List<String> tiles = tiles("10", "40px", "stretch", 40, 100);
        assertEquals("0 0 20 20 <- 0 0 10 10", tiles.get(0));
        assertEquals("20 0 20 20 <- 20 0 10 10", tiles.get(1));
    }

    @Test
    public void aSliceOfZeroLeavesItsSideOut() {
        List<String> tiles = tiles("0 10 10 10", "1", "stretch", 100, 60);
        assertEquals(List.of(
                "0 55 5 5 <- 0 20 10 10",
                "95 55 5 5 <- 20 20 10 10",
                "5 55 90 5 <- 10 20 10 10",
                "0 5 5 50 <- 0 0 10 20",
                "95 5 5 50 <- 20 0 10 20"), tiles);
    }

    @Test
    public void tilesAreCapped() {
        int[] count = new int[1];
        new BorderImageGrid().cut(BorderImageSlice.parse("0 fill"), BorderImageSides.WIDTH,
                        BorderImageRepeat.parse("repeat"), 1, 1)
                .over(0, 0, 4000, 4000, 0, 0, 0, 0)
                .pieces((x, y, w, h, sx, sy, sw, sh) -> count[0]++);
        assertEquals(BorderImageGrid.MOST, count[0]);
    }
}
