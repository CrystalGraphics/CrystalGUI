package com.crystalgui.html.view;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/** A page in a frame 200 by 100, in a document 800 by 600. */
public class HtmlFrameTest extends UiDocumentTestBase {

    private final List<String> opened = new ArrayList<>();
    private final HtmlFrame frame = new HtmlFrame(new HtmlHost() {
        @Override
        public void open(String address) {
            opened.add(address);
        }
    });

    @Before
    public void place() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        UIElement around = new UIElement().layout(l -> l.width(200).height(100).marginLeft(50).marginTop(40));
        frame.layout(l -> l.widthPercent(100f).heightPercent(100f));
        around.append(frame);
        document.append(around);
    }

    private void show(String html) {
        frame.page().show(HtmlParser.document(html));
        frames(4);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) document.frame(1f / 60f, 800f, 600f);
    }

    private UIElement tag(String name) {
        return frame.page().elementOf(frame.page().page().first(name));
    }

    private <T> T is(String tag, StyleProperty<T> property) {
        return tag(tag).computedStyle().get(property);
    }

    private void mouse(float x, float y, int button, boolean pressed, float wheel) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) x, (int) y, 0, 0, button, pressed, wheel, 1L));
        frames(2);
    }

    @Test
    public void itsWindowIsTheFrame() {
        show("<style>body { margin: 0 } div { width: 50vw; height: 100vh } p { color: #ff0000 }"
                + "@media (width <= 200px) { p { color: #00ff00 } }</style><div></div><p>one");
        assertEquals(100f, tag("div").box().width(), 0f);
        assertEquals(100f, tag("div").box().height(), 0f);
        assertEquals(0xFF00FF00, (int) is("p", StylePropertyRegistry.COLOR));

        frame.setZoom(0.5f);
        frames(3);
        assertEquals("twice as much fits", 200f, tag("div").box().width(), 0f);
        assertEquals(0xFFFF0000, (int) is("p", StylePropertyRegistry.COLOR));
    }

    @Test
    public void aDragFromBelowAShortPageSelectsIt() {
        show("<style>body { margin: 0 } p { margin: 0 }</style><p>one two");
        // A page shorter than its window, as a preview can lay one out
        frame.inner().styles().addStylesheet(StyleSheet.parse(".html-frame > htmlview { height: auto }"));
        frames(3);
        assertTrue(frame.page().box().height() < 60f);
        mouse(200f, 120f, CgMouseCodes.LEFT_BUTTON, true, 0f);
        mouse(52f, 42f, -1, false, 0f);
        mouse(52f, 42f, CgMouseCodes.LEFT_BUTTON, false, 0f);
        assertEquals("one two", frame.inner().selection().text());
    }

    @Test
    public void aRemIsOfItsHtml() {
        show("<style>html { font-size: 10px } p { font-size: 2rem } div { height: 100% } html, body { height: 100%; margin: 0 }</style><p>one<div></div>");
        assertEquals(20f, is("p", StylePropertyRegistry.FONT_SIZE), 0f);
        assertEquals("a chain of 100% heights is the window's", 100f, tag("div").box().height(), 0f);
        frame.page().show(HtmlParser.document("<style>p { font-size: 2rem }</style><p>one"));
        frames(3);
        assertEquals(32f, is("p", StylePropertyRegistry.FONT_SIZE), 0f);
    }

    @Test
    public void itScrollsByItselfAndWhatIsFixedStays() {
        show("<style>body { margin: 0; height: 900px } div { position: fixed; top: 10px; left: 0; width: 20px; height: 20px }</style><div></div>");
        assertEquals(800f, frame.scroller().box().maxScrollTop(), 0f);
        mouse(100f, 90f, CgMouseCodes.NONE, false, 0f);
        mouse(100f, 90f, CgMouseCodes.NONE, false, 1f);
        frames(60);
        assertTrue("" + frame.scroller().scrollTop(), frame.scroller().scrollTop() > 0f);
        assertEquals(10f, Box.originIn(tag("div").box(), frame.scroller().box()).y, 0.5f);
    }

    @Test
    public void aClickIsWhereItLands() {
        show("<style>body { margin: 0 } a { display: block; margin: 30px 0 0 50px; width: 60px; height: 20px } a:hover { color: #00ff00 }</style>"
                + "<a href='https://example.com'>go</a>");
        mouse(50f + 60f, 40f + 40f, CgMouseCodes.NONE, false, 0f);
        assertEquals(0xFF00FF00, (int) is("a", StylePropertyRegistry.COLOR));
        mouse(50f + 60f, 40f + 40f, 0, true, 0f);
        mouse(50f + 60f, 40f + 40f, 0, false, 0f);
        assertEquals(List.of("https://example.com"), opened);
        mouse(10f, 10f, CgMouseCodes.NONE, false, 0f);
        assertEquals("it left", 0xFF0000EE, (int) is("a", StylePropertyRegistry.COLOR));
    }

    /** The window paints the background of html, or of body where html has none, and neither paints it again. */
    @Test
    public void theWindowHasThePagesBackground() {
        show("<body style='background: linear-gradient(red, blue)'><p>one");
        assertEquals(tag("body"), frame.scroller().backgroundFrom());
        assertTrue(tag("body").backgroundTaken());
        show("<html style='background: red'><body style='background: blue'><p>one");
        assertEquals(tag("html"), frame.scroller().backgroundFrom());
        assertEquals(tag("html"), frame.scroller().backgroundArea());
        assertFalse(tag("body").backgroundTaken());
    }

    @Test
    public void itIsPutAwayAndComesBack() {
        show("<p>one");
        UIElement around = frame.parentElement();
        HtmlNode page = frame.page().page();
        around.remove(frame);
        frames(2);
        around.append(frame);
        frames(3);
        assertEquals(page, frame.page().page());
        assertTrue(tag("p").box().height() > 0f);
    }
}
