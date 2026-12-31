package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;

/** The glass of a popup in an application's document, and of what it holds, is the shell's to draw. */
public class PopupLayerGlassTest extends UiDocumentTestBase {

    @Test
    public void glassInsideAPopupIsDrawnByTheShellOverThePopupsOwn() {
        UIDocument application = new UIDocument();
        application.styles().addStylesheet(StyleSheet.parse(PopupLayer.SHEET
                + ".card { position: absolute; left: 10px; top: 10px; width: 200px; height: 100px; backdrop-filter: blur(8px); }"
                + ".pane { margin: 20px; width: 160px; height: 30px; backdrop-filter: brightness(1.6); }"));
        PopupLayer layer = new PopupLayer();
        application.useTopLayer(layer);
        Popover card = new Popover();
        card.addClass("card");
        UIElement pane = new UIElement().addClass("pane");
        card.append(pane);
        application.addOverlay(card, null);
        card.showAt(10, 10, null);
        for (int pass = 0; pass < 2; pass++) {
            application.frame(0.016f, 800, 600);
            layer.committed();
        }

        List<PopupLayer.Glass> glass = layer.glass();
        assertEquals(2, glass.size());
        assertEquals("the popup's own first, so the pane reads it", 8f, glass.get(0).filter().blur(), 0.001f);
        assertEquals(30f, glass.get(1).x0(), 0.001f);
        assertEquals(190f, glass.get(1).x1(), 0.001f);
        assertTrue("left out of the picture", pane.isBackdropBehind() && card.isBackdropBehind());

        pane.removeClass("pane");
        application.frame(0.016f, 800, 600);
        layer.committed();
        assertEquals(1, layer.glass().size());
    }
}
