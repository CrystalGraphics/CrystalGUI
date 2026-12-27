package com.crystalgui.html.view;

import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class HtmlViewTest extends UiDocumentTestBase {

    private final HtmlView view = new HtmlView(HtmlHost.NONE);

    private void show(String html, String css) {
        view.addStylesheet(HtmlView.sheet(css, "a test's page"));
        view.show(HtmlParser.document(html));
        document.append(view);
        document.update(400, 300);
    }

    private HtmlElement tag(String name) {
        return find(view.shadowRoot(), name);
    }

    private static HtmlElement find(UINode in, String name) {
        for (UIElement child : in.children()) {
            if (child instanceof HtmlElement tag && tag.html().tag().equals(name)) return tag;
            HtmlElement below = find(child, name);
            if (below != null) return below;
        }
        return null;
    }

    private int color(String tag) {
        return tag(tag).computedStyle().get(StylePropertyRegistry.COLOR);
    }

    @Test
    public void theAppsRulesStopAtThePageAndThePagesAtTheApp() {
        document.styles().addStylesheet(StyleSheet.parse("* { color: #ff0000 } .title { color: #ff0000 } text { color: #ff0000 }"));
        UIElement outside = new UIElement().addClass("title");
        document.append(outside);
        show("<h1 class=title>One", "* { font-weight: 400 } .title { font-size: 40px }");
        assertEquals(0xFF000000, color("h1"));
        assertEquals(40f, tag("h1").computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0f);
        assertTrue(outside.computedStyle().get(StylePropertyRegistry.FONT_SIZE) != 40f);
    }

    @Test
    public void rootIsHtmlAndItsVariablesReachEverything() {
        show("<p>One", ":root { --ink: #00ff00 } p { color: var(--ink) }");
        assertEquals(0xFF00FF00, color("p"));
    }

    @Test
    public void wordsAreNotElements() {
        show("<div>words <b>one</b> and <i>two</i></div><p>only words</p>",
                "b:first-child { color: #00ff00 } i:nth-child(2) { color: #0000ff } p:empty { color: #ff0000 } * { margin-left: 3px }");
        assertEquals(0xFF00FF00, color("b"));
        assertEquals(0xFF0000FF, color("i"));
        assertEquals("a p with words isn't empty", 0xFF000000, color("p"));
        UIElement words = tag("p").children().get(0);
        assertEquals("nor does a rule for everything choose them", 0f, words.box().margin().left, 0f);
    }

    @Test
    public void anAttributesStyleIsWeakerThanAnyRule() {
        show("<table bgcolor=#112233><tr><td width=80 bgcolor=lime style='height: 50px'>A", "td { background-color: #445566 }");
        assertEquals(0xFF445566, (int) tag("td").computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0xFF112233, (int) tag("table").computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals("80, and the padding a table gives its cells", 82f, tag("td").box().width(), 0.1f);
        assertEquals(52f, tag("td").box().height(), 0.1f);
    }

    @Test
    public void aCellCoversWhatItSays() {
        show("<table cellspacing=0 cellpadding=0><tr><th colspan=2><tr><td><div class=a></div><td><div class=a></div></table>", ".a { width: 30px; height: 10px }");
        assertEquals(60f, tag("th").box().width(), 0.1f);
    }

    @Test
    public void detailsShowTheirRestOnceOpened() {
        show("<details><summary>More</summary>words<p>And a paragraph</details>", "");
        assertNull(tag("p").box());
        float closed = tag("details").box().height();
        tag("details").attribute("open", "");
        document.update(400, 300);
        assertNotNull(tag("p").box());
        assertTrue(tag("details").box().height() > closed);
    }

    @Test
    public void aBlockFillsThePageAndMarginsCollapse() {
        show("<h1 class=a></h1><p class=a></p>", ".a { height: 20px; margin: 10px 0 }");
        assertEquals("400, less the body's margins", 384f, tag("p").box().width(), 0.1f);
        assertEquals(30f, tag("p").box().y() - tag("h1").box().y(), 0.1f);
    }

    @Test
    public void aNodeIsFoundFromItsElement() {
        show("<p>One</p><p>Two", "");
        assertEquals(0, ((HtmlTag) tag("p")).html().node().from());
    }

    @Test
    public void aMarkerIsBesideItsItem() {
        show("<p>Before</p><ol><li>words<li><p>A paragraph</ol>", "");
        for (UIElement item : tag("ol").children()) {
            UIElement marker = item.composedChildren().get(0);
            assertTrue(marker.isPseudo("::marker"));
            assertEquals(0f, marker.box().y(), 0.1f);
            assertEquals("its right edge is the item's left", 0f, marker.box().x() + marker.box().width(), 0.1f);
        }
    }
}
