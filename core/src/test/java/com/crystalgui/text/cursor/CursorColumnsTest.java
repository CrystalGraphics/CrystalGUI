package com.crystalgui.text.cursor;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CursorColumnsTest {

    @Test
    public void aCharacterThatWouldBreakTheLineIsDrawnAsASymbol() {
        CursorColumns.Line line = CursorColumns.expand("a\u000Bb\u000Cc\u0085d\u2028e\u2029f", 4);

        assertEquals("a\u240Bb\u240Cc\u2424d\u2424e\u2424f", line.display());
        assertEquals(10, line.displayIndexOf(10));
    }
}
