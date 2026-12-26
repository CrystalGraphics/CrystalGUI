package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEngine;
import com.crystalgui.style.animation.CompositorAnimation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.Arrays;

/**
 * Promotion by Chromium's rule: the engine hands an animation of transform and opacity to the compositor that presents
 * its document, as a picture the render thread samples to the same values the document does.
 */
public class CompositorPromotionTest {

    private static final long ZERO = 1_000_000_000L;
    private long now = ZERO;
    private boolean presented = true;
    private final UIDocument document = new UIDocument();
    private final UIElement card = new UIElement().addClass("card");

    {
        document.timeline().virtualClock(() -> now);
        document.styles().animations().compositor(() -> presented, () -> 1);
        document.styles().addStylesheet(StyleSheet.parse(".card { width: 40px; height: 40px; transition: transform 1s linear; } "
                + ".glass { backdrop-filter: blur(4px); } .kept { width: 80px; height: 80px; will-change: transform; } "
                + ".moved { transform: translate(100px, 0px); }"));
        document.append(card);
        frame(0);
    }

    private AnimationEngine engine() {
        return document.styles().animations();
    }

    private void frame(double seconds) {
        now += (long) (seconds * 1e9);
        document.frame((float) seconds, 200, 200);
    }

    private Animation slide() {
        return card.animate(Arrays.asList(
                Keyframe.at(0).set("transform", "translate(0px, 0px)").set("opacity", "0.2"),
                Keyframe.at(0.25).set("opacity", "0.8"),
                Keyframe.at(1).set("transform", "translate(100px, 50px) rotate(30deg)").set("opacity", "1")),
                EffectTiming.of(1000));
    }

    private Transform shownTransform() {
        return card.getStyle().getComputed(StylePropertyRegistry.TRANSFORM);
    }

    private float shownOpacity() {
        return card.getStyle().getComputed(StylePropertyRegistry.OPACITY);
    }

    @Test
    public void aTransformAndOpacityAnimationIsPromotedAndWaitsForItsPresent() {
        slide();
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertNotNull("promoted", picture);
        assertTrue("its start waits for the frame carrying it to be presented", picture.pending());
        frame(0.3);
        assertTrue("held at its start until then", picture.pending());
        assertEquals(0.2f, shownOpacity(), 1e-4f);
        long presentedAt = now + 50_000_000L;
        picture.startAt(presentedAt);
        now = presentedAt + 250_000_000L;
        document.frame(0.3f, 200, 200);
        assertEquals("the document takes the compositor's start", 0.8f, shownOpacity(), 1e-3f);
    }

    @Test
    public void theCompositorSamplesWhatTheDocumentShows() {
        slide();
        frame(0);
        engine().promoted(card).startAt(now);
        for (int i = 1; i <= 9; i++) {
            frame(0.1);
            CompositorAnimation picture = engine().promoted(card);
            assertEquals("transform at " + i, shownTransform(), picture.transformAt(now));
            assertEquals("opacity at " + i, shownOpacity(), picture.opacityAt(now), 1e-5f);
        }
    }

    @Test
    public void aStallTheCompositorGivesBackHoldsTheDocumentToo() {
        slide();
        frame(0);
        engine().promoted(card).startAt(now);
        frame(0.1);
        // 60 ms of the 100 ms between presents nobody saw: 40 ms played
        engine().promoted(card).skip(60_000_000L, now);
        frame(0);
        assertEquals(0.2f + 0.6f * 0.16f, shownOpacity(), 1e-3f);
        for (int i = 1; i <= 4; i++) {
            frame(0.05);
            CompositorAnimation picture = engine().promoted(card);
            assertEquals("the same frame on both sides at " + i, shownOpacity(), picture.opacityAt(now), 1e-5f);
        }
    }

    @Test
    public void aSeekAfterAStallIsTheDocuments() {
        Animation slide = slide();
        frame(0);
        engine().promoted(card).startAt(now);
        frame(0.1);
        engine().promoted(card).skip(60_000_000L, now);
        frame(0);
        slide.currentTime(500);
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        picture.catchUp();
        assertEquals("the seek, not the stall", shownOpacity(), picture.opacityAt(now), 1e-5f);
        assertEquals(0.8f + 0.2f * (0.25f / 0.75f), shownOpacity(), 1e-3f);
    }

