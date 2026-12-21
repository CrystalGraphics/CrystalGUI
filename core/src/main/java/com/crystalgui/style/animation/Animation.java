package com.crystalgui.style.animation;

import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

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
 * <ul>
 *   <li>Times are milliseconds, as on the web.</li>
 *   <li>A CSS animation or transition you play, pause, seek or cancel stays so until the CSS stops asking for it. After
 *       {@link #play} or {@link #pause} a change to {@code animation-play-state} does not move it again.</li>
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

    /** What an animation is made of: the engine's side, never called by anything but {@link Animation}. */
    public interface Backend {
        Styleable target();

        Origin origin();

        /** The {@code @keyframes} name, or the transitioned property's; null for a script's. */
        @Nullable
        String name();

        /** Nanoseconds into the animation, rate applied; the effect's delay included. */
        long timeNanos();

        void seekNanos(long nanos);

        boolean paused();

        void pause();

        void resume();

        double rate();

        void rate(double rate);

        /** Where the effect ends, delays included, in nanoseconds; {@code Long.MAX_VALUE} for no end. */
        long endNanos();

        boolean cancelled();

        void cancel();

        /** Starts again from the beginning after a cancel. */
        void restart();

        boolean replaced();

        void commit();

        KeyframeEffect effect();

        AnimationTimeline timeline();

        AnimationRange range();

        void range(AnimationRange range);

        /** Follows {@code trigger}'s activations, or none with null. */
        void trigger(@Nullable AnimationTrigger trigger);

        /** The clock now, in nanoseconds. */
        long now();
    }

    private final Backend backend;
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

    public Animation(Backend backend) {
        this.backend = backend;
    }

    /** The element it animates. */
    public Styleable target() {
        return backend.target();
    }

    public Origin origin() {
        return backend.origin();
    }

    /** {@code CSSAnimation.animationName}: the {@code @keyframes} it plays; null if it is not a CSS animation. */
    @Nullable
    public String animationName() {
        return backend.origin() == Origin.CSS_ANIMATION ? backend.name() : null;
    }

    /** {@code CSSTransition.transitionProperty}: the CSS property it changes; null if it is not a transition. */
    @Nullable
    public String transitionProperty() {
        return backend.origin() == Origin.CSS_TRANSITION ? backend.name() : null;
    }

    public String id() {
        return id;
    }

    public Animation id(String id) {
        this.id = id;
        return this;
    }

    public KeyframeEffect effect() {
        return backend.effect();
    }

    /** The timeline it runs on: the document's clock unless it is driven by a scroll or view timeline. */
    public AnimationTimeline timeline() {
        return backend.timeline();
    }

    /** Where on its timeline it starts: the range of a scroll or view timeline it runs over. */
    public AnimationRange.Edge rangeStart() {
        return backend.range().start();
    }

    public AnimationRange.Edge rangeEnd() {
        return backend.range().end();
    }

    /** Runs it over {@code range} of its timeline: {@code animation.range(AnimationRange.parse("entry"))}. */
    public void range(AnimationRange range) {
        backend.range(range);
    }

    /**
     * How far through its effect it is, 0 to 1, or null when it has no end: a repeat for ever, or not started. On a scroll
     * timeline, how far the timeline is through its range.
     */
    @Nullable
    public Double overallProgress() {
        if (backend.cancelled()) return null;
        if (backend.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            double progress = backend.target().timelineProgress(backend.timeline(), backend.range());
            return Double.isNaN(progress) ? null : Math.max(0, Math.min(1, progress));
        }
        long end = backend.endNanos();
        if (end == Long.MAX_VALUE || end <= 0) return null;
        return Math.max(0, Math.min(1, backend.timeNanos() / (double) end));
    }

    /** Hands it to {@code trigger}, or to none: the engine plays it by what the trigger does. */
    void trigger(@Nullable AnimationTrigger trigger) {
        backend.trigger(trigger);
    }

    /** Milliseconds into it, the effect's delay included. */
    public double currentTime() {
        return backend.timeNanos() / 1e6;
    }

    /** Seeks to {@code ms}. A paused animation stays paused there. */
    public void currentTime(double ms) {
        backend.seekNanos((long) (ms * 1e6));
    }

    /** The clock reading at which it started, or null while paused or cancelled. */
    @Nullable
    public Double startTime() {
        if (backend.cancelled() || backend.paused()) return null;
        return backend.now() / 1e6 - currentTime() / backend.rate();
    }

    public double playbackRate() {
        return backend.rate();
    }

    /** Plays faster ({@code 2}), slower, or backwards ({@code -1}); the time it is at stays. */
    public void playbackRate(double rate) {
        if (rate == 0 || Double.isNaN(rate) || Double.isInfinite(rate)) {
            throw new IllegalArgumentException("playbackRate " + rate + ": pause() holds an animation");
        }
        backend.rate(rate);
    }

    /** As {@link #playbackRate(double)}: nothing here waits for a frame. */
    public void updatePlaybackRate(double rate) {
        playbackRate(rate);
    }

    public PlayState playState() {
        if (backend.cancelled()) return PlayState.IDLE;
        if (backend.paused()) return PlayState.PAUSED;
        return reachedEnd() ? PlayState.FINISHED : PlayState.RUNNING;
    }

    private boolean reachedEnd() {
        double rate = backend.rate();
        long time = backend.timeNanos();
        return rate > 0 ? backend.endNanos() != Long.MAX_VALUE && time >= backend.endNanos() : rate < 0 && time <= 0;
    }

    /** Always false: nothing here waits for a frame before it takes effect. */
    public boolean pending() {
        return false;
    }

    public ReplaceState replaceState() {
        if (persisted) return ReplaceState.PERSISTED;
        return backend.replaced() ? ReplaceState.REMOVED : ReplaceState.ACTIVE;
    }

    /** Runs it: from where it is, from the start if it was finished or cancelled. */
    public void play() {
        if (backend.cancelled()) {
            backend.restart();
            cancelSent = false;
            return;
        }
        if (reachedEnd()) backend.seekNanos(backend.rate() > 0 ? 0 : backend.endNanos());
        // Played backwards from its start: from its end
        else if (backend.rate() < 0 && backend.timeNanos() <= 0) backend.seekNanos(backend.endNanos());
        backend.resume();
    }

    public void pause() {
        if (backend.cancelled()) {
            backend.restart();
            cancelSent = false;
        }
        backend.pause();
    }

    /** Takes it off the element, the CSS or script that made it forgotten: nothing it showed stays. */
    public void cancel() {
        if (backend.cancelled()) return;
        backend.cancel();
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
        if (backend.rate() > 0 && backend.endNanos() == Long.MAX_VALUE) {
            throw new IllegalStateException("an animation that repeats for ever has no end to finish at");
        }
        if (backend.cancelled()) {
            backend.restart();
            cancelSent = false;
        }
        backend.seekNanos(backend.rate() > 0 ? backend.endNanos() : 0);
        backend.resume();
    }

    /** Plays it the other way, from where it is. */
    public void reverse() {
        backend.rate(-backend.rate());
        play();
    }

    /** Keeps it after a later animation would have replaced it. */
    public void persist() {
        persisted = true;
    }

    /** Writes what it shows now as the element's own inline style, which outlasts it. */
    public void commitStyles() {
        backend.commit();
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
        if (backend.cancelled()) return;
        boolean over = reachedEnd() && !backend.paused();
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
