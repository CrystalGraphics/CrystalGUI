package com.crystalgui.widget.control;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Vector3f;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** CSS {@code field-sizing} and {@code transform-box}. */
public class FieldSizingTest extends UiDocumentTestBase {

    @Test
    public void aFixedFieldKeepsItsWidthWhateverItHolds() {
        document.styles().addStylesheet(StyleSheet.parse("#row { flex-direction: row; } .fixed { field-sizing: fixed; }"));
        UIElement row = new UIElement();
        row.setId("row");
        TextField grows = new TextField();
        TextField fixed = new TextField();
        fixed.addClass("fixed");
        row.append(grows);
        row.append(fixed);
        document.append(row);
        frame();
        float empty = fixed.box().width();
        assertTrue("twenty characters, was " + empty + " beside " + grows.box().width(), empty > 40f);
        assertTrue("an empty field takes its text's width", grows.box().width() < empty);
        grows.setText("a good deal more than twenty characters of text");
        fixed.setText("a good deal more than twenty characters of text");
        frame();
        assertEquals(empty, fixed.box().width(), 0.5f);
        assertTrue(grows.box().width() > empty);
    }

    @Test
    public void aContentBoxTransformTurnsAboutTheContent() {
        document.styles().addStylesheet(StyleSheet.parse("#a { width: 60px; height: 40px; padding-left: 20px; "
                + "transform: rotate(180deg); transform-box: content-box; }"));
        UIElement element = new UIElement();
        element.setId("a");
        document.append(element);
        frame();
        // The content is 40 by 40 from x 20, so its centre (40, 20) stays put
        Vector3f at = element.box().localToWorld().transformPosition(new Vector3f(20f, 0f, 0f));
        element.box().restToWorld().invert(new org.joml.Matrix4f()).transformPosition(at);
        assertEquals(60f, at.x, 0.1f);
        assertEquals(40f, at.y, 0.1f);
    }
}
