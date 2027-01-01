package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @starting-style}: where an element's transitions run from when it appears. */
public class StartingStyleTest extends UiDocumentTestBase {

    private long now = 1_000_000_000L;

    @Before
    public void ownClock() {
        document.timeline().virtualClock(() -> now);
    }

    /** Past the end of the one-second transition. */
    private void finish() {
        now += 2_000_000_000L;
        frame();
        frame();
    }

    private float opacity(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    private UIElement show(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement box = new UIElement().addClass("toast");
        document.append(box);
        frame();
        return box;
    }

    @Test
    public void aNewElementFadesInFromItsStartingStyle() {
        UIElement toast = show(".toast { opacity: 1; transition: opacity 1s linear; }"
                + " @starting-style { .toast { opacity: 0; } }");
        assertTrue(opacity(toast) < 0.2f);
        finish();
        assertEquals(1f, opacity(toast), 0.001f);
    }

    /** A menu's first frames can take longer than its fade: it waits to be seen until one was quick. */
    @Test
    public void aFadeInWaitsForAQuickFrame() {
        document.styles().animations().holdSlowStarts(() -> true);
        UIElement toast = show(".toast { opacity: 1; transition: opacity 100ms linear; }"
                + " @starting-style { .toast { opacity: 0; } }");
        for (int slow = 0; slow < 2; slow++) {
            now += 200_000_000L;
            frame();
            assertTrue("shown before a quick frame", opacity(toast) < 0.05f);
        }
        now += 8_000_000L;
        frame();
        assertTrue("began at its start", opacity(toast) < 0.2f);
        now += 50_000_000L;
        frame();
        // 9 ms in, and at most a thirtieth of a second more
        assertEquals(0.42f, opacity(toast), 0.05f);
    }

    @Test
    public void theNestedFormReadsToo() {
        UIElement toast = show(".toast { opacity: 1; transition: opacity 1s linear; @starting-style { opacity: 0; } }");
        assertTrue(opacity(toast) < 0.2f);
    }

    @Test
    public void itFadesInAgainAfterDisplayNone() {
        UIElement toast = show(".toast { opacity: 1; transition: opacity 1s linear; }"
                + " .toast.gone { display: none; } @starting-style { .toast { opacity: 0; } }");
        finish();
        toast.addClass("gone");
        frame();
        assertEquals(1f, opacity(toast), 0.001f);
        toast.removeClass("gone");
        frame();
        assertTrue(opacity(toast) < 0.2f);
    }

    @Test
    public void itFadesInWhenAParentsRuleShowsIt() {
        UIElement card = show(".toast { display: none; opacity: 1; transform: translateY(0); transition: opacity 1s, transform 1s; }"
                + " .holder.open .toast { display: flex; }"
                + " @starting-style { .toast { opacity: 0; transform: translateY(30px); } }");
        UIElement holder = new UIElement().addClass("holder");
        document.append(holder);
        holder.append(card);
        finish();
        holder.addClass("open");
        frame();
        assertTrue("opacity " + opacity(card), opacity(card) < 0.2f);
    }

    @Test
    public void aClassChangeStartsNothingOver() {
        UIElement toast = show(".toast { opacity: 1; } @starting-style { .toast { opacity: 0; } }");
        toast.addClass("other");
        frame();
        assertEquals(1f, opacity(toast), 0.001f);
    }
}
