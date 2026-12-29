package com.crystalgui.conformance.waapi;

import com.crystalgui.style.property.StyleProperty;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * One page of the web platform's Web Animations tests, rewritten in Java: each of its {@code test()}s is a case under
 * the name it has there.
 *
 * <pre>{@code
 * final class PlayStates extends WaapiPage {
 *     PlayStates() {
 *         super("web-animations/timing-model/animations/play-states.html");
 *         test("reports 'paused' for an animation with a pending pause task", () -> {
 *             Animation animation = animate(createDiv(), 100 * SEC);
 *             animation.pause();
 *             assertEquals(PlayState.PAUSED, animation.playState());
 *         });
 *     }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Every case starts on a new document whose clock only moves by {@link #frame}.</li>
 *   <li>Where a case passes a null target only to have no element, pass {@link #createDiv}: a Java animation's
 *       document is its target's.</li>
 *   <li>{@code onfinish} and {@code oncancel} are {@code onFinish} and {@code onCancel}.</li>
 *   <li>A case Java's types cannot express, such as assigning {@code null} to a {@code double}, is left out by name.</li>
 *   <li>{@code waitForAnimationFrames(n)} is {@code frames(n)}; an awaited promise is a {@code frame} and a check that
 *       the stage is done.</li>
 * </ul>
 *
 * <p>Ported from the Web Platform Tests' {@code web-animations/}, Copyright © web-platform-tests contributors,
 * BSD-3-Clause.</p>
 */
abstract class WaapiPage {

    /** {@code MS_PER_SEC}. */
    static final double SEC = 1000;

    interface Body {
        void run() throws Exception;
    }

    record Case(String name, Body body) {
    }

    final String path;
    final List<Case> cases = new ArrayList<>();
    /** The cases Java cannot express. */
    /** Why, for each case left out. */
    final List<String> leftOut = new ArrayList<>();
    UIDocument document;
    private long now;

    WaapiPage(String path) {
        this.path = path;
    }

    final void test(String name, Body body) {
        cases.add(new Case(name, body));
    }

    final void leaveOut(String name) {
        leaveOut(name, "Java's types can't express it");
    }

    final void leaveOut(String name, String why) {
        leftOut.add(why);
    }

    private int rules;

    /** The page's {@code element.style.property = css}, as a rule of its own, under what Java writes inline. */
    final void inline(UIElement element, String property, String css) {
        String name = "w" + rules++;
        element.addClass(name);
        document.styles().addStylesheet(StyleSheet.parse("." + name + " { " + property + ": " + css + " }"));
    }

    /** {@code element}'s computed value is what an element given {@code css} computes. */
    final void assertStyle(UIElement element, String property, String css) {
        UIElement reference = createDiv();
        inline(reference, "font-size", "10px");
        inline(reference, property, css);
        frame(0);
        assertEquals(computed(reference, property), computed(element, property));
    }

    static String computed(UIElement element, String property) {
        StyleProperty<?> named = StylePropertyRegistry.byName(property);
        Object value = element.getStyle().getComputed(named);
        // What no rule sets is its initial value
        return String.valueOf(value == null ? element.getStyle().startingValue(named) : value);
    }

    /** A new document, a frame old. */
    final void fresh() {
        now = 1_000_000_000L;
        viewport = 300;
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        frame(0);
    }

    /** How wide the document is laid out: the page's window, or a frame it resizes. */
    float viewport = 300;

    final void frame(double millis) {
        now += (long) (millis * 1_000_000L);
        document.frame((float) (millis / 1000), viewport, 200f);
    }

    final void frames(int count) {
        for (int i = 0; i < count; i++) frame(16);
    }

    /** {@code document.timeline.currentTime}. */
    final double timelineTime() {
        return document.timeline().currentTime();
    }

    final UIElement createDiv() {
        UIElement div = new UIElement();
        document.append(div);
        return div;
    }

    /** {@code element.animate({}, ms)}. */
    final Animation animate(UIElement element, double ms) {
        return element.animate(List.of(), EffectTiming.of(ms));
    }

    final Animation animate(UIElement element, EffectTiming timing, Keyframe... keyframes) {
        return element.animate(List.of(keyframes), timing);
    }

    /** {@code new Animation(new KeyframeEffect(target, {}, timing))}: not playing. */
    final Animation idle(UIElement target, EffectTiming timing) {
        return new Animation(new KeyframeEffect(target, List.of(), timing), AnimationTimeline.AUTO);
    }

    /** {@code await animation.ready}: a frame, and it has resolved. */
    final void ready(Animation animation) {
        frame(16);
        assertTrue("ready has not resolved", done(animation.ready()));
    }

    /** {@code await animation.finished}, for one that is at its end or a frame from it. */
    final void finished(Animation animation) {
        frame(16);
        frame(16);
        assertTrue("finished has not resolved", done(animation.finished()));
    }

    static boolean done(CompletionStage<?> stage) {
        CompletableFuture<?> future = stage.toCompletableFuture();
        return future.isDone() && !future.isCompletedExceptionally();
    }

    /** {@code promise_rejects_dom(t, 'AbortError', promise)}. */
    static void assertAborted(CompletionStage<?> stage) {
        CompletableFuture<?> future = stage.toCompletableFuture();
        assertTrue("not rejected", future.isCompletedExceptionally());
        try {
            future.join();
        } catch (CancellationException e) {
            return;
        } catch (RuntimeException e) {
            fail("rejected with " + e);
        }
    }

    /** {@code assert_throws_dom('InvalidStateError', ...)}. */
    static void assertInvalidState(Runnable call) {
        try {
            call.run();
        } catch (IllegalStateException e) {
            return;
        }
        fail("did not throw");
    }

    /** {@code assert_times_equal}, to the web's precision of a millisecond. */
    static void assertTime(double expected, Double actual) {
        assertNotNull("unresolved", actual);
        assertEquals(expected, actual, 0.001);
    }
}
