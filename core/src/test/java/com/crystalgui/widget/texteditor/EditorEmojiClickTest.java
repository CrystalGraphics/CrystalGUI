package com.crystalgui.widget.texteditor;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Set;
import java.util.TreeSet;

/** A click anywhere along a line lands at a grapheme's edge, never inside an emoji or a family of them. */
public class EditorEmojiClickTest extends EditorTestBase {

    @Test
    public void aClickNeverLandsInsideAnEmoji() {
        String family = new String(new int[] {0x1F468, 0x200D, 0x1F469, 0x200D, 0x1F467}, 0, 5);  // man, woman, girl
        String text = "a" + family + "b";
        build(text);
        settle();
        editor.updateWindow();
        settle();

        float scale = document.styles().layoutZoom();
        float y = editor.box().y() + 2f;
        Set<Integer> landed = new TreeSet<>();
        for (float x = editor.box().x(); x < editor.box().x() + editor.box().width(); x += 0.5f) {
            landed.add(editor.offsetAt(x * scale, y * scale));
        }
        int end = 1 + family.length();
        Set<Integer> edges = Set.of(0, 1, end, text.length());
        assertTrue("landed at " + landed + ", edges are " + edges, edges.containsAll(landed));
        assertTrue("both sides of the family were reachable: " + landed, landed.contains(1) && landed.contains(end));
    }
}
