package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.UIImage;

/** Flexbox sizes that hold in both of Taffy's layouts, and where {@link Attribute#CSS_DEFAULTS} tells them apart. */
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
        assertEquals(0f, widthAroundAnAbsoluteChild(CssDefaults.TODAY), 0.5f);
        assertEquals(800f, widthAroundAnAbsoluteChild(CssDefaults.WEB), 0.5f);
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
    public void aPictureStretchesWhereWhatHoldsItIsOnTodaysSet() {
        assertEquals(100f, pictureInACell(CssDefaults.TODAY), 0.5f);
        assertEquals(0f, pictureInACell(CssDefaults.WEB), 0.5f);
    }

    private static float pictureInACell(CssDefaults defaults) {
        UIElement grid = new UIElement().addClass("g"), picture = new UIImage();
        grid.append(picture);
        grid.set(Attribute.CSS_DEFAULTS, defaults);
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".g { display: grid; width: 100px; grid-template-columns: 100px; grid-template-rows: 40px; }"));
        document.append(grid);
        document.update(800f, 600f);
        return picture.box().width();
    }

    private static float widthAroundAnAbsoluteChild(CssDefaults defaults) {
        UIElement box = new UIElement(), child = new UIElement().addClass("a");
        box.append(child);
        box.set(Attribute.CSS_DEFAULTS, defaults);
        layOut(".a { position: absolute; width: 10px; height: 10px; }", box);
        return box.box().width();
    }
}
