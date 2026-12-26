package com.crystalgui.style;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static com.crystalgui.style.property.layout.LayoutProperties.*;
import static org.junit.Assert.assertEquals;

public class LogicalPropertiesTest extends UiDocumentTestBase {

    private UIElement styled(String css, String... classes) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement element = new UIElement();
        for (String cls : classes) element.addClass(cls);
        document.append(element);
        document.update(800f, 600f);
        return element;
    }

    private static String margins(UIElement e) {
        var c = e.computedStyle();
        return c.get(MARGIN_TOP).getValue() + " " + c.get(MARGIN_RIGHT).getValue() + " "
                + c.get(MARGIN_BOTTOM).getValue() + " " + c.get(MARGIN_LEFT).getValue();
    }

    @Test
    public void startIsTheRightSideRightToLeft() {
        UIElement e = styled(".a { direction: rtl; margin-inline-start: 4px; margin-inline-end: 2px; }", "a");
        assertEquals("0.0 4.0 0.0 2.0", margins(e));
    }

    @Test
    public void verticalTurnsSidesAndSizes() {
        UIElement e = styled(".a { writing-mode: vertical-rl; margin-inline-start: 4px; margin-block-start: 2px; "
                + "inline-size: 30px; }", "a");
        assertEquals("4.0 2.0 0.0 0.0", margins(e));
        assertEquals(30f, e.computedStyle().get(HEIGHT).getValue(), 0f);
    }

    @Test
    public void whatIsWrittenLaterWins() {
        UIElement e = styled(".a { direction: rtl; margin-right: 1px; margin-inline-start: 4px; }"
                + " .b { margin-inline-start: 4px; margin-right: 1px; } .b { direction: rtl; }", "a");
        assertEquals("0.0 4.0 0.0 0.0", margins(e));
        UIElement other = new UIElement();
        other.addClass("b");
        document.append(other);
        document.update(800f, 600f);
        assertEquals("0.0 1.0 0.0 0.0", margins(other));
    }

    @Test
    public void aChildTurnsAgainWhenItsParentDoes() {
        UIElement parent = styled(".rtl { direction: rtl; } .child { margin-inline-start: 4px; }");
        UIElement child = new UIElement();
        child.addClass("child");
        parent.append(child);
        document.update(800f, 600f);
        assertEquals("0.0 0.0 0.0 4.0", margins(child));
        parent.addClass("rtl");
        document.update(800f, 600f);
        assertEquals("0.0 4.0 0.0 0.0", margins(child));
        parent.removeClass("rtl");
        document.update(800f, 600f);
        assertEquals("0.0 0.0 0.0 4.0", margins(child));
    }
}
