package com.crystalgui.ui.dom;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class GeneratedPicturesTest {
    private static UIElement before(String content) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("#a::before { content: " + content + "; }"));
        UIElement host = new UIElement().setId("a");
        document.append(host);
        document.update(200f, 100f);
        return (UIElement) host.composedChildren().iterator().next();
    }

    @Test
    public void imageSetIsAPicture() {
        assertTrue(before("image-set(url(a.png) 1x)") instanceof UIImage);
    }

    @Test
    public void aPictureBesideTextIsARowOfBoth() {
        UIElement row = before("url(a.png) \"40\"");
        assertTrue(row.children().get(0) instanceof UIImage);
        assertEquals("40", ((UIText) row.children().get(1)).getText());
    }
}
