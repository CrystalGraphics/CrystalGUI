package com.crystalgui.ui.service;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLoop;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.LongSupplier;
import javax.annotation.Nullable;

/**
 * A document's frame callbacks, which are not animations: work each frame, work after layout, once on the next frame,
 * and timers on the document's time. Each belongs to an element: it is skipped while the element is frozen and dropped
 * when it leaves the tree, and its {@link Connection} stops it.
 *
 * <pre>{@code
 * Connection follow = document.scheduler().every(panel, delta -> panel.scrollBy(speed * delta));
 * document.scheduler().afterLayout(tip, delta -> tip.placeBeside(anchor));   // reads a measured box
 * document.scheduler().nextFrame(card, () -> card.addClass("shown"));        // as requestAnimationFrame
 * document.scheduler().after(toast, 3.0, toast::removeSelf);                 // three seconds of the document's time
 * document.scheduler().repeat(caret, 0.5, caret::toggle);                    // a blink
 * follow.disconnect();                                                       // the one way to stop any of them
 * }</pre>
 *
 * A hook that stops itself takes its own connection:
 *
 * <pre>{@code
 * document.scheduler().every(bar, (delta, self) -> {
 *     if (bar.grow(delta)) return;
 *     self.disconnect();                                                     // grown: no more frames
 * });
 * }</pre>
 *
 * <ul>
 *   <li>The frame runs them in HTML's order: timers due, then {@code every} and {@code nextFrame} (its animation frame
 *       callbacks), then style and layout, then {@code afterLayout}.</li>
 *   <li>An {@code every} hook runs before layout, so on its first frame, and its first after a thaw, its owner may have
 *       no box. Anything positioned from a measured box uses {@code afterLayout}.</li>
 *   <li>An {@code afterLayout} hook may move or read a box, never add one: there is no second layout.</li>
 *   <li>Timers run on the document's time: they pause with it and slow with its playback rate. One set before its
 *       element joins the document waits for it; once the element leaves, the timer is dropped.</li>
 * </ul>
 */
public final class FrameScheduler {

    /** A frame gap longer than this is a stall nobody rendered, and advances the timeline by nothing. */
    public static final float MAX_STEP = 0.1f;

    /** ...but only this many in a row, so a host that never settles still finishes. */
    public static final int MAX_HELD_FRAMES = 10;

    /** What a timeline writes, given its eased progress. Transform, opacity, scroll, a layout value. */
    public interface Body {
        void apply(float easedProgress);
    }

    /** Work for each frame, given the frame's delta in seconds. */
    public interface Hook {
        void frame(float deltaSeconds);
    }

    /** As {@link Hook}, given its own connection, which it disconnects to stop. */
    public interface StoppingHook {
        void frame(float deltaSeconds, Connection self);
    }

    /** One running animation. */
    public final class Timeline {
        private final float duration;
        private final CgEasing easing;
        private final Body body;
        private final @Nullable Runnable onDone;
        private float elapsed;
        private int held;
        private boolean running = true;

        private Timeline(float duration, CgEasing easing, Body body, @Nullable Runnable onDone) {
            this.duration = Math.max(0f, duration);
            this.easing = easing;
            this.body = body;
            this.onDone = onDone;
            // THROUGH THE EASING, like every other write. A raw `0f` is the same number for every
            // easing that passes through the origin and a different one for any that does not, so the
            // start value and the first re-assert of it would disagree — a jump on the first held
            // frame, under exactly the easing chosen to hold a value constant.
            body.apply(easedProgress());
        }

        public boolean isRunning() {
            return running;
        }

        public float progress() {
            return duration <= 0f ? 1f : Math.min(1f, elapsed / duration);
        }

        /** Runs to the end value and reports completion — what a caller waiting on it must go through. */
        public void finish() {
            if (!running) return;
            running = false;
            elapsed = duration;
            body.apply((float) easing.ease(1.0));
            timelines.remove(this);
            if (onDone != null) onDone.run();
        }

        /** Stops where it is: no end value, no completion callback. */
        public void cancel() {
            if (!running) return;
            running = false;
            timelines.remove(this);
        }

