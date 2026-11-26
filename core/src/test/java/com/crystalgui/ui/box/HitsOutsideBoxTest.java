package com.crystalgui.ui.box;

import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.TaffyPosition;

/** An element whose area is not its box (an image map's) takes the pointer there, over what is under it. */
public class HitsOutsideBoxTest extends UiDocumentTestBase {

    @Test
    public void anAreaTakesThePointerOutsideItsBox() {
        assertAreaHit(false);
    }

    /** Positioned, it is hit from its stacking context's lists, past the ink cull that skips what paints elsewhere. */
    @Test
    public void aPositionedAreaTakesThePointerOutsideItsInk() {
        assertAreaHit(true);
    }

    private void assertAreaHit(boolean positioned) {
        UIElement root = new UIElement().layout(l -> l.width(200).height(200));
        UIElement under = new UIElement().layout(l -> l.width(200).height(200));
        // A 10 x 10 hotspot whose area is the right half of the root
        UIElement area = new UIElement() {
            @Override
            public boolean hitsOutsideBox(float worldX, float worldY) {
                return worldX >= 100f && worldX < 200f && worldY >= 0f && worldY < 200f;
            }
        }.layout(l -> {
            l.width(10).height(10);
            if (positioned) l.positionType(TaffyPosition.ABSOLUTE);
        });
        under.append(area);
        root.append(under);
        document.append(root);
        frame();

        assertSame("its own box", area, document.boxes().hitTest(5f, 5f).node());
        assertSame("its area", area, document.boxes().hitTest(150f, 150f).node());
        assertSame("neither: what is under it", under, document.boxes().hitTest(50f, 150f).node());
    }
}
