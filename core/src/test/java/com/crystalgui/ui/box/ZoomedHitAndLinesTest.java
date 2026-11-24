package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import org.joml.Vector2f;
import org.junit.Test;

import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/**
 * A zoomed document is hit-tested and drawn where it lays out: world space is device pixels, a box's own space its CSS
 * pixels; border widths snap to whole device pixels as Blink's {@code ClampLineWidth}.
 */
public class ZoomedHitAndLinesTest extends UiDocumentTestBase {

    @Test
    public void aDevicePointLandsOnTheBoxDrawnThereInItsCssPixels() {
        UIElement target = new UIElement().layout(l -> l.width(100).height(20));
        UIElement holder = new UIElement().layout(l -> l.width(300).height(200).paddingLeft(50).paddingTop(40));
        holder.append(target);
        document.append(holder);
        document.styles().setZoom(1f, 2f);
        document.update(800, 800);

        // 10, 5 CSS pixels into the target: (50 + 10) * 2, (40 + 5) * 2 device pixels from the corner
        assertSame(target.box(), document.boxes().hitTest(120f, 90f));
        Vector2f local = target.toLocal(120f, 90f);
        assertEquals(10f, local.x, 0.01f);
        assertEquals(5f, local.y, 0.01f);
        assertEquals("its origin in device pixels", 100f, target.box().worldX(), 0.01f);
        assertEquals("one CSS pixel is two device pixels", 2f, target.box().localToWorld().m00(), 1e-5f);
    }

    @Test
    public void aOnePixelBorderIsOneDevicePixelAt125() {
        document.styles().addStylesheet(StyleSheet.parse(".b { border-left-width: 1px; border-left-style: solid; width: 40px; height: 10px; }"));
        UIElement node = new UIElement();
        node.addClass("b");
        document.append(node);
        document.styles().setZoom(1f, 1.25f);
        document.update(800, 800);

        assertEquals("device", 1f, node.box().border.left, 0f);
        assertEquals("CSS", 0.8f, node.box().border().left, 1e-5f);
    }

    @Test
    public void lineWidthsAndOffsetsSnapAsBlinks() {
        assertEquals(1f, ZoomedLengths.lineWidth(0.3f, 1f), 0f);
        assertEquals(1f, ZoomedLengths.lineWidth(1f, 1.25f), 0f);
        assertEquals(3f, ZoomedLengths.lineWidth(1.5f, 2.5f), 0f);
        assertEquals(0f, ZoomedLengths.lineWidth(0f, 3f), 0f);
        assertEquals(-1f, ZoomedLengths.offset(-0.2f, 1f), 0f);
        assertEquals(-2f, ZoomedLengths.offset(-1f, 2.5f), 0f);
    }
}