        private void advance(float delta) {
            if (delta > MAX_STEP && held < MAX_HELD_FRAMES) {
                held++;
                // RE-ASSERTED, NOT ASSUMED. A held frame advances the timeline by nothing, which is
                // not the same as writing nothing: what a body writes is a COMPOSITOR OVERRIDE, and
                // an override lives on the BOX rather than on the node -- so it does not survive the
                // box being destroyed and rebuilt, which is what a node leaving and rejoining the
                // tree does. The constructor's `body.apply(0f)` is therefore not a value that can be
                // relied on to still be there by the first advancing tick.
                body.apply(easedProgress());
                return;
            }
            held = 0;
            elapsed += Math.min(delta, MAX_STEP);
            if (elapsed >= duration) {
                finish();
                return;
            }
            body.apply(easedProgress());
        }

        /** The value this timeline stands at — written on an advancing frame AND re-asserted on a held one. */
        private float easedProgress() {
            return (float) easing.ease(progress());
        }
    }

    /** One registration: its owner, its hook, and whether it still runs. */
    private final class Registration implements Connection {
        final UIElement owner;
        /** The hook as given, so {@code everyIfAbsent} finds the same instance. */
        final Object given;
        @Nullable
        final Hook hook;
        @Nullable
        final StoppingHook stopping;
        final List<Registration> list;
        boolean live = true;

        Registration(UIElement owner, Object given, @Nullable Hook hook, @Nullable StoppingHook stopping,
                     List<Registration> list) {
            this.owner = owner;
            this.given = given;
            this.hook = hook;
            this.stopping = stopping;
            this.list = list;
        }

        void run(float delta) {
            if (hook != null) hook.frame(delta);
            else stopping.frame(delta, this);
        }

        @Override
        public void disconnect() {
            if (!live) return;
            live = false;
            list.remove(this);
        }

        @Override
        public boolean isConnected() {
            return live;
        }
    }

    /** A timer: its owner, the loop's timer, and its task, held back while the owner is frozen. */
    private final class OwnedTimer implements Connection {
        final UIElement owner;
        final Runnable task;
        final boolean repeats;
        CgJob.Timer timer;
        /** Came due while its owner was frozen, or before it first joined: it runs at the first frame it can. */
        boolean owed;
        /** Its owner has been in a document: leaving one then drops the timer. */
        boolean joined;
        boolean live = true;

        OwnedTimer(UIElement owner, Runnable task, boolean repeats) {
            this.owner = owner;
            this.task = task;
            this.repeats = repeats;
        }

        void due() {
            if (!live) return;
            if (!owner.isConnected()) {
                // Set before its owner joined, it waits for it; once the owner has left, it is gone
                if (joined) disconnect();
                else owed = true;
                return;
            }
            joined = true;
            if (owner.isFrozen()) {
                owed = true;
                return;
            }
            if (!repeats) disconnect();
            task.run();
        }

        @Override
        public void disconnect() {
            if (!live) return;
            live = false;
            if (timer != null) timer.cancel();
            timers.remove(this);
        }

        @Override
        public boolean isConnected() {
            return live;
        }
    }

    private final List<Timeline> timelines = new ArrayList<>();
    private final List<Registration> hooks = new ArrayList<>();
    private final List<Registration> afterLayout = new ArrayList<>();
    private final List<OwnedTimer> timers = new ArrayList<>();
    private final List<CompositorAnimation> onCompositor = new ArrayList<>();
    private final BooleanSupplier compositing;
    /** The document's time, in nanoseconds: what the timers count. */
    private final LongSupplier nanos;
    @Nullable
    private CgJobLoop loop;

    /** A document no compositor presents, timed by the wall: for a scheduler outside a document. */
    public FrameScheduler() {
        this(() -> false, System::nanoTime);
    }

    /**
     * @param compositing whether a compositor presents this document's frames and plays its animations
     * @param nanos       the document's time, in nanoseconds, which the timers count
     */
    public FrameScheduler(BooleanSupplier compositing, LongSupplier nanos) {
        this.compositing = compositing;
        this.nanos = nanos;
    }

    /**
     * Hands {@code animation} to the compositor, which plays it at the display's rate; false, and nothing kept, when
     * no compositor presents this document. Stop it with {@link #stopOnCompositor} however it ends.
     */
    public boolean playOnCompositor(CompositorAnimation animation) {
        if (!compositing.getAsBoolean()) return false;
        onCompositor.add(animation);
        return true;
    }

