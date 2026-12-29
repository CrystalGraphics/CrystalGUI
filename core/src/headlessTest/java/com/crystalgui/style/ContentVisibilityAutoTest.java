package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.headless.ColumnBoxes;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

/** {@code content-visibility: auto}: what is far from the view has no contents, and its stand-in's size. */
public class ContentVisibilityAutoTest {

    private final UIDocument document = new UIDocument();

    {
        ColumnBoxes.install(document);
    }
    private final UIElement view = new UIElement().addClass("view");
    private final UIElement[] rows = new UIElement[100], inside = new UIElement[100];

    private void build(String more) {
        document.styles().addStylesheet(StyleSheet.parse(".view { width: 100px; height: 100px; overflow: scroll; display: block; }"
                + " .row { display: block; content-visibility: auto; contain-intrinsic-size: auto 50px; }"
                + " .in { display: block; height: 20px; } " + more));
        document.append(view);
        for (int i = 0; i < rows.length; i++) {
            rows[i] = new UIElement().addClass("row");
            inside[i] = new UIElement().addClass("in");
            rows[i].append(inside[i]);
            view.append(rows[i]);
        }
        document.frame(0f, 200f, 200f);
    }

    @Test
    public void whatIsFarIsLeftOutAndStandsAtItsIntrinsicSize() {
        build("");
        assertEquals("shown: its contents' own height", 20f, rows[0].box().height(), 0.01f);
        assertNotNull(inside[0].box());
        assertNull("far away: nothing inside is laid out", inside[60].box());
        assertFalse("nor styled", inside[60].computedStyle().isSet(LayoutProperties.HEIGHT));
        assertEquals(50f, rows[60].box().height(), 0.01f);
    }

    @Test
    public void scrollingShowsWhatComesNearInTheSameFrameAndLeavesOutWhatGoes() {
        build("");
        view.box().setScroll(0f, 2000f);
        document.frame(0f, 200f, 200f);
        int shown = 0;
        for (UIElement each : inside) if (each.box() != null) shown++;
        assertTrue("only what is near: " + shown, shown > 4 && shown < 30);
        assertNull(inside[0].box());
        assertEquals("the size it had when it was shown", 20f, rows[0].box().height(), 0.01f);
        for (int i = 0; i < rows.length; i++) {
            float y = rows[i].box().y() - view.scrollTop();
            if (y > -20f && y < 100f) assertNotNull("row " + i + " is in view", inside[i].box());
        }
    }

    @Test
    public void aStyleChangedWhileLeftOutIsThereWhenItComesBack() {
        build(".tall .in { height: 30px; }");
        view.addClass("tall");
        document.frame(0f, 200f, 200f);
        view.box().setScroll(0f, 3000f);
        document.frame(0f, 200f, 200f);
        for (UIElement each : inside) if (each.box() != null) assertEquals(30f, each.box().height(), 0.01f);
    }

    @Test
    public void whatStopsBeingAutoIsWhole() {
        build(".whole .row { content-visibility: visible; }");
        view.addClass("whole");
        document.frame(0f, 200f, 200f);
        for (UIElement each : inside) assertNotNull(each.box());
        assertFalse(rows[99].skipsContents());
    }

    @Test
    public void aBoxThatContainsItsSizeIsAsBigAsItWouldBeEmpty() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; }"
                + " .size { contain: size; padding: 3px; } .wide { contain: inline-size; } .told { contain: size; contain-intrinsic-size: 30px 40px; }"
                + " .in { width: 50px; height: 20px; }"));
        UIElement row = new UIElement().addClass("row");
        UIElement size = new UIElement().addClass("size"), wide = new UIElement().addClass("wide"), told = new UIElement().addClass("told");
        for (UIElement each : new UIElement[] {size, wide, told}) row.append(each.append(new UIElement().addClass("in")));
        document.append(row);
        document.frame(0f, 200f, 200f);
        assertEquals(6f, size.box().width(), 0.01f);
        assertEquals(6f, size.box().height(), 0.01f);
        assertEquals("its width only", 0f, wide.box().width(), 0.01f);
        assertEquals(20f, wide.box().height(), 0.01f);
        assertEquals(30f, told.box().width(), 0.01f);
        assertEquals(40f, told.box().height(), 0.01f);
    }
}
