package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.visual.WebkitInertProperties;
import com.crystalgui.style.property.visual.column.ColumnBreak;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import dev.vfyjxf.taffy.style.AlignContent;

/** The {@code -webkit-} properties with no standard twin: Chromium's legacy names, read as what they stand for. */
public class WebkitLegacyTest extends UiDocumentTestBase {

    private UIElement styled(String css, String clazz) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement element = new UIElement().addClass(clazz);
        document.append(element);
        frame();
        return element;
    }

    /** A 100 x 100 container of two 10 x 10 children, under {@code css} on {@code .a}. */
    private UIElement[] pair(String css) {
        UIElement a = styled(".a { width: 100px; height: 100px; " + css + " } .k { width: 10px; height: 10px; }", "a");
        UIElement first = new UIElement().addClass("k"), second = new UIElement().addClass("k");
        a.append(first);
        a.append(second);
        frame();
        return new UIElement[] {first, second};
    }

    @Test
    public void displayWebkitBoxIsAFlexRow() {
        UIElement[] kids = pair("display: -webkit-box;");
        assertEquals(0f, kids[0].box().y(), 0f);
        assertEquals(0f, kids[1].box().y(), 0f);
        assertEquals(10f, kids[1].box().x() - kids[0].box().x(), 0.5f);
    }

    @Test
    public void boxOrientAndDirectionMakeOneFlexDirection() {
        UIElement[] kids = pair("display: -webkit-box; -webkit-box-orient: vertical; -webkit-box-direction: reverse;");
        assertEquals(0f, kids[1].box().x() - kids[0].box().x(), 0f);
        assertTrue("column-reverse puts the first child lower", kids[0].box().y() > kids[1].box().y());
    }

    @Test
    public void theOldBoxAlignmentWordsMapOntoFlexbox() {
        UIElement box = styled(".a { display: -webkit-box; -webkit-box-pack: justify; -webkit-box-align: center;"
                + " -webkit-box-flex: 2; -webkit-box-ordinal-group: 3; }", "a");
        assertEquals(AlignContent.SPACE_BETWEEN, box.getStyle().getComputed(LayoutProperties.JUSTIFY_CONTENT));
        assertEquals(2f, box.getStyle().getComputed(LayoutProperties.FLEX_GROW), 0f);
        assertEquals(3, (int) box.getStyle().getComputed(StylePropertyRegistry.ORDER));
    }

    @Test
    public void theOldColumnBreakWordAlwaysIsColumn() {
        UIElement element = styled(".a { -webkit-column-break-before: always; }", "a");
        assertEquals(ColumnBreak.COLUMN, element.getStyle().getComputed(StylePropertyRegistry.BREAK_BEFORE));
    }

    @Test
    public void aLegacyOriginLonghandIsWrittenByName() {
        UIElement element = styled(".a { -webkit-transform-origin-x: 25%; }", "a");
        assertEquals(StylePropertyRegistry.TRANSFORM_ORIGIN_X.valueParser.parse("25%").compute(),
                element.getStyle().getComputed(StylePropertyRegistry.TRANSFORM_ORIGIN_X));
    }

    @Test
    public void theOldTextStrokeNamesSetTheStroke() {
        UIElement element = styled(".a { -webkit-text-stroke-width: 3px; -webkit-text-stroke-color: #ff0000; "
                + "-webkit-text-fill-color: #00ff00; }", "a");
        assertEquals("3.0px", element.getStyle().getComputed(StylePropertyRegistry.STROKE_WIDTH).css());
    }

    @Test
    public void theInertWebkitPropertiesCascadeAndInherit() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".a { -webkit-font-smoothing: antialiased; -webkit-user-drag: element; -webkit-locale: \"fr\";"
                        + " -webkit-tap-highlight-color: transparent; -webkit-user-modify: read-write; }"));
        UIElement a = new UIElement().addClass("a"), child = new UIElement();
        a.append(child);
        document.append(a);
        frame();
        assertEquals(WebkitInertProperties.FontSmoothing.ANTIALIASED,
                child.getStyle().getComputed(WebkitInertProperties.WEBKIT_FONT_SMOOTHING));
        assertEquals(WebkitInertProperties.UserDrag.ELEMENT, a.getStyle().getComputed(WebkitInertProperties.WEBKIT_USER_DRAG));
        assertEquals(WebkitInertProperties.UserDrag.AUTO, child.getStyle().computed().get(WebkitInertProperties.WEBKIT_USER_DRAG));
        assertEquals(WebkitInertProperties.UserModify.READ_WRITE,
                child.getStyle().getComputed(WebkitInertProperties.WEBKIT_USER_MODIFY));
    }

    @Test
    public void aPerspectiveOriginAxisReplacesThatAxis() {
        UIElement a = styled(".a { -webkit-perspective-origin-x: 25%; }", "a");
        assertTrue(a.getStyle().computed().isSet(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_X));
        assertTrue(!a.getStyle().computed().isSet(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_Y));
    }

    @Test
    public void textSecurityDrawsBulletsAndKeepsTheText() {
        document.styles().addStylesheet(StyleSheet.parse(".secret { -webkit-text-security: disc; }"));
        UIText text = new UIText("hunter2");
        text.addClass("secret");
        document.append(text);
        frame();
        assertEquals("\u2022\u2022\u2022\u2022\u2022\u2022\u2022", text.displayedText());
        assertEquals("hunter2", text.getText());
    }
}
