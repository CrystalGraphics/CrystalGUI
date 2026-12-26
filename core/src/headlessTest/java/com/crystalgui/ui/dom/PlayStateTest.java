package com.crystalgui.ui.dom;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.sheet.StyleSheet;

/** {@link UIElement#playState}: a state held until the animations it started end. */
public class PlayStateTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;
    private int done;

    private void build(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes out { from { opacity: 1; } to { opacity: 0; } } .card { width: 20px; height: 20px; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        frame(0);
    }

    private void frame(double seconds) {
        now += (long) (seconds * 1e9);
        document.frame((float) seconds, 200f, 200f);
    }

    @Test
    public void doneRunsWhenTheStatesAnimationEnds() {
        build(".card:state(closing) { animation: out 300ms linear both; }");
        card.playState("closing", () -> done++);
        frame(0.1);
        frame(0.1);
        assertEquals("still playing", 0, done);
        // It started at the first style pass after the state, so it ends past 0.4 s; the hook hears it a frame later
        frame(0.3);
        frame(0.016);
        assertEquals(1, done);
        assertTrue("the state holds its end until let go", card.hasState("closing"));
    }

    @Test
    public void stoppedItRunsNothingAndLetsTheStateGo() {
        build(".card:state(closing) { animation: out 300ms linear both; }");
        Connection closing = card.playState("closing", () -> done++);
        frame(0.1);
        closing.disconnect();
        assertFalse(card.hasState("closing"));
        frame(0.5);
        assertEquals(0, done);
    }

    @Test
    public void withNothingToPlayDoneRunsAfterAStylePass() {
        build("");
        card.playState("closing", () -> done++);
        frame(0.016);
        frame(0.016);
        assertEquals(1, done);
    }

    /** An animation already running inside it is not the state's: a window's content animating does not hold its close. */
    @Test
    public void whatAlreadyPlaysInsideItDoesNotHoldIt() {
        build(".card:state(closing) { animation: out 100ms linear both; }");
        UIElement inside = new UIElement();
        card.append(inside);
        inside.animate(Arrays.asList(Keyframe.at(0).set("opacity", "1"), Keyframe.at(1).set("opacity", "0")),
                EffectTiming.of(5000));
        frame(0.016);
        card.playState("closing", () -> done++);
        for (int i = 0; i < 10; i++) frame(0.02);
        assertEquals(1, done);
    }
}
