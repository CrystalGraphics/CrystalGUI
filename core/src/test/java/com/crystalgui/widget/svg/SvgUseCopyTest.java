package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.element.SvgUse;
import com.crystalgraphics.svg.style.SvgStyle;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/** A {@code use} styles its own copy: a selector's ancestors end at the copied element, as in a browser. */
public class SvgUseCopyTest {

    private final UIDocument document = new UIDocument();

    private SvgElement svg(String inside) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>" + inside + "</svg>");
        document.append(svg);
        document.update(400, 300);
        return svg;
    }

    private SvgStyle copy(SvgElement svg, String use, String id) {
        document.update(400, 300);
        SvgNode named = svg.find(id);
        return svg.find(use).svgStyle().instance(named);
    }

    @Test
    public void rulesReachTheCopyAsABrowsersDo() {
        SvgElement svg = svg("<style>.wrap rect { fill: #ff0000 } rect:first-child { fill: #00ff00 } #r{opacity:.4}</style>"
                + "<defs><g class='wrap'><rect/><rect id='r' width='1' height='1'/></g></defs><use id='u' href='#r'/>");
        assertEquals(0xFF00FF00, copy(svg, "u", "r").fill().argb());
        assertEquals(0.4f, copy(svg, "u", "r").opacity(), 0.001f);
    }

    @Test
    public void aCopyFollowsItsNodeAndItsUse() {
        SvgElement svg = svg("<style>.on { fill: #0000ff }</style><defs><g id='g'><rect id='r' width='1' height='1'/></g>"
                + "<rect id='s' width='1' height='1'/></defs><use id='u' href='#g'/>");
        svg.find("r").addClass("on");
        assertEquals(0xFF0000FF, copy(svg, "u", "r").fill().argb());
        ((SvgUse) svg.find("u")).href("#s");
        assertEquals(0xFF000000, copy(svg, "u", "s").fill().argb());
    }

    @Test
    public void whatIsInDefsIsATemplateAndItsCopyIsNot() {
        SvgElement svg = svg("<defs><g><rect id='r' width='1' height='1'/></g></defs><use id='u' href='#r'/>");
        document.update(400, 300);
        SvgTwin drawn = (SvgTwin) svg.element(svg.find("r"));
        assertTrue(drawn.isTemplate());
        assertFalse(drawn.copies.get(0).isTemplate());
        assertFalse(((SvgTwin) svg.element(svg.find("u"))).isTemplate());
    }

    @Test
    public void aBareLengthInARuleLeavesTheNextRuleAlone() {
        SvgElement svg = svg("<style>rect{stroke-width:8} #r{opacity:.4}</style><rect id='r' width='1' height='1'/>");
        assertEquals(0.4f, svg.find("r").svgStyle().opacity(), 0.001f);
    }

    @Test
    public void anIdNamesTheNodeAndNeverACopy() {
        SvgElement svg = svg("<use id='u' href='#r'/><defs><rect id='r' width='1' height='1'/></defs>");
        assertSame(svg.element(svg.find("r")), document.getElementById("r"));
        ((SvgUse) svg.find("u")).href("#r");
        assertSame(svg.element(svg.find("r")), document.getElementById("r"));
    }
}
