package com.crystalgui.style.animation;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.Styleable;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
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
    /** {@link #finish} owes {@link #onFinish} its call, though a seek moves it off the end before the next frame. */
    private boolean finishOwed;
    /** Cancelled because its element left the document, so a {@link #cancel} is still to be heard. */
    private boolean orphaned;
    /** {@link #effect(KeyframeEffect)} took its effect away: an empty one of no length stands in. */
    private boolean noEffect;
    private boolean removeSent;
    private CompletableFuture<Animation> finished = new CompletableFuture<>();
    /** Resolved once nothing is pending; a new one for each play or pause that waits for a frame. */
    private CompletableFuture<Animation> ready;

    /** Fires when it reaches its end (or its start, played backwards). */
    public final Signal.Value<Animation> onFinish = new Signal.Value<>();
    /** Fires when it is cancelled, by {@link #cancel} or because the CSS stopped asking for it. */
    public final Signal.Value<Animation> onCancel = new Signal.Value<>();
    /** Fires when it becomes {@link ReplaceState#REMOVED}. */
    public final Signal.Value<Animation> onRemove = new Signal.Value<>();

    /**
     * Fires once for each frame on which {@link #currentTime()} has moved, after the elements show it, and at its end just
     * before {@link #onFinish}.
     *
     * <pre>{@code
     * run.onUpdate.connect(now -> bar.setValue((float) (now.currentTime() / 6000)));
     * }</pre>
     *
     * <ul>
     *   <li>Nothing while it is paused, but for a {@code currentTime(ms)} that moves it.</li>
     *   <li>Seek it from here and it does not fire again until its time moves on.</li>
     * </ul>
     */
    public final Signal.Value<Animation> onUpdate = new Signal.Value<>();
    private long updatedAt = Long.MIN_VALUE;

    /** One the engine already plays. */
    /**
     * The web's order across elements: transitions, then CSS animations, then Java's in the order they were made. A
     * stable sort by it keeps the first two in the order they were found.
     */
    public static final Comparator<Animation> COMPOSITE_ORDER = Comparator
            .<Animation>comparingInt(each -> each.one == null ? 2 : each.one.scripted ? 2 : each.one.transitioned != null ? 0 : 1)
            .thenComparingInt(each -> each.one != null && each.one.scripted ? each.one.order : 0);

    Animation(AnimationEngine engine, Styleable element, AnimationEngine.Running one) {
        this.engine = engine;
        this.element = element;
        this.one = one;
        if (one.effect != null) one.effect.player = this;
        this.ready = waiting() ? new CompletableFuture<>() : CompletableFuture.completedFuture(this);
    }

    /**
     * An animation of {@code effect} on {@code timeline}, idle until {@link #play}: the web's
     * {@code new Animation(effect, timeline)}. {@link AnimationTimeline#AUTO} is the document's clock. A
     * {@link GroupEffect} plays all its children as one.
     *
     * @throws IllegalArgumentException for a group with no keyframes anywhere in it
     */
    public Animation(AnimationEffect effect, AnimationTimeline timeline) {
        if (effect instanceof GroupEffect group) {
            this.one = AnimationEngine.grouped(group, timeline);
            if (one.leaves.isEmpty()) throw new IllegalArgumentException("a group with no keyframes plays nothing");
            this.element = one.leaves.get(0).effect.target();
        } else {
            KeyframeEffect frames = (KeyframeEffect) effect;
            this.element = frames.target();
            this.one = AnimationEngine.scripted(frames, timeline);
            if (frames.player != null) frames.player.effect((KeyframeEffect) null);
            frames.player = this;
        }
        this.one.cancelled = true;
        this.one.handle = this;
        this.ready = CompletableFuture.completedFuture(this);
    }

    /** As {@link #Animation(AnimationEffect, AnimationTimeline)}, on the document's clock. */
    public Animation(AnimationEffect effect) {
        this(effect, AnimationTimeline.AUTO);
    }

    /** As {@link #Animation(AnimationEffect, AnimationTimeline)}, on a timeline object. */
    public Animation(AnimationEffect effect, Timeline timeline) {
        this(effect, timeline.spec());
        timeline.adopt(this);
    }

    /** What was asked of it before its target was in a document, in order: done once that is. */
    @Nullable
    private List<Runnable> askedEarly;
    /** Asked to play or pause then, and the last of the two: what {@link #playState} answers meanwhile. */
    private boolean waitsForDocument, waitsPaused;

    /** Leaves {@code call} to when the target joins a document; whether it did. */
    private boolean early(Runnable call) {
        Styleable target = one.effect != null ? one.effect.target() : one.leaves != null ? one.leaves.get(0).effect.target() : element;
        if (engine != null || target.styleEngine() != null || !(target instanceof UIElement joining)) return false;
        if (askedEarly == null) {
            askedEarly = new ArrayList<>();
            joining.onConnected(() -> {
                // A pseudo-element is made by the frame that first reads the element's rules
                if (one.effect != null && one.effect.pseudoElement() != null) {
                    joining.document().scheduler().nextFrame(joining, this::doAskedEarly);
                } else {
                    doAskedEarly();
                }
            });
        }
        askedEarly.add(call);
        return true;
    }

    private void doAskedEarly() {
        List<Runnable> calls = askedEarly;
        askedEarly = null;
        waitsForDocument = false;
        if (calls != null) calls.forEach(Runnable::run);
    }

    private void waitForDocument(boolean paused) {
        waitsForDocument = true;
        waitsPaused = paused;
        if (ready.isDone()) ready = new CompletableFuture<>();
    }

    /** One of nothing on {@code element}: what a name it does not play now answers. It has no keyframes and stays idle. */
    public static Animation idle(UIElement element) {
        return new Animation(new KeyframeEffect(element, List.of(), EffectTiming.of(0)), AnimationTimeline.AUTO);
    }

    /** The engine, found through the target's document the first time one made with {@code new} plays. */
    private AnimationEngine engine() {
        if (engine == null) {
            // Its pseudo-element, made by now, where its effect names one
            if (one.effect != null) element = one.effect.effectTarget();
            else if (one.leaves != null) element = one.leaves.get(0).home;
            StyleEngine styles = element.styleEngine();
            if (styles == null) throw new IllegalStateException("its target is in no document: add it first");
            engine = styles.animations();
            engine.adopt(this, one);
        }
        return engine;
    }

    /**
     * The element whose style made a CSS animation, which its effect may since have been pointed away from; null for
     * any other animation.
     */
    @Nullable
    public Styleable owningElement() {
        return one == null ? null : one.owner;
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
     * Whether the compositor plays it: the engine promoted it, by Chromium's rule, so it moves at the display's rate on
     * the render thread whatever the document's frames cost. What the Animations tab marks.
     */
    public boolean onCompositor() {
        return one.promoted != null;
    }

    /** Whether it waits for the frame carrying it to be presented, which starts it on the compositor. */
    public boolean waitingForPresent() {
        return one.promoted != null && one.promoted.pending();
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

    /** What it plays: keyframes ({@link KeyframeEffect}), or a {@link GroupEffect} of others. */
    public AnimationEffect effect() {
        if (one.group != null) return one.group;
        if (noEffect) return null;
        return engine == null ? one.effect : engine.effect(element, one);
    }

    /**
     * Plays {@code effect} from now on, at the time it is at: its target may be another element. Null plays nothing,
     * and an effect another animation plays is taken from that one.
     *
     * <pre>{@code
     * animation.effect(new KeyframeEffect(card, frames, EffectTiming.of(300)));
     * animation.effect(null);   // finished, showing nothing
     * }</pre>
     */
    public void effect(@Nullable KeyframeEffect effect) {
        if (one.group != null) throw new IllegalStateException("a group's animation plays its group: make another");
        noEffect = effect == null;
        if (effect == null) effect = new KeyframeEffect(element, List.of(), EffectTiming.of(0));
        else {
            if (effect.player != null && effect.player != this) effect.player.effect((KeyframeEffect) null);
            effect.player = this;
        }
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

    /**
     * Runs it on a timeline object, as {@code element.animate(effect, timeline)} does at its start.
     *
     * <pre>{@code
     * animation.timeline(new ScrollTimeline(list));
     * animation.timeline(document.timeline());         // back on the clock
     * }</pre>
     */
    public void timeline(Timeline timeline) {
        timeline(timeline.spec());
        timeline.adopt(this);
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
        if (early(() -> range(range))) return;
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
        if (noEffect || currentTime() == null) return null;
        if (end == Long.MAX_VALUE) return 0.0;
        if (end <= 0) return timeNanos() < 0 ? 0.0 : 1.0;
        return Math.max(0, Math.min(1, timeNanos() / (double) end));
    }

    /** Hands it to {@code trigger}, or to none: the engine plays it by what the trigger does. */
    void trigger(@Nullable AnimationTrigger trigger) {
        if (early(() -> trigger(trigger))) return;
        engine().trigger(element, one, trigger);
    }

    private long timeNanos() {
        return engine == null ? 0 : engine.timeNanos(one);
    }

    /**
     * Milliseconds into it, the effect's delay included; null while it is idle (made and never played, or cancelled), as
     * the web's {@code currentTime}.
     *
     * <pre>{@code
     * Double at = animation.currentTime();
     * if (at != null && at > 200) label.setText("almost there");
     * }</pre>
     */
    @Nullable
    public Double currentTime() {
        if (one.cancelled) return null;
        // With no timeline there is no time, unless one is held
        if (one.spec.timeline().kind() == AnimationTimeline.Kind.NONE && one.pausedAt < 0 && !one.playPending) return null;
        return timeNanos() / 1e6;
    }

    /** Seeks to {@code ms}. A paused animation stays paused there; an idle one is held there, paused. */
    public void currentTime(double ms) {
        if (early(() -> currentTime(ms))) return;
        AnimationEngine engine = engine();
        if (one.cancelled) {
            engine.holdIdle(element, one);
            cancelSent = false;
        }
        engine.seek(element, one, (long) (ms * 1e6));
        unfinish();
        readyIfSettled();
    }

    /**
     * The document's time at which it started, in milliseconds, or null while it is held: idle, paused, or playing but
     * not yet started (its start is the next frame's).
     */
    @Nullable
    public Double startTime() {
        if (one.cancelled || one.pausedAt >= 0 || one.playPending && !one.aborting) return null;
        double now = (engine().now() - one.origin) / 1e6;
        if (one.rate == 0) return now;
        return now - engine().runNanos(one) / 1e6 / one.rate;
    }

    /**
     * Starts it at {@code ms} on the document's time, or holds it where it is for null: the web's setting
     * {@code startTime}. Whatever was pending (a play, a pause, a new rate) is done with at once.
     *
     * <pre>{@code
     * animation.startTime(document.timeline().nanos() / 1e6 - 500);   // runs as if it started half a second ago
     * animation.startTime(null);                                       // holds it, paused, at the time it shows
     * }</pre>
     */
    public void startTime(@Nullable Double ms) {
        overriding(() -> startTimeNow(ms));
    }

    private void startTimeNow(@Nullable Double ms) {
        if (early(() -> startTime(ms))) return;
        // With no time to hold, an unresolved start leaves it idle
        if (ms == null && currentTime() == null) {
            if (!one.cancelled) engine().cancel(element, one);
            return;
        }
        engine().startAt(element, one, ms == null ? null : (long) (ms * 1e6) + one.origin);
        cancelSent = false;
        unfinish();
        readyIfSettled();
    }

    public double playbackRate() {
        return one.rate;
    }

    /**
     * Plays faster ({@code 2}), slower, or backwards ({@code -1}); the time it is at stays. At {@code 0} it is running
     * and stands still.
     */
    public void playbackRate(double rate) {
        if (Double.isNaN(rate) || Double.isInfinite(rate)) {
            throw new IllegalArgumentException("playbackRate " + rate + " is not a finite number");
        }
        if (engine == null) {
            one.rate = rate;
            return;
        }
        engine.rate(element, one, rate);
        unfinish();
    }

    /**
     * Changes the rate without a jump, as {@link #playbackRate(double)}, but from the next frame where it is running:
     * {@link #playbackRate()} reports the old rate and {@link #pending()} is true until then.
     */
    public void updatePlaybackRate(double rate) {
        if (Double.isNaN(rate) || Double.isInfinite(rate)) {
            throw new IllegalArgumentException("playbackRate " + rate + " is not a finite number");
        }
        if (early(() -> updatePlaybackRate(rate))) return;
        // Finished, there is nothing running to carry the old rate to the next frame
        if (!pending() && (playState() == PlayState.FINISHED || currentTime() == null && !one.cancelled)) playbackRate(rate);
        else engine().pendingRate(element, one, rate);
        renewReady();
    }

    /**
     * Runs {@code call}, which holds against the CSS {@code animation-play-state} from now only if it paused or
     * unpaused the animation, as on the web.
     */
    private void overriding(Runnable call) {
        sync();
        boolean overrode = one.userPlayState;
        boolean paused = state() == PlayState.PAUSED;
        call.run();
        one.userPlayState = overrode || paused != (state() == PlayState.PAUSED);
    }

    /** A CSS animation or transition answers for the style as written, not as last framed. */
    private void sync() {
        if (engine != null && element != null && !one.scripted) engine.sync(element);
    }

    public PlayState playState() {
        sync();
        return state();
    }

    /** {@link #playState()} of what the engine holds now, the style not read again. */
    PlayState state() {
        if (waitsForDocument) return waitsPaused ? PlayState.PAUSED : PlayState.RUNNING;
        if (one.cancelled) return PlayState.IDLE;
        if (one.pausePending) return PlayState.PAUSED;
        // A play still pending is finished where it has nowhere to go
        if (!one.playPending && one.pausedAt >= 0) return PlayState.PAUSED;
        return reachedEnd() ? PlayState.FINISHED : PlayState.RUNNING;
    }

    /** The rate it is about to have: {@link #updatePlaybackRate}'s until it is taken. */
    private double effectiveRate() {
        return Double.isNaN(one.pendingRate) ? one.rate : one.pendingRate;
    }

    private boolean reachedEnd() {
        long end = AnimationEngine.endNanos(one);
        long time = timeNanos();
        double rate = effectiveRate();
        return rate > 0 ? end != Long.MAX_VALUE && time >= end : rate < 0 && time <= 0;
    }

    /**
     * Whether a play, a pause or a new rate waits for the next frame, or its start for the compositor: the web's
     * {@code pending}. {@link #ready()} resolves when it is false again.
     */
    public boolean pending() {
        sync();
        return waiting();
    }

    private boolean waiting() {
        return waitsForDocument || one.playPending || one.pausePending || !Double.isNaN(one.pendingRate) || one.waitsFor != null;
    }

    public ReplaceState replaceState() {
        if (persisted) return ReplaceState.PERSISTED;
        // With no effect there is nothing to be replaced
        return one.superseded && !noEffect ? ReplaceState.REMOVED : ReplaceState.ACTIVE;
    }

    /**
     * Runs it: from where it is, from the start if it was finished, cancelled or never played. Before its target is in a
     * document it waits, and plays as that is first shown.
     */
    public void play() {
        overriding(() -> playNow());
    }

    private void playNow() {
        if (early(this::play)) {
            waitForDocument(false);
            return;
        }
        AnimationEngine engine = engine();
        double rate = effectiveRate();
        long end = AnimationEngine.endNanos(one);
        boolean idle = one.cancelled;
        long at = idle ? 0 : timeNanos();
        // Outside what it plays, in the direction it is to go: from the other end
        boolean rewind = rate > 0 ? !idle && (at < 0 || end != Long.MAX_VALUE && at >= end)
                : rate < 0 && (idle || at <= 0 || end != Long.MAX_VALUE && at > end);
        if (rewind && rate < 0 && end == Long.MAX_VALUE) {
            throw new IllegalStateException("an animation that repeats for ever has no end to play back from");
        }
        if (idle) {
            engine.restart(element, one);
            cancelSent = false;
        }
        if (rewind) engine.seek(element, one, rate > 0 ? 0 : end);
        // Run past its end it is held there, so a new direction starts from the end and not from the clock's time
        else if (!idle && at != engine.runNanos(one)) engine.seek(element, one, at);
        engine.resume(element, one, rewind);
        if (finished.isDone() && !reachedEnd()) {
            finished = new CompletableFuture<>();
            finishSent = false;
        }
        renewReady();
    }

    public void pause() {
        if (early(this::pause)) {
            waitForDocument(true);
            return;
        }
        AnimationEngine engine = engine();
        if (one.cancelled) {
            // Run backwards, it is held at its end
            long end = effectiveRate() < 0 ? AnimationEngine.endNanos(one) : 0;
            if (end == Long.MAX_VALUE) {
                throw new IllegalStateException("an animation that repeats for ever has no end to pause at");
            }
            engine.restart(element, one);
            cancelSent = false;
            if (end != 0) engine.seek(element, one, end);
        }
        engine.pause(element, one);
        renewReady();
    }

    /** A new finished promise where a change took it off its end. */
    private void unfinish() {
        if (one.cancelled || !finished.isDone() || reachedEnd()) return;
        finished = new CompletableFuture<>();
        finishSent = false;
    }

    /** Its effect's timing changed: finished, or no longer, from this call. */
    void timingChanged() {
        if (one.cancelled || pending() || one.pausedAt >= 0) return;
        if (!reachedEnd()) {
            unfinish();
        } else if (!finished.isDone()) {
            finished.complete(this);
            finishSent = finishOwed = true;
        }
    }

    boolean playedBy(AnimationEngine by) {
        return engine == by;
    }

    /** The engine dropped it because its element left the document. */
    void orphaned() {
        cancelledByEngine();
        orphaned = true;
    }

    /** On a document timeline with its time zero at {@code nanos}. */
    void origin(long nanos) {
        if (engine == null) one.origin = nanos;
        else engine.origin(element, one, nanos);
    }

    /** The effect's target was changed: it plays on that from now on. */
    void retargeted() {
        Styleable was = element;
        element = one.effect.effectTarget();
        engine.effect(was, one, one.effect);
    }

    /** Whether its finish is heard before {@code other}'s: by when each is due, then by which was made first. */
    boolean finishesBefore(Animation other) {
        long mine = due(), theirs = other.due();
        return mine != theirs ? mine < theirs : one.order < other.one.order;
    }

    private long due() {
        long end = AnimationEngine.endNanos(one);
        return end == Long.MAX_VALUE || one.rate <= 0 ? Long.MAX_VALUE : one.start + (long) (end / one.rate);
    }

    /** Takes it off the element, the CSS or script that made it forgotten: nothing it showed stays. */
    public void cancel() {
        // A finish() not yet heard is still heard, and first
        if (finishOwed) {
            finishOwed = false;
            onFinish.emit(this);
        }
        if (askedEarly != null) askedEarly.clear();
        if (waitsForDocument) {
            waitsForDocument = false;
            cancelledByEngine();
        }
        if (one.cancelled) {
            if (!orphaned) return;
            cancelSent = false;
        } else {
            engine().cancel(element, one);
        }
        orphaned = false;
        cancelledByEngine();
    }

    /** A new ready promise where a play or pause made it wait for a frame; the same one where it already waited. */
    void renewReady() {
        if (waiting() && ready.isDone()) ready = new CompletableFuture<>();
        else readyIfSettled();
    }

    /** Resolves the ready promise once nothing is pending. The engine calls it after a frame settles what was. */
    void readyIfSettled() {
        if (!waiting() && !ready.isDone()) ready.complete(this);
    }

    /** The engine took it off, or {@link #cancel} did: tells the listeners, once until it plays again. */
    public void cancelledByEngine() {
        if (cancelSent) return;
        cancelSent = true;
        finishSent = false;
        one.playPending = one.pausePending = false;
        one.pendingRate = Double.NaN;
        // Ready before finished, as the web rejects them
        if (!ready.isDone()) ready.completeExceptionally(new CancellationException("animation cancelled"));
        ready = CompletableFuture.completedFuture(this);
        finished.completeExceptionally(new CancellationException("animation cancelled"));
        finished = new CompletableFuture<>();
        onCancel.emit(this);
    }

    /** Seeks to the end (the start, played backwards); an animation without an end cannot. */
    public void finish() {
        long end = AnimationEngine.endNanos(one);
        double rate = effectiveRate();
        if (rate == 0 || rate > 0 && end == Long.MAX_VALUE) {
            throw new IllegalStateException(rate == 0 ? "an animation at a rate of 0 never finishes"
                    : "an animation that repeats for ever has no end to finish at");
        }
        if (early(this::finish)) return;
        AnimationEngine engine = engine();
        if (one.cancelled) {
            engine.restart(element, one);
            cancelSent = false;
        }
        engine.applyPendingRate(one);
        engine.seek(element, one, rate > 0 ? end : 0);
        engine.resumeNow(element, one);
        // The stage settles now; the listeners hear at the next frame
        readyIfSettled();
        finished.complete(this);
        finishSent = finishOwed = true;
    }

    /** Plays it the other way, from where it is: the new rate is taken at the next frame. */
    public void reverse() {
        if (early(this::reverse)) return;
        if (one.spec.timeline().kind() == AnimationTimeline.Kind.NONE) {
            throw new IllegalStateException("an animation with no timeline cannot be reversed");
        }
        double was = one.pendingRate;
        one.pendingRate = -effectiveRate();
        try {
            play();
        } catch (IllegalStateException e) {
            one.pendingRate = was;
            throw e;
        }
    }

    /** Keeps it after a later animation would have replaced it. */
    public void persist() {
        persisted = one.persisted = true;
        if (one.superseded && !one.cancelled && !noEffect && engine != null) engine.reinstate(element, one);
    }

    /**
     * Writes what the element shows up to this animation as its own inline style, which outlasts it: the web's
     * {@code commitStyles()}. Animations made after this one don't count.
     *
     * <pre>{@code
     * Animation move = card.animate(slide, EffectTiming.of(300).fill(EffectTiming.Fill.FORWARDS));
     * move.finished().thenRun(() -> {
     *     move.commitStyles();   // the card keeps where it ended
     *     move.cancel();
     * });
     * }</pre>
     *
     * @throws IllegalStateException where the element is not in a document, is under {@code display: none}, or is a
     *         pseudo-element
     */
    public void commitStyles() {
        if (one.effect != null && one.effect.pseudoElement() != null) {
            throw new IllegalStateException("a pseudo-element has no inline style to commit to");
        }
        if (element instanceof UINode node && !node.isConnected()) {
            throw new IllegalStateException("an element that is not in a document has no styles to commit");
        }
        // The web's commit updates style first, so a change waiting on it starts its transition
        StyleEngine styles = element.styleEngine();
        if (styles != null) styles.flush();
        if (engine != null) engine.commit(element, one);
    }

    /** Completes when it finishes; each time it plays again, a new one. A cancel fails it. */
    public CompletionStage<Animation> finished() {
        return finished;
    }

    /**
     * Completes with this animation once nothing is {@link #pending()}: when a play or pause takes effect, at the next
     * frame. Each play or pause that waits makes a new one; a cancel fails the one waiting.
     *
     * <pre>{@code
     * card.animate(slide, EffectTiming.of(300)).ready().thenRun(() -> log("started at the frame that shows it"));
     * }</pre>
     */
    public CompletionStage<Animation> ready() {
        sync();
        return ready;
    }

    /** Called by the engine after each frame's sampling: sends what it reached. */
    public void poll() {
        if (one.cancelled) return;
        long at = timeNanos();
        if (at != updatedAt) {
            updatedAt = at;
            onUpdate.emit(this);
            if (one.cancelled) return;
            // What a listener sought to has been heard of
            updatedAt = timeNanos();
        }
        if (finishOwed) {
            finishOwed = false;
            onFinish.emit(this);
            if (one.cancelled) return;
        }
        boolean over = reachedEnd() && one.pausedAt < 0;
        if (over && !finishSent) {
            finishSent = true;
            finished.complete(this);
            onFinish.emit(this);
        } else if (!over && finishSent) {
            finishSent = false;
            finished = new CompletableFuture<>();
        }
    }

    /** Called by the engine after every animation was polled: sends its removal. */
    void pollRemoved() {
        if (!one.cancelled && !removeSent && replaceState() == ReplaceState.REMOVED) {
            removeSent = true;
            onRemove.emit(this);
        }
    }
}
