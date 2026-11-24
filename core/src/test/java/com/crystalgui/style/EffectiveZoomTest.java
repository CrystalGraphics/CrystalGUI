package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/**
 * Effective zoom as Blink's: the root's is the document's device scale times its page zoom, and each {@code zoom}
 * multiplies what is under it. The document's chrome starts from the device scale alone.
 */
public class EffectiveZoomTest extends UiDocumentTestBase {

    @Test
    public void zoomComposesDownTheTree() {
        document.styles().addStylesheet(StyleSheet.parse(".half { zoom: 0.5; } .double { zoom: 2; }"));
        UIElement outer = new UIElement(), inner = new UIElement(), leaf = new UIElement();
        outer.addClass("double");
        inner.addClass("half");
        outer.append(inner);
        inner.append(leaf);
        document.append(outer);
        document.styles().setZoom(1.5f, 1.25f);
        document.update(W, H);

        assertEquals(1.875f * 2f, outer.computedStyle().effectiveZoom(), 1e-5f);
        assertEquals(1.875f, inner.computedStyle().effectiveZoom(), 1e-5f);
        assertEquals(1.875f, leaf.computedStyle().effectiveZoom(), 1e-5f);
    }

    @Test
    public void aZoomChangeReachesEveryElement() {
        UIElement parent = new UIElement(), child = new UIElement();
        parent.append(child);
        document.append(parent);
        document.update(W, H);
        assertEquals(1f, child.computedStyle().effectiveZoom(), 0f);

        document.styles().setZoom(1f, 3f);
        document.update(W, H);

        assertEquals(3f, child.computedStyle().effectiveZoom(), 0f);
    }

    @Test
    public void chromeKeepsTheDeviceScale() {
        UIElement page = new UIElement();
        UIElement bar = new UIElement() {
            @Override
            public boolean followsPageZoom() {
                return false;
            }
        };
        UIElement thumb = new UIElement();
        bar.append(thumb);
        page.append(bar);
        document.append(page);
        document.styles().setZoom(2f, 3f);
        document.update(W, H);

        assertEquals(6f, page.computedStyle().effectiveZoom(), 0f);
        assertEquals(2f, bar.computedStyle().effectiveZoom(), 0f);
        assertEquals(2f, thumb.computedStyle().effectiveZoom(), 0f);
    }
}
