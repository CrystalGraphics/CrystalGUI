package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/** {@code lang}, {@code :lang()}, {@code :target}, percentages, links and accessible names in an {@code svg}. */
public class SvgStructureLangTest {

    private static final String OPEN = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 100'>";
    private UIDocument document;

    @Before
    public void open() {
        document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
    }

    private SvgElement svg(String inside) {
        SvgElement svg = SvgElement.parse(OPEN + inside + "</svg>");
        document.append(svg);
        document.update(400, 300);
        return svg;
    }

    private int fill(SvgElement svg, String id) {
        document.update(400, 300);
        return svg.find(id).svgStyle().fill().argb();
    }

    @Test
    public void langMatchesTheNearestLanguageAndItsNarrowerTags() {
        SvgElement svg = svg("<style>rect:lang(en) { fill: #ff0000 } rect:lang(fr, 'de') { fill: #0000ff }</style>"
                + "<g lang='en-GB'><rect id='a' width='1' height='1'/></g><rect id='b' xml:lang='de' width='1' height='1'/>");
        assertEquals(0xFFFF0000, fill(svg, "a"));
        assertEquals(0xFF0000FF, fill(svg, "b"));
        svg.find("a").parent().lang("fr");
        assertEquals(0xFF0000FF, fill(svg, "a"));
    }

    @Test
    public void targetFollowsTheDocument() {
        SvgElement svg = svg("<style>rect { fill: #ff0000 } rect:target { fill: #00ff00 }</style>"
                + "<rect id='a' width='1' height='1'/>");
        assertEquals(0xFFFF0000, fill(svg, "a"));
        svg.svgDocument().target("a");
        assertEquals(0xFF00FF00, fill(svg, "a"));
        svg.svgDocument().target(null);
        assertEquals(0xFFFF0000, fill(svg, "a"));
    }

    @Test
    public void percentagesAreOfTheViewBox() {
        SvgElement svg = svg("<rect id='r' width='50%' height='50%'/>");
        assertEquals(100f, svg.find("r").svgStyle().width().or(200f, 0f), 0f);
        assertEquals(50f, svg.find("r").svgStyle().height().or(100f, 0f), 0f);
    }

    @Test
    public void aLinkAndANameSayWhatTheyHold() {
        SvgElement svg = svg("<desc id='d'>A chart</desc><a id='l' href='x' target='_blank' rel='help'><title>Help</title>"
                + "<text>More</text></a><a id='m' href='y'><text>Read on</text></a><rect id='r' aria-labelledby='d' width='1' height='1'/>");
        SvgGroup link = (SvgGroup) svg.find("l");
        assertEquals("_blank", link.target());
        assertEquals("help", link.rel());
        assertEquals("Help", link.accessibleName());
        assertEquals("link", link.role());
        assertEquals("Read on", svg.find("m").accessibleName());
        assertEquals("A chart", svg.find("r").accessibleName());
        assertEquals("graphics-symbol", svg.find("r").role());
    }

    @Test
    public void aDrawingsStyleReadsTextAsItsOwn() {
        SvgElement svg = svg("<style>text { fill: #ff0000 } text > tspan { fill: #0000ff } :not(text) > image { opacity: 0 }</style>"
                + "<text id='t'>a<tspan id='s'>b</tspan></text>");
        assertEquals(0xFFFF0000, fill(svg, "t"));
        assertEquals(0xFF0000FF, fill(svg, "s"));
    }

    @Test
    public void aDrawingInsideAnotherTakesItsPaint() {
        SvgElement svg = svg("<g fill='#00ff00'><svg width='10' height='10'><rect id='r' width='1' height='1'/></svg></g>"
                + "<rect id='o' width='1' height='1'/>");
        assertEquals(0xFF00FF00, fill(svg, "r"));
        assertEquals(0xFF000000, fill(svg, "o"));
    }

    @Test
    public void aFilesXmlStylesheetStylesIt() {
        SvgPicture picture = SvgPicture.load("cgui_harness:svg/sheeted.svg");
        assertNotNull(picture);
        assertEquals(0xFF00FF00, picture.document().find("r").svgStyle().fill().argb());
    }
}
