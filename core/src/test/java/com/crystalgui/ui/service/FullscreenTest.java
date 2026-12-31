package com.crystalgui.ui.service;

import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Full screen's one path: what leaves it, and the host's window filled once however many elements hold it. */
public class FullscreenTest extends UiDocumentTestBase {

    private int filled, putBack;
    private UIElement film;

    @Before
    public void window() {
        CgPlatform.provide(CgHostWindow.HOST, new CgHostWindow.Host() {
            @Override public void hide() { }
            @Override public void show() { }
            @Override public boolean visible() { return true; }
            @Override public Runnable fillMonitor() {
                filled++;
                return () -> putBack++;
            }
        });
        film = new UIElement();
        document.append(film);
        frame();
    }

    @After
    public void noWindow() {
        CgPlatform.provide(CgHostWindow.HOST, CgHostWindow.Host.NONE);
    }

    /** The fade, the switch and the wait for the new size. */
    private static void settle(UIDocument on) {
        for (int i = 0; i < 40; i++) on.frame(0.05f, 800, 600);
    }

    @Test
    public void escapeAndRemovalEachPutItBack() {
        document.fullscreen().request(film);
        assertTrue(document.fullscreen().is(film));
        settle(document);
        assertTrue(document.isPromoted(film));
        assertTrue(document.dismiss().escape(null));
        settle(document);
        assertFalse(document.isPromoted(film));

        document.fullscreen().request(film);
        settle(document);
        document.remove(film);
        frame();
        assertNull(document.fullscreen().element());
        assertEquals(2, filled);
        assertEquals(2, putBack);
    }

    @Test
    public void theBlackFadesBothWays() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.fullscreen().request(film);
        boolean in = false, out = false;
        for (int i = 0; i < 80; i++) {
            frame(0.02f);
            UIElement veil = (UIElement) document.querySelector(".fullscreen-veil");
            if (veil == null) break;
            float opacity = veil.getStyle().getComputed(StylePropertyRegistry.OPACITY);
            boolean partly = opacity > 0.05f && opacity < 0.95f;
            if (partly && !document.isPromoted(film)) in = true;
            if (partly && document.isPromoted(film)) out = true;
        }
        assertTrue("to black " + in + ", back " + out, in && out);
    }

    @Test
    public void theHostsWindowIsHeldUntilTheLastLeaves() {
        UIDocument inner = new UIDocument().markFrameThread();
        UIElement video = new UIElement();
        inner.append(video);

        document.fullscreen().request(film);
        inner.fullscreen().request(video);
        settle(document);
        settle(inner);
        document.fullscreen().exit(film);
        settle(document);
        assertEquals(0, putBack);
        inner.fullscreen().exit(video);
        settle(inner);
        assertEquals(1, filled);
        assertEquals(1, putBack);
    }
}
