package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code Animation}, {@code animate()} and {@code getAnimations()}, on a clock the test moves. */
public class AnimationObjectsTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement card;

    private void play(String css) {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                "@keyframes grow { from { width: 10px; } to { width: 30px; } }"
                        + " .card { height: 5px; width: 20px; align-self: flex-start; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        document.update(200f, 200f);
    }

    private float at(double seconds) {
        now = 1_000_000_000L + (long) (seconds * 1e9);
        document.update(200f, 200f);
        return card.box().width();
    }

    private Animation grow(double ms) {
        return card.animate(List.of(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(ms));
    }

    /** A page's constructor makes its animation and holds it halfway, before the page is on the screen. */
    @Test
    public void whatIsAskedBeforeItsElementIsInADocumentIsDoneInOrderOnceItIs() {
        play("");
        UIElement early = new UIElement().addClass("card");
        Animation held = early.animate(Arrays.asList(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000));
        held.pause();
        held.currentTime(500);
        assertEquals(Animation.PlayState.PAUSED, held.playState());
        UIElement cancelled = new UIElement().addClass("card");
        Animation gone = cancelled.animate(Arrays.asList(Keyframe.at(0).set("width", "10px"), Keyframe.at(1)), EffectTiming.of(1000));
        gone.cancel();
        document.append(early, cancelled);
        at(0.1);
        at(0.6);
        assertEquals(20f, early.box().width(), 0.01f);
        assertEquals(Animation.PlayState.PAUSED, held.playState());
        assertEquals("nothing left of a cancelled one", 20f, cancelled.box().width(), 0f);
        held.play();
        at(0.61);
        at(0.86);
        assertEquals(25f, early.box().width(), 0.3f);
    }

    /** The card inherits its {@code font-size}, so an {@code em} counts the size in effect. */
    @Test
    public void anEmInAKeyframeCountsAnInheritedFontSize() {
        play("");
        card.animate(List.of(Keyframe.at(0).set("width", "1em"), Keyframe.at(1).set("width", "3em")),
                EffectTiming.of(1000));
        float em = card.getStyle().getGeneralGroup().fontSize();
        at(0.1);
        at(0.6);
        assertEquals(2f * em, card.box().width(), 0.5f);
    }

    /** {@code animation: grow infinite}: no time is none however often it repeats, as the web counts it. */
    @Test
    public void anAnimationWithNoTimeIsOverAtOnceEvenForEver() {
        play(".card { animation: grow linear infinite both; }");
        at(0.1);
        assertEquals("held at its end", 30f, card.box().width(), 0f);
        assertEquals(Animation.PlayState.FINISHED, card.getAnimations().get(0).playState());
        assertEquals(0d, card.getAnimations().get(0).effect().timing().endTime(), 0d);
    }

    /** The end it holds is its last keyframe's, or its first's in reverse; CSS runs both alternating kinds forwards there. */
    @Test
    public void whichEndAnEndlessAnimationWithNoTimeHolds() {
        String[] directions = {"reverse", "alternate", "alternate-reverse"};
        float[] widths = {10f, 30f, 30f};
        for (int i = 0; i < directions.length; i++) {
            play(".card { animation: grow linear infinite both " + directions[i] + "; }");
            at(0.1);
            assertEquals(directions[i], widths[i], card.box().width(), 0f);
        }
    }

    /**
     * What a finished promise runs comes after the frame's animations are written, as the web settles promises after
     * the update: here it starts another element's animation, which the engine was walking its list of.
     */
    @Test
    public void aFinishedCallbackMayAnimateAnotherElement() {
        play("");
        UIElement other = new UIElement().addClass("card");
        document.append(other);
        Animation first = card.animate(Arrays.asList(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000));
        Animation[] second = new Animation[1];
        first.finished().thenRun(() -> second[0] = other.animate(
                Arrays.asList(Keyframe.at(0).set("width", "40px"), Keyframe.at(1).set("width", "60px")), EffectTiming.of(1000)));
        at(0);
        at(1.5);
        assertNotNull("the callback ran", second[0]);
        at(2.0);
        assertEquals("what it started begins at the next frame, as a pending play does", 40f, other.box().width(), 1f);
        at(2.5);
        assertEquals("and plays from there", 50f, other.box().width(), 1f);
    }

    @Test
    public void animateRunsAndLeavesNothingBehindWithNoFill() {
        play("");
        Animation animation = grow(1000);
        List<String> told = new ArrayList<>();
        animation.onFinish.connect(a -> told.add("finish"));
        assertEquals(Animation.Origin.SCRIPT, animation.origin());
        assertEquals(List.of(animation), card.getAnimations());
        assertEquals(10f, at(0), 0.5f);
        assertEquals(20f, at(0.5), 0.5f);
        assertEquals(Animation.PlayState.RUNNING, animation.playState());
        assertEquals("back to the cascade", 20f, at(1.2), 0.5f);
        assertEquals(Animation.PlayState.FINISHED, animation.playState());
        assertEquals(List.of("finish"), told);
        at(1.3);
        assertEquals("a finished one that fills nothing is gone", List.of(), card.getAnimations());
        assertEquals("only a later one replacing it says REMOVED", Animation.ReplaceState.ACTIVE, animation.replaceState());
    }

    @Test
    public void aCssAnimationIsListedPausedAndSeekedAndStaysSo() {
        play(".card.on { animation: grow 2s linear forwards; } .card.go { animation-play-state: running; }"
                + " .card.hold { animation-play-state: paused; }");
        card.addClass("on");
        at(0);
        Animation animation = card.getAnimations().get(0);
        assertEquals(Animation.Origin.CSS_ANIMATION, animation.origin());
        assertEquals("grow", animation.animationName());
        assertNull(animation.transitionProperty());
        assertEquals(15f, at(0.5), 0.5f);
        animation.pause();
        assertEquals(Animation.PlayState.PAUSED, animation.playState());
        // A pause takes hold at its frame, as the web's
        at(0.5);
        assertEquals("held", 15f, at(1.5), 0.5f);
        // The CSS says run, and a paused animation stays paused
        card.addClass("go");
        assertEquals(15f, at(1.6), 0.5f);
        animation.currentTime(1500);
        assertEquals("seeked, still paused", 25f, at(1.7), 0.5f);
        animation.play();
        assertEquals(Animation.PlayState.RUNNING, animation.playState());
        // It runs on from its hold at its frame
        at(1.7);
        assertEquals(30f, at(2.4), 0.5f);
    }

    @Test
    public void reverseAndPlaybackRateAndFinishMoveTheTime() {
        play("");
        Animation animation = card.animate(List.of(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000).fill(EffectTiming.Fill.BOTH));
        at(0);
        assertEquals(20f, at(0.5), 0.5f);
        animation.playbackRate(2);
        assertEquals("twice as fast: 0.5s + 0.25s x 2 is the end", 30f, at(0.75), 0.5f);
        animation.reverse();
        assertEquals("the old rate until a frame takes it", 2.0, animation.playbackRate(), 0.001);
        assertEquals("that frame starts it from the end", 30f, at(1.0), 0.5f);
        assertEquals(-2.0, animation.playbackRate(), 0.001);
        assertEquals("back from the end at twice the speed", 20f, at(1.25), 0.5f);
        animation.finish();
        assertEquals("finished the way it was playing: at its start", 10f, at(1.25), 0.5f);
        assertEquals(Animation.PlayState.FINISHED, animation.playState());
    }

    @Test
    public void cancelTakesItOffAndAnAnimationCancelledStaysSoUntilPlayed() {
        play(".card { animation: grow 2s linear forwards; }");
        at(0);
        Animation animation = card.getAnimations().get(0);
        List<String> told = new ArrayList<>();
        animation.onCancel.connect(a -> told.add("cancel"));
        assertEquals(12.5f, at(0.25), 0.5f);
        animation.cancel();
        assertEquals(Animation.PlayState.IDLE, animation.playState());
        assertEquals("what it showed is gone", 20f, at(0.3), 0.5f);
        assertEquals(List.of("cancel"), told);
        assertEquals(List.of(), card.getAnimations());
        animation.play();
        assertEquals("from the start", 10f, at(0.3), 0.5f);
        assertEquals(30f, at(2.5), 0.5f);
    }

    @Test
    public void commitStylesKeepsWhatItShowedAsInlineStyle() {
        play("");
        Animation animation = card.animate(List.of(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000));
        at(0);
        at(0.5);
        animation.commitStyles();
        animation.cancel();
        assertEquals("the inline value outlives the animation", 20f, at(0.6), 0.5f);
    }

    @Test
    public void updateTimingAndSetKeyframesChangeAPlayingAnimation() {
        play("");
        Animation animation = grow(1000);
        at(0);
        animation.effect().updateTiming(animation.effect().timing().duration(2000));
        assertEquals("a quarter of two seconds", 15f, at(0.5), 0.5f);
        ((KeyframeEffect) animation.effect()).keyframes(List.of(Keyframe.at(0).set("width", "100px"), Keyframe.at(1).set("width", "200px")));
        assertEquals(125f, at(0.5), 1f);
        assertEquals(2000.0, animation.effect().computedTiming().endTime(), 0.001);
        assertEquals(2, ((KeyframeEffect) animation.effect()).keyframes().size());
    }

    @Test
    public void finishedCompletesAndAnimateOnTheDocumentListsEverything() {
        play("");
        Animation animation = grow(100);
        boolean[] done = {false};
        animation.finished().thenAccept(a -> done[0] = true);
        assertTrue(document.getAnimations().contains(animation));
        at(0);
        at(0.5);
        assertTrue(done[0]);
    }

    @Test
    public void aTransitionIsAnAnimationThatCanBeHeldSeekedAndCancelled() {
        play(".card { transition: width 1s linear; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        Animation transition = card.getAnimations().get(0);
        assertEquals(Animation.Origin.CSS_TRANSITION, transition.origin());
        assertEquals("width", transition.transitionProperty());
        assertNull(transition.animationName());
        assertEquals(30f, at(0.5), 0.5f);
        transition.pause();
        at(0.5);
        assertEquals("held", 30f, at(0.9), 0.5f);
        transition.currentTime(250);
        assertEquals("seeked, still held", 25f, at(1.0), 0.5f);
        transition.play();
        at(1.0);
        assertEquals(40f, at(2.0), 0.5f);
        assertEquals("over: it is gone", List.of(), card.getAnimations());
    }

    @Test
    public void cancellingATransitionLeavesTheEndValueAndSendsOnCancel() {
        play(".card { transition: width 1s linear; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        Animation transition = card.getAnimations().get(0);
        List<String> told = new ArrayList<>();
        transition.onCancel.connect(a -> told.add("cancel"));
        assertEquals(30f, at(0.5), 0.5f);
        transition.cancel();
        assertEquals("the cascade's value", 40f, at(0.6), 0.5f);
        assertEquals(List.of("cancel"), told);
        assertEquals(Animation.PlayState.IDLE, transition.playState());
    }

    @Test
    public void aTransitionPlayedFasterFinishesSooner() {
        play(".card { transition: width 1s linear; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        Animation transition = card.getAnimations().get(0);
        transition.playbackRate(4);
        assertEquals(40f, at(0.3), 0.5f);
    }

    private static KeyframeEffect widen(UIElement target) {
        return new KeyframeEffect(target, List.of(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000));
    }

    @Test
    public void oneMadeWithNewIsIdleUntilItPlays() {
        play("");
        Animation made = new Animation(widen(card), AnimationTimeline.AUTO);
        assertEquals(Animation.PlayState.IDLE, made.playState());
        assertEquals("idle, it shows nothing", 20f, at(0.5), 0.5f);
        made.play();
        assertEquals(Animation.PlayState.RUNNING, made.playState());
        // Its start is the frame it was played in, as the web resolves a pending play at that frame's commit
        at(0.5);
        assertEquals("from its start when it plays: 0.75 s in", 25f, at(1.25), 0.5f);
        assertTrue(card.getAnimations().contains(made));
    }

    @Test
    public void aNewEffectMovesTheAnimationToItsTargetAndKeepsItsTime() {
        play("");
        UIElement other = new UIElement().addClass("card");
        document.append(other);
        Animation made = card.animate(List.of(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "30px")),
                EffectTiming.of(1000));
        at(0);     // the frame it was played in, which starts it
        assertEquals(15f, at(0.25), 0.5f);
        made.effect(widen(other));
        at(0.75);
        assertEquals("the old target goes back to its own width", 20f, card.box().width(), 0.5f);
        assertEquals("the new one at the time it had reached: 0.75 s in", 25f, other.box().width(), 0.5f);
        assertTrue(other.getAnimations().contains(made));
    }

    @Test
    public void aTargetInNoDocumentWaitsToPlay() {
        Animation made = new Animation(widen(new UIElement()), AnimationTimeline.AUTO);
        made.play();
        assertTrue(made.pending());
    }

    @Test
    public void aTransitionWhoseKeyframesAreSetFromJavaPlaysThem() {
        play(".card { transition: width 1s linear; } .card.on { width: 40px; }");
        card.addClass("on");
        at(0);
        Animation transition = card.getAnimations().get(0);
        assertEquals(30f, at(0.5), 0.5f);
        ((KeyframeEffect) transition.effect()).keyframes(List.of(Keyframe.at(0).set("width", "100px"), Keyframe.at(1).set("width", "200px")));
        assertEquals("its own keyframes, at its own time", 160f, at(0.6), 0.5f);
        assertEquals("still a transition", Animation.Origin.CSS_TRANSITION, transition.origin());
        assertEquals("width", transition.transitionProperty());
    }
}
