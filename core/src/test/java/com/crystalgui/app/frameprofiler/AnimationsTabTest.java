package com.crystalgui.app.frameprofiler;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** The profiler's Animations tab lists, scrubs and slows a running document's animations. */
public class AnimationsTabTest extends UiDocumentTestBase {

    private final AnimationsTab tab = new AnimationsTab();
    private UIElement card;

    private void lay(String css) {
        timeByFrames();
        document.styles().addStylesheet(StyleSheet.parse("@keyframes glow { to { opacity: 0.2; } } "
                + ".card { width: 40px; height: 20px; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        document.append(tab);
        frame();
    }

    @Test
    public void itListsWhatMadeEachAnimation() {
        lay(".card { animation: glow 2s linear; }");
        frame(0.1f);
        tab.refresh();
        List<AnimationsTab.Row> rows = tab.rows();
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).title(), rows.get(0).title().startsWith("CSS animation  glow  on "));
        assertTrue(rows.get(0).title(), rows.get(0).title().endsWith(".card"));
        assertTrue(rows.get(0).details(), rows.get(0).details().contains("/ 2000 ms"));
    }

    @Test
    public void draggingARowScrubsItAndPausesIt() {
        lay(".card { animation: glow 2s linear; }");
        frame(0.1f);
        tab.refresh();
        AnimationsTab.Row row = tab.rows().get(0);
        row.slider().setValue(0.5f);
        Animation animation = row.animation();
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
        assertEquals(1000, animation.currentTime(), 1);
        frame(0.5f);
        assertEquals("paused where it was dropped", 1000, animation.currentTime(), 1);
    }

    @Test
    public void pauseAndSpeedActOnTheDocumentsTime() {
        lay(".card { animation: glow 2s linear; }");
        tab.refresh();
        document.timeline().playbackRate(0.25);
        frame(0.4f);
        tab.refresh();
        assertEquals("a quarter speed", 100, tab.rows().get(0).animation().currentTime(), 2);
        document.timeline().pause();
        frame(0.4f);
        assertEquals(100, tab.rows().get(0).animation().currentTime(), 2);
    }

    @Test
    public void anInterruptedTransitionShowsTheSpeedItCarried() {
        lay(".card { margin-left: 0px; transition: margin-left 1s linear; }"
                + " .card.go { margin-left: 200px; } .card.back { margin-left: 50px; transition: margin-left 1s spring(0.3); }");
        card.addClass("go");
        frame(0.016f);
        frame(0.3f);
        card.addClass("back");
        frame(0.016f);
        tab.refresh();
        AnimationsTab.Row row = tab.rows().get(0);
        assertTrue(row.title(), row.title().startsWith("transition  margin-left"));
        assertTrue(row.details(), row.details().contains("spring(0.3)"));
        assertFalse("the speed it kept", row.carries().isEmpty());
        assertTrue(row.carries(), row.carries().startsWith("carried: "));
    }

    @Test
    public void draggingATransitionsRowScrubsItAndPausesIt() {
        lay(".card { margin-left: 0px; transition: margin-left 2s linear; } .card.go { margin-left: 200px; }");
        card.addClass("go");
        frame(0.016f);
        frame(0.1f);
        tab.refresh();
        AnimationsTab.Row row = tab.rows().get(0);
        row.slider().setValue(0.5f);
        frame(0.016f);
        Animation animation = row.animation();
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
        assertEquals(1000, animation.currentTime(), 1);
        frame(0.5f);
        assertEquals("paused where it was dropped", 1000, animation.currentTime(), 1);
    }

    @Test
    public void aGroupIsOneRowNamingItsChildren() {
        lay("");
        UIElement other = new UIElement().addClass("other");
        document.append(other);
        frame();
        SequenceEffect cues = new SequenceEffect(Arrays.asList(
                new KeyframeEffect(card, Arrays.asList(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(500)),
                new KeyframeEffect(other, Arrays.asList(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(500))),
                EffectTiming.auto());
        new Animation(cues, AnimationTimeline.AUTO).play();
        frame(0.1f);
        tab.refresh();
        assertEquals(1, tab.rows().size());
        assertEquals("Java  sequence of 2:  crystalgui:element.card, crystalgui:element.other", tab.rows().get(0).title());
    }
}
