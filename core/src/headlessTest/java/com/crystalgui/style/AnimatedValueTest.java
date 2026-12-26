package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** {@link AnimatedValue}: a value moved on its document's time, which keeps its speed when sent somewhere else. */
public class AnimatedValueTest {

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private final UIElement owner = new UIElement();
    private final List<String> ends = new ArrayList<>();
    private final AnimatedValue.Listener log = new AnimatedValue.Listener() {
        @Override
        public void changed(AnimatedValue value) {
        }

        @Override
        public void ended(AnimatedValue value, boolean arrived) {
            ends.add(arrived ? "arrived" : "stopped");
        }
    };

    {
        document.timeline().virtualClock(() -> now);
        document.append(owner);
        frame(0);
    }

    private void frame(double seconds) {
        now += (long) (seconds * 1e9);
        document.frame((float) seconds, 200, 200);
    }

    @Test
    public void aTimedMotionArrivesOnTimeAndSaysSoOnce() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).animateTo(0.5, CgEasings.LINEAR, 100f);
        frame(0.25);
        assertEquals(50f, value.value(), 0.01f);
        assertEquals(200f, value.velocity(0), 0.01f);
        frame(0.25);
        assertEquals(100f, value.value(), 0f);
        assertFalse(value.isRunning());
        assertEquals(0f, value.velocity(0), 0f);
        frame(0.1);
        assertEquals(List.of("arrived"), ends);
    }

    @Test
    public void stoppingIsNotArriving() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).animateTo(1, CgEasings.LINEAR, 100f);
        frame(0.25);
        value.stop();
        frame(0.25);
        assertEquals(25f, value.value(), 0.01f);
        assertEquals(List.of("stopped"), ends);
    }

    @Test
    public void aCurveSentOnKeepsItsSpeed() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).animateTo(0.5, CgEasings.EASE_IN_OUT, 100f);
        frame(0.2);
        float speed = value.velocity(0);
        assertTrue(speed > 100);
        value.animateTo(0.5, CgEasings.EASE_IN_OUT, 300f);
        float from = value.value();
        frame(0.004);
        // Started again from rest, an ease-in-out would leave at almost nothing
        assertEquals(speed, (value.value() - from) / 0.004, 0.1 * speed);
        frame(0.6);
        assertEquals(300f, value.value(), 0f);
    }

    @Test
    public void aSpringKeepsEachNumbersSpeed() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f, 0f).threshold(0.5f).animateTo(AnimatedValue.SPRING, 100f, 0f);
        frame(0.05);
        float across = value.velocity(0);
        assertTrue(across > 100);
        value.animateTo(AnimatedValue.SPRING, 100f, 100f);     // sent down too, not across
        assertEquals("across keeps its speed", across, value.velocity(0), 0.01f);
        assertEquals(0f, value.velocity(1), 0f);
        for (int i = 0; i < 60; i++) frame(1 / 60.0);
        assertEquals(100f, value.value(0), 0f);
        assertEquals(100f, value.value(1), 0f);
        assertEquals(List.of("arrived"), ends);
    }

    @Test
    public void aSpringLetGoWithASpeedCarriesOnThenReturns() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).threshold(0.5f);
        value.withVelocity(2000f).animateTo(CgSpringEasing.physics(1, 170, 26, 0), 0f);
        frame(0.05);
        assertTrue("carried on the way it was thrown: " + value.value(), value.value() > 20);
        for (int i = 0; i < 120; i++) frame(1 / 60.0);
        assertEquals(0f, value.value(), 0f);
    }

    @Test
    public void itStopsWhenItsOwnerLeaves() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).animateTo(1, CgEasings.LINEAR, 100f);
        frame(0.1);
        document.remove(owner);
        frame(0.1);
        assertFalse(value.isRunning());
        assertEquals("told it did not arrive", List.of("stopped"), ends);
        assertEquals("its speed let go, so a later start is not thrown by it", 0f, value.velocity(0), 0f);
    }

    @Test
    public void withNoDocumentItGoesStraightThere() {
        AnimatedValue value = new AnimatedValue(new UIElement(), log, 0f).animateTo(1, CgEasings.LINEAR, 100f);
        assertEquals(100f, value.value(), 0f);
        assertFalse(value.isRunning());
    }

    @Test
    public void shiftingMovesTheWholeMotion() {
        AnimatedValue value = new AnimatedValue(owner, log, 0f).animateTo(1, CgEasings.LINEAR, 100f);
        frame(0.5);
        value.shift(30f);
        assertEquals(80f, value.value(), 0.01f);
        frame(0.25);
        assertEquals("the same motion, 30 further on", 105f, value.value(), 0.01f);
        frame(0.25);
        assertEquals(130f, value.value(), 0f);
    }
}
