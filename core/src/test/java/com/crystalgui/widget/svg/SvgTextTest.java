package com.crystalgui.widget.svg;

import java.util.List;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Assert;
import org.junit.Test;

import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgui.render.text.FontFamilyCache;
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
        assertTrue(text.xs().length > 1);
    }

    @Test
    public void aPlainTextIsSetAsARun() {
        SvgText text = (SvgText) load("<text id='t' x='10' y='20'>abc</text>").find("t");
        assertTrue(text.xs().length <= 1);
        assertEquals(3, SvgGeometry.numberOfChars(text));
        assertTrue(SvgGeometry.computedTextLength(text) > 0f);
    }

    @Test
    public void aTextLengthIsTheLengthMeasured() {
        SvgText text = (SvgText) load("<text id='t' textLength='123'>abc</text>").find("t");
        assertEquals(123f, SvgGeometry.computedTextLength(text), 0f);
    }

    @Test
    public void onlyWordsThatAreTooWideAreSqueezed() {
        SvgElement svg = load("<text id='t' x='10' y='20' font-size='20'>Bartholomew Fitzgerald-Jones</text>");
        SvgText text = svg.text("t").fitWithin(80f);
        assertEquals(80f, svg.lengthOf("t"), 0f);
        int last = SvgGeometry.numberOfChars(text) - 1;
        assertEquals(90f, SvgGeometry.endPositionOfChar(text, last)[0], 0.5f);

        text.content("Al");
        assertTrue(svg.lengthOf("t") < 80f);
        assertEquals(10f + svg.lengthOf("t"), SvgGeometry.endPositionOfChar(text, 1)[0], 0.5f);
    }

    @Test
    public void aSpaceAfterTheLastRunIsDropped() {
        SvgText text = (SvgText) load("<text id='t'>\n one <tspan>two</tspan> three <tspan>four</tspan>\n </text>").find("t");
        assertEquals("one two three four", text.plainText());
    }

    @Test
    public void hangingLettersHangFromTheirPoint() {
        SvgElement svg = load("<text id='t' x='10' y='50' font-size='20' dominant-baseline='hanging'>Pay</text>"
                + "<text id='c' x='10' y='50' font-size='20' dominant-baseline='central'>Pay</text>");
        // The box of the line starts just above the point, where a centred one starts half a line above
        assertTrue(svg.boundsOf("t").top() > 50f - 20f * 0.3f);
        assertTrue(svg.boundsOf("c").top() < 50f - 20f * 0.4f);
    }

    @Test
    public void aTextLengthIsMeasuredFromWhereTheTextStarts() {
        for (String adjust : new String[] {"spacing", "spacingAndGlyphs"}) {
            SvgText text = (SvgText) load("<text id='t' x='40' y='20' textLength='123' lengthAdjust='" + adjust + "'>abc</text>")
                    .find("t");
            assertEquals(adjust, 40f, SvgGeometry.startPositionOfChar(text, 0)[0], 0.01f);
            assertEquals(adjust, 163f, SvgGeometry.endPositionOfChar(text, 2)[0], 0.01f);
        }
    }

    @Test
    public void aTextPathReadsItsSide() {
        SvgElement svg = load("<path id='p' d='M0 50 H100'/><text><textPath id='tp' href='#p' side='right'>abc</textPath></text>");
        assertTrue(((SvgText) svg.find("tp")).rightSide());
    }

    @Test
    public void eachCharacterHasAPlaceAndAnExtent() {
        SvgText text = (SvgText) load("<text id='t' x='10' y='20'>abc</text>").find("t");
        float[] first = SvgGeometry.startPositionOfChar(text, 0), second = SvgGeometry.startPositionOfChar(text, 1);
        assertEquals(10f, first[0], 0f);
        assertEquals(SvgGeometry.endPositionOfChar(text, 0)[0], second[0], 0.001f);
        float[] box = SvgGeometry.extentOfChar(text, 0);
        assertTrue(box[1] < 20f && box[1] + box[3] > 20f);
        assertEquals(1, SvgGeometry.charNumAtPosition(text, second[0] + 1f, 19f));
    }

    @Test
    public void aVerticalTextGoesDownAndTurnsLatin() {
        SvgText text = (SvgText) load("<text id='t' x='50' y='10' writing-mode='tb'>ab</text>").find("t");
        float[] second = SvgGeometry.startPositionOfChar(text, 1);
        assertEquals(50f, second[0], 0f);
        assertTrue(second[1] > 10f);
        assertEquals(90f, SvgGeometry.rotationOfChar(text, 1), 0.01f);
    }

    @Test
    public void aTextPathMayBringItsOwnPath() {
        SvgText run = (SvgText) load("<text><textPath id='tp' path='M0 50 V100'>ab</textPath></text>").find("tp");
        assertEquals(90f, SvgGeometry.rotationOfChar(run, 0), 0.01f);
    }

    @Test
    public void digitsAfterRightToLeftTextReorderWithIt() {
        var family = FontFamilyCache.resolve(List.of("IBM Plex Sans"), 20);
        var runs = CgTextLayout.of("abc \u05e9\u05dc\u05d5\u05dd 123", family).build().lines().get(0);
        int hebrew = -1, digits = -1;
        for (int i = 0; i < runs.size(); i++) {
            if (runs.get(i).sourceStart() == 4) hebrew = i;
            if (runs.get(i).sourceStart() >= 9) digits = i;
        }
        Assert.assertTrue("123 is drawn left of the Hebrew: " + digits + " " + hebrew, digits >= 0 && digits < hebrew);
    }
}
