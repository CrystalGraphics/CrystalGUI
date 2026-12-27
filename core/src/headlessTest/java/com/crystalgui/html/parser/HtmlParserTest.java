package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlNode;
import org.junit.Test;

import java.io.IOException;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class HtmlParserTest {

    private static String at(HtmlNode node, String text) {
        return text.substring(node.from(), node.to());
    }

    @Test
    public void aNodeKnowsWhereItWasWritten() {
        String text = "<h1 id=top>A &amp; B</h1>\r\n<ul><li>one<li><b>two</b></ul><table><tr><td>x</table>";
        HtmlNode page = HtmlParser.document(text);
        assertEquals("<h1 id=top>A &amp; B</h1>", at(page.first("h1"), text));
        assertEquals("A &amp; B", at(page.first("h1").children().get(0), text));
        assertEquals("a left out end is where the next begins", "<li>one", at(page.first("ul").children().get(0), text));
        assertEquals("<li><b>two</b>", at(page.first("ul").children().get(1), text));
        assertEquals("<table><tr><td>x</table>", at(page.first("table"), text));
        assertEquals("nobody wrote it", -1, page.first("tbody").from());
        assertEquals("nor the page", -1, page.first("html").from());
    }

    @Test
    public void aPieceIsReadAsWhereItGoesWouldHaveIt() {
        assertEquals("bold text", HtmlParser.fragment("<b>bold</b> text").text());
        assertEquals("rows alone are nothing in a div", null, HtmlParser.fragment("<tr><td>1").first("tr"));
        assertNotNull(HtmlParser.fragment("<tr><td>1", HtmlNode.element("tbody")).first("tr"));
    }

    @Test
    public void theSamePageIsTheSame() {
        String text = "<p class=a>One <i>two</i>";
        assertTrue(HtmlParser.document(text).same(HtmlParser.document("\n" + text)));
        assertTrue(!HtmlParser.document(text).same(HtmlParser.document("<p class=b>One <i>two</i>")));
    }

    /** Cut, doubled and shuffled, a page is still a page. */
    @Test
    public void nothingBreaksIt() throws IOException {
        Random random = new Random(7);
        String all = String.join("", Html5libTests.files("tree-construction").values());
        for (int i = 0; i < 4000; i++) {
            StringBuilder text = new StringBuilder();
            for (int piece = 0; piece < 6; piece++) {
                int from = random.nextInt(all.length() - 80);
                text.append(all, from, from + random.nextInt(80));
            }
            String broken = text.toString();
            HtmlNode page = HtmlParser.document(broken);
            assertNotNull(page.first("html"));
            for (String in : new String[] {"div", "table", "select", "template", "td", "script", "textarea"}) {
                HtmlParser.fragment(broken, HtmlNode.element(in));
            }
        }
    }

    /** As deep as anybody nests, without running out of stack. */
    @Test(timeout = 5000)
    public void aThousandInsideEachOtherEndUpBesideEachOther() {
        HtmlNode page = HtmlParser.document("<div>".repeat(20_000) + "x");
        assertTrue(page.text().endsWith("x"));
    }
}
