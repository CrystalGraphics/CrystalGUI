package com.crystalgui.ui.service;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A popup easing through fractional sizes keeps still along the edge held to its anchor. */
public class PlacedEdgeTest {

    private final UIDocument document = new UIDocument();
    private final UIElement popup = new UIElement();

    @Test
    public void aPopupAboveItsAnchorKeepsItsBottomAndRightStill() {
        document.append(popup);
        for (float size : new float[] {100.3f, 101.7f, 133.5f, 90.9f}) {
            document.styles().addStylesheet(StyleSheet.parse(
                    "element { position: absolute; width: " + size + "px; height: " + size + "px; }"));
            document.update(800, 600);
            AnchoredPlacement.placeInRect(popup, new AnchoredPlacement.Rect(500.4f, 400.6f, 30f, 20f),
                    AnchoredPlacement.Side.TOP, 6f, AnchoredPlacement.CrossAlign.END);
            document.update(800, 600);
            assertEquals("bottom at " + size, 395f, popup.box().y() + popup.box().height(), 0.001f);
            assertEquals("right at " + size, 530f, popup.box().x() + popup.box().width(), 0.001f);
        }
    }
}
