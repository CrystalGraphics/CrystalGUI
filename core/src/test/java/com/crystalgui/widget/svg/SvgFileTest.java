package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** An {@code svg} read from a file: {@code new SvgElement(path)}. */
public class SvgFileTest extends UiDocumentTestBase {

    private static final String LAMP = "cguitest:ui/lamp.svg";

    @Test
    public void aRuleReachesTheFilesShapes() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(".flame { opacity: 0.5; }"));
        SvgElement lamp = new SvgElement(LAMP);
        document.append(lamp);
        frame();
        SvgShape flame = lamp.svgDocument().children().stream().filter(n -> n.classes().contains("flame"))
                .map(SvgShape.class::cast).findFirst().orElseThrow(AssertionError::new);
        assertEquals(0.5f, lamp.element(flame).getStyle().computed().get(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void eachOneIsItsOwn() {
        SvgElement first = new SvgElement(LAMP), second = new SvgElement(LAMP);
        int shapes = second.svgDocument().children().size();
        first.append(SvgShape.circle(4, 4, 2));
        assertEquals(shapes, second.svgDocument().children().size());
    }

    @Test
    public void aMissingFileIsAnEmptyDrawing() {
        SvgElement missing = new SvgElement("cguitest:ui/nothing-here.svg");
        document.append(missing);
        frame();
        assertTrue(missing.svgDocument().children().isEmpty());
    }
}
