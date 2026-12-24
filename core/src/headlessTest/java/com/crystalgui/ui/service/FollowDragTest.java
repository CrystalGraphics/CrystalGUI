package com.crystalgui.ui.service;

import static com.crystalgui.ui.service.ServiceFixtures.at;
import static com.crystalgui.ui.service.ServiceFixtures.frame;
import static com.crystalgui.ui.service.ServiceFixtures.move;
import static com.crystalgui.ui.service.ServiceFixtures.press;
import static com.crystalgui.ui.service.ServiceFixtures.release;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@link DrivenTimeline#followDrag}: a real press, moves and a release on its handle. */
public class FollowDragTest {

    private static final int LEFT = CgMouseCodes.LEFT_BUTTON;

    private long millis = 10_000;
    private UIDocument document;
    private DrivenTimeline open;
    private Connection dragging;

    @Before
    public void open() {
        document = new UIDocument();
        document.input().useClock(() -> millis);
        UIElement handle = at("handle", 0, 100, 100, 100);
        handle.append(at("grip", 40, 40, 20, 20));      // what a press at (50, 150) lands on
        document.append(handle);
        open = new DrivenTimeline(handle);
        dragging = open.followDrag(handle, AnimationTimeline.Axis.Y, -200);
        frame(document);
    }

    /** From (50, 150) to {@code y}, in ten moves {@code step} milliseconds apart. */
    private void dragTo(float y, int step) {
        press(document, 50, 150, LEFT);
        for (int i = 1; i <= 10; i++) {
            millis += step;
            move(document, 50, 150 + (y - 150) * i / 10);
        }
    }

    @Test
    public void upOpensItByADistanceBelowZero() {
        dragTo(50, 50);
        assertEquals(0.5f, open.at(), 0.01f);
        move(document, 50, -400);
        assertEquals("no further than the end", 1f, open.at(), 0f);
    }

    @Test
    public void letGoSlowlyItGoesToTheNearerEnd() {
        dragTo(90, 50);
        millis += 300;
        release(document, 50, 90, LEFT);
        assertEquals(0f, open.progress().target(0), 0f);
    }

    @Test
    public void aThrowCarriesOn() {
        dragTo(90, 5);
        release(document, 50, 90, LEFT);
        assertEquals("1200 pixels a second, from under half way", 1f, open.progress().target(0), 0f);
    }

    @Test
    public void aClickMovesNothing() {
        press(document, 50, 150, LEFT);
        release(document, 50, 150, LEFT);
        assertEquals(0f, open.at(), 0f);
        assertFalse(open.progress().isRunning());
    }

    @Test
    public void disconnectedItFollowsNothing() {
        dragging.disconnect();
        dragTo(50, 50);
        assertEquals(0f, open.at(), 0f);
        assertTrue(assertThrows(IllegalArgumentException.class,
                () -> open.followDrag(document, AnimationTimeline.Axis.X, 0)).getMessage().contains("0 pixels"));
    }
}
