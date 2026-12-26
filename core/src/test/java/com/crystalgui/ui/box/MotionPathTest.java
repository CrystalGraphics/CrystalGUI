package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector3f;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** CSS Motion Path: where {@code offset-path} puts an element's anchor, and which way it faces. */
public class MotionPathTest extends UiDocumentTestBase {

    private UIElement stage;
    private UIElement mover;
    private StyleSheet sheet;

    @Test
    public void aPathPlacesTheAnchorAndTurnsTheElement() {
        place("offset-path: path('M 0 0 L 100 0'); offset-distance: 50%;");
        assertAt(50f, 0f, 5f, 5f);
        // Down the page, so what points right now points down
        place("offset-path: path('M 20 0 L 20 100'); offset-distance: 30px;");
        assertAt(20f, 30f, 5f, 5f);
        assertAt(20f, 35f, 10f, 5f);
        place("offset-path: path('M 20 0 L 20 100'); offset-distance: 30px; offset-rotate: 0deg;");
        assertAt(25f, 30f, 10f, 5f);
    }

    @Test
    public void raysAndShapesStartFromTheOffsetPosition() {
        place("offset-path: ray(90deg); offset-distance: 20px; offset-rotate: 0deg;");
        assertAt(120f, 50f, 5f, 5f);
        place("offset-path: circle(30px); offset-rotate: 0deg;");
        assertAt(130f, 50f, 5f, 5f);
        place("offset-path: circle(30px); offset-distance: 25%; offset-rotate: 0deg;");
        assertAt(100f, 80f, 5f, 5f);
        place("offset: left top ray(90deg) 20px 0deg / left top;");
        assertAt(20f, 0f, 0f, 0f);
    }

    @Test
    public void aClickLandsWhereItIsDrawn() {
        place("offset-path: path('M 0 0 L 100 0'); offset-distance: 80px; offset-rotate: 0deg;");
        assertSame(mover, document.boxes().hitTest(80f, 1f).node());
    }

    private void place(String style) {
        if (sheet != null) {
            document.styles().removeStylesheet(sheet);
            document.remove(stage);
        }
        sheet = StyleSheet.parse("#stage { width: 200px; height: 100px; position: relative; } "
                + "#mover { position: absolute; left: 0; top: 0; width: 10px; height: 10px; " + style + " }");
        document.styles().addStylesheet(sheet);
        stage = new UIElement();
        stage.setId("stage");
        mover = new UIElement();
        mover.setId("mover");
        stage.append(mover);
        document.append(stage);
        frame();
    }

    /** The element's local point {@code (x, y)} is at {@code (stageX, stageY)} in the stage. */
    private void assertAt(float stageX, float stageY, float x, float y) {
        Vector3f at = mover.box().localToWorld().transformPosition(new Vector3f(x, y, 0f));
        stage.box().worldToLocal().transformPosition(at);
        assertEquals(stageX, at.x, 0.2f);
        assertEquals(stageY, at.y, 0.2f);
    }
}
