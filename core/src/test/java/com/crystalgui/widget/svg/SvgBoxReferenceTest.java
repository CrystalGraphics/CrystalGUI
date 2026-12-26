package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.BoxReference;
import com.crystalgui.ui.dom.UIElement;

/** A box's {@code url(#id)} naming an svg's clipPath and filter. */
public class SvgBoxReferenceTest extends UiDocumentTestBase {

    private UIElement card(String css) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("#card { width: 100px; height: 100px; " + css + " }"));
        document.append(SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' width='0' height='0'>"
                + "<clipPath id='half'><rect width='50' height='100'/></clipPath>"
                + "<filter id='soft'><feGaussianBlur stdDeviation='2'/></filter></svg>"));
        UIElement card = at("card", 0, 0, 100, 100);
        document.append(card);
        frame();
        return card;
    }

    @Test
    public void aClipPathReferenceCutsWhatAPointerHits() {
        UIElement card = card("clip-path: url(#half);");
        float x = card.box().x(), y = card.box().y();
        assertEquals(card, hit(x + 10, y + 10));
        assertNotEquals(card, hit(x + 80, y + 10));
        CgVectorPath outline = BoxReference.named(card, "half").clip(100f, 100f);
        assertEquals(50f, outline.maxX(), 0f);
    }

    @Test
    public void aFilterReferenceCompilesTheSvgsFilter() {
        UIElement card = card("filter: url(#soft);");
        assertNotEquals(CgFilter.NONE, BoxReference.named(card, "soft").filter(100f, 100f));
        assertEquals("a clipPath is no filter", CgFilter.NONE, BoxReference.named(card, "half").filter(100f, 100f));
        assertNull(BoxReference.named(card, "soft").clip(100f, 100f));
        assertNotNull(card.box());
        assertNull(BoxReference.named(card, "nothing"));
    }
}
