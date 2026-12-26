package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** A motion in a variable: a time and a curve a sheet's transition and Java's animations both take, by element. */
public class ThemeMotionTest {

    private long now = 1_000_000_000L;
    private UIDocument document;

    private float at(UIElement element, double seconds) {
        now += (long) (seconds * 1e9);
        document.update(200f, 200f);
        return element.box().width();
    }

    private UIElement knob(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                ".knob { height: 10px; width: 0px; align-self: flex-start; } .knob.on { width: 100px; } " + css));
        UIElement knob = new UIElement().addClass("knob");
        document.append(knob);
        document.update(200f, 200f);
        return knob;
    }

    @Test
    public void aTransitionTakesItsTimeCurveAndADelayBesideThem() {
        UIElement knob = knob(":root { --m: 1s linear; } .knob { transition: width var(--m, 9s ease) 1s; }");
        knob.addClass("on");
        at(knob, 0);
        assertEquals("its delay", 0f, at(knob, 0.9), 0.5f);
        assertEquals(50f, at(knob, 0.6), 0.5f);
    }

    @Test
    public void noTimeStillWaitsItsDelay() {
        UIElement knob = knob(":root { --m: 0ms linear; } .knob { transition: width var(--m) 1s; }");
        knob.addClass("on");
        assertEquals(0f, at(knob, 0), 0.5f);
        assertEquals(0f, at(knob, 0.9), 0.5f);
        assertEquals(100f, at(knob, 0.2), 0.5f);
    }

    @Test
    public void noTimeAndNoDelayChangesAtOnce() {
        UIElement knob = knob(".knob { transition: width 0ms linear; }");
        knob.addClass("on");
        assertEquals(100f, at(knob, 0), 0.5f);
    }

    @Test
    public void javaReadsTheNearestOne() {
        UIElement knob = knob(":root { --m: 400ms linear; } .calm { --m: 2s linear 100ms; } .bad { --m: gold; }");
        UIElement inside = new UIElement();
        assertEquals(400, EffectTiming.of(knob, "--m", "1ms linear").duration(), 0);
        assertSame(CgEasings.LINEAR, EffectTiming.of(knob, "--m", "1ms ease").easing());
        knob.addClass("calm").append(inside);
        document.update(200f, 200f);
        assertEquals("inherited", 2000, EffectTiming.of(inside, "--m", "1ms linear").duration(), 0);
        assertEquals(100, EffectTiming.of(inside, "--m", "1ms linear").delay(), 0);
        assertEquals("unset", 70, EffectTiming.of(knob, "--none", "70ms linear").duration(), 0);
        assertEquals("a time alone", 250, EffectTiming.of(knob, "--none", "250ms").duration(), 0);
        assertSame("a curve alone", CgEasings.LINEAR, EffectTiming.of(knob, "--none", "linear").easing());
        knob.removeClass("calm").addClass("bad");
        document.update(200f, 200f);
        assertEquals("not a motion", 70, EffectTiming.of(knob, "--m", "70ms linear").duration(), 0);
        assertThrows(IllegalArgumentException.class, () -> EffectTiming.of(knob, "--none", "width 1s"));
    }
}
