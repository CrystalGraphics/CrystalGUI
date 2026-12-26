package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class VerticalTextTest {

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
