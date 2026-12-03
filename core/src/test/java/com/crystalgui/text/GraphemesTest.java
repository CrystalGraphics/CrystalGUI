package com.crystalgui.text;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** What a caret steps over, as VS Code steps it. */
public class GraphemesTest {

    private static final String FAMILY = "👨‍👩‍👧";   // man ZWJ woman ZWJ girl
    private static final String THUMBS_DARK = "👍🏿";                      // thumbs up, darkest skin
    private static final String FLAG_US = "🇺🇸";
    private static final String KEYCAP_HASH = "#️⃣";
    private static final String E_ACUTE = "é";                                          // e and a combining acute
    private static final String HANGUL_GA = "가";                                   // jamo L and V

    @Test
    public void eachClusterIsOneStepEitherWay() {
        for (String cluster : new String[]{FAMILY, THUMBS_DARK, FLAG_US, KEYCAP_HASH, E_ACUTE, HANGUL_GA, "\r\n"}) {
            String text = "a" + cluster + "b";
            int start = 1, end = 1 + cluster.length();
            assertEquals("right over " + cluster, end, Graphemes.next(text, start));
            assertEquals("left over " + cluster, start, Graphemes.previous(text, end));
        }
    }

    @Test
    public void plainTextStepsOneCharacter() {
        assertEquals(1, Graphemes.next("ab", 0));
        assertEquals(1, Graphemes.previous("ab", 2));
        assertEquals(2, Graphemes.next("ab", 2));
        assertEquals(0, Graphemes.previous("ab", 0));
        assertEquals("a lone surrogate pair is one step", 2, Graphemes.next("😭", 0));
    }

    @Test
    public void backspaceTakesTheLastEmojiOfASequence() {
        String text = "x" + FAMILY;
        int afterWoman = text.length() - "‍👧".length();
        assertEquals("the girl and the joiner before her", afterWoman, Graphemes.leftDeleteOffset(text, text.length()));
        assertEquals("a skin tone goes with its emoji", 1, Graphemes.leftDeleteOffset("x" + THUMBS_DARK, 1 + THUMBS_DARK.length()));
        assertEquals("an accent goes before its letter", 1, Graphemes.leftDeleteOffset(E_ACUTE, 2));
        assertEquals(1, Graphemes.leftDeleteOffset("ab", 2));
        assertEquals(0, Graphemes.leftDeleteOffset("ab", 0));
    }
}
