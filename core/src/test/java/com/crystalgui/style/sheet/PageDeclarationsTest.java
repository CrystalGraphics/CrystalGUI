package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.svg.SvgElement;
import org.junit.Test;

public class PageDeclarationsTest {

    private static StyleSheet face(String family, String file, String name) {
        return StyleSheet.parse("@font-face { font-family: " + family + "; src: url(\"mymod:" + file + "\"); }", name);
    }

    private static int faces(UIDocument page, String family) {
        try (UIDocument.Running ignored = page.makeCurrent()) {
            return FontFaces.family(family).size();
        }
    }

    @Test
    public void aDocumentsFacesAreItsOwn() {
        UIDocument a = new UIDocument(), b = new UIDocument();
        a.styles().addStylesheet(face("Pages", "a.ttf", "test:page-a"));
        b.styles().addStylesheet(face("Pages", "b.ttf", "test:page-b"));
        assertEquals(1, faces(a, "Pages"));
        assertEquals("outside any document every face is seen", 2, FontFaces.family("Pages").size());
    }

    @Test
    public void aSheetInNoDocumentIsSeenByAll() {
        face("Registered", "r.ttf", "test:registered");
        assertEquals(1, faces(new UIDocument(), "Registered"));
    }

    @Test
    public void theBuiltInFontsAreEveryDocuments() {
        new UIDocument().styles().addStylesheet(StyleSheet.DEFAULT);
        assertTrue(faces(new UIDocument(), "IBM Plex Sans") > 0);
    }

    @Test
    public void removingASheetDoesNotGiveItsFacesAway() {
        UIDocument a = new UIDocument();
        StyleSheet sheet = face("Removed", "a.ttf", "test:removed");
        a.styles().addStylesheet(sheet);
        a.styles().removeStylesheet(sheet);
        assertEquals(0, faces(a, "Removed"));
        assertEquals(0, faces(new UIDocument(), "Removed"));
    }

    @Test
    public void twoDrawingsKeepTheirOwnFaces() {
        UIDocument a = new UIDocument(), b = new UIDocument();
        a.append(SvgElement.parse(drawing("a.ttf")));
        b.append(SvgElement.parse(drawing("b.ttf")));
        assertEquals(1, faces(a, "Drawn"));
        assertEquals(1, faces(b, "Drawn"));
    }

    private static String drawing(String file) {
        return "<svg xmlns=\"http://www.w3.org/2000/svg\"><style>"
                + "@font-face { font-family: Drawn; src: url(\"mymod:" + file + "\"); }</style></svg>";
    }
}
