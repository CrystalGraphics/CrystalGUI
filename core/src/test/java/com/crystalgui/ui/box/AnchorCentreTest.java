package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AnchorCentreTest {
    @Test
    public void anAbsoluteBoxIsCentredOnItsAnchor() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("#anchor { anchor-name: --a; position: absolute; left: 40px;"
                + " top: 30px; width: 40px; height: 20px; }"
                + " #tip { position-anchor: --a; position: absolute; top: 60px; width: 10px; height: 10px;"
                + " justify-self: anchor-center; }"));
        UIElement anchor = new UIElement().setId("anchor"), tip = new UIElement().setId("tip");
        document.append(anchor);
        document.append(tip);
        document.update(200f, 100f);
        assertEquals(55f, tip.box().x(), 0.01f);
        assertEquals(60f, tip.box().y(), 0.01f);
    }
}
