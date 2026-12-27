package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class VerticalTextTest {

    @Test
    public void aPointDownAVerticalLineIsAlongIt() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                "text { writing-mode: vertical-rl; font-size: 20px; align-self: flex-start; }"));
        UIText text = new UIText("mmmm");
        document.append(text);
        document.update(400, 300);
        // The first line of vertical-rl is at the right
        float x = text.box().width() - 13f, height = text.box().height();
        assertEquals(0, text.caretAt(x, 1f));
        assertEquals(2, text.caretAt(x, height / 2f));
        assertEquals(4, text.caretAt(x, height - 1f));
        assertEquals(3, text.offsetAt(x, height - 4f));
    }

    @Test
    public void textOrientationReachesTheShaper() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                "text { writing-mode: vertical-rl; font-size: 20px; align-self: flex-start; }"
                        + " .up { text-orientation: upright; } .tall { height: 200px; }"));
        UIText text = new UIText("mmmm");
        UIElement holder = new UIElement().addClass("tall");
        holder.append(text);
        document.append(holder);
        document.update(400, 300);
        float sideways = text.box().height();
        text.addClass("up");
        document.update(400, 300);
        // Stood upright, each letter advances by about the line it would take, not by its width
        assertEquals(104f, text.box().height(), 4f);
        assertEquals(69f, sideways, 4f);
    }
}
