package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import org.junit.Test;

/** CSS {@code image-rendering}: its keywords, its initial value, and that it inherits. */
public class ImageRenderingTest extends UiDocumentTestBase {

    @Test
    public void everyKeywordParsesAndAutoFiltersOnlyWhatIsShrunk() {
        String[] keywords = {"auto", "smooth", "high-quality", "crisp-edges", "pixelated"};
        StringBuilder css = new StringBuilder();
        UIElement root = new UIElement();
        document.append(root);
        UIElement[] elements = new UIElement[keywords.length];
        for (int i = 0; i < keywords.length; i++) {
            css.append(".k").append(i).append(" { image-rendering: ").append(keywords[i]).append("; }\n");
            elements[i] = new UIElement().addClass("k" + i);
            root.append(elements[i]);
        }
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        frame();
        ImageRendering[] expected = ImageRendering.values();
        for (int i = 0; i < keywords.length; i++) {
            assertEquals(keywords[i], expected[i], rendering(elements[i]));
        }
        assertFalse("auto stays sharp: pixel art", ImageRendering.AUTO.smooth(false));
        assertTrue("auto filters a shrunk picture", ImageRendering.AUTO.smooth(true));
        assertTrue(ImageRendering.SMOOTH.smooth(false));
        assertTrue(ImageRendering.HIGH_QUALITY.smooth(false));
        assertFalse(ImageRendering.PIXELATED.smooth(true));
        assertFalse(ImageRendering.CRISP_EDGES.smooth(true));
    }

    @Test
    public void itStartsAtAutoAndInherits() {
        UIElement parent = new UIElement().addClass("art"), child = new UIElement(), other = new UIElement();
        parent.append(child);
        document.append(parent);
        document.append(other);
        document.styles().addStylesheet(StyleSheet.parse(".art { image-rendering: smooth; }"));
        frame();
        assertEquals(ImageRendering.AUTO, rendering(other));
        assertEquals("inherited from .art", ImageRendering.SMOOTH, rendering(child));
    }

    private static ImageRendering rendering(UIElement e) {
        return e.computedStyle().get(StylePropertyRegistry.IMAGE_RENDERING);
    }
}
