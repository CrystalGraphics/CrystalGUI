package com.crystalgui.widget.overlay;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.AnchoredPlacement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A tooltip's arrow points at its anchor's middle from whichever side the tooltip landed on. */
public class TooltipArrowTest extends UiDocumentTestBase {

    private Tooltip tip;
    private UIElement anchor;

    private void open(float x, float y, AnchoredPlacement.Side side) {
        withDefaultStyles();
        anchor = new UIElement().layout(l -> l.width(40).height(40).marginLeft(x).marginTop(y));
        UIElement root = new UIElement().layout(l -> l.width(600).height(400));
        root.append(anchor);
        document.append(root);
        frame();
        tip = Tooltip.attach(anchor, "Pakacord!").setSide(side).setArrow(true).setGap(6f);
        tip.showFor(anchor);
        for (int i = 0; i < 4; i++) frame();
    }

    /** The arrow's centre, which sits on the edge it comes out of. */
    private float[] arrow() {
        Box box = part(tip, Tooltip.ARROW_PART).box();
        return new float[] {box.worldX() + box.width() / 2f, box.worldY() + box.height() / 2f};
    }

    @Test
    public void besideItsAnchorItPointsAtTheMiddle() {
        open(20, 100, AnchoredPlacement.Side.RIGHT);
        Box box = tip.box(), at = anchor.box();
        assertEquals("past the anchor by the gap and the arrow", at.worldX() + 40 + 6 + 12, box.worldX(), 1f);
        assertEquals("on the left edge", box.worldX(), arrow()[0], 1f);
        assertEquals("level with the anchor", at.worldY() + 20, arrow()[1], 1f);
        var style = tip.getStyle().computed();
        assertEquals("the colour it fills with", 0xFF2B2D30, (int) style.get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals("the border it strokes", 2f, box.border().left, 0.01f);
        assertEquals(0xFF43454A, style.argb(StylePropertyRegistry.BORDER_LEFT_COLOR));
    }

    @Test
    public void flippedItMovesToTheOtherEdge() {
        open(590 - 40, 100, AnchoredPlacement.Side.RIGHT);
        document.layout(600, 400);
        for (int i = 0; i < 3; i++) document.frame(0.016f, 600, 400);
        Box box = tip.box();
        assertEquals("on the right edge", box.worldX() + box.width(), arrow()[0], 1f);
    }

    @Test
    public void belowAnAnchorAtTheEdgeItStaysOnTheAnchor() {
        open(0, 100, AnchoredPlacement.Side.BOTTOM);
        tip.setText("a tooltip far wider than the little thing it names");
        for (int i = 0; i < 4; i++) frame();
        Box box = tip.box(), at = anchor.box();
        assertEquals("pushed in from the edge", at.worldX(), box.worldX(), 1f);
        assertEquals("on the top edge", box.worldY(), arrow()[1], 1f);
        assertEquals("as near the anchor's middle as the corner lets it", box.worldX() + 8 + 16, arrow()[0], 1f);
    }

    @Test
    public void belowAnAnchorItIsCentredOnIt() {
        open(280, 100, AnchoredPlacement.Side.BOTTOM);
        Box box = tip.box(), at = anchor.box();
        assertEquals(at.worldX() + 20, box.worldX() + box.width() / 2f, 1f);
        assertEquals(at.worldX() + 20, arrow()[0], 1f);
    }

    @Test
    public void theMiddleStaysOffTheCorners() {
        assertEquals(50f, TooltipArrow.middle(40, 20, 100, 30, 8), 0.001f);
        assertEquals("anchor past the start", 8 + 15, TooltipArrow.middle(-30, 20, 100, 30, 8), 0.001f);
        assertEquals("anchor past the end", 100 - 8 - 15, TooltipArrow.middle(200, 20, 100, 30, 8), 0.001f);
        assertEquals("too short for the padding", 17f, TooltipArrow.middle(0, 4, 34, 30, 8), 1.001f);
    }
}
