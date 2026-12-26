package com.crystalgui.style.property.visual.transform;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@link Transform#composed}: translate, rotate and scale first, then transform, as the box tree and SVG both read it. */
public class ComposedTransformTest extends UiDocumentTestBase {

    private Transform composed(String css) {
        document.styles().addStylesheet(StyleSheet.parse("#t { " + css + " }", "composed"));
        UIElement t = new UIElement().setId("t");
        document.append(t);
        document.update(200, 200);
        return Transform.composed(t.computedStyle());
    }

    @Test
    public void theIndividualPropertiesComeBeforeTransform() {
        Transform all = composed("translate: 10px 0; rotate: 90deg; scale: 2; transform: skewX(5deg);");
        assertEquals(4, all.ops().size());
        assertEquals(Transform.Kind.TRANSLATE, all.ops().get(0).kind());
        assertEquals(Transform.Kind.SKEW, all.ops().get(3).kind());
    }

    @Test
    public void transformAloneIsReturnedAsItIs() {
        Transform only = composed("transform: rotate(10deg);");
        assertEquals(1, only.ops().size());
    }
}