    public void stopOnCompositor(CompositorAnimation animation) {
        onCompositor.remove(animation);
    }

    /** What the compositor is playing, in the order handed over. */
    public List<CompositorAnimation> onCompositor() {
        return Collections.unmodifiableList(onCompositor);
    }

    /** What the compositor plays on {@code node}'s box, or null. */
    @Nullable
    public CompositorAnimation onCompositor(UIElement node) {
        for (int i = 0; i < onCompositor.size(); i++) {
            if (onCompositor.get(i).target() == node) return onCompositor.get(i);
        }
        return null;
    }

    /** Starts a timeline, writing its start value now. */
    public Timeline start(float durationSeconds, CgEasing easing, Body body, @Nullable Runnable onDone) {
        Timeline timeline = new Timeline(durationSeconds, easing, body, onDone);
        if (timeline.running) timelines.add(timeline);
        return timeline;
    }

    /** How many timelines are running. */
    public int timelinesRunning() {
        return timelines.size();
    }

    /**
     * Runs {@code hook} every frame, before style and layout, until its connection is disconnected or {@code owner}
     * leaves the tree; skipped while {@code owner} is frozen.
     *
     * <p>A freeze is temporary, so a frozen owner's hook is kept and runs again when it thaws. Before layout, its owner
     * may have no box, on its first frame and its first after a thaw: guard there, or use {@link #afterLayout}.</p>
     */
    public Connection every(UIElement owner, Hook hook) {
        return add(hooks, owner, hook, hook, null);
    }

    /** As {@link #every}, the hook given its own connection to stop with. */
    public Connection every(UIElement owner, StoppingHook hook) {
        return add(hooks, owner, hook, null, hook);
    }

    /**
     * As {@link #every}, but run after layout has settled: for a hook that reads geometry. A popover or a tooltip placed
     * against its own measured size is placed here, or it is placed as a point on its opening frame and jumps on the
     * next. It may move or read a box, never add one: there is no second layout.
     */
    public Connection afterLayout(UIElement owner, Hook hook) {
        return add(afterLayout, owner, hook, hook, null);
    }

    /** As {@link #afterLayout}, the hook given its own connection to stop with. */
    public Connection afterLayout(UIElement owner, StoppingHook hook) {
        return add(afterLayout, owner, hook, null, hook);
    }

    /**
     * As {@link #every}, unless this very {@code hook} is already live, whose connection it answers: for a widget that
     * registers on demand. Hold the hook in a field; a lambda written at the call is a new instance each time.
     *
     * <pre>{@code
     * private final FrameScheduler.StoppingHook sweep = this::sweep;   // disconnects itself when nothing is left
     *
     * void startSweeping() {
     *     document().scheduler().everyIfAbsent(this, sweep);
     * }
     * }</pre>
     */
    public Connection everyIfAbsent(UIElement owner, Hook hook) {
        Registration live = find(hooks, hook);
        return live != null ? live : every(owner, hook);
    }

    public Connection everyIfAbsent(UIElement owner, StoppingHook hook) {
        Registration live = find(hooks, hook);
        return live != null ? live : every(owner, hook);
    }

    /** As {@link #afterLayout}, unless this very {@code hook} is already live. @see #everyIfAbsent */
    public Connection afterLayoutIfAbsent(UIElement owner, Hook hook) {
        Registration live = find(afterLayout, hook);
        return live != null ? live : afterLayout(owner, hook);
    }

    public Connection afterLayoutIfAbsent(UIElement owner, StoppingHook hook) {
        Registration live = find(afterLayout, hook);
        return live != null ? live : afterLayout(owner, hook);
    }

    /** Runs {@code run} once, in the next frame's callbacks, before style and layout: HTML's {@code requestAnimationFrame}. */
    public Connection nextFrame(UIElement owner, Runnable run) {
        return every(owner, (delta, self) -> {
            self.disconnect();
            run.run();
        });
    }

    /** Runs {@code run} once, {@code seconds} of the document's time from now, at the start of a frame. */
    public Connection after(UIElement owner, double seconds, Runnable run) {
        return timer(owner, seconds, run, false);
    }

    /** Runs {@code run} every {@code seconds} of the document's time, from {@code seconds} from now. */
    public Connection repeat(UIElement owner, double seconds, Runnable run) {
        return timer(owner, seconds, run, true);
    }

