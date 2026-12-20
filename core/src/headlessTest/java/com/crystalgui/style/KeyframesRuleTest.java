package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.sheet.KeyframesRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code @keyframes} read and edited from Java, and a running animation following the edit. */
public class KeyframesRuleTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;
    private StyleSheet sheet;

    private void play(String css) {
        TransitionEngine.timeSource(() -> now);
        document = new UIDocument();
        sheet = StyleSheet.parse("@keyframes grow { from { width: 10px; } to { width: 30px; } } " + css
                + " .card { height: 5px; width: 20px; align-self: flex-start; animation: grow 2s linear infinite; }");
        document.styles().addStylesheet(sheet);
        card = new UIElement().addClass("card");
        document.append(card);
        document.update(200f, 200f);
    }

    private float at(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
        return card.box().width();
    }

    @After
    public void restoreClock() {
        TransitionEngine.timeSource(System::nanoTime);
    }

    @Test
    public void theRulesAreReadWithFromAndToAsPercentages() {
        play("");
        KeyframesRule grow = sheet.keyframesRule("grow");
        assertNotNull(grow);
        assertEquals("grow", grow.name());
        assertEquals(2, grow.rules().size());
        assertEquals("0%", grow.rules().get(0).keyText());
        assertEquals("100%", grow.findRule("to").keyText());
        assertEquals("30px", grow.findRule("100%").style().get("width"));
        assertNull(sheet.keyframesRule("nothing"));
    }

    @Test
    public void anAppendedRuleIsFollowedByTheRunningAnimation() {
        play("");
        at(0);
        assertEquals(20f, at(1), 0.5f);
        sheet.keyframesRule("grow").appendRule("50% { width: 100px; }");
        at(1);
        assertEquals("at 50% of two seconds, the new keyframe", 100f, at(1), 0.5f);
        sheet.keyframesRule("grow").deleteRule("50%");
        at(1);
        assertEquals(20f, at(1), 0.5f);
    }

    @Test
    public void setPropertyChangesAFrameAndInsertAddsARuleOfItsOwn() {
        play("");
        at(0);
        sheet.keyframesRule("grow").findRule("100%").setProperty("width", "50px");
        at(1);
        assertEquals(30f, at(1), 0.5f);
        sheet.insertKeyframes("@keyframes wide { from { width: 100px } to { width: 100px } }");
        sheet.keyframesRule("wide");
        document.styles();
        card.getStyle();
        assertEquals("wide", sheet.keyframesRule("wide").name());
    }

    @Test(expected = IllegalArgumentException.class)
    public void aBlockThatIsNoKeyframeIsRefused() {
        play("");
        sheet.keyframesRule("grow").appendRule("middle { width: 1px; }");
    }
}
