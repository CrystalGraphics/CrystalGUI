package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import com.crystalgui.style.transition.TransitionSpec;

/** CSS's step and piecewise easing functions, in transitions as in animations. */
public class TimingFunctionTest {

    private static double at(String function, double t) {
        return TransitionSpec.parseTimingFunction(function).ease(t);
    }

    @Test
    public void stepsJumpWhereTheySay() {
        assertEquals(0.25, at("steps(4)", 0.3), 1e-6);
        assertEquals(0.5, at("steps(4, jump-start)", 0.3), 1e-6);
        assertEquals(0.4, at("steps(4, jump-both)", 0.3), 1e-6);
        assertEquals(1.0 / 3, at("steps(4, jump-none)", 0.3), 1e-6);
        assertEquals(1.0, at("step-start", 0.1), 1e-6);
        assertEquals(0.0, at("step-end", 0.9), 1e-6);
    }

    @Test
    public void linearGoesThroughItsStops() {
        assertEquals(0.8, at("linear(0, 0.8 20%, 1)", 0.2), 1e-5);
        assertEquals(0.9, at("linear(0, 0.8 20%, 1)", 0.6), 1e-5);
        assertEquals(0.5, at("linear(0, 0.5, 1)", 0.5), 1e-5);
        // Two positions on one stop hold its value between them
        assertEquals(0.5, at("linear(0, 0.5 25% 75%, 1)", 0.5), 1e-5);
    }

    @Test
    public void aTransitionWritesThemBack() {
        String css = "left 1000ms steps(3, jump-both), top 200ms linear(0 0%, 0.5 50%, 1 100%)";
        assertEquals(css, TransitionSpec.write(TransitionSpec.parse(css)));
    }

    @Test
    public void aTransitionsPartsInAnyOrderAndAnyLeftOut() {
        assertEquals("left 200ms 50ms linear", TransitionSpec.write(TransitionSpec.parse("linear 200ms left 50ms")));
        assertEquals("display 0ms linear allow-discrete", TransitionSpec.write(TransitionSpec.parse("display linear allow-discrete")));
        assertThrows(IllegalArgumentException.class, () -> TransitionSpec.parse("left 200"));
        assertThrows(IllegalArgumentException.class, () -> TransitionSpec.parse("left 1s steps(0)"));
    }

    @Test
    public void whatCssRefuses() {
        for (String bad : new String[] {"steps(0)", "steps(1, jump-none)", "linear(1)", "cubic-bezier(-0.1, 0, 1, 1)"}) {
            assertThrows(bad, IllegalArgumentException.class, () -> TransitionSpec.parseTimingFunction(bad));
        }
    }
}
