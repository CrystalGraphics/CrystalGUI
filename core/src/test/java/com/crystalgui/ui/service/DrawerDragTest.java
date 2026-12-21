package com.crystalgui.ui.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

/**
 * A drawer a drag drives: the pointer moves its {@link DrivenTimeline}, a stylesheet animates by it, and letting go
 * springs it from the hand's speed, which the {@link Drag} reports.
 */
public class DrawerDragTest extends UiDocumentTestBase {

    private static final float TRAVEL = 240f;

    private long millis = 10_000;
    private UIElement drawer;
    private DrivenTimeline open;
    private float releasedWith = Float.NaN;

    private Drag grab() {
        timeByFrames();
        document.input().useClock(() -> millis);
        document.styles().addStylesheet(StyleSheet.parse(".drawer { width: 240px; height: 40px;"
                + " animation: open 1s linear both; animation-timeline: --drawer; }"
                + " @keyframes open { from { opacity: 0; } to { opacity: 1; } }"));
        drawer = new UIElement().addClass("drawer");
        document.append(drawer);
        open = new DrivenTimeline(drawer);
        DrivenTimeline.publish(drawer, "--drawer", open);
        frame();
        return Drag.start(drawer, 0f, 10f, CgMouseCodes.LEFT_BUTTON, null, 0f, new Drag.Listener() {
            @Override
            public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                open.follow(dx / TRAVEL);
            }

            @Override
            public void onDragEnd(float x, float y, float velocityX, float velocityY) {
                releasedWith = velocityX;
                open.release(x > TRAVEL / 2 ? 1 : 0, velocityX / TRAVEL);
            }
        });
    }

    /** Ten moves of 15px, 10ms apart: 1500px a second. */
    private void drag(Drag drag) {
        for (int i = 1; i <= 10; i++) {
            millis += 10;
            drag.pointerMoved(15f * i, 10f);
        }
    }

    private float opacity() {
        return drawer.getStyle().getComputed(StylePropertyRegistry.OPACITY);
    }

    @Test
    public void theStylesheetFollowsThePointer() {
        Drag drag = grab();
        drag(drag);
        frame();
        assertEquals(150f / TRAVEL, open.at(), 1e-4f);
        assertEquals("the @keyframes at the drawer's progress", 150f / TRAVEL, opacity(), 0.01f);
    }

    @Test
    public void lettingGoSpringsOnFromTheHandsSpeed() {
        Drag drag = grab();
        drag(drag);
        drag.end(150f, 10f);
        assertEquals("the hand's speed, fitted from its moves", 1500f, releasedWith, 30f);
        float before = open.at();
        frame(0.008f);
        double speed = (open.at() - before) / 0.008;
        assertEquals("it leaves at the hand's speed, in progress a second", 1500 / TRAVEL, speed, 0.6);
        for (int f = 0; f < 60; f++) frame();
        assertEquals("open", 1f, open.at(), 0f);
        assertEquals(1f, opacity(), 0.01f);
    }

    @Test
    public void aHandHeldStillLetsGoWithNoSpeed() {
        Drag drag = grab();
        drag(drag);
        millis += 200;
        drag.end(150f, 10f);
        assertEquals(0f, releasedWith, 0f);
        assertTrue(open.progress().isRunning());
    }
}
