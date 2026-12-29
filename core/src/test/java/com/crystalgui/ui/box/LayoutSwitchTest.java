package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.UIImage;

/** Sizes where flexbox, block and grid layout meet. */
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
    public void anOutOfFlowChildLeavesABlockAsWideAsItsContainer() {
        UIElement box = new UIElement(), child = new UIElement().addClass("a");
        box.append(child);
        layOut(".a { position: absolute; width: 10px; height: 10px; }", box);
        assertEquals(800f, box.box().width(), 0.5f);
    }

    @Test
    public void anAbsoluteChildPlacedByInsetsAddsNothingToAStaticParentsScroll() {
        UIElement holder = new UIElement().addClass("h"), page = new UIElement().addClass("p"),
                fill = new UIElement().addClass("fill"), corner = new UIElement().addClass("corner");
        holder.append(page.append(fill, corner));
        layOut(".h { position: relative; width: 100px; height: 100px; } .p { position: static; height: 100px; }"
                + " .fill { height: 100px; } .corner { position: absolute; left: 0; top: 0; width: 10px; height: 30px; }",
                holder);
        assertEquals(100f, page.box().scrollHeight(), 0.5f);
    }

    @Test
    public void aPictureWithNoSizeDoesNotStretchToItsCell() {
        UIElement grid = new UIElement().addClass("g"), picture = new UIImage();
        grid.append(picture);
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".g { display: grid; width: 100px; grid-template-columns: 100px; grid-template-rows: 40px; }"));
        document.append(grid);
        document.update(800f, 600f);
        assertEquals(0f, picture.box().width(), 0.5f);
    }
}
