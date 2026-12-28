package com.crystalgui.html.view;

import static org.junit.Assert.assertFalse;
import java.util.List;
import java.util.ArrayList;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.ui.box.Box;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.element.media.HtmlImage;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.Map;
import java.util.TreeMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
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
    public void aPictureThatCantBeReadIsItsWords() throws InterruptedException {
        show("<p><img src='nowhere/at/all.png' alt='A wolf' width=80 height=60></p>", "");
        for (int i = 0; i < 200 && !outline(view.shadowRoot()).contains("A wolf"); i++) {
            document.frame(0.016f, 400, 300);
            Thread.sleep(5);
        }
        assertTrue(outline(view.shadowRoot()), outline(view.shadowRoot()).contains("A wolf"));
        assertFalse(tag("p").children().get(0) instanceof HtmlImage);
    }

    @Test
    public void aRuleForSvgReachesTheDrawings() {
        show("<div><svg viewBox='0 0 100 20'><path d='M0 0h9v9z'/></svg></div>", "div svg { width: 50px; height: 40px } path { fill: #00ff00 }");
        UIElement drawing = tag("div").children().get(0);
        assertEquals(50f, drawing.box().width(), 0.1f);
        assertEquals(40f, drawing.box().height(), 0.1f);
    }

    /** A ratio's height is one that percentages are of, and only content that shows makes the box taller. */
    @Test
    public void aRatioGivesAHeight() {
        for (String display : new String[] {"block", "flex", "grid"}) {
            show("<section><p></p></section>", "section { margin-right: 240px; aspect-ratio: 16 / 8; display: " + display
                    + "; overflow: hidden } p { margin: 0; width: 10px; height: 50% }");
            float wide = tag("section").box().width(), tall = tag("section").box().height();
            assertEquals(display, wide / 2f, tall, 0.1f);
            assertEquals(display, tall / 2f, tag("p").box().height(), 0.1f);
            show("<section><p></p></section>", "section { margin-right: 240px; aspect-ratio: 16 / 8; display: " + display + "; overflow: visible } p { margin: 0; width: 10px; height: 300px }");
            assertEquals(display + " grows with it", 300f, tag("section").box().height(), 0.1f);
        }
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

    /** A page in an app, whose sheets and elements around it say plenty, is the same as one on its own. */
    @Test
    public void nothingAroundThePageReachesIt() {
        String page = "<h1>a</h1><p>b <a href=x>c</a> <code>d</code></p><ul><li>e</ul><table><tr><th>f<td>g</table><pre>h</pre>"
                + "<blockquote>i</blockquote><hr><details open><summary>j</summary>k</details><kbd>l</kbd><input type=checkbox>";
        show(page, "");
        Map<String, String> alone = computed();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(".around { color: red; font: italic 700 31px serif; white-space: pre; "
                + "letter-spacing: 3px; word-break: break-all; text-align: center; line-height: 3; cursor: pointer; tab-size: 7; "
                + "direction: rtl; list-style-type: square; text-transform: uppercase; text-indent: 9px; font-variant-caps: small-caps }"));
        UIElement around = new UIElement().addClass("around");
        document.remove(view);
        around.append(view);
        document.append(around);
        document.update(400, 300);
        Map<String, String> inside = computed();
        StringBuilder wrong = new StringBuilder();
        alone.forEach((what, value) -> {
            if (!value.equals(inside.get(what))) wrong.append(what).append(": ").append(value).append(" -> ").append(inside.get(what)).append('\n');
        });
        assertEquals("", wrong.toString());
    }

    private Map<String, String> computed() {
        Map<String, String> out = new TreeMap<>();
        for (String tag : new String[] {"html", "body", "h1", "p", "a", "code", "ul", "li", "table", "tr", "th", "td", "pre", "blockquote", "hr",
                "details", "summary", "kbd", "input"}) {
            HtmlElement element = tag(tag);
            if (element == null) continue;
            for (StyleProperty<?> each : StylePropertyRegistry.all()) {
                out.put(tag + " " + each.name, String.valueOf(element.computedStyle().get(each)));
            }
        }
        return out;
    }

    @Test
    public void aPagesOwnSheetsReload() {
        String[] css = {"p { color: #00ff00 }"};
        StyleSheet mine = StyleSheetRegistry.file("nowhere:page.css", text -> HtmlView.sheet(css[0], "nowhere:page.css"));
        assertSame(mine, StyleSheetRegistry.file("nowhere:page.css", text -> null));
        show("<p>One", "");
        int before = color("p");
        assertTrue(StyleSheetRegistry.reload("crystalgui:html/html.css"));
        document.update(400, 300);
        assertEquals("read again as it was, its tags still tags", before, color("p"));
        assertTrue(tag("p").computedStyle().get(StylePropertyRegistry.COLOR) == 0xFF000000);
    }

    /** After each edit, the page is what showing it afresh makes, and only what changed was made again. */
    @Test
    public void anEditKeepsWhatItDidNotTouch() {
        String[] pages = {"<h1>One</h1><p>two <b>three</b></p><ul><li>a<li>b</ul><details><summary>S</summary><p>in</p></details><p>end",
                "<h1>One</h1><p>two <b>threes</b></p><ul><li>a<li>b</ul><details><summary>S</summary><p>in</p></details><p>end",
                "<h1>One</h1><ul><li>a<li>new<li>b</ul><details><summary>S</summary><p>inside</p><p>more</p></details><p>end",
                "<p>first<h1>One</h1><ul><li>b</ul><details><summary>S</summary></details><!-- c --><p>end",
                "<!-- c -->", "", "<p>end", "<p>end<p>end<p>end", "<p>end<p>end", "words <i>and</i> more", "<i>and</i> more words"};
        show(pages[0], "");
        HtmlElement h1 = tag("h1"), details = tag("details");
        for (int i = 1; i < pages.length; i++) {
            view.update(HtmlParser.document(pages[i]));
            document.update(400, 300);
            assertEquals(pages[i], outline(fresh(pages[i]).shadowRoot()), outline(view.shadowRoot()));
            if (i <= 3) assertSame(pages[i], h1, tag("h1"));
            if (i <= 3) assertSame(pages[i], details, tag("details"));
        }
        // Any page to any other, there and back
        for (String from : pages) for (String to : pages) {
            view.update(HtmlParser.document(from));
            view.update(HtmlParser.document(to));
            assertEquals(from + " -> " + to, outline(fresh(to).shadowRoot()), outline(view.shadowRoot()));
        }
    }

    private static HtmlView fresh(String html) {
        return new HtmlView(HtmlHost.NONE).show(HtmlParser.document(html));
    }

    private static String outline(UINode in) {
        StringBuilder out = new StringBuilder();
        for (UIElement each : in.children()) {
            out.append(each instanceof HtmlTag tag ? tag.html().tag() : each instanceof UIText text ? '"' + text.getText() + '"' : "?");
            out.append('(').append(outline(each)).append(')');
        }
        return out.toString();
    }

    /** A link before words that wrap: their box is as tall as both lines, and only the lines take the pointer. */
    @Test
    public void wordsThatWrapLeaveTheLinkBeforeThemAlone() {
        show("<p><a href=x>Howl</a> and then many more words that go on to a second line and a third</p><p id=after>x</p>",
                "body { width: 160px } p { margin-top: 0px }");
        Box link = tag("a").box();
        assertSame(tag("a"), hitAt(link.worldX() + 3f, link.worldY() + link.height() / 2f));
        // The line's boxes are put together again, and come out as they were
        tag("p").parentElement().insertAt(0, new UIElement());
        document.update(400, 300);
        link = tag("a").box();
        assertSame(tag("a"), hitAt(link.worldX() + 3f, link.worldY() + link.height() / 2f));
    }

    private UIElement hitAt(float x, float y) {
        Box hit = document.boxes().hitTest(x, y);
        UIElement at = hit == null ? null : hit.node();
        while (at != null && !(at instanceof HtmlElement)) at = at.composedParent();
        return at;
    }

    @Test
    public void aLinkToAPartOfThePageScrollsToItAndOpensWhatItIsIn() {
        List<String> opened = new ArrayList<>(), over = new ArrayList<>();
        HtmlView page = new HtmlView(new HtmlHost() {
            @Override
            public void open(String address) {
                opened.add(address);
            }

            @Override
            public void over(String address) {
                over.add(address);
            }
        });
        page.addStylesheet(HtmlView.sheet("body > * { content-visibility: auto; contain-intrinsic-size: auto 5px } div { height: 60px }", "a test's page"));
        page.show(HtmlParser.document("<a href=#deep>go</a>" + "<div>x</div>".repeat(30)
                + "<details><summary>s</summary><div>a</div><h2 id=deep>Deep</h2></details><a name=old></a>" + "<div>x</div>".repeat(30)));
        ScrollerView scroller = new ScrollerView();
        document.styles().addStylesheet(StyleSheet.parse("scrollerview { width: 300px; height: 200px } htmlview { width: 100% }"));
        scroller.append(page);
        document.append(scroller);
        frames(3);

        assertFalse("nothing is called that", page.scrollTo("nowhere"));
        assertTrue(page.scrollTo("deep"));
        frames(12);
        UIElement deep = page.elementOf(HtmlView.target(page.page(), "deep"));
        assertNotNull("the details round it opened", deep.box());
        assertEquals("at the top, though most above it had never been laid out", 0f, Box.originIn(deep.box(), scroller.box()).y, 1f);

        assertTrue(page.scrollTo("old"));
        frames(12);
        assertTrue(page.scrollTo("top"));
        frames(12);
        assertEquals(0f, scroller.scrollTop(), 1f);

        UIElement link = page.elementOf(page.page().first("a"));
        press(link);
        frames(12);
        assertNotNull(deep.box());
        assertEquals(0f, Box.originIn(deep.box(), scroller.box()).y, 1f);
        assertTrue("the host isn't asked about its own page", opened.isEmpty());
        assertEquals("#deep", over.get(0));
        assertNull("and it left as the page moved from under the pointer", over.get(over.size() - 1));
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) document.frame(0.016f, 400, 300);
    }

    private void press(UIElement on) {
        Box box = on.box();
        int x = Math.round(box.worldX() + 3f), y = Math.round(box.worldY() + box.height() / 2f);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.NONE, false, 0f, 1L));
        frames(1);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, true, 0f, 2L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, false, 0f, 3L));
        frames(1);
    }

    /** A {@code style} attribute is in the cascade: its relative values are of what is around the element, and follow it. */
    @Test
    public void aStyleAttributesRelativeValuesAreOfTheElementAroundIt() {
        show("<p style='font-size: 80%'>a <span style='font-size: 0.5em; display: inline-block; margin-left: 2em'>b</span>", "body { font-size: 50px }");
        assertEquals(40f, tag("p").computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0.01f);
        assertEquals(20f, tag("span").computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0.01f);
        assertEquals("of its own size", 40f, tag("span").box().margin().left, 0.01f);
        tag("p").attribute("style", "font-size: 200px");
        document.update(400, 300);
        assertEquals(100f, tag("span").computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0.01f);
    }

    /** The fieldset's border runs through the middle of its legend, which is as wide as its words. */
    @Test
    public void aLegendSitsOnTheBorder() {
        show("<fieldset><legend align=right>Words</legend><p>inside", "body, p { margin: 0 } fieldset { margin: 0; padding: 0; border: 10px solid } "
                + "legend { line-height: 30px }");
        Box legend = tag("legend").box(), inside = tag("p").box(), around = tag("fieldset").box();
        assertEquals(0f, legend.y(), 0.01f);
        assertEquals("at the right", around.width() - 10f, legend.x() + legend.width(), 0.01f);
        assertTrue(legend.width() < 100f);
        assertEquals("under the legend", 30f, inside.y(), 0.01f);
    }

    /** A list item's number is on its first line's baseline, however far raised text pushes that down. */
    @Test
    public void aMarkerIsOnItsLinesBaseline() {
        show("<ol><li>plain<li>x<sup>2</sup></ol>", "sup { line-height: 60px }");
        List<UIElement> items = List.copyOf(tag("ol").children());
        float[] down = new float[2];
        for (int i = 0; i < 2; i++) {
            Box item = items.get(i).box(), marker = null, words = null;
            for (Box each : item.children()) {
                if (each.node().isPseudo("::marker")) marker = each;
                else if (words == null) words = each;
            }
            down[i] = words.y() - marker.y();
            assertTrue("the second line is taller", i == 0 || item.height() > items.get(0).box().height() + 5f);
        }
        assertEquals(down[0], down[1], 0.5f);
    }

    @Test
    public void scopeOutsideAScopeIsThePage() {
        show("<p>words", ":scope { color: #00ff00 } :scope p { font-size: 33px }");
        assertEquals(0xFF00FF00, color("html"));
        assertEquals(33f, tag("p").computedStyle().get(StylePropertyRegistry.FONT_SIZE), 0f);
    }

    /** A line cut short with an ellipsis needs as much room as it would whole: only its own box may be narrower. */
    @Test
    public void anEllipsisTakesNothingOffAColumn() {
        show("<div><i>a</i><p>Words that go on for a good while longer than this</div>",
                "div { display: grid; grid-template-columns: 2fr 1fr; width: 300px } p { margin: 0; overflow: visible; white-space: nowrap }");
        float whole = tag("p").box().width();
        view.addStylesheet(HtmlView.sheet("p { text-overflow: ellipsis }", "more"));
        document.update(400, 300);
        assertEquals(whole, tag("p").box().width(), 0.5f);
        assertTrue(whole > 200f);
    }

    /** A form is there to be used: one radio button of a group is on, a label ticks its box, and a slider goes where it is pressed. */
    @Test
    public void controlsAnswerToAPress() {
        show("<form><input type=radio name=a checked><input type=radio name=a id=b><label for=c>Tick</label><input type=checkbox id=c>"
                + "<input type=range min=0 max=10></form>", "input[type=range] { width: 116px; margin: 0 }");
        List<HtmlElement> inputs = all("input");
        press(inputs.get(1), 5f);
        assertFalse(inputs.get(0).isChecked());
        assertTrue(inputs.get(1).isChecked());
        press(tag("label"), 5f);
        assertTrue(inputs.get(2).isChecked());
        press(inputs.get(3), 8f + 70f);
        assertEquals("7", inputs.get(3).attributeText("value"));
    }

    private void press(HtmlElement on, float x) {
        int at = Math.round(on.box().worldX() + x), down = Math.round(on.box().worldY() + on.box().height() / 2f);
        for (int each = 0; each < 3; each++) {
            document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(at, down, 0, 0, each == 0 ? CgMouseCodes.NONE : 0, each == 1, 0f, each));
            document.frame(1f / 60f, 400f, 300f);
        }
    }

    private List<HtmlElement> all(String name) {
        List<HtmlElement> found = new ArrayList<>();
        collect(view.shadowRoot(), name, found);
        return found;
    }

    private static void collect(UINode in, String name, List<HtmlElement> out) {
        for (UIElement child : in.children()) {
            if (child instanceof HtmlElement tag && tag.html().tag().equals(name)) out.add(tag);
            collect(child, name, out);
        }
    }

    /** A control's size is of its own font, and is its contents' whatever box-sizing says. */
    @Test
    public void aControlIsAsLargeAsWhatItHolds() {
        show("<input size=10><textarea rows=3></textarea><select><option>One<option>A longer one</select>",
                "* { box-sizing: border-box } input { font-size: 20px }");
        assertEquals("10 letters at 20px, and its edges", 156.5f, tag("input").box().width(), 1.5f);
        assertEquals(51f, tag("textarea").box().height(), 1f);
        assertTrue("as wide as its widest choice", tag("select").box().width() > 80f);
    }

    @Test
    public void aStyleAttributeSetsVariables() {
        show("<section style='--wide: 40px'><div style='--tall: 30px; width: calc(var(--wide) * 2)'></div></section>", "div { height: var(--tall) }");
        assertEquals(80f, tag("div").box().width(), 0.1f);
        assertEquals(30f, tag("div").box().height(), 0.1f);
    }
}
