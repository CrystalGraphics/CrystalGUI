package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.testsupport.UiDocumentTestBase;
import org.junit.Test;

/** An inline element that is an item of a flex container holds lines as a block does; one in a line is in it, and nowhere else. */
public class InlineItemsTest extends UiDocumentTestBase {

    private Box box(String html, String tag) {
        HtmlView view = new HtmlView(HtmlHost.NONE);
        HtmlNode page = HtmlParser.document(html);
        view.show(page);
        document.append(view);
        document.update(400, 300);
        return view.elementOf(page.first(tag)).box();
    }

    @Test
    public void anItemHoldsLines() {
        String html = "<div style='display: flex'><label>Name <b>x</b></label></div>";
        assertNotNull(box(html, "label").inlineRuns);
        assertEquals("on one line", box(html, "label").height(), box(html, "b").height(), 3f);
    }

    /** One that held lines of its own as well would be drawn twice. */
    @Test
    public void oneInACellIsInTheCellsLine() {
        assertNull(box("<table><tr><td>a <a href=x>link</a> b</table>", "a").inlineRuns);
        assertNull(box("<p>a <a href=x>link</a> b", "a").inlineRuns);
    }

    @Test
    public void whatHidesItsOverflowStandsOnItsEdge() {
        String box = "<p>x <b style='display: inline-block; width: 20px; height: 60px; overflow: %s'>y</b> z</p>";
        assertEquals("its first line is the line's", 60f, box(String.format(box, "visible"), "p").height(), 1f);
        assertEquals("its bottom is, with what hangs under it", 64f, box(String.format(box, "hidden"), "p").height(), 2f);
    }
}
