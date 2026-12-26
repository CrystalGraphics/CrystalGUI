package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** The web's shorter forms of {@code animate()}, playing before the element is shown, and what CrystalGUI adds beside them. */
public class AnimationShortcutsTest {

    private static final long START = 1_000_000_000L;
    private long now = START;
    private UIDocument document;
    private UIElement card;

    @Before
    public void open() {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes run { from { width: 0px; } to { width: 100px; } }"
                        + " .card { width: 20px; height: 10px; align-self: flex-start; } .card.go { animation: run 1s linear both; }"
                        + " .badge::before { content: \"\"; width: 10px; height: 10px; }"));
        card = new UIElement().addClass("card");
    }

    private float at(double seconds) {
        now = START + (long) (seconds * 1e9);
        document.update(400f, 400f);
        return card.box() == null ? -1 : card.box().width();
    }

    private static Keyframe wide(double at, int px) {
        return Keyframe.at(at).set("width", px + "px");
    }

    @Test
    public void animateBeforeItIsShownPlaysOnceItIs() {
        Animation grow = card.animate(1000, wide(0, 0), wide(1, 100));
        assertTrue("waiting is pending, as the web's", grow.pending());
        assertEquals(Animation.PlayState.RUNNING, grow.playState());
        at(3);
        document.append(card);
        at(5);
        at(5.01);
        assertEquals("from its start, however long it waited", 50f, at(5.51), 2f);
        assertEquals(20f, at(7), 0.5f);
    }

    @Test
    public void oneCancelledWhileItWaitsNeverPlays() {
        Animation grow = card.animate(1000, wide(0, 0), wide(1, 100));
        grow.cancel();
        document.append(card);
        at(0);
        assertEquals(20f, at(0.5), 0.5f);
        assertEquals(Animation.PlayState.IDLE, grow.playState());
    }

    @Test
    public void aNameFindsTheCssAnimationAndOneNotPlayingIsIdle() {
        card.addClass("go");
        document.append(card);
        at(0);
        Animation run = card.getAnimation("run");
        assertSame(card.getAnimations().get(0), run);
        run.pause();
        run.currentTime(250);
        assertEquals(25f, at(0.6), 0.5f);
        card.removeClass("go");
        at(0.7);
        Animation none = card.getAnimation("run");
        assertEquals(Animation.PlayState.IDLE, none.playState());
        none.play();
        none.pause();
        none.currentTime(500);
        none.reverse();
        none.cancel();
        assertEquals(20f, at(0.8), 0.5f);
    }

    @Test
    public void onUpdateFollowsItsTimeAndSeekingInItDoesNotRepeat() {
        document.append(card);
        at(0);
        Animation grow = card.animate(1000, wide(0, 0), wide(1, 100));
        List<Double> heard = new ArrayList<>();
        grow.onUpdate.connect(each -> heard.add(each.currentTime()));
        at(0);
        at(0.25);
        at(0.5);
        grow.pause();
        at(0.6);
        int paused = heard.size();
        at(0.7);
        at(0.8);
        assertEquals("nothing while it is held", paused, heard.size());
        grow.currentTime(900);
        at(0.9);
        assertEquals(900, heard.get(heard.size() - 1), 1);
        grow.play();
        at(1);
        at(2);
        assertEquals("its end is heard", 1000, heard.get(heard.size() - 1), 1);
    }

    @Test
    public void timesAndPlacesReadAsCss() {
        assertEquals("the same curve", EffectTiming.of(1).easing("linear").easing().ease(0.3), 0.3, 1e-6);
        assertThrows(IllegalArgumentException.class, () -> EffectTiming.of(1).easing("bouncy"));
        assertEquals(0.5, Keyframe.at("50%").offset(), 0);
        assertEquals(1, Keyframe.at("to").offset(), 0);
        assertEquals(0.25, Keyframe.at("entry 25%").offset(), 0);
        assertThrows(IllegalArgumentException.class, () -> Keyframe.at("entry"));
        assertThrows(IllegalArgumentException.class, () -> Keyframe.at("middle"));
    }

    @Test
    public void aCopiedEffectIsItsOwnAndATargetCanChange() {
        UIElement other = new UIElement().addClass("card");
        document.append(card);
        document.append(other);
        at(0);
        KeyframeEffect grow = new KeyframeEffect(card, List.of(wide(0, 0), wide(1, 100)), EffectTiming.of(1000));
        KeyframeEffect copy = new KeyframeEffect(grow);
        copy.target(other);
        copy.updateTiming(EffectTiming.of(2000));
        assertEquals(1000, grow.timing().duration(), 0);
        new Animation(copy).play();
        at(0);
        at(1);
        assertEquals(20f, card.box().width(), 0.5f);
        assertEquals(50f, other.box().width(), 0.5f);
    }

    @Test
    public void iterationsBuildOnEachOther() {
        document.append(card);
        at(0);
        KeyframeEffect grow = new KeyframeEffect(card, List.of(wide(0, 0), wide(1, 100)), EffectTiming.of(1000).iterations(3));
        grow.iterationComposite(Composite.ACCUMULATE);
        card.animate(grow);
        at(0);
        assertEquals(50f, at(0.5), 0.5f);
        assertEquals(150f, at(1.5), 0.5f);
        assertEquals(250f, at(2.5), 0.5f);
    }

    @Test
    public void aPseudoElementsAnimationsAreFoundByItsName() {
        card.addClass("badge");
        document.append(card);
        at(0);
        at(0.01);
        card.animate(new KeyframeEffect(card, "::before", List.of(wide(1, 40)), EffectTiming.of(1000)));
        at(0.02);
        assertTrue(card.getAnimations().isEmpty());
        assertEquals(1, card.getAnimations("::before").size());
        assertEquals("subtree has it too", 1, card.getAnimations(true).size());
        assertFalse(card.getAnimations("::after").iterator().hasNext());
    }

    @Test
    public void aMiddleIsMeasuredFromAnother() {
        UIElement page = new UIElement();
        page.append(card);
        document.append(page);
        assertEquals("nothing until it is laid out", 0f, card.centreIn(page).x, 0);
        at(0);
        assertEquals(10f, card.centreIn(page).x, 0.5f);
        assertEquals(5f, card.centreIn(page).y, 0.5f);
    }
}
