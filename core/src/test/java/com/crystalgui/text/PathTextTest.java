package com.crystalgui.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.text.layout.CgWebLineBreaks;
import java.util.Arrays;
import org.junit.Test;

public class PathTextTest {

    @Test
    public void aPathGetsABreakAfterEachFolder() {
        assertEquals("/\u200Bhome/\u200Bme//\u200Ba.txt", PathText.breakable("/home/me//a.txt"));
        assertEquals("C:\\\u200BUsers\\\u200Bme/", PathText.breakable("C:\\Users\\me/"));
    }

    @Test
    public void textWithoutOneIsItself() {
        String plain = "Saved";
        assertSame(plain, PathText.breakable(plain));
    }

    @Test
    public void layoutMayWrapThere() {
        String shown = PathText.breakable("assets/textures");
        int[] breaks = CgWebLineBreaks.opportunities(shown);
        assertTrue(Arrays.binarySearch(breaks, "assets/\u200B".length()) >= 0);
    }
}
