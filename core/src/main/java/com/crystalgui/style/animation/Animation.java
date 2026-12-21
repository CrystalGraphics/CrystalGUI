package com.crystalgui.style.animation;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * One running animation or transition of an element, as the web's {@code Animation}, {@code CSSAnimation} and
 * {@code CSSTransition} are: it can be played, paused, seeked, reversed, finished and cancelled from Java.
 *
 * <pre>{@code
 * for (Animation each : card.getAnimations()) {
 *     if ("pulse".equals(each.animationName())) each.pause();            // a CSS animation, held where it is
 * }
 * Animation fade = card.animate(List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")), EffectTiming.of(300));
 * fade.onFinish.connect(a -> card.removeSelf());
 * fade.currentTime(150);            // seek to the middle
 * fade.reverse();                   // and back
 * }</pre>
 *
 * <p>Made first and played later, as the web's {@code new Animation(effect, timeline)}:</p>
 *
 * <pre>{@code
 * Animation glow = new Animation(new KeyframeEffect(card, frames, EffectTiming.of(400)), AnimationTimeline.AUTO);
 * glow.play();                      // now it runs, on card's document
 * glow.effect(new KeyframeEffect(badge, frames, EffectTiming.of(400)));   // the same animation, on another element
 * }</pre>
 *
 * <ul>
 *   <li>Times are milliseconds, as on the web.</li>
 *   <li>A CSS animation or transition you play, pause, seek or cancel stays so until the CSS stops asking for it. After
 *       {@link #play} or {@link #pause} a change to {@code animation-play-state} does not move it again.</li>
 *   <li>One made with {@code new} is idle until {@link #play} or {@link #pause}, which need its target in a document.</li>
 *   <li>{@link #finished} completes each time the animation finishes, and is replaced when it plays again.</li>
 *   <li>An animation that is over and shows nothing, or whose property a later one holds, is
 *       {@link ReplaceState#REMOVED}: {@link #persist} keeps it.</li>
 * </ul>
 */
public final class Animation {

    public enum PlayState { IDLE, RUNNING, PAUSED, FINISHED }

    public enum ReplaceState { ACTIVE, REMOVED, PERSISTED }

    /** Where it came from. */
    public enum Origin { CSS_ANIMATION, CSS_TRANSITION, SCRIPT }

    /** The engine that plays it; null until one made with {@code new} first plays. */
    @Nullable
    private AnimationEngine engine;
    private Styleable element;
    /** Its timing state, which the engine samples. */
    private final AnimationEngine.Running one;
    private String id = "";
    private boolean persisted;
    private boolean finishSent, cancelSent;
    private boolean removeSent;
    private CompletableFuture<Animation> finished = new CompletableFuture<>();

    /** Fires when it reaches its end (or its start, played backwards). */
    public final Signal.Value<Animation> onFinish = new Signal.Value<>();
    /** Fires when it is cancelled, by {@link #cancel} or because the CSS stopped asking for it. */
    public final Signal.Value<Animation> onCancel = new Signal.Value<>();
    /** Fires when it becomes {@link ReplaceState#REMOVED}. */
    public final Signal.Value<Animation> onRemove = new Signal.Value<>();

    /** One the engine already plays. */
    Animation(AnimationEngine engine, Styleable element, AnimationEngine.Running one) {
        this.engine = engine;
        this.element = element;
        this.one = one;
    }

    /**
     * An animation of {@code effect} on {@code timeline}, idle until {@link #play}: the web's
     * {@code new Animation(effect, timeline)}. {@link AnimationTimeline#AUTO} is the document's clock.
     */
    public Animation(KeyframeEffect effect, AnimationTimeline timeline) {
        this.element = effect.target();
        this.one = AnimationEngine.scripted(effect, timeline);
        this.one.cancelled = true;
        this.one.handle = this;
    }

    /** The engine, found through the target's document the first time one made with {@code new} plays. */
    private AnimationEngine engine() {
        if (engine == null) {
            StyleEngine styles = element.styleEngine();
            if (styles == null) throw new IllegalStateException("its target is in no document: add it first");
            engine = styles.animations();
            engine.adopt(this, one);
        }
        return engine;
    }

    /** The element it animates. */
    public Styleable target() {
        return element;
    }

    public Origin origin() {
        if (one.transitioned != null) return Origin.CSS_TRANSITION;
        return one.scripted ? Origin.SCRIPT : Origin.CSS_ANIMATION;
    }

    /** {@code CSSAnimation.animationName}: the {@code @keyframes} it plays; null if it is not a CSS animation. */
    @Nullable
    public String animationName() {
        return origin() == Origin.CSS_ANIMATION ? one.spec.name() : null;
    }

    /** {@code CSSTransition.transitionProperty}: the CSS property it changes; null if it is not a transition. */
    @Nullable
    public String transitionProperty() {
        return one.transitioned != null ? one.transitioned.name : null;
    }

    /**
     * The curve it plays its effect by, as written: a transition's or an animation's {@code *-timing-function}, or
     * an {@code animate()}'s {@code easing}. Null for none, the effect running linearly.
     */
    @Nullable
    public CgEasing easing() {
        return one.spec.effectEasing();
    }

    /**
     * The speeds this transition carried from the one it interrupted, largest first: each a straight line the value
     * keeps moving along at the start, fading out by the end. Empty for anything else, or an interruption that kept
     * nothing.
     *
     * <pre>{@code
     * for (Animation.Carried carried : animation.carried()) log(carried.from() + " -> " + carried.to() + " at " + carried.velocity());
     * }</pre>
     */
    public List<Carried> carried() {
        AnimationEngine.Carry[] carries = one.carries;
        if (carries == null) return List.of();
        List<Carried> out = new ArrayList<>(carries.length);
        for (AnimationEngine.Carry carry : carries) out.add(new Carried(carry.from(), carry.to(), carry.velocity()));
        return out;
    }

    /**
     * One speed a transition kept: the line from {@code from} to {@code to}, along which it starts at {@code velocity}
     * lengths of that line for each length of its own duration.
     */
    public record Carried(Object from, Object to, double velocity) {
    }

    public String id() {
        return id;
    }

    public Animation id(String id) {
        this.id = id;
        return this;
    }

    public KeyframeEffect effect() {
        return engine == null ? one.effect : engine.effect(element, one);
    }

    /** Plays {@code effect} from now on, at the time it is at: its target may be another element. */
    public void effect(KeyframeEffect effect) {
        Styleable was = element;
        element = effect.target();
        if (engine == null) {
            one.effect = effect;
            one.frames = effect.compiled();
            one.named = AnimationEngine.named(one.frames);
            one.spec = AnimationEngine.specOf(effect.timing(), effect.composite(), one.spec);
        } else {
            engine.effect(was, one, effect);
        }
    }

    /** The timeline it runs on: the document's clock unless it is driven by a scroll or view timeline. */
    public AnimationTimeline timeline() {
        return one.spec.timeline();
    }

    /** Runs it on {@code timeline} from now on: the document's clock, or a scroll or view timeline. */
    public void timeline(AnimationTimeline timeline) {
        if (engine == null) one.spec = one.spec.withTimeline(timeline);
        else engine.timeline(element, one, timeline);
    }

    /** Where on its timeline it starts: the range of a scroll or view timeline it runs over. */
    public AnimationRange.Edge rangeStart() {
        return one.spec.range().start();
    }

    public AnimationRange.Edge rangeEnd() {
        return one.spec.range().end();
    }

    /** Runs it over {@code range} of its timeline: {@code animation.range(AnimationRange.parse("entry"))}. */
    public void range(AnimationRange range) {
        engine().range(element, one, range);
    }

    /**
     * How far through its effect it is, 0 to 1, or null when it has no end: a repeat for ever, or not started. On a scroll
     * timeline, how far the timeline is through its range.
     */
    @Nullable
    public Double overallProgress() {
        if (one.cancelled) return null;
        if (timeline().kind() != AnimationTimeline.Kind.AUTO) {
            double progress = element.timelineProgress(timeline(), one.spec.range());
            return Double.isNaN(progress) ? null : Math.max(0, Math.min(1, progress));
        }
        long end = AnimationEngine.endNanos(one);
        if (end == Long.MAX_VALUE || end <= 0) return null;
        return Math.max(0, Math.min(1, timeNanos() / (double) end));
    }

    /** Hands it to {@code trigger}, or to none: the engine plays it by what the trigger does. */
    void trigger(@Nullable AnimationTrigger trigger) {
        engine().trigger(element, one, trigger);
    }

    private long timeNanos() {
        return engine == null ? 0 : engine.timeNanos(one);
    }

    /** Milliseconds into it, the effect's delay included. */
    public double currentTime() {
        return timeNanos() / 1e6;
    }

    /** Seeks to {@code ms}. A paused animation stays paused there. */
    public void currentTime(double ms) {
        engine().seek(element, one, (long) (ms * 1e6));
    }

    /** The clock reading at which it started, or null while paused or idle. */
    @Nullable
    public Double startTime() {
        if (one.cancelled || one.pausedAt >= 0) return null;
        return engine().now() / 1e6 - currentTime() / one.rate;
    }

    public double playbackRate() {
        return one.rate;
    }

    /** Plays faster ({@code 2}), slower, or backwards ({@code -1}); the time it is at stays. */
    public void playbackRate(double rate) {
        if (rate == 0 || Double.isNaN(rate) || Double.isInfinite(rate)) {
            throw new IllegalArgumentException("playbackRate " + rate + ": pause() holds an animation");
        }
        if (engine == null) one.rate = rate;
        else engine.rate(element, one, rate);
    }

    /** As {@link #playbackRate(double)}: nothing here waits for a frame. */
    public void updatePlaybackRate(double rate) {
        playbackRate(rate);
    }

    public PlayState playState() {
        if (one.cancelled) return PlayState.IDLE;
        if (one.pausedAt >= 0) return PlayState.PAUSED;
        return reachedEnd() ? PlayState.FINISHED : PlayState.RUNNING;
    }

    private boolean reachedEnd() {
        long end = AnimationEngine.endNanos(one);
        long time = timeNanos();
        return one.rate > 0 ? end != Long.MAX_VALUE && time >= end : one.rate < 0 && time <= 0;
    }

    /** Always false: nothing here waits for a frame before it takes effect. */
    public boolean pending() {
        return false;
    }

    public ReplaceState replaceState() {
        if (persisted) return ReplaceState.PERSISTED;
        return one.replaced ? ReplaceState.REMOVED : ReplaceState.ACTIVE;
    }

    /** Runs it: from where it is, from the start if it was finished, cancelled or never played. */
    public void play() {
        AnimationEngine engine = engine();
        if (one.cancelled) {
            engine.restart(element, one);
            cancelSent = false;
            return;
        }
        long end = AnimationEngine.endNanos(one);
        if (reachedEnd()) engine.seek(element, one, one.rate > 0 ? 0 : end);
        // Played backwards from its start: from its end
        else if (one.rate < 0 && timeNanos() <= 0) engine.seek(element, one, end);
        engine.resume(element, one);
    }

    public void pause() {
        AnimationEngine engine = engine();
        if (one.cancelled) {
            engine.restart(element, one);
            cancelSent = false;
        }
        engine.pause(element, one);
    }

    /** Takes it off the element, the CSS or script that made it forgotten: nothing it showed stays. */
    public void cancel() {
        if (one.cancelled) return;
        engine().cancel(element, one);
        cancelledByEngine();
    }

    /** The engine took it off, or {@link #cancel} did: tells the listeners, once until it plays again. */
    public void cancelledByEngine() {
        if (cancelSent) return;
        cancelSent = true;
        finishSent = false;
        finished.completeExceptionally(new CancellationException("animation cancelled"));
        finished = new CompletableFuture<>();
        onCancel.emit(this);
    }

    /** Seeks to the end (the start, played backwards); an animation without an end cannot. */
    public void finish() {
        long end = AnimationEngine.endNanos(one);
        if (one.rate > 0 && end == Long.MAX_VALUE) {
            throw new IllegalStateException("an animation that repeats for ever has no end to finish at");
        }
        AnimationEngine engine = engine();
        if (one.cancelled) {
            engine.restart(element, one);
            cancelSent = false;
        }
        engine.seek(element, one, one.rate > 0 ? end : 0);
        engine.resume(element, one);
    }

    /** Plays it the other way, from where it is. */
    public void reverse() {
        playbackRate(-one.rate);
        play();
    }

    /** Keeps it after a later animation would have replaced it. */
    public void persist() {
        persisted = true;
    }

    /** Writes what it shows now as the element's own inline style, which outlasts it. */
    public void commitStyles() {
        if (engine != null) engine.commit(element, one);
    }

    /** Completes when it finishes; each time it plays again, a new one. A cancel fails it. */
    public CompletionStage<Animation> finished() {
        return finished;
    }

    /** Already complete: nothing here waits for a frame before it takes effect. */
    public CompletionStage<Animation> ready() {
        return CompletableFuture.completedFuture(this);
    }

    /** Called by the engine after each frame's sampling: sends what it reached. */
    public void poll() {
        if (one.cancelled) return;
        boolean over = reachedEnd() && one.pausedAt < 0;
        if (over && !finishSent) {
            finishSent = true;
            finished.complete(this);
            onFinish.emit(this);
        } else if (!over && finishSent) {
            finishSent = false;
            finished = new CompletableFuture<>();
        }
        if (!removeSent && replaceState() == ReplaceState.REMOVED) {
            removeSent = true;
            onRemove.emit(this);
        }
    }
}
