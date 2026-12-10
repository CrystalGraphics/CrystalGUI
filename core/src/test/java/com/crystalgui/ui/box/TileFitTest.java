package com.crystalgui.ui.box;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.visual.BackgroundRepeat;
import com.crystalgui.style.property.StylePropertyRegistry;

/** {@code background-repeat: round} and {@code space}, and the two-word spellings. */
public class TileFitTest {

    /** A 100 by 100 area at 10, 20, and a 30 by 40 tile placed somewhere in it. */
    private static float[][] fit(BackgroundRepeat repeat) {
        float[] tile = {45f, 55f, 30f, 40f}, step = new float[2];
        BoxPainter.fitTiles(repeat, tile, step, new float[] {10f, 20f, 100f, 100f});
        return new float[][] {tile, step};
    }

    @Test
    public void roundResizesToAWholeNumber() {
        float[][] round = fit(BackgroundRepeat.ROUND);
        // 100 / 30 is nearest three, 100 / 40 two and a half, which rounds up to three
        assertArrayEquals(new float[] {10f, 20f, 100f / 3f, 100f / 3f}, round[0], 0.01f);
        assertArrayEquals(new float[] {100f / 3f, 100f / 3f}, round[1], 0.01f);
    }

    @Test
    public void spaceSharesTheGaps() {
        float[][] space = fit(BackgroundRepeat.SPACE);
        assertArrayEquals(new float[] {10f, 20f, 30f, 40f}, space[0], 0.01f);
        // three across with 10 over in two gaps; two down with 20 over in one
        assertArrayEquals(new float[] {35f, 60f}, space[1], 0.01f);
    }

    @Test
    public void theOrdinaryOnesStepByTheTile() {
        float[][] repeat = fit(BackgroundRepeat.REPEAT);
        assertArrayEquals(new float[] {45f, 55f, 30f, 40f}, repeat[0], 0.01f);
        assertArrayEquals(new float[] {30f, 40f}, repeat[1], 0.01f);
    }

    @Test
    public void twoWordsRead() {
        for (String[] each : new String[][] {{"repeat no-repeat", "REPEAT_X"}, {"no-repeat repeat", "REPEAT_Y"},
                {"round round", "ROUND"}, {"space", "SPACE"}}) {
            assertEquals(each[0], BackgroundRepeat.valueOf(each[1]),
                    StylePropertyRegistry.BACKGROUND_REPEAT.valueParser.parse(each[0]).compute());
        }
        assertEquals(null, StylePropertyRegistry.BACKGROUND_REPEAT.valueParser.parse("space no-repeat").compute());
    }
}