    @Test
    public void aTransitionWithACarriedSpeedSamplesTheSameToo() {
        card.addClass("moved");
        frame(0);
        engine().promoted(card).startAt(now);
        frame(0.3);
        // Sent back mid-flight: the new transition carries nothing for linear, but reverses by CSS's rule
        card.removeClass("moved");
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertNotNull(picture);
        picture.startAt(now);
        for (int i = 1; i <= 4; i++) {
            frame(0.05);
            assertEquals(shownTransform(), engine().promoted(card).transformAt(now));
        }
    }

    @Test
    public void nothingIsPromotedWhereNoCompositorPresents() {
        presented = false;
        slide();
        frame(0);
        assertNull(engine().promoted(card));
        assertTrue(engine().promoted().isEmpty());
    }

    @Test
    public void aPropertyTheCompositorCannotMoveKeepsItOnTheDocument() {
        card.animate(Arrays.asList(Keyframe.at(0).set("width", "10px").set("opacity", "0"),
                Keyframe.at(1).set("width", "40px").set("opacity", "1")), EffectTiming.of(1000));
        frame(0);
        assertNull(engine().promoted(card));
    }

    /**
     * A compositor's start that reads as the next tick's own time is still a start given, not a fresh play: the picture
     * made again in that tick stays started rather than waiting again, which would replay the flight from its beginning.
     */
    @Test
    public void aStartTheCompositorGaveIsKeptWhenItEqualsTheTick() {
        Animation sliding = slide();
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertTrue(picture.pending());
        picture.startAt(now);
        // Its keyframes set again in that tick: the picture is made again, as a window's is when its classes change
        KeyframeEffect effect = (KeyframeEffect) sliding.effect();
        effect.keyframes(effect.keyframes());
        frame(0);
        CompositorAnimation after = engine().promoted(card);
        assertFalse("started, not pending again", after.pending());
        assertEquals("from the start it was given", now, after.startNanos());
        frame(0.1);
        assertFalse(engine().promoted(card).pending());
    }

    /** Glass is promoted as Chromium promotes a backdrop-filter element's animation: its backdrop is read where it is moved. */
    @Test
    public void glassIsPromoted() {
        card.addClass("glass");
        frame(0);
        slide();
        frame(0);
        assertNotNull(engine().promoted(card));
    }

    /**
     * Inside a box that keeps its picture it stays on the document: it lands in that picture, which the compositor moves
     * whole or not at all, so only repainting the picture shows it.
     */
    @Test
    public void insideAKeptPictureItIsNotPromoted() {
        UIElement kept = new UIElement().addClass("kept");
        document.remove(card);
        kept.append(card);
        document.append(kept);
        frame(0);
        slide();
        frame(0);
        assertNull(engine().promoted(card));
    }

