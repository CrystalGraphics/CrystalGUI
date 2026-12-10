package com.crystalgui.ui.box;

import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector2f;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** CSS 3D transforms, {@code perspective}, {@code backface-visibility} and {@code transform-style}. */
public class ThreeDTransformTest extends UiDocumentTestBase {

    private UIElement stage, first, second;
    private StyleSheet sheet;

    @Test
    public void theFunctionsAndTheIndividualPropertiesAreRead() {
        place("", "transform: perspective(300px) translate3d(1px, 2px, 3px) rotateY(60deg) rotate3d(1, 1, 0, 10deg);"
                + " rotate: x 45deg; scale: 1 2 3; transform-origin: left top -20px;", "");
        StringBuilder kinds = new StringBuilder();
        for (Transform.Op op : first.computedStyle().get(StylePropertyRegistry.TRANSFORM).ops()) {
            kinds.append(op.kind()).append(' ');
        }
        assertEquals("PERSPECTIVE TRANSLATE TRANSLATE_Z ROTATE_Y ROTATE_AXIS ", kinds.toString());
        assertEquals(Transform.Kind.ROTATE_X, first.computedStyle().get(StylePropertyRegistry.ROTATE).ops().get(0).kind());
        assertEquals(2, first.computedStyle().get(StylePropertyRegistry.SCALE).ops().size());
        assertEquals(-20f, first.computedStyle().get(StylePropertyRegistry.TRANSFORM_ORIGIN_Z), 0f);
    }

    @Test
    public void emIsTheElementsOwnFontSizeAndADepthIsNoPercentage() {
        place("", "font-size: 20px; translate: 2em 0 1em; transform: translateZ(10%);", "display: none;");
        assertEquals(40f, first.computedStyle().get(StylePropertyRegistry.TRANSLATE).ops().get(0).lx().value, 0.01f);
        assertEquals(20f, first.computedStyle().get(StylePropertyRegistry.TRANSLATE).ops().get(1).fx(), 0.01f);
        assertEquals(Transform.IDENTITY, first.computedStyle().get(StylePropertyRegistry.TRANSFORM));
    }

    @Test
    public void perspectiveMakesTheNearerLarger() {
        // Halfway to the viewer is twice the size, about the stage's middle
        place("perspective: 200px;", "transform: translateZ(100px);", "display: none;");
        assertAt(0f, 0f, 0f, 0f);
        assertSame(first, document.boxes().hitTest(2f, 2f).node());
    }

    @Test
    public void aTiltedPointComesBackFromTheScreen() {
        place("perspective: 300px;", "transform: rotateY(50deg) rotateX(20deg);", "display: none;");
        Vector2f screen = Transform2D.apply(first.box().localToWorld(), 80f, 30f);
        Vector2f local = Transform2D.apply(first.box().worldToLocal(), screen.x, screen.y);
        assertEquals(80f, local.x, 0.05f);
        assertEquals(30f, local.y, 0.05f);
    }

    @Test
    public void aTurnWithoutPerspectiveNarrowsWhatTakesThePointer() {
        place("", "transform: rotateY(60deg);", "display: none;");
        assertSame(stage, document.boxes().hitTest(60f, 100f).node());
        assertSame(first, document.boxes().hitTest(100f, 100f).node());
    }

    @Test
    public void aHiddenBackfaceIsNotThere() {
        place("", "transform: rotateY(180deg);", "display: none;");
        assertSame(first, document.boxes().hitTest(100f, 100f).node());
        place("", "transform: rotateY(180deg); backface-visibility: hidden;", "display: none;");
        assertSame(stage, document.boxes().hitTest(100f, 100f).node());
    }

    @Test
    public void preserve3dOrdersByDepth() {
        place("", "transform: translateZ(10px);", "transform: translateZ(-10px);");
        assertSame(second, document.boxes().hitTest(100f, 100f).node());
        place("transform-style: preserve-3d;", "transform: translateZ(10px);", "transform: translateZ(-10px);");
        assertSame(first, document.boxes().hitTest(100f, 100f).node());
    }

    /** A 200px stage with two 100px children, both in its middle. */
    private void place(String stageStyle, String firstStyle, String secondStyle) {
        if (sheet != null) {
            document.styles().removeStylesheet(sheet);
            document.remove(stage);
        }
        sheet = StyleSheet.parse("#stage { width: 200px; height: 200px; position: relative; " + stageStyle + " } "
                + "#stage > * { position: absolute; left: 50px; top: 50px; width: 100px; height: 100px; } "
                + "#first { " + firstStyle + " } #second { " + secondStyle + " }");
        document.styles().addStylesheet(sheet);
        stage = new UIElement();
        stage.setId("stage");
        first = new UIElement();
        first.setId("first");
        second = new UIElement();
        second.setId("second");
        stage.append(first);
        stage.append(second);
        document.append(stage);
        frame();
    }

    private void assertAt(float screenX, float screenY, float x, float y) {
        Vector2f at = Transform2D.apply(first.box().localToWorld(), x, y);
        assertEquals(screenX, at.x, 0.05f);
        assertEquals(screenY, at.y, 0.05f);
    }
}
