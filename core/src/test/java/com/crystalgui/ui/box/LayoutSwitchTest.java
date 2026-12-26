package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.TaffyStyle;

/** Flexbox sizes that hold in both of Taffy's layouts, and where {@link TaffyStyle#webLayout} tells them apart. */
public class LayoutSwitchTest {

    private static void layOut(String css, UIElement root) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.append(root);
        document.update(800f, 600f);
    }

    @Test
    public void percentageWidthResolvesAgainstAMinWidth() {
        UIElement window = new UIElement().addClass("w"), bar = new UIElement().addClass("bar"),
                button = new UIElement().addClass("button");
        window.append(bar.append(button));
        layOut(".w { position: absolute; min-width: 240px; } .bar { display: flex; flex-direction: row; width: 100%; }"
                + " .button { width: 160px; height: 40px; }", window);
        assertEquals(240f, window.box().width(), 0.5f);
        assertEquals(240f, bar.box().width(), 0.5f);
    }

    @Test
    public void zeroSizeKeepsPaddingAndBorder() {
        UIElement row = new UIElement(), thin = new UIElement().addClass("thin");
        row.append(thin);
        layOut(".thin { width: 0; height: 0; border: 1px solid red; padding: 0 0 4px; box-sizing: border-box; }", row);
        assertEquals(2f, thin.box().width(), 0.5f);
        assertEquals(6f, thin.box().height(), 0.5f);
    }

    @Test
    public void onlyOutOfFlowChildrenLeaveTodaysContainerEmpty() {
        assertEquals(0f, widthAroundAnAbsoluteChild(), 0.5f);
        TaffyStyle.webLayoutByDefault = true;
        try {
            assertEquals(800f, widthAroundAnAbsoluteChild(), 0.5f);
        } finally {
            TaffyStyle.webLayoutByDefault = false;
        }
    }

    private static float widthAroundAnAbsoluteChild() {
        UIElement box = new UIElement(), child = new UIElement().addClass("a");
        box.append(child);
        layOut(".a { position: absolute; width: 10px; height: 10px; }", box);
        return box.box().width();
    }
}
