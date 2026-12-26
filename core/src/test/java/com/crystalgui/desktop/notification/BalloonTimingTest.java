package com.crystalgui.desktop.notification;

import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A balloon's fades are the sheet's, and its wait is the document's time, paused under the pointer. */
public class BalloonTimingTest extends UiDocumentTestBase {

    private NotificationService service;
    private NotificationBalloons layer;

    @Before
    public void lay() {
        withDefaultStyles();
        service = new NotificationService();
        NotificationService.install(service, () -> service, () -> null);
        layer = new NotificationBalloons();
        document.append(layer);
        frame();
    }

    private UIElement card() {
        for (UIElement child : layer.children()) {
            if (child instanceof NotificationCard) return child;
        }
        return null;
    }

    private static float opacity(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    @Test
    public void aBalloonRaisedBetweenFramesFadesIn() {
        // Raised between frames, where off-thread work lands: it still starts from its @starting-style
        service.show(Notification.info("File Changed").withDetail("a.java was changed"));
        frame(0.05f);
        UIElement card = card();
        assertNotNull("the balloon was added", card);
        assertEquals("its first frame starts from the starting style", 0f, opacity(card), 0.001f);
        frame(0.05f);
        assertTrue("fading in, " + opacity(card), opacity(card) > 0f && opacity(card) < 1f);
        frame(0.2f);
        assertEquals(1f, opacity(card), 0.001f);
    }

    @Test
    public void itFadesOutAfterItsWaitThenGoes() {
        service.show(Notification.info("Saved"));
        frame(0.3f);
        UIElement card = card();
        frame((float) NotificationBalloons.LINGER_SECONDS - 0.25f);
        assertTrue("still there before its wait ends", card.isConnected());
        frame(0.3f);
        frame(0.05f);
        assertTrue("fading out, " + opacity(card), card.isExiting() && opacity(card) < 1f);
        frame(0.2f);
        frame(0.016f);
        assertNull("gone once its fade has played", card());
    }

    @Test
    public void theWaitPausesWhileThePointerIsOnIt() {
        service.show(Notification.info("Build failed").withDetail("3 errors"));
        frame(0.3f);
        UIElement card = card();
        int[] centre = centreOf(card);
        move(centre[0], centre[1]);
        frame();
        frame((float) NotificationBalloons.LINGER_SECONDS + 1f);
        assertTrue("held while hovered", card.isConnected() && !card.isExiting());
    }

    @Test
    public void movedMidWaitItRunsOnFromWhereItWas() {
        service.show(Notification.info("Saved"));
        frame(0.3f);
        UIElement card = card();
        frame((float) NotificationBalloons.LINGER_SECONDS - 2f);
        layer.removeSelf();
        frame(5f);
        document.append(layer);
        frame(1.5f);
        assertTrue("half a second of its wait left", card.isConnected() && !card.isExiting());
        frame(1f);
        assertTrue("then it leaves", card.isExiting() || !card.isConnected());
    }
}
