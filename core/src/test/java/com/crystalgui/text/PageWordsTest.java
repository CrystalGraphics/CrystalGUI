package com.crystalgui.text;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

/** Which boundary each key stops at, as Chrome's {@code position_units_word.cc} has it. */
public class PageWordsTest {

    private static List<Integer> rightwards(String text, boolean windows) {
        List<Integer> stops = new ArrayList<>();
        for (int at = 0; at < text.length(); ) stops.add(at = PageWords.next(text, at, windows));
        return stops;
    }

    private static List<Integer> leftwards(String text) {
        List<Integer> stops = new ArrayList<>();
        for (int at = text.length(); at > 0; ) stops.add(at = PageWords.previous(text, at));
        return stops;
    }

    @Test
    public void theWordsOfEveryLineAreChromes() throws IOException {
        int lines = 0;
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                PageWordsTest.class.getResourceAsStream("/conformance/chrome-words.txt"), StandardCharsets.UTF_8))) {
            for (String row; (row = in.readLine()) != null; ) {
                if (row.startsWith("#")) continue;
                String text = row.replace("|", "").replace("\\v", "|");
                StringBuilder ours = new StringBuilder();
                int from = 0;
                for (int to : PageWords.boundaries(text)) {
                    ours.append(text.substring(from, to).replace("|", "\\v")).append('|');
                    from = to;
                }
                assertEquals(row, ours.append(text.substring(from).replace("|", "\\v")).toString());
                lines++;
            }
        }
        assertEquals(18, lines);
    }

    @Test
    public void rightStopsAfterTheSpacesOnWindowsAndAtTheWordsEndElsewhere() {
        assertEquals(List.of(6, 11), rightwards("hello world", true));
        assertEquals(List.of(5, 11), rightwards("hello world", false));
    }

    @Test
    public void punctuationGoesWithTheWordBeforeIt() {
        assertEquals(List.of(3, 4, 7, 8), rightwards("foo(bar)", false));
        assertEquals(List.of(5, 3, 0), leftwards("foo, bar"));
    }

    @Test
    public void windowsStopsAtMarksThatFollowASpace() {
        assertEquals(List.of(5, 9, 13), rightwards("word ... more", true));
    }

    @Test
    public void leftStopsAtEachWordsStart() {
        assertEquals(List.of(6, 0), leftwards("hello world"));
    }

    @Test
    public void aDoublePressTakesTheWordAndOnWindowsTheSpaceAfterIt() {
        assertArrayEquals(new int[] {0, 5}, PageWords.wordAt("can't stop", 2, false));
        assertArrayEquals(new int[] {0, 6}, PageWords.wordAt("can't stop", 2, true));
        assertArrayEquals(new int[] {6, 10}, PageWords.wordAt("can't stop", 10, true));
        assertArrayEquals(new int[] {0, 4}, PageWords.wordAt("3.14,x", 1, false));
    }
}
