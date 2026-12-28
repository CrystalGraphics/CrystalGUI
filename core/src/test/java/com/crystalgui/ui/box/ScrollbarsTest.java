package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;

/** The engine's own scrollbars, in an app on the web's values. */
public class ScrollbarsTest extends UiDocumentTestBase {

    private UIElement log, line;

    /** A 100px square that scrolls, holding 400px of content. */
    private void build(CssDefaults defaults, String css) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".log { width: 100px; height: 100px; overflow: auto; } .line { height: 400px; } " + css));
        log = new UIElement().addClass("log");
        log.set(Attribute.CSS_DEFAULTS, defaults);
        line = new UIElement().addClass("line");
        log.append(line);
        document.append(log);
        for (int i = 0; i < 3; i++) frame();
    }

    @Test
    public void aBarTakesRoomOnlyInAnAppOnTheWebsValues() {
        build(CssDefaults.WEB, "");
        assertEquals(85f, widthOf(line), 0.5f);
        assertEquals(85f, log.box().clientWidth(), 0.5f);
    }

    @Test
    public void aBarLiesOverNothingElsewhere() {
        build(CssDefaults.TODAY, ".line { width: 100%; }");
        assertEquals(100f, widthOf(line), 0.5f);
    }

    @Test
    public void theRoomGoesWithTheOverflow() {
        build(CssDefaults.WEB, "");
        line.addClass("short");
        document.styles().addStylesheet(StyleSheet.parse(".line.short { height: 20px; }"));
        for (int i = 0; i < 3; i++) frame();
        assertEquals(100f, widthOf(line), 0.5f);
    }

    @Test
    public void noWidthNoBar() {
        build(CssDefaults.WEB, ".log { scrollbar-width: none; }");
        assertEquals(100f, widthOf(line), 0.5f);
    }

    @Test
    public void theArrowsStepTheTrackPagesAndTheThumbDrags() {
        build(CssDefaults.WEB, "");
        float x = log.box().worldX() + 92f, y = log.box().worldY();
        // Arrows 15px each, and 3px of gap: the thumb has 64px to travel in, and takes 17 of them
        click(x, y + 92f);
        assertEquals(40f, log.scrollTop(), 0.5f);
        click(x, y + 8f);
        assertEquals(0f, log.scrollTop(), 0.5f);
        click(x, y + 70f);
        assertEquals(85f, log.scrollTop(), 0.5f);
        press(x, y + 36f);
        move(x, y + 46f);
        frame();
        release(x, y + 46f);
        assertEquals(85f + 10f * 300f / 47f, log.scrollTop(), 1f);
    }
}
