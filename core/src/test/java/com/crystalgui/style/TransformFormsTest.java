package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code matrix()} and percentage scales, by where they put a point. */
public class TransformFormsTest extends UiDocumentTestBase {

    private Vector4f moved(String transform, float x, float y) {
        Transform read = (Transform) StylePropertyRegistry.TRANSFORM.valueParser.parse(transform).compute();
        Matrix4f matrix = read.applyTo(new Matrix4f(), 0f, 0f, 100f, 100f, 0f, 0f);
        return matrix.transform(new Vector4f(x, y, 0f, 1f));
    }

    @Test
    public void aMatrixPutsPointsWhereCssDoes() {
        for (float[] m : new float[][] {{1, 2, 3, 4, 5, 6}, {2, 0, 0, 3, -4, 7}, {0, 1, -1, 0, 0, 0}, {-1, 0, 0.5f, 1, 0, 0}}) {
            Vector4f at = moved("matrix(" + m[0] + ", " + m[1] + ", " + m[2] + ", " + m[3] + ", " + m[4] + ", " + m[5] + ")", 10, 20);
            assertEquals(m[0] * 10 + m[2] * 20 + m[4], at.x, 0.01f);
            assertEquals(m[1] * 10 + m[3] * 20 + m[5], at.y, 0.01f);
        }
    }

    @Test
    public void aScaleMayBeAPercentage() {
        assertEquals(20f, moved("scale(200%)", 10, 0).x, 0.01f);
        document.styles().addStylesheet(StyleSheet.parse(".a { width: 100px; height: 100px; scale: 50%; transform-origin: 0 0; }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        document.update(400, 300);
        assertEquals(true, a.box().hitShape().contains(40f, 40f));
        assertEquals(false, a.box().hitShape().contains(60f, 60f));
    }
}
