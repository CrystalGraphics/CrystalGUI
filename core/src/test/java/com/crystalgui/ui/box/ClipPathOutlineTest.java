package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code clip-path: path()}: SVG path data in the box's pixels, one outline or several. */
public class ClipPathOutlineTest extends UiDocumentTestBase {

    /** A square with a square hole; the second outline is relative, so its case matters. */
    private static final String RING = "M0 0H100V100H0Z M30 30h40v40h-40z";

    @Test
    public void thePressFollowsTheOutlinesAndTheHole() {
        document.styles().addStylesheet(StyleSheet.parse(".ring { width: 100px; height: 100px; "
                + "clip-path: path(evenodd, \"" + RING + "\"); }"));
        UIElement ring = new UIElement().addClass("ring");
        document.append(ring);
        document.update(400, 300);
        assertSame(ring, document.boxes().hitTest(10f, 10f).node());
        assertSame(ring, document.boxes().hitTest(29f, 65f).node());      // each outline closes on itself
        assertNotSame(ring, document.boxes().hitTest(50f, 50f).node());
        assertNotSame(ring, document.boxes().hitTest(110f, 50f).node());
    }

    @Test
    public void itReadsAndWritesBackWithItsCase() {
        ClipPath path = ClipPath.parse("PATH( \"M0 0 l10 0 l0 10 z\" )");
        assertEquals("path(\"M0 0 l10 0 l0 10 z\")", path.toString());
        assertEquals(path, ClipPath.parse(path.toString()));
        assertEquals(1, path.polygon().outlines().size());
        assertEquals(2, ClipPath.parse("path(\"" + RING + "\")").polygon().outlines().size());
        assertNull(ClipPath.parse("path(M0 0 L10 10)"));
        assertNull(ClipPath.parse("path(sideways, \"M0 0 L10 10 L0 10\")"));
    }
}
