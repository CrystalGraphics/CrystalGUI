package com.crystalgui.ui.box;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/** On the web's defaults a line and its baseline are on whole pixels, as Blink's are. */
public class WholePixelLinesTest {

    private static UIText line(boolean web) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 17px; align-self: flex-start; }"));
        UIElement holder = new UIElement();
        if (web) holder.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIText text = new UIText("Ag");
        holder.append(text);
        document.append(holder);
        document.update(400, 300);
        return text;
    }

    @Test
    public void onTheWebsDefaults() {
        UIText text = line(true);
        assertEquals(Math.round(text.box().height()), text.box().height(), 0.001f);
        assertEquals(Math.round(text.baseline(400)), text.baseline(400), 0.001f);
    }

    @Test
    public void todaysLinesKeepTheFontsOwnHeight() {
        float height = line(false).box().height();
        assertNotEquals(Math.round(height), height, 0.001f);
    }

    @Test
    public void pixelSnapNoneKeepsThemInAWebApp() {
        float fontsOwn = line(false).box().height();
        UIText text = line(true);
        UIDocument document = text.document();
        StyleSheet none = StyleSheet.parse("element { pixel-snap: none; }");

        document.styles().addStylesheet(none);
        document.update(400, 300);
        assertEquals("inherited by the text, and laid out again", fontsOwn, text.box().height(), 0.001f);

        document.styles().removeStylesheet(none);
        document.update(400, 300);
        assertEquals(Math.round(text.box().height()), text.box().height(), 0.001f);
    }
}