    private Connection timer(UIElement owner, double seconds, Runnable run, boolean repeats) {
        if (loop == null) loop = CgJobLoop.create("frame-scheduler", () -> nanos.getAsLong() / 1_000_000L);
        OwnedTimer timer = new OwnedTimer(owner, run, repeats);
        long millis = Math.max(0, Math.round(seconds * 1000));
        timer.timer = repeats ? CgJob.on(loop).every(millis, timer::due) : CgJob.on(loop).after(millis, timer::due);
        timers.add(timer);
        return timer;
    }

    private Connection add(List<Registration> list, UIElement owner, Object given, @Nullable Hook hook,
                           @Nullable StoppingHook stopping) {
        Registration made = new Registration(owner, given, hook, stopping, list);
        list.add(made);
        return made;
    }

    @Nullable
    private static Registration find(List<Registration> list, Object hook) {
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).given == hook) return list.get(i);
        }
        return null;
    }

    public int hookCount() {
        return hooks.size();
    }

    /** How many post-layout hooks are live. The counterpart to {@link #hookCount}. */
    public int afterLayoutCount() {
        return afterLayout.size();
    }

    /** Runs the timers due, advances every timeline and runs every live hook. Called once per frame by the document. */
    public void tick(float deltaSeconds) {
        if (loop != null) {
            loop.drain();
            // What came due while its owner was frozen runs once it is thawed
            for (int i = timers.size() - 1; i >= 0 && i < timers.size(); i--) {
                OwnedTimer timer = timers.get(i);
                if (timer.owed && timer.owner.isConnected() && !timer.owner.isFrozen()) {
                    timer.owed = false;
                    timer.due();
                }
            }
        }
        // Walked over a copy, since a hook may add or drop hooks; the copy is a held list, not a new one a frame.
        timelineWalk.clear();
        timelineWalk.addAll(timelines);
        for (int i = 0; i < timelineWalk.size(); i++) timelineWalk.get(i).advance(deltaSeconds);
        timelineWalk.clear();
        run(hooks, hookWalk, deltaSeconds);
    }

    /** Runs the post-layout hooks, once layout has settled; whether any ran. */
    public boolean tickAfterLayout(float deltaSeconds) {
        // WHETHER ANY RAN, the only cheap signal that the frame may need settling: what a post-layout hook writes goes
        // into the cascade, which reaches layout only at the next pass. @see UIDocument#settleAfterLayout
        return run(afterLayout, afterLayoutWalk, deltaSeconds);
    }

    private static boolean run(List<Registration> list, List<Registration> walk, float deltaSeconds) {
        boolean ran = false;
        walk.clear();
        walk.addAll(list);
        for (int i = 0; i < walk.size(); i++) {
            Registration one = walk.get(i);
            if (!one.live) continue;
            // GONE is gone; FROZEN is coming back
            if (!one.owner.isConnected()) {
                one.disconnect();
                continue;
            }
            if (one.owner.isFrozen()) continue;
            ran = true;
            one.run(deltaSeconds);
        }
        walk.clear();
        return ran;
    }

    /** The copies {@link #tick} and {@link #tickAfterLayout} walk; empty between walks. */
    private final List<Timeline> timelineWalk = new ArrayList<>();
    private final List<Registration> hookWalk = new ArrayList<>();
    private final List<Registration> afterLayoutWalk = new ArrayList<>();

    /** Drops what a subtree owns: the lifecycle service, destroying it. */
    public void forget(UIElement node) {
        dropOwned(hooks, node);
        dropOwned(afterLayout, node);
        for (int i = timers.size() - 1; i >= 0; i--) {
            if (UIElement.isShadowIncludingInclusiveAncestor(node, timers.get(i).owner)) timers.get(i).disconnect();
        }
        onCompositor.removeIf(played -> UIElement.isShadowIncludingInclusiveAncestor(node, played.target()));
    }

    private static void dropOwned(List<Registration> list, UIElement node) {
        for (int i = list.size() - 1; i >= 0; i--) {
            Registration one = list.get(i);
            if (UIElement.isShadowIncludingInclusiveAncestor(node, one.owner)) {
                one.live = false;
                list.remove(i);
            }
        }
    }
}
