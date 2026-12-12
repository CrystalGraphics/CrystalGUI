package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** What the reader keeps of a text's lists, lengths and sides, and what it measures. */
public class SvgTextTest extends UiDocumentTestBase {

    private SvgElement load(String body) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' width='200' height='100'>" + body + "</svg>");
        document.append(svg);
        frame();
        return svg;
    }

    @Test
    public void listsOfPositionsAndRotationsAreRead() {
        SvgElement svg = load("<text id='t' x='10 30 50' y='20' dy='0 5' rotate='0 15 30' textLength='60' lengthAdjust='spacingAndGlyphs'>abc</text>");
        SvgText text = (SvgText) svg.find("t");
        assertEquals(3, text.xs().length);
        assertEquals(30f, text.xs()[1], 0f);
        assertEquals(5f, text.dys()[1], 0f);
        assertEquals(30f, text.rotates()[2], 0f);
        assertEquals(60f, text.textLength(), 0f);
        assertTrue(text.lengthGlyphs());
        assertTrue(text.perCharacter());
    }

    @Test
    public void aPlainTextIsSetAsARun() {
        SvgText text = (SvgText) load("<text id='t' x='10' y='20'>abc</text>").find("t");
        assertTrue(!text.perCharacter());
        assertEquals(3, SvgGeometry.numberOfChars(text));
        assertTrue(SvgGeometry.computedTextLength(text) > 0f);
    }

    @Test
    public void aTextLengthIsTheLengthMeasured() {
        SvgText text = (SvgText) load("<text id='t' textLength='123'>abc</text>").find("t");
        assertEquals(123f, SvgGeometry.computedTextLength(text), 0f);
    }

    @Test
    public void aTextPathReadsItsSide() {
        SvgElement svg = load("<path id='p' d='M0 50 H100'/><text><textPath id='tp' href='#p' side='right'>abc</textPath></text>");
        assertTrue(((SvgText) svg.find("tp")).rightSide());
    }
}
