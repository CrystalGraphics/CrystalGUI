package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import org.junit.Test;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.MaskClip;
import com.crystalgui.style.property.visual.MaskMode;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** What the {@code mask} and {@code mask-border} shorthands set. */
public class MaskValueTest extends UiDocumentTestBase {

    private UIElement styled(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".a { " + css + " }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        document.update(400, 300);
        return a;
    }

    private static <T> T of(UIElement element, StyleProperty<T> property) {
        return element.computedStyle().get(property);
    }

    @Test
    public void theShorthandReadsEveryPart() {
        UIElement a = styled("mask: linear-gradient(black, white) left 10px top 5px / 20px 20px space round"
                + " content-box no-clip luminance;");
        assertEquals(BoxOrigin.CONTENT_BOX, of(a, StylePropertyRegistry.MASK_ORIGIN).at(0));
        assertEquals(MaskClip.NO_CLIP, of(a, StylePropertyRegistry.MASK_CLIP).at(0));
        assertEquals(MaskMode.LUMINANCE, of(a, StylePropertyRegistry.MASK_MODE).at(0));
        assertEquals("space round", of(a, StylePropertyRegistry.MASK_REPEAT).at(0).toString());
    }

    @Test
    public void oneBoxIsTheOriginAndTheClip() {
        UIElement a = styled("mask: linear-gradient(black, white) fill-box;");
        assertEquals(BoxOrigin.CONTENT_BOX, of(a, StylePropertyRegistry.MASK_ORIGIN).at(0));
        assertEquals(MaskClip.CONTENT_BOX, of(a, StylePropertyRegistry.MASK_CLIP).at(0));
    }

    @Test
    public void maskBorderIsReadAsBorderImageIs() {
        UIElement a = styled("mask-border: linear-gradient(black, white) 30 / 10px / 2px round luminance;");
        assertEquals(MaskMode.LUMINANCE, of(a, StylePropertyRegistry.MASK_BORDER_MODE));
        assertEquals("round", StylePropertyRegistry.MASK_BORDER_REPEAT.write(
                of(a, StylePropertyRegistry.MASK_BORDER_REPEAT)).split(" ")[0]);
        assertNotEquals(StylePropertyRegistry.MASK_BORDER_SOURCE.initialValue,
                of(a, StylePropertyRegistry.MASK_BORDER_SOURCE));
    }
}
