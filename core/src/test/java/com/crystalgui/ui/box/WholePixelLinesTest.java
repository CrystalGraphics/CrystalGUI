package com.crystalgui.ui.box;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** A line and its baseline are on whole pixels, as Blink's are, unless {@code pixel-snap: none}. */
public class WholePixelLinesTest {

    private static UIText line() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 17px; align-self: flex-start; }"));
        UIElement holder = new UIElement();
        UIText text = new UIText("Ag");
        holder.append(text);
        document.append(holder);
        document.update(400, 300);
        return text;
    }

    @Test
    public void linesAreOnWholePixels() {
        UIText text = line();
        assertEquals(Math.round(text.box().height()), text.box().height(), 0.001f);
        assertEquals(Math.round(text.baseline(400)), text.baseline(400), 0.001f);
    }

    @Test
    public void pixelSnapNoneKeepsTheFontsOwnHeight() {
        UIText text = line();
        UIDocument document = text.document();
        StyleSheet none = StyleSheet.parse("element { pixel-snap: none; }");

        document.styles().addStylesheet(none);
        document.update(400, 300);
        float fontsOwn = text.box().height();
        assertNotEquals("inherited by the text, and laid out again", Math.round(fontsOwn), fontsOwn, 0.001f);

        document.styles().removeStylesheet(none);
        document.update(400, 300);
        assertEquals(Math.round(text.box().height()), text.box().height(), 0.001f);
    }

    @Test
    public void theBuiltInStylesLeaveVectorsUnsnapped() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        UIElement icon = new UIElement();
        document.append(icon);
        document.update(400, 300);
        assertFalse(icon.getStyle().wholeVectors());
        assertTrue("boxes still snap", icon.getStyle().wholePixels());
    }
}
