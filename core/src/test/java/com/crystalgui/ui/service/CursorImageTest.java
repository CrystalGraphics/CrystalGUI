package com.crystalgui.ui.service;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.cursor.CursorImages;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** CSS {@code cursor: url()}: what it parses to, and the picture the pointer gets. */
public class CursorImageTest extends UiDocumentTestBase {

    /** 4 x 3, every pixel red at half alpha. */
    private static final String SMALL = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAAQAAAADCAYAAAC09K7GAAAAEklEQVR42mP4z8DQgIwZCAoAANL+EfXC3p6bAAAAAElFTkSuQmCC";
    /** 129 x 1: one too wide to be a cursor. */
    private static final String LARGE = "data:image/png;base64,"
            + "iVBORw0KGgoAAAANSUhEUgAAAIEAAAABCAYAAAD5EM2IAAAAEUlEQVR42mP4z8DQMIpHNgYATu7BAFABeGgAAAAASUVORK5CYII=";

    private UIElement over(String css) {
        document.styles().addStylesheet(StyleSheet.parse("#a { " + css + " }"));
        UIElement a = at("a", 0, 0, 50, 50);
        document.append(a);
        frame();
        move(10, 10);
        frame();
        return a;
    }

    @Test
    public void theShorthandSetsBoth() {
        UIElement a = over("cursor: url(mymod:a.png) 6 2, url('mymod:b.png'), pointer;");
        assertEquals(Cursor.POINTER, a.computedStyle().get(StylePropertyRegistry.CURSOR));
        CursorImages images = a.computedStyle().get(StylePropertyRegistry.CURSOR_IMAGE);
        assertEquals(2, images.pictures().size());
        assertEquals(6, images.pictures().get(0).hotspotX());
        assertEquals(2, images.pictures().get(0).hotspotY());
        assertEquals("mymod:b.png", images.pictures().get(1).path());
        assertEquals(images, CursorImages.parse(images.write()));
    }

    @Test
    public void aKeywordAloneTakesInheritedPicturesAway() {
        document.styles().addStylesheet(StyleSheet.parse(
                "#outer { cursor: url(mymod:a.png), pointer; } #inner { cursor: text; }"));
        UIElement outer = at("outer", 0, 0, 50, 50), inner = at("inner", 0, 0, 20, 20);
        outer.append(inner);
        document.append(outer);
        frame();
        assertEquals(CursorImages.NONE, inner.computedStyle().get(StylePropertyRegistry.CURSOR_IMAGE));
    }

    @Test
    public void whatIsNotACursor() {
        for (String bad : new String[] {"url(mymod:a.png)", "url(mymod:a.png) 4, pointer", "mymod:a.png, pointer",
                "url(mymod:a.svg), pointer", "url(mymod:a.png) x y, pointer", "pointer, url(mymod:a.png)"}) {
            assertEquals(bad, 0, StyleSheet.parse(".a { cursor: " + bad + "; }").getRules().size());
        }
    }

    @Test
    public void thePointerGetsThePicture() {
        over("cursor: url(" + SMALL + ") 2 1, crosshair;");
        assertEquals(Cursor.CROSSHAIR, document.input().currentCursor());
        CgCursorService.Image image = document.input().currentCursorImage();
        assertNotNull(image);
        assertEquals(4, image.width());
        assertEquals(3, image.height());
        assertEquals(2, image.hotspotX());
        assertEquals(1, image.hotspotY());
        int[] red = new int[12];
        java.util.Arrays.fill(red, 0x80FF0000);
        assertArrayEquals(red, image.argb());
        // The same picture is the same object, so a still pointer shows it once
        frame();
        assertSame(image, document.input().currentCursorImage());
        move(80, 80);
        frame();
        assertNull(document.input().currentCursorImage());
    }

    @Test
    public void aHotspotOutsideIsMovedInside() {
        over("cursor: url(" + SMALL + ") 40 -3, default;");
        CgCursorService.Image image = document.input().currentCursorImage();
        assertEquals(3, image.hotspotX());
        assertEquals(0, image.hotspotY());
    }

    @Test
    public void oneThatCannotBeShownFallsToTheNext() {
        over("cursor: url(mymod:missing.png), url(" + LARGE + "), url(" + SMALL + "), pointer;");
        assertEquals(4, document.input().currentCursorImage().width());
    }

    @Test
    public void noneThatCanBeShownLeavesTheKeyword() {
        over("cursor: url(mymod:missing.png), url(" + LARGE + "), pointer;");
        assertEquals(Cursor.POINTER, document.input().currentCursor());
        assertNull(document.input().currentCursorImage());
    }

    @Test
    public void anOverrideShowsItsKeywordAlone() {
        over("cursor: url(" + SMALL + "), pointer;");
        document.input().setCursorOverride(Cursor.GRABBING);
        frame();
        assertEquals(Cursor.GRABBING, document.input().currentCursor());
        assertNull(document.input().currentCursorImage());
    }
}
