package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * {@code spring()} and what an interrupted transition keeps of its speed, one test per row of the motion engine's
 * interruption table: a timed curve interrupting a timed one is the web's, with its reversing rule; a spring keeps the
 * speed through its own response; a timed curve interrupting a spring keeps it and lets it go by its end; per component.
 */
public class SpringInterruptionTest {

    private static final long ZERO = 1_000_000_000L;
    private long now = ZERO;
    private UIDocument document;
    private UIElement card;

    private void play(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 0px; height: 5px; align-self: flex-start; transition: width 1s linear; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        document.update(1000f, 200f);
    }

    private float width(double seconds) {
        now = ZERO + (long) (seconds * 1e9);
        document.update(1000f, 200f);
        return card.box().width();
    }

    /** px a second at {@code seconds}, from the motion just after it: second order, so a spring's pull is not counted. */
    private double speed(double seconds) {
        double h = 0.002;
        float a = width(seconds), b = width(seconds + h), c = width(seconds + 2 * h);
        return (4 * b - c - 3 * a) / (2 * h);
    }

    private Transform transform() {
        return card.getStyle().getComputed(StylePropertyRegistry.TRANSFORM);
    }

    @Test
    public void springParsesAsCrystalGuisOwnEasing() {
        CssTimingFunction spring = (CssTimingFunction) TransitionSpec.parseTimingFunction("spring(0.3)");
        assertEquals(0.3, ((CgSpringEasing) spring.curve()).getBounce(), 0);
        assertEquals("spring(0.3)", spring.css());
        assertEquals(0, ((CgSpringEasing) ((CssTimingFunction) TransitionSpec.parseTimingFunction("spring()")).curve())
                .getBounce(), 0);
        for (String bad : new String[]{"spring(2)", "spring(-1.5)", "spring(a)"}) {
            try {
                TransitionSpec.parseTimingFunction(bad);
                throw new AssertionError(bad + " parsed");
            } catch (IllegalArgumentException expected) {
                // refused, as an unknown function is
            }
        }
    }

    @Test
    public void aSpringTransitionSettlesByItsEnd() {
        play(".card { transition: width 1s spring(0.4); } .card.go { width: 100px; }");
        card.addClass("go");
        width(0);
        float peak = 0;
        for (int i = 1; i < 100; i++) peak = Math.max(peak, width(i / 100.0));
        assertTrue("overshoots on the way: " + peak, peak > 102);
        assertEquals(100f, width(0.999), 0.2f);
        assertEquals(100f, width(1.2), 0f);
    }

    @Test
    public void timedInterruptingTimedIsTheWebs() {
        play(".card.go { width: 100px; } .card.far { width: 200px; }");
        card.addClass("go");
        width(0);
        assertEquals(30f, width(0.3), 0.01f);
        card.addClass("far");
        width(0.3);
        // From where it shows, at the new curve's own speed: 170 px over a second
        assertEquals(30f + 170f * 0.5f, width(0.8), 0.05f);
    }

    @Test
    public void goingBackShortensByHowFarItHadGone() {
        play(".card.go { width: 100px; }");
        card.addClass("go");
        width(0);
        assertEquals(30f, width(0.3), 0.01f);
        card.removeClass("go");
        width(0.3);
        // Back to where it started: 0.3 of its second, as CSS's reversing shortening factor
        assertEquals(15f, width(0.45), 0.05f);
        assertEquals(0f, width(0.6), 0.01f);
    }

    @Test
    public void aSpringInterruptingATimedCurveKeepsItsSpeed() {
        play(".card.go { width: 100px; } .card.far { width: 200px; transition: width 1s spring(0); }");
        card.addClass("go");
        width(0);
        double before = speed(0.28);
        assertEquals(100, before, 0.5);
        width(0.3);
        card.addClass("far");
        width(0.3);
        assertEquals("leaves at the speed it had", before, speed(0.3), 6);
        assertEquals("settled before its end", 200f, width(1.299), 0.3f);
        assertEquals(200f, width(1.3), 0f);
    }

    @Test
    public void aTimedCurveInterruptingASpringKeepsItsSpeedAndLetsItGo() {
        play(".card { transition: width 1s spring(0.2); } .card.go { width: 100px; } "
                + ".card.far { width: 200px; transition: width 1s linear; }");
        card.addClass("go");
        width(0);
        double before = speed(0.198);
        assertTrue("the spring is moving: " + before, before > 50);
        width(0.2);
        card.addClass("far");
        float shown = width(0.2);
        assertEquals("leaves at the spring's speed, not the line's", before, speed(0.2), 8);
        double nearEnd = speed(1.15);
        assertEquals("the line's own speed by the end: the carried speed let go", 200 - shown, nearEnd, 30);
        assertEquals(200f, width(1.2), 0f);
    }

    @Test
    public void speedIsKeptPerComponent() {
        play(".card { transform: translate(0px, 0px); transition: transform 1s spring(0); } "
                + ".card.go { transform: translate(100px, 0px); } "
                + ".card.up { transform: translate(100px, 100px); }");
        card.addClass("go");
        width(0);
        width(0.2);
        float x0 = transform().ops().get(0).lx().value;
        width(0.202);
        double vx = (transform().ops().get(0).lx().value - x0) / 0.002;
        assertTrue("moving in x: " + vx, vx > 50);
        width(0.21);
        card.addClass("up");
        width(0.21);
        float x1 = transform().ops().get(0).lx().value;
        width(0.212);
        double after = (transform().ops().get(0).lx().value - x1) / 0.002;
        // Retargeted only in y: x keeps going at the speed it had, where a restart from rest would stand still
        assertTrue("x keeps its speed: " + after + " against " + vx, after > 0.6 * vx);
    }

    @Test
    public void aPhysicsSpringTimesItself() {
        CgSpringEasing spring = CgSpringEasing.physics(1, 170, 26, 0);
        EffectTiming timing = EffectTiming.spring(spring);
        assertEquals(spring.seconds() * 1000, timing.duration(), 1e-9);
        assertEquals(spring, timing.easing());
    }
}
