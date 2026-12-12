package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.overlay.Tooltip;

/** What a pointer does to an svg: links, focus, and the events a picture's animation can begin on. */
public class SvgInteractionTest extends UiDocumentTestBase {

    private SvgElement load(String body) {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse("svg { width: 100px; height: 100px; }"));
        SvgElement svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>" + body + "</svg>");
        assertNotNull(svg);
        document.append(svg);
        frame();
        return svg;
    }

    @Test
    public void aClickInsideALinkGivesItsHref() {
        SvgElement svg = load("<a href='next'><rect width='50' height='50' fill='red'/></a>");
        List<String> opened = new ArrayList<>();
        svg.onLink(opened::add);
        float x = svg.box().x() + 10, y = svg.box().y() + 10;
        click(x, y);
        assertEquals(List.of("next"), opened);
        click(svg.box().x() + 80, svg.box().y() + 80);
        assertEquals("outside the link nothing opens", 1, opened.size());
    }

    @Test
    public void aTabindexMakesANodeFocusable() {
        SvgElement svg = load("<rect id='a' width='10' height='10' tabindex='0'/><rect id='b' width='10' height='10' tabindex='-1'/>"
                + "<rect id='c' width='10' height='10'/>");
        assertEquals(FocusPolicy.FOCUSABLE, ((UIElement) svg.find("a").host()).focusPolicy());
        assertEquals(FocusPolicy.CLICK, ((UIElement) svg.find("b").host()).focusPolicy());
        assertTrue(!((UIElement) svg.find("c").host()).focusPolicy().isFocusable());
    }

    @Test
    public void aTitleIsTheTooltipOfWhatItIsIn() {
        SvgElement svg = load("<title>Whole</title><rect width='50' height='50' fill='red'><title>Red</title></rect>");
        float x = svg.box().x(), y = svg.box().y();
        move(x + 10, y + 10);
        frame();
        assertEquals("Red", tip().getLabel().text());
        move(x + 80, y + 80);
        frame();
        assertEquals("Whole", tip().getLabel().text());
    }

    private Tooltip tip() {
        for (UINode child : document.children()) if (child instanceof Tooltip found) return found;
        throw new AssertionError("no tooltip was shown");
    }
}
