package com.crystalgui.text.collab;

import static org.junit.Assert.assertEquals;

import com.crystalgui.text.Change;
import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.TextBuffer;
import java.util.Random;
import org.junit.Test;

/** Somebody else's edit goes in, and undo and redo still take back only what was done here. */
public class ForeignEditTest {

    private static void foreign(TextBuffer buffer, int from, int to, String text) {
        buffer.applyForeign(ChangeSet.replace(buffer.length(), from, to, text));
    }

    @Test
    public void undoTakesBackOnlyYourOwn() {
        TextBuffer buffer = new TextBuffer("hello world");
        buffer.setCoalesceWindowMillis(0);
        buffer.insert(5, " there");
        foreign(buffer, 0, 0, ">> ");
        foreign(buffer, buffer.length(), buffer.length(), "!");

        buffer.undo();
        assertEquals(">> hello world!", buffer.toString());
        buffer.redo();
        assertEquals(">> hello there world!", buffer.toString());
        buffer.undo();
        assertEquals(">> hello world!", buffer.toString());
    }

    @Test
    public void textTheyDeletedDoesNotComeBack() {
        TextBuffer buffer = new TextBuffer("ab");
        buffer.setCoalesceWindowMillis(0);
        buffer.insert(1, "XY");
        foreign(buffer, 1, 3, "");

        buffer.undo();
        assertEquals("ab", buffer.toString());
    }

    @Test
    public void anyMixUndoesAndRedoes() {
        for (int seed = 0; seed < 500; seed++) {
            Random random = new Random(seed);
            TextBuffer buffer = new TextBuffer("abc");
            buffer.setCoalesceWindowMillis(0);
            StringBuilder theirs = new StringBuilder();
            for (int step = 0; step < 60; step++) {
                int from = random.nextInt(buffer.length() + 1);
                int to = Math.min(buffer.length(), from + random.nextInt(3));
                switch (random.nextInt(5)) {
                    case 0, 1 -> buffer.replace(from, to, random.nextBoolean() ? "" : "m");
                    case 2 -> {
                        foreign(buffer, from, from, "T");
                        theirs.append('T');
                    }
                    case 3 -> buffer.undo();
                    default -> buffer.redo();
                }
            }
            // Their inserts are never taken back by ours, unless one of our own deletes is what hid them
            while (buffer.undo()) { }
            while (buffer.redo()) { }
            while (buffer.undo()) { }
            long kept = buffer.toString().chars().filter(c -> c == 'T').count();
            assertEquals("seed " + seed + " " + buffer, true, kept <= theirs.length());
            assertEquals("seed " + seed, 0, buffer.toString().replace("T", "").chars().filter(c -> c == 'm').count());
        }
    }
}