    @Test
    public void twoOnOneElementPromoteUnlessTheyMoveTheSameProperty() {
        card.animate(Arrays.asList(Keyframe.at(0).set("transform", "scale(0.5)"), Keyframe.at(1).set("transform", "none")),
                EffectTiming.of(1000));
        card.animate(Arrays.asList(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")),
                EffectTiming.of(300));
        frame(0);
        assertEquals("a transform and an opacity: both", 2, engine().promoted().size());
        CompositorAnimation fade = engine().promoted().get(1);
        assertTrue(fade.movesOpacity());
        assertFalse("it writes only what it moves", fade.movesTransform());

        card.animate(Arrays.asList(Keyframe.at(0).set("opacity", "1"), Keyframe.at(1).set("opacity", "0.5")),
                EffectTiming.of(500));
        frame(0);
        assertEquals("two on opacity: neither of those", 1, engine().promoted().size());
    }

    @Test
    public void whatStartsBesideAPromotedAnimationWaitsForItsStart() {
        UIElement other = new UIElement().addClass("card");
        document.append(other);
        frame(0);
        slide();
        Animation grow = other.animate(Arrays.asList(Keyframe.at(0).set("width", "10px"), Keyframe.at(1).set("width", "40px")),
                EffectTiming.of(1000));
        frame(0);
        assertNull("the width stays the document's", engine().promoted(other));
        frame(0.4);
        assertEquals("held at its start with the promoted one", 10f, other.box().width(), 0.5f);
        engine().promoted(card).startAt(now);
        frame(0.5);
        assertEquals("then from that start", 25f, other.box().width(), 0.5f);
        assertSame(Animation.PlayState.RUNNING, grow.playState());
    }

    @Test
    public void itsElementLeavingTakesItOffTheCompositor() {
        slide();
        frame(0);
        assertNotNull(engine().promoted(card));
        document.remove(card);
        frame(0.1);
        assertNull(engine().promoted(card));
    }

    @Test
    public void aTransitionWhoseKeyframesAreEditedIsPictured() {
        card.addClass("moved");
        frame(0);
        engine().promoted(card).startAt(now);
        frame(0.2);
        Animation transition = card.getAnimations().get(0);
        ((KeyframeEffect) transition.effect()).keyframes(Arrays.asList(
                Keyframe.at(0).set("transform", "translate(0px, 30px)"),
                Keyframe.at(1).set("transform", "translate(0px, 90px)")));
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertNotNull("still promoted, on its new keyframes", picture);
        for (int i = 1; i <= 4; i++) {
            frame(0.1);
            assertEquals("the edit, not its two values, at " + i, shownTransform(), engine().promoted(card).transformAt(now));
        }
    }

    private GroupEffect slideGroup(EffectTiming timing) {
        return new GroupEffect(Arrays.asList(new KeyframeEffect(card, Arrays.asList(
                Keyframe.at(0).set("transform", "translate(0px, 0px)"),
                Keyframe.at(1).set("transform", "translate(100px, 0px)")), EffectTiming.of(1000).delay(200))), timing);
    }

    @Test
    public void aChildOfALinearGroupIsPromotedAndSampledAsTheDocumentShowsIt() {
        new Animation(slideGroup(EffectTiming.auto().delay(100)), AnimationTimeline.AUTO).play();
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertNotNull("a group that moves time evenly: its child promotes", picture);
        picture.startAt(now);
        for (int i = 1; i <= 12; i++) {
            frame(0.1);
            // Before its delays end, the document has no transform and the compositor the identity: the same picture
            assertEquals("transform at " + i, orNone(shownTransform()), orNone(engine().promoted(card).transformAt(now)));
        }
    }

    private static Transform orNone(Transform transform) {
        return transform == null ? Transform.IDENTITY : transform;
    }

    @Test
    public void aChildOfAnEasedGroupStaysOnTheDocument() {
        new Animation(slideGroup(EffectTiming.auto().easing(CgEasings.EASE_IN)), AnimationTimeline.AUTO).play();
        frame(0);
        frame(0.1);
        assertNull("its time is eased by its group: no start and rate say that", engine().promoted(card));
    }

    private GroupEffect filledGroup(EffectTiming group) {
        return new GroupEffect(Arrays.asList(new KeyframeEffect(card, Arrays.asList(
                Keyframe.at(0).set("transform", "translate(10px, 0px)"),
                Keyframe.at(1).set("transform", "translate(100px, 0px)")),
                EffectTiming.of(500).fill(EffectTiming.Fill.BOTH))), group);
    }

    @Test
    public void aChildFillingWhereItsGroupDoesNotStaysOnTheDocument() {
        new Animation(filledGroup(EffectTiming.of(500).delay(200)), AnimationTimeline.AUTO).play();
        frame(0);
        frame(0.1);
        assertNull("in the group's delay the document shows nothing, the child's fill something", engine().promoted(card));
    }

    @Test
    public void aChildFillingWhereItsGroupDoesIsSampledAsTheDocumentBeforeAndAfter() {
        new Animation(filledGroup(EffectTiming.of(500).delay(200).fill(EffectTiming.Fill.BOTH)), AnimationTimeline.AUTO)
                .play();
        frame(0);
        CompositorAnimation picture = engine().promoted(card);
        assertNotNull(picture);
        picture.startAt(now);
        int compared = 0;
        for (int i = 1; i <= 12; i++) {
            frame(0.1);
            CompositorAnimation promoted = engine().promoted(card);
            // Once its animation is over and held, the document keeps it: nothing is left to play
            if (promoted == null) continue;
            compared++;
            assertEquals("transform at " + i, orNone(shownTransform()), orNone(promoted.transformAt(now)));
        }
        assertTrue("the delay and the play compared, " + compared, compared >= 6);
        assertEquals("held at its end by both fills", "translate(100.0px, 0.0px)", String.valueOf(shownTransform()));
    }
}
