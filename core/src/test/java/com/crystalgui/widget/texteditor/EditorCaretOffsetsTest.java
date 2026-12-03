package com.crystalgui.widget.texteditor;

import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgSystemFonts;
import org.junit.After;
import org.junit.Test;

import java.io.InputStream;
import java.util.List;
import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Where the caret is drawn before each character, on a line whose emoji are a fallback font's run of their own. */
public class EditorCaretOffsetsTest {

    private CgFont plex;

    @After
    public void dispose() {
        if (plex != null) plex.dispose();
    }

    @Test
    public void everyEmojiAfterTheRowsOwnTextHasItsOwnCaretPosition() throws Exception {
        try (InputStream in = EditorCaretOffsetsTest.class.getResourceAsStream("/assets/crystalgui/ui/fonts/IBMPlexSans.ttf")) {
            plex = CgFont.load(in.readAllBytes(), "plex", CgFontStyle.REGULAR, 20);
        }
        CgFontFamily family = CgFontFamily.of(plex).withFallback(CgSystemFonts.of(List.of()).fallback(Locale.ROOT));
        String prefix = " * ";
        String text = prefix + new String(new int[] {0x1F198, 0x1F49A, 0x1F600, 0x1F923, 0x1F605}, 0, 5);

        float[] xs = TextEditor.caretOffsets(text, family);
        float step = xs[prefix.length() + 2] - xs[prefix.length()];
        assertTrue("an emoji has width: " + step, step > 5f);
        for (int emoji = 0; emoji < 5; emoji++) {
            int at = prefix.length() + emoji * 2;
            assertEquals("before emoji " + emoji, xs[prefix.length()] + emoji * step, xs[at], 0.01f);
            assertEquals("inside it, its own leading edge", xs[at], xs[at + 1], 0.01f);
        }
        assertEquals("the end, after the last", xs[prefix.length()] + 5 * step, xs[text.length()], 0.01f);
    }
}
