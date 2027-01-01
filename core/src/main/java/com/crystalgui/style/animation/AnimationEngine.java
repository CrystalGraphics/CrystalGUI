package com.crystalgui.style.animation;

import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.FontWeightValue;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.rule.GapDecoration;
import com.crystalgui.style.property.layout.PixelSnap;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.ViewportValue;
import com.crystalgui.style.property.visual.text.FontShorthand;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.LayerList;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.color.CurrentColorValue;
import com.crystalgui.style.property.general.floats.FloatProperty;
import dev.vfyjxf.taffy.style.LengthPercentage;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.ClipPathProperty;
import com.crystalgui.style.property.visual.motion.OffsetPath;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.CssWideValue;
import com.crystalgui.style.property.CssWide;
import com.crystalgui.style.sheet.PropertyRule;
import com.crystalgui.style.variable.StyleEnvironment;
import com.crystalgui.style.variable.TypedValue;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.style.variable.VariableProperty;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.property.IValueInterpolator;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.dimension.CalcSize;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.color.ColorProperty;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.transition.CssTimingFunction;
import com.crystalgui.style.transition.InterpolateSize;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.style.transition.TransitionSpec;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.variable.DeferredValue;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import com.crystalgui.ui.dom.UIElement;
import java.util.List;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.function.LongSupplier;

/**
 * Plays CSS {@code animation}s: each frame, every property an element's {@code @keyframes} name is shown at its place
 * between two of them, over the cascade, on the clock transitions run by. A later animation in the list wins a property
 * two of them name.
 *
 * <ul>
 *   <li>A frame that leaves a property out takes it from the cascade at 0% and 100%.</li>
 *   <li>The timing function eases each interval between two frames, as CSS does, not the whole iteration.</li>
 *   <li>{@code animation-composition: add} and {@code accumulate} put an animation's value on top of what is under it,
 *       for numbers, lengths, colours and transforms; anything else replaces.</li>
 *   <li>With an {@link AnimationTimeline} the progress is the timeline's, and duration and delay are not read.</li>
 * </ul>
 */
public final class AnimationEngine {

    // Threads: filled once by the static initialiser
    private static final Set<StyleProperty<?>> READ = new HashSet<>(Arrays.asList(
            StylePropertyRegistry.ANIMATION_NAME, StylePropertyRegistry.ANIMATION_DURATION,
            StylePropertyRegistry.ANIMATION_TIMING_FUNCTION, StylePropertyRegistry.ANIMATION_DELAY,
            StylePropertyRegistry.ANIMATION_DELAY_END,
            StylePropertyRegistry.ANIMATION_ITERATION_COUNT, StylePropertyRegistry.ANIMATION_DIRECTION,
            StylePropertyRegistry.ANIMATION_FILL_MODE, StylePropertyRegistry.ANIMATION_PLAY_STATE,
            StylePropertyRegistry.ANIMATION_TIMELINE, StylePropertyRegistry.ANIMATION_RANGE_START,
            StylePropertyRegistry.ANIMATION_RANGE_END, StylePropertyRegistry.ANIMATION_COMPOSITION,
            StylePropertyRegistry.ANIMATION_TRIGGER,
            // A transition no longer named is cancelled
            StylePropertyRegistry.TRANSITION, StylePropertyRegistry.TRANSITION_PROPERTY));

    static final class Running {
        AnimationSpec spec;
        /** 1, or what {@code Animation.playbackRate} made it: time here runs this much faster. */
        double rate = 1;
        /** Made by {@code animate()}, not by the CSS: nothing the CSS says takes it away. */
        boolean scripted;
        /** A CSS one the CSS stopped asking for: played again, it is as one Java made. */
        boolean untied;
        /** Where {@code animation-name} lists it, which it goes back to when played again. */
        int listed;
        /** Where the last sample found it, which the next one's events are measured from. */
        byte at;
        /** Cancelled from Java: it stays so until it is played, or the CSS stops asking for it. */
        boolean cancelled;
        /** {@code play()} or {@code pause()} was called: {@code animation-play-state} no longer moves it. */
        boolean userPlayState;
        /** {@code updateTiming()} or {@code setKeyframes()} was called: the CSS no longer sets these. */
        int heldTiming;
        boolean framesFrozen;
        /** The {@link AnimationEngine#generation} a transition was made in, which orders transitions before their names do. */
        long generated;
        boolean persisted, replaced;
        /** Replaced by later ones, which is what {@code replaceState} says; {@code replaced} is also one over. */
        boolean superseded;
        /** When it was made among the engine's animations: a later one composites over an earlier one. */
        int order;
        Animation handle;
        KeyframeEffect effect;
        Keyframes frames;
        /** The element whose style made it, which hears its events; null for Java's. */
        Styleable owner;
        /** Every property the frames name, once each. */
        StyleProperty<?>[] named;
        long start;
        /** How long a fade in has waited to be seen; {@code REVEALED} once it has begun. @see #holdSlowStarts */
        long revealHeld;
        /** Its document timeline's time zero, which its start time is told against. */
        long origin;
        /** When it was paused, or -1 while it runs. */
        long pausedAt = -1;
        /** At a rate of 0, the time it stands at: nothing moves it. */
        long stood;
        /** The play pending is one that took a pause back: it never stopped, so it keeps its start time. */
        boolean aborting;
        /** Whole iterations begun, -1 before the delay is over. */
        long iteration = -1;
        boolean ended;
        /** The iteration it shows, which one that jumped to its end has not {@link #iteration counted} to. */
        long shownIteration;
        /** A triggered animation's own position: nanoseconds in, which way it runs, and when it was last moved. */
        long held, moved;
        int direction;
        boolean triggered, active;
        /** Where it was last sampled: what it shows is a function of this alone. @see #position */
        double position = Double.NaN;
        /** The frames with each range-placed one at its offset now, or null where none is. */
        Keyframes resolved;
        /** A transition's property and the two values it runs between, as Blink's two typed keyframes; null for an animation. */
        @Nullable
        StyleProperty<?> transitioned;
        Object from, to;
        /** The two colours as written, blended in place of {@link #from} and {@link #to}; null where the ints say it all. */
        @Nullable
        StyleColor fromExact, toExact;
        /** What changes one image into the other, where a transition's {@code material()} drives an image. */
        @Nullable
        CgUiImage.Material material;
        /** Two pictures with nothing between them: the value swaps halfway. */
        boolean flips;
        /**
         * The velocity it carries from the motion it interrupted, as terms each added on top of it; null for none. A
         * spring's response to each, or a timed curve's {@link #hermite}, so it leaves at the speed the other had.
         */
        @Nullable
        Carry[] carries;
        /** CSS Transitions' reversing-adjusted start value and shortening factor, as Blink keeps them. */
        Object reversingStart;
        double shortening = 1;
        /** Whether {@link #readFrom}'s values name a variable. */
        boolean reads;
        @Nullable
        Keyframes readFrom;
        /** Its picture on the compositor while promoted; null while the document alone plays it. */
        @Nullable
        CompositorAnimation promoted;
        /**
         * The web's pending play task: it starts at the next tick, from the time it holds (0 for a fresh play), as
         * Chromium's PendingAnimations::Update resolves it at the frame's commit. One played outside a frame starts with
         * the frame that shows it.
         */
        boolean playPending;
        /** The web's pending pause task: it runs until the next tick, which holds it there. */
        boolean pausePending;
        /** {@code updatePlaybackRate}'s rate, taken at the next tick keeping its time; NaN for none. */
        double pendingRate = Double.NaN;
        /** Sought or given a start since it last played: past its end it shows that time, not its end (the web's did-seek). */
        boolean sought;
        /** The time last sought, which is held where it lies past an end. */
        long soughtTo;
        /**
         * The group above it, whose transformed time is its time: Web Animations Level 2. Null for an animation of its
         * own, and for a group's root, which holds the clock.
         */
        @Nullable
        Running parent;
        /** Where it starts in its parent's time, in nanoseconds: 0 in a group, the one before's end in a sequence. */
        long childStart;
        /** The element a group's keyframes play on: its effect's target or pseudo-element. */
        @Nullable
        Styleable home;
        /** The group this node plays, root or nested; null for keyframes. */
        @Nullable
        GroupEffect group;
        /** A group node's children, in order. */
        @Nullable
        List<Running> kids;
        /** A group root's keyframe leaves, on their elements, in order. */
        @Nullable
        List<Running> leaves;
        /** Ticks its start has waited for its element's first layout, so it can start on the compositor. */
        int layoutWaits;
        /** The compositor's start it waits for, with the animations started in its frame: Chromium's synchronized start. */
        @Nullable
        CompositorAnimation waitsFor;
        /** What {@link #promoted} was made from: a change makes it again. */
        @Nullable
        Object madeSpec, madeFrames, madeFrom, madeTo, madeCarries;
        long madeStart;
        double madeRate;
        /** The start last taken from the compositor; while it is still the start, a picture made again keeps what the
         * compositor gave back since. A seek or restart moves the start off it. */
        long adoptedStart = Long.MIN_VALUE;
    }

    /**
     * A velocity carried into a transition: along the line {@code from} to {@code to} of the motion it came from, in
     * fractions of that line per whole duration of the transition carrying it. What the Animations tab shows of an
     * interruption.
     */
    record Carry(Object from, Object to, double velocity) {
    }

    private static final class Animated {
        /** Its transitions, by property name: below every animation, as the web composites them. */
        final List<Running> transitions = new ArrayList<>();
        final List<Running> running = new ArrayList<>();
        /** Cancelled from Java, and kept so the CSS asking for it again does not bring it back. */
        final List<Running> parked = new ArrayList<>();
        /** Taken off as replaced, to be told of it. */
        final List<Animation> dropped = new ArrayList<>();
        /** Its styles were read again since it was last sampled. */
        boolean stale = true;
        /** It is not displayed, so its CSS animations are cancelled, to start again once it is. */
        boolean hidden;
        /** It names an animation that has no {@code @keyframes}, which a stylesheet may still bring. */
        boolean waiting;
        long waitingSince;
        /** The names it waits for, until they have been said. */
        @Nullable
        List<String> missing;
        /** What is on the element now, by property, so a still frame writes nothing. */
        final Map<StyleProperty<?>, Object> shown = new HashMap<>();
        /** Its element was detached by a listener during this apply: nothing more is written to it. */
        boolean gone;
    }

    /** In {@link #tick()}'s loop over {@link #active}, which a listener may detach an element from. */
    private boolean ticking;

    private final Map<Styleable, Animated> active = new IdentityHashMap<>();
    private final Set<Styleable> changed = new LinkedHashSet<>();
    private final Function<String, Keyframes> keyframes;
    /** What one element's animations come to this frame: a property and its value at the same index. Reused. */
    private final List<StyleProperty<?>> sampled = new ArrayList<>();
    private final List<Object> sampledValues = new ArrayList<>();

    /** The document's time, in nanoseconds. */
    private final LongSupplier time;
    private BooleanSupplier holds = () -> false;
    private long ticked = Long.MIN_VALUE;
    /** Transition events a tick reached, sent once it is over: a listener may remove the element it is told of. */
    /** An animation's phase at a sample: not running, in its delay, active, over. */
    private static final byte IDLE = 0, BEFORE = 1, ACTIVE = 2, AFTER = 3;

    /**
     * Moved on at each frame and each look at what is running: transitions made between two are one style change, as on
     * the web, and order by name.
     */
    private long generation;
    private final List<TransitionEvent> transitionEvents = new ArrayList<>();

    /** Animations of {@code keyframes} timed by {@code nanos}: its document's timeline ({@code DocumentTimeline::nanos}). */
    public AnimationEngine(Function<String, Keyframes> keyframes, LongSupplier nanos) {
        this.keyframes = keyframes;
        this.time = nanos;
    }

    // ── Variables ───────────────────────────────────────────────────────────────────────────────────────────────

    /** Whether some of {@code running} read variables and others move them, and no property is moved by both kinds. */
    private static boolean partsByVariables(List<Running> running) {
        if (running.size() < 2) return false;
        boolean reads = false, moves = false;
        for (int i = 0; i < running.size(); i++) {
            Running one = running.get(i);
            if (readsVariables(one)) reads = true;
            else if (one.named != null) for (StyleProperty<?> each : one.named) moves |= each instanceof VariableProperty;
        }
        if (!reads || !moves) return false;
        for (Running one : running) {
            if (!readsVariables(one) || one.named == null) continue;
            for (Running other : running) {
                if (readsVariables(other) || other.named == null) continue;
                for (StyleProperty<?> each : one.named) if (Arrays.asList(other.named).contains(each)) return false;
            }
        }
        return true;
    }

    private static boolean readsVariables(Running one) {
        if (one.readFrom != one.frames) {
            one.readFrom = one.frames;
            one.reads = false;
            if (one.frames != null) {
                for (Keyframes.Frame frame : one.frames.frames()) {
                    for (StyleRule.Declaration each : frame.declarations()) {
                        one.reads |= each.value() instanceof DeferredValue<?>
                                || each.property() instanceof VariableProperty && VarText.mayReference(each.value().rawValue);
                    }
                }
            }
        }
        return one.reads;
    }

    /** {@code element}'s variables as this pass leaves them so far: its rules', with those sampled already over them, but {@code reading} itself. */
    private StyleEnvironment environmentNow(Styleable element, String reading) {
        StyleEnvironment settled = element.getStyle().settledEnvironment();
        if (settled == null) return element.getStyle().environment();
        Map<String, String> moved = null;
        for (int i = 0; i < sampled.size(); i++) {
            if (!(sampled.get(i) instanceof VariableProperty) || sampled.get(i).name.equals(reading)) continue;
            if (moved == null) moved = new HashMap<>(4);
            moved.put(sampled.get(i).name, (String) settled(sampled.get(i), sampledValues.get(i)));
        }
        return moved == null ? settled : settled.showing(moved);
    }

    private Function<String, PropertyRule> registered = name -> null;
    /** The viewport or a root font size moved: what a finished animation holds is sampled again. */
    public void remeasured() {
        for (Animated animated : active.values()) animated.stale = true;
    }

    /** A variable's keyframe with its viewport and root units as pixels, so two of them blend. */
    private UnaryOperator<String> absolute = UnaryOperator.identity();
    /** A keyframe's viewport or root units, against the document as it is. */
    private BiFunction<Styleable, ViewportValue<?>, StyleValue<?>> sizedNow = (element, value) -> value;
    private Consumer<Styleable> variableMoved = element -> {
    };

    /**
     * Lets this engine move custom properties: {@code registered} is a name's {@code @property}, or null, and
     * {@code moved} hears of each element one of whose variables shows another value now. Set by the style engine.
     */
    public void variables(Function<String, PropertyRule> registered, Consumer<Styleable> moved,
                          UnaryOperator<String> absolute,
                          BiFunction<Styleable, ViewportValue<?>, StyleValue<?>> sizedNow) {
        this.sizedNow = sizedNow;
        this.registered = registered;
        this.absolute = absolute;
        this.variableMoved = moved;
    }

    /** A keyframe's property as this document types it: a variable by its {@code @property}, any other as it is. */
    private StyleProperty<?> typed(StyleProperty<?> property) {
        if (!(property instanceof VariableProperty)) return property;
        PropertyRule rule = registered.apply(property.name);
        String syntax = rule == null ? "*" : rule.syntax();
        VariableProperty known = typedVariables.get(property.name);
        if (known != null && known.syntax.equals(syntax)) return known;
        known = VariableProperty.of(property.name, syntax);
        typedVariables.put(property.name, known);
        return known;
    }

    /** What {@link #typed} last made of each name: it is asked for every frame. */
    private final Map<String, VariableProperty> typedVariables = new HashMap<>();

    /** {@code property} as {@code element} shows it: a variable from its environment, any other from its slots. */
    @Nullable
    private static Object showing(Styleable element, StyleProperty<?> property) {
        return property instanceof VariableProperty ? element.getStyle().environment().get(property.name)
                : element.getStyle().getComputed(property);
    }

    /** As it is put on an element: a whole number for an {@code <integer>}. */
    private static Object settled(StyleProperty<?> property, Object value) {
        return property instanceof VariableProperty variable ? TypedValue.settle(variable.syntax, (String) value) : value;
    }

    // ── The compositor ──────────────────────────────────────────────────────────────────────────────────────────

    /** Whether a compositor presents this document's frames; its document's playback rate. */
    private BooleanSupplier presented = () -> false;
    private DoubleSupplier documentRate = () -> 1;
    /** What the compositor plays this frame, made again each tick. */
    private final List<CompositorAnimation> promoted = new ArrayList<>();
    /** The elements with an animation on the compositor, last tick and this one: told when they join or leave. */
    private List<Styleable> promotedElements = new ArrayList<>(), spareElements = new ArrayList<>();
    /** Each promoted element's first animation, and those any animation fades: what paint asks of every box. */
    private final IdentityHashMap<Styleable, CompositorAnimation> promotedBy = new IdentityHashMap<>();
    private final IdentityHashMap<Styleable, Boolean> promotedFading = new IdentityHashMap<>();
    private Set<Styleable> promotedSet = Collections.newSetFromMap(new IdentityHashMap<>()),
            spareSet = Collections.newSetFromMap(new IdentityHashMap<>());
    /** What {@link #sliding} answers for, and what is being gathered for the next tick. */
    private Set<Styleable> slidingBefore = Collections.newSetFromMap(new IdentityHashMap<>()),
            slidingNow = Collections.newSetFromMap(new IdentityHashMap<>());
    /** The animations started this tick, which wait with a promoted one started beside them. */
    private final List<Running> startedNow = new ArrayList<>();
    /** What was on the compositor last tick and still waited for its first present. Reused. */
    private final List<CompositorAnimation> withdrawn = new ArrayList<>();
    @Nullable
    private CompositorAnimation groupStart;

    /**
     * Lets this engine hand animations to a compositor: {@code presented} says whether one presents the document's
     * frames, {@code rate} is the document's playback rate. Set by the document.
     */
    public void compositor(BooleanSupplier presented, DoubleSupplier rate) {
        this.presented = presented;
        this.documentRate = rate;
    }

    /**
     * What the compositor plays this frame: every animation promoted by Chromium's rule, as pictures it samples at
     * each present. The list is the engine's, read on the document's thread; the pictures are the render thread's.
     */
    public List<CompositorAnimation> promoted() {
        return promoted;
    }

    /** The compositor's picture of the animation it plays on {@code element}, or null. */
    @Nullable
    public CompositorAnimation promoted(Styleable element) {
        return promotedBy.get(element);
    }

    /** Whether any animation the compositor plays on {@code element} moves its opacity, as of the last tick. */
    public boolean promotedFades(Styleable element) {
        return promotedFading.containsKey(element);
    }

    // ── Animation objects ───────────────────────────────────────────────────────────────────────────────────────

    /**
     * Starts {@code effect} on {@code element}, as {@code element.animate()} does, and answers the animation that plays it.
     * It runs after the CSS animations, so it wins a property both move.
     */
    public Animation animate(Styleable element, KeyframeEffect effect) {
        return animate(element, effect, AnimationTimeline.AUTO);
    }

    /** As {@link #animate(Styleable, KeyframeEffect)}, its progress following {@code timeline}. */
    public Animation animate(Styleable element, KeyframeEffect effect, AnimationTimeline timeline) {
        Running one = scripted(effect, timeline);
        one.start = time.getAsLong();
        one.playPending = true;
        Animated animated = active.computeIfAbsent(element, e -> new Animated());
        add(animated, one);
        animated.stale = true;
        attach(element, one, effect);
        one.handle = new Animation(this, element, one);
        return one.handle;
    }

    /** The animations on {@code element} in the web's order: its transitions, its CSS animations, then Java's. */
    @SuppressWarnings("unchecked")
    private static List<Running> kept(Styleable element) {
        return (List<Running>) element.getStyle().keptAnimations;
    }

    /** Puts back what {@link #onElementDetached} kept, where this is still the engine that played it. */
    private void resume(Styleable element) {
        List<Running> kept = kept(element);
        if (kept == null) return;
        element.getStyle().keptAnimations = null;
        for (int i = 0; i < kept.size(); i++) {
            Running one = kept.get(i);
            if (one.handle != null && !one.handle.playedBy(this)) {
                one.cancelled = true;
                one.handle.orphaned();
                continue;
            }
            reinstate(element, one);
        }
    }

    public List<Animation> animationsOf(Styleable element) {
        List<Animation> out = everyAnimationOf(element);
        if (!out.isEmpty()) out.removeIf(each -> !relevant(each));
        return out;
    }

    /** {@link #animationsOf}, and the finished ones that show nothing, which can still be played again. */
    public List<Animation> everyAnimationOf(Styleable element) {
        generation++;
        Animated animated = active.get(element);
        if (animated == null) return List.of();
        List<Animation> out = new ArrayList<>(animated.transitions.size() + animated.running.size());
        for (Running one : animated.transitions) {
            if (one.handle == null) one.handle = new Animation(this, element, one);
            out.add(one.handle);
        }
        for (Running one : animated.running) {
            if (one.handle == null) one.handle = new Animation(this, element, one);
            out.add(one.handle);
        }
        return out;
    }

    /** The web's relevant animation: not removed, and either in effect or still to come the way it plays. */
    private static boolean relevant(Animation animation) {
        if (animation.replaceState() == Animation.ReplaceState.REMOVED) return false;
        // computedTiming() reads the clock, which says nothing on a scroll or view timeline
        if (animation.timeline().kind() != AnimationTimeline.Kind.AUTO) return animation.state() != Animation.PlayState.IDLE;
        AnimationEffect.Computed now = animation.effect().computedTiming();
        if (now.progress() != null) return true;
        Double at = now.localTime();
        double rate = animation.playbackRate();
        if (at == null) return animation.state() != Animation.PlayState.IDLE;
        // In effect covers the active phase: what is left is one still to come
        double start = Math.max(Math.min(now.timing().delay(), now.endTime()), 0);
        double end = Math.max(Math.min(now.timing().delay() + now.activeDuration(), now.endTime()), 0);
        return rate > 0 && at < start || rate < 0 && at > end;
    }

    private void attach(Styleable element, Running one, KeyframeEffect effect) {
        effect.attach(() -> {
            // A new target takes the animation with it
            if (one.handle != null && effect.effectTarget() != element) {
                one.handle.retargeted();
                return;
            }
            long before = timeNanos(one);
            AnimationSpec set = specOf(effect.timing(), effect.composite(), one.spec);
            one.heldTiming |= one.spec.differing(set);
            one.spec = set;
            if (effect.compiled() != one.frames) {
                one.framesFrozen = true;
                // Keyframes a script gave ease as they say, not by animation-timing-function
                one.spec = one.spec.withEasing(CgEasings.LINEAR);
                one.heldTiming |= AnimationSpec.FRAME_EASING;
            }
            one.frames = effect.compiled();
            one.named = named(one.frames);
            Animated animated = active.get(element);
            if (animated != null) animated.stale = true;
            if (one.replaced && !one.superseded && !one.cancelled && one.spec.forwards()) reinstate(element, one);
            // A new length keeps the current time: one held at the old end goes on from there, or stays past the new one
            boolean running = !one.cancelled && !one.playPending && one.pausedAt < 0 && one.rate != 0;
            if (running && (before != runNanos(one) || before > endNanos(one))) {
                anchor(one, ref(one), before);
                one.sought = true;
                one.soughtTo = before;
            }
            if (one.handle != null) one.handle.timingChanged();
        }, () -> cur(one, one.pausedAt >= 0 ? one.pausedAt : time.getAsLong()), () -> one.rate);
    }

    private static AnimationSpec specOf(EffectTiming t, Composite composite) {
        return specOf(t, composite, null);
    }

    /** The engine's spec for {@code t}; {@code base} keeps a CSS animation's name, timeline and trigger. */
    static AnimationSpec specOf(EffectTiming t, Composite composite, @Nullable AnimationSpec base) {
        long duration = Double.isNaN(t.duration()) ? 0 : (long) (t.duration() * 1e6);
        boolean forwards = t.fill() == EffectTiming.Fill.FORWARDS || t.fill() == EffectTiming.Fill.BOTH;
        boolean backwards = t.fill() == EffectTiming.Fill.BACKWARDS || t.fill() == EffectTiming.Fill.BOTH;
        boolean reverse = t.direction() == EffectTiming.Direction.REVERSE || t.direction() == EffectTiming.Direction.ALTERNATE_REVERSE;
        boolean alternate = t.direction() == EffectTiming.Direction.ALTERNATE || t.direction() == EffectTiming.Direction.ALTERNATE_REVERSE;
        CgEasing effect = t.easing() == com.crystalgraphics.easing.CgEasings.LINEAR ? null : t.easing();
        return new AnimationSpec(base == null ? "" : base.name(), duration,
                base == null ? com.crystalgraphics.easing.CgEasings.LINEAR : base.easing(), effect, t.iterationStart(),
                (long) (t.delay() * 1e6), (long) (t.endDelay() * 1e6), t.iterations(), reverse, alternate,
                forwards, backwards, base != null && base.paused(),
                base == null ? AnimationTimeline.AUTO : base.timeline(), base == null ? AnimationRange.NORMAL : base.range(),
                composite.mode(), base == null ? null : base.trigger());
    }

    private static EffectTiming timingOf(AnimationSpec spec) {
        EffectTiming.Direction direction = spec.reverse()
                ? spec.alternate() ? EffectTiming.Direction.ALTERNATE_REVERSE : EffectTiming.Direction.REVERSE
                : spec.alternate() ? EffectTiming.Direction.ALTERNATE : EffectTiming.Direction.NORMAL;
        EffectTiming.Fill fill = spec.forwards() ? spec.backwards() ? EffectTiming.Fill.BOTH : EffectTiming.Fill.FORWARDS
                : spec.backwards() ? EffectTiming.Fill.BACKWARDS : EffectTiming.Fill.NONE;
        return new EffectTiming(spec.delay() / 1e6, spec.delayEnd() / 1e6, fill, spec.iterationStart(), spec.iterations(),
                spec.duration() / 1e6, direction,
                spec.effectEasing() == null ? com.crystalgraphics.easing.CgEasings.LINEAR : spec.effectEasing());
    }

    /** A time with no value: before a group's start with nothing filling it, or after its end with nothing held. */
    static final long UNRESOLVED = Long.MIN_VALUE;

    /** What groups roots there are: their clocks settle each tick, and their leaves are taken off when they end. */
    private final List<Running> groups = new ArrayList<>();

    // ── What an Animation does ──────────────────────────────────────────────────────────────────────────────────

    /** The document's time, in nanoseconds: what every animation here is timed by. */
    public long now() {
        return time.getAsLong();
    }

    private int made;

    /** Takes in {@code animation}, made with {@code new Animation(...)}: it stays idle until it plays. */
    void adopt(Animation animation, Running one) {
        if (one.order == 0) one.order = ++made;
        one.handle = animation;
        if (one.effect != null) {
            // What Java changed in it while it was idle, which nothing heard
            if (one.transitioned == null) {
                one.frames = one.effect.compiled();
                one.named = named(one.frames);
                one.spec = specOf(one.effect.timing(), one.effect.composite(), one.spec);
            }
            attach(animation.target(), one, one.effect);
        }
    }

    /** Nanoseconds into {@code one}, its rate applied: where it was held, or now. */
    /**
     * Its current time as Java reads it and a change keeps: held at its end once it runs past it, and at 0 run backwards
     * past its start, as the web's finished state holds it.
     */
    long timeNanos(Running one) {
        long at = cur(one, ref(one));
        if (one.pausedAt >= 0 || one.playPending || one.rate == 0) return at;
        if (one.rate < 0) return Math.max(at, one.sought ? Math.min(0, one.soughtTo) : 0);
        long end = endNanos(one);
        if (end == Long.MAX_VALUE) return at;
        return Math.min(at, one.sought ? Math.max(end, one.soughtTo) : end);
    }

    /** Its time on its clock, never held: what its start time is worked out from. */
    long runNanos(Running one) {
        return cur(one, ref(one));
    }

    private long ref(Running one) {
        return one.pausedAt >= 0 ? one.pausedAt : time.getAsLong();
    }

    /** Sets its start so that it stands {@code at} on its clock at the time {@code ref}. */
    private static void anchor(Running one, long ref, long at) {
        if (one.rate == 0) {
            one.start = ref;
            one.stood = at;
        } else {
            one.start = ref - (long) (at / one.rate);
        }
    }

    void seek(Styleable element, Running one, long nanos) {
        one.sought = true;
        one.soughtTo = nanos;
        // A pause waiting for its frame is done now, held at the time sought: the web's setting the current time
        if (one.pausePending) {
            applyPendingRate(one);
            if (one.pausedAt < 0) one.pausedAt = time.getAsLong();
            one.pausePending = false;
        }
        // A play waiting for its frame holds the time sought, and starts from it
        if (one.playPending && !one.aborting && one.pausedAt < 0) one.pausedAt = time.getAsLong();
        anchor(one, ref(one), nanos);
        // One taken off for being over is back to be sampled
        // A transition over was taken off, and a time set inside it brings it back
        boolean over = one.transitioned != null && !listed(element, one);
        if ((one.replaced && !one.spec.forwards() || over) && !one.cancelled) {
            one.ended = false;
            reinstate(element, one);
        }
        stale(element, one);
    }

    /**
     * The web's pause: pending until the next tick, which holds it where it is then. Paused already, nothing; a play
     * still pending is abandoned at the time it holds.
     */
    void pause(Styleable element, Running one) {
        one.userPlayState = true;
        if (one.playPending) {
            one.playPending = false;
            if (one.pausedAt < 0 && !one.aborting) one.pausedAt = time.getAsLong();
            one.pausePending = true;
        } else if (one.pausedAt < 0) {
            one.pausePending = true;
        }
        stale(element, one);
    }

    /**
     * The web's play: pending until the next tick, which starts it from the time it holds. Running already with nothing
     * pending, nothing; {@code seeked} (played again from its start or end) makes it pending all the same.
     */
    void resume(Styleable element, Running one, boolean seeked) {
        one.sought = false;
        one.userPlayState = true;
        boolean running = one.pausedAt < 0 && !one.playPending && !seeked;
        if (one.pausePending && running) {
            one.pausePending = false;
            one.playPending = one.aborting = true;
        } else if (one.pausePending || one.pausedAt >= 0 || seeked || !Double.isNaN(one.pendingRate)) {
            // It starts at its frame from the time it holds now
            if (one.pausedAt < 0) one.pausedAt = time.getAsLong();
            one.pausePending = false;
            one.playPending = true;
            one.aborting = false;
        }
        // A finished transition was taken off without being replaced
        if (one.replaced || one.cancelled || one.transitioned != null && !listed(element, one)) {
            one.ended = false;
            reinstate(element, one);
        }
        stale(element, one);
    }

    /** Runs it from now with nothing pending: {@code finish()}'s, whose start is resolved at once. */
    void resumeNow(Styleable element, Running one) {
        one.sought = false;
        one.userPlayState = true;
        one.playPending = one.pausePending = false;
        applyPendingRate(one);
        if (one.pausedAt >= 0) {
            one.start += time.getAsLong() - one.pausedAt;
            one.pausedAt = -1;
        }
        if (one.replaced || one.cancelled) reinstate(element, one);
        stale(element, one);
    }

    /**
     * The web's setting the start time, in the document's nanoseconds, or null: what is pending is done with now, a
     * pending rate taken. A start makes it run from there; null holds it at the time it shows.
     */
    void startAt(Styleable element, Running one, @Nullable Long nanos) {
        one.sought = true;
        long at = timeNanos(one);
        applyPendingRate(one);
        one.playPending = one.pausePending = false;
        one.userPlayState = true;
        if (nanos == null) {
            one.pausedAt = time.getAsLong();
            anchor(one, one.pausedAt, at);
        } else {
            one.start = nanos;
            one.pausedAt = -1;
            one.soughtTo = cur(one, time.getAsLong());
        }
        if (one.cancelled) {
            one.cancelled = false;
            one.iteration = -1;
            one.at = IDLE;
            one.ended = false;
        }
        if (one.replaced || (root(one) ? !groups.contains(one) : !listed(element, one))) reinstate(element, one);
        stale(element, one);
    }

    /** Holds an idle {@code one} at its start, paused, so its time can be set: the web's current time on an idle animation. */
    void holdIdle(Styleable element, Running one) {
        restart(element, one);
        one.playPending = false;
        one.pausedAt = time.getAsLong();
        one.start = one.pausedAt;
    }

    /** {@code updatePlaybackRate}: at once where nothing runs, else taken at the next tick, keeping the time it is at. */
    void pendingRate(Styleable element, Running one, double rate) {
        if (one.cancelled || one.pausedAt >= 0 && !one.playPending) {
            rate(element, one, rate);
            return;
        }
        one.pendingRate = rate;
        stale(element, one);
    }

    void applyPendingRate(Running one) {
        if (Double.isNaN(one.pendingRate)) return;
        long at = timeNanos(one);
        one.rate = one.pendingRate;
        one.pendingRate = Double.NaN;
        anchor(one, ref(one), at);
    }

    private boolean listed(Styleable element, Running one) {
        Animated animated = active.get(element);
        return animated != null && (animated.running.contains(one) || animated.transitions.contains(one));
    }

    void rate(Styleable element, Running one, double rate) {
        long at = timeNanos(one);
        one.rate = rate;
        one.pendingRate = Double.NaN;
        anchor(one, ref(one), at);
        one.sought = true;
        one.soughtTo = at;
        stale(element, one);
    }

    /** Where {@code one}'s effect ends, delays included, in nanoseconds; {@code Long.MAX_VALUE} for no end. */
    static long endNanos(Running one) {
        return endNanos(one.spec);
    }

    /** As {@link #endNanos(Running)}, from its spec alone. */
    static long endNanos(AnimationSpec spec) {
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO || spec.trigger() != null
                || spec.duration() > 0 && Double.isInfinite(spec.iterations())) {
            return Long.MAX_VALUE;
        }
        return Math.max(0, spec.delay() + (long) EffectTiming.active(spec.duration(), spec.iterations()) + spec.delayEnd());
    }

    void cancel(Styleable element, Running one) {
        one.cancelled = true;
        if (root(one)) {
            groups.remove(one);
            for (int i = 0; i < one.leaves.size(); i++) {
                Running leaf = one.leaves.get(i);
                Animated animated = active.get(leaf.home);
                if (animated != null && animated.running.remove(leaf)) animated.stale = true;
            }
            return;
        }
        if (one.transitioned != null) {
            Animated animated = active.get(element);
            if (animated != null && animated.transitions.remove(one)) {
                double cancelledAt = elapsedAt(one, TransitionPhase.CANCEL);
                if (one.handle != null) one.handle.cancelledByEngine();
                if (cancelHeardBy(one)) {
                    element.transitionEvent(one.transitioned.name, TransitionPhase.CANCEL, cancelledAt);
                }
                endSlot(element, animated, one.transitioned);
            }
            return;
        }
        List<Running> kept = kept(element);
        if (kept != null && kept.remove(one)) {
            if (one.handle != null) one.handle.cancelledByEngine();
            return;
        }
        Animated animated = animated(element);
        animated.running.remove(one);
        // A CSS animation is remembered so the CSS asking for it again does not bring it back
        if (!one.scripted) animated.parked.add(one);
        if (one.handle != null) one.handle.cancelledByEngine();
        // animationcancel and its kin are a CSS animation's alone
        cancelHeard(element, one);
        animated.stale = true;
    }

    /** Starts {@code one} again from the beginning after a cancel, or for the first time. */
    void restart(Styleable element, Running one) {
        one.sought = false;
        one.cancelled = false;
        one.start = time.getAsLong();
        one.stood = 0;
        one.playPending = true;
        one.aborting = false;
        one.pausePending = false;
        one.pausedAt = -1;
        one.iteration = -1;
        one.at = IDLE;
        one.ended = false;
        one.userPlayState = true;
        reinstate(element, one);
        if (one.transitioned != null) {
            startSlot(element, one.transitioned, one.from);
            animated(element).shown.put(one.transitioned, one.from);
            queueRun(element, one);
        }
    }

    /**
     * The web's commitStyles(): what the stack up to {@code one} shows, over the underlying value, as the element's
     * inline style. Nothing later than it counts, and it counts itself unless it is cancelled.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    void commit(Styleable element, Running one) {
        if (undisplayed(element) || undisplayedParent(element)) {
            throw new IllegalStateException("an element that is not rendered has no styles to commit");
        }
        // A listener can ask while a pass still holds what it sampled
        List<StyleProperty<?>> heldProperties = new ArrayList<>(sampled);
        List<Object> heldValues = new ArrayList<>(sampledValues);
        sampled.clear();
        sampledValues.clear();
        long now = time.getAsLong();
        Animated animated = active.get(element);
        if (animated != null) {
            for (int i = 0; i < animated.transitions.size() && animated.transitions.get(i) != one; i++) {
                contribute(element, animated.transitions.get(i), now, false);
            }
            for (int i = 0; one.transitioned == null && i < animated.running.size(); i++) {
                Running each = animated.running.get(i);
                if (each == one || each.scripted && (!one.scripted || each.order > one.order)) break;
                contribute(element, each, now, false);
            }
        }
        if (!one.cancelled) contribute(element, one, now, true);
        for (StyleProperty property : one.named) {
            int had = sampled.indexOf(typed(property));
            Object value = had < 0 ? underlying(element, typed(property)) : inRange(property, sampledValues.get(had));
            if (value == null) continue;
            if (property instanceof VariableProperty) {
                element.getStyle().setInlineVariable(property.name, (String) settled(typed(property), value));
            } else {
                element.getStyle().getGeneralGroup().setInline(property, value);
            }
        }
        sampled.clear();
        sampled.addAll(heldProperties);
        sampledValues.clear();
        sampledValues.addAll(heldValues);
    }

    /**
     * Puts what {@code one} shows at {@code now} on the values sampled so far, saying and changing nothing.
     * {@code committed}: it is the one being committed, which stopped exactly at its end still counts.
     */
    private void contribute(Styleable element, Running one, long now, boolean committed) {
        AnimationSpec spec = one.spec;
        long ref = one.pausedAt >= 0 ? one.pausedAt : now;
        if (one.transitioned != null && twoValued(one)) {
            double progress = transitionProgress(one, ref);
            if (progress >= 1 && one.rate > 0 && !spec.forwards()) return;
            show(one.transitioned, snapped(element, one.transitioned, transitionValue(one, progress)),
                    sampled.indexOf(one.transitioned));
            return;
        }
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            if (spec.timeline().kind() != AnimationTimeline.Kind.NONE) scrolledValues(element, one);
            return;
        }
        if (one.parent != null && cur(one, ref) == UNRESOLVED) return;
        // Its current time, which holds at the end once finished
        long elapsed = spec.trigger() != null ? one.held - spec.delay()
                : (committed && one.parent == null ? timeNanos(one) : cur(one, ref)) - spec.delay();
        if (spec.trigger() != null && !one.triggered) elapsed = -1;
        boolean atEnd = committed && one.rate >= 0 && !Double.isInfinite(spec.iterations())
                && elapsed == EffectTiming.active(spec.duration(), spec.iterations()) + Math.min(0, spec.delayEnd());
        double at = keyframeAt(spec, elapsed, spec.forwards() || atEnd);
        if (Double.isNaN(at)) return;
        // Which iteration this is, for one that accumulates: a seek may not have been sampled yet
        long had = one.iteration;
        double position = elapsed < 0 ? 0 : spec.duration() <= 0 ? spec.iterations() : elapsed / (double) spec.duration();
        double total = Math.min(position, spec.iterations()) + spec.iterationStart();
        one.iteration = (long) (position >= spec.iterations() ? Math.max(0, Math.ceil(total) - 1) : total);
        values(element, one, at, stepsBefore(spec, elapsed));
        one.iteration = had;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    KeyframeEffect effect(Styleable element, Running one) {
        if (one.effect == null && one.transitioned != null) {
            StyleProperty property = one.transitioned;
            one.effect = new KeyframeEffect(element, List.of(Keyframe.at(0).set(property, one.from),
                    Keyframe.at(1).set(property, one.to)), timingOf(one.spec)).ofTransition();
            attach(element, one, one.effect);
        } else if (one.effect == null) {
            one.effect = KeyframeEffect.over(element, one.frames, timingOf(one.spec));
            one.effect.follow(one.frames, one.spec.easing());
            one.effect.composite(Composite.of(one.spec.composition()));
            attach(element, one, one.effect);
        }
        return one.effect;
    }

    /**
     * {@code one} plays {@code effect} from now, at the time it is at, as the web's setting the target effect: on
     * {@code effect}'s target, moved there from {@code was}'s list where that is another element.
     */
    void effect(Styleable was, Running one, KeyframeEffect effect) {
        if (one.effect instanceof KeyframeEffect had && !one.scripted) had.takenFromCss();
        Styleable target = effect.effectTarget();
        if (was != target) {
            Animated from = active.get(was);
            if (from != null && from.running.remove(one)) {
                from.stale = true;
                add(animated(target), one);
            }
        }
        one.effect = effect;
        one.frames = effect.compiled();
        one.named = named(one.frames);
        one.spec = specOf(effect.timing(), effect.composite(), one.spec);
        one.heldTiming = AnimationSpec.TIMING;
        one.framesFrozen = true;
        // A transition stays one, and plays what it was given as any animation does
        if (one.transitioned != null) effect.edited = true;
        attach(target, one, effect);
        // One taken off for being over, with what it played before, is back to play this
        if (one.replaced && !one.cancelled) {
            one.ended = false;
            reinstate(target, one);
        }
        stale(target);
    }

    /** Moves {@code one} to a document timeline with another time zero: its start time stays, so its time moves. */
    void origin(Styleable element, Running one, long origin) {
        if (origin == one.origin) return;
        if (one.pausedAt < 0 && !one.playPending) one.start += origin - one.origin;
        one.origin = origin;
        stale(element, one);
    }

    void timeline(Styleable element, Running one, AnimationTimeline timeline) {
        if (timeline.kind() == AnimationTimeline.Kind.NONE) {
            if (one.transitioned == null) cancelHeard(element, one);
            else if (cancelHeardBy(one)) queue(element, one, TransitionPhase.CANCEL, 0);
        }
        one.spec = one.spec.withTimeline(timeline);
        one.heldTiming |= AnimationSpec.TIMELINE;
        stale(element);
    }

    void range(Styleable element, Running one, AnimationRange range) {
        if (one.transitioned != null) {
            throw new UnsupportedOperationException("a transition runs on the document's clock, which has no range");
        }
        one.spec = one.spec.withRange(range);
        one.heldTiming |= AnimationSpec.RANGE;
        stale(element);
    }

    void trigger(Styleable element, Running one, @Nullable AnimationTrigger trigger) {
        if (one.transitioned != null) {
            throw new UnsupportedOperationException("a transition is started by its style change, not by a trigger");
        }
        one.spec = one.spec.withTrigger(trigger);
        one.heldTiming |= AnimationSpec.TRIGGER;
        one.triggered = false;
        one.active = false;
        one.held = 0;
        one.direction = 0;
        one.moved = time.getAsLong();
        stale(element);
    }

    private Animated animated(Styleable element) {
        return active.computeIfAbsent(element, e -> new Animated());
    }

    /** What {@code element}'s animations are laid over moved, without moving them: sampled again at the next tick. */
    public void underlyingChanged(Styleable element) {
        stale(element);
    }

    /**
     * A value of {@code parent}'s moved: what animates below it is sampled again, as a keyframe's {@code inherit} reads it.
     */
    public void parentChanged(UIElement parent) {
        if (active.isEmpty()) return;
        List<UIElement> children = parent.children();
        for (int i = 0; i < children.size(); i++) stale(children.get(i));
    }

    private void stale(Styleable element) {
        Animated animated = active.get(element);
        if (animated != null) animated.stale = true;
    }

    /** As {@link #stale(Styleable)}, for each element a group's leaves play on. */
    private void stale(Styleable element, Running one) {
        if (!root(one)) {
            stale(element);
            return;
        }
        for (int i = 0; i < one.leaves.size(); i++) stale(one.leaves.get(i).home);
    }

    /** Back in the element's list, where taking it off or its being over left it. */
    void reinstate(Styleable element, Running one) {
        if (root(one)) {
            for (int i = 0; i < one.leaves.size(); i++) {
                Running leaf = one.leaves.get(i);
                leaf.handle = one.handle;
                leaf.iteration = -1;
                leaf.at = IDLE;
                leaf.ended = false;
                attach(leaf.home, leaf, leaf.effect);
                reinstate(leaf.home, leaf);
            }
            // A child's change, anywhere below, reaches the root's group: every start and length again
            one.group.attach(() -> {
                retime(one);
                stale(element, one);
            }, () -> cur(one, one.pausedAt >= 0 ? one.pausedAt : time.getAsLong()), () -> one.rate);
            if (!groups.contains(one)) groups.add(one);
            one.replaced = one.superseded = false;
            return;
        }
        Animated animated = animated(element);
        animated.parked.remove(one);
        if (one.transitioned != null) {
            if (!animated.transitions.contains(one)) {
                insertTransition(animated, one);
                // Taken off for being over, its slot went back to the cascade
                startSlot(element, one.transitioned, one.from);
                animated.shown.put(one.transitioned, one.from);
            }
        } else if (!animated.running.contains(one)) {
            add(animated, one);
        }
        one.replaced = one.superseded = false;
        animated.stale = true;
    }

    /** A group's animation on {@code timeline}, its leaves made, not yet on any element. */
    static Running grouped(GroupEffect group, AnimationTimeline timeline) {
        Running root = new Running();
        root.scripted = true;
        root.group = group;
        root.leaves = new ArrayList<>();
        root.spec = groupSpec(group).withTimeline(timeline);
        root.kids = new ArrayList<>();
        build(root, root, group);
        return root;
    }

    private static void build(Running root, Running node, GroupEffect group) {
        for (AnimationEffect child : group.children) {
            Running one;
            if (child instanceof KeyframeEffect frames) {
                one = scripted(frames, AnimationTimeline.AUTO);
                one.home = frames.effectTarget();
                root.leaves.add(one);
            } else {
                GroupEffect inner = (GroupEffect) child;
                one = new Running();
                one.scripted = true;
                one.group = inner;
                one.spec = groupSpec(inner);
                one.kids = new ArrayList<>();
                build(root, one, inner);
            }
            one.parent = node;
            one.childStart = (long) (group.startOf(child) * 1e6);
            one.handle = root.handle;
            node.kids.add(one);
        }
    }

    /** A group's spec, its {@code auto} duration its children's length. */
    private static AnimationSpec groupSpec(GroupEffect group) {
        return specOf(group.timing().duration(group.iterationDuration()), Composite.REPLACE);
    }

    /** A child's timing changed: every start and length in its group is worked out again, keeping the nodes. */
    private static void retime(Running node) {
        GroupEffect group = node.group;
        node.spec = groupSpec(group).withTimeline(node.spec.timeline());
        for (int i = 0; i < node.kids.size(); i++) {
            Running kid = node.kids.get(i);
            AnimationEffect effect = kid.group != null ? kid.group : kid.effect;
            kid.childStart = (long) (group.startOf(effect) * 1e6);
            if (kid.group != null) retime(kid);
        }
    }

    /**
     * Where a leaf's time starts in its root's, in nanoseconds, while every group above it moves time evenly (no easing,
     * one iteration, forwards, from its start, ending no sooner than the leaf) and fills each side the leaf fills;
     * {@link #UNRESOLVED} otherwise. What the compositor's snapshot can say with a start alone: outside a group's
     * interval the document shows the leaf only where the group's fill covers it, and the snapshot knows only the leaf's.
     */
    private static long linearOffset(Running leaf) {
        long offset = leaf.childStart;
        long end = leaf.childStart + endNanos(leaf.spec);
        for (Running group = leaf.parent; group != null; group = group.parent) {
            AnimationSpec spec = group.spec;
            if (spec.effectEasing() != null || spec.iterations() != 1 || spec.iterationStart() != 0 || spec.reverse()
                    || spec.alternate() || end > spec.duration()) {
                return UNRESOLVED;
            }
            if (leaf.spec.backwards() && !spec.backwards() || leaf.spec.forwards() && !spec.forwards()) return UNRESOLVED;
            offset += spec.delay();
            end = spec.delay() + spec.duration();
            if (group.parent != null) {
                offset += group.childStart;
                end += group.childStart;
            } else if (group.rate != 1) {
                return UNRESOLVED;
            }
        }
        return offset;
    }

    /** The root above {@code one}. */
    private static Running rootOf(Running one) {
        Running at = one;
        while (at.parent != null) at = at.parent;
        return at;
    }

    /**
     * A group root's leaves carry its clock as their own start and rate where time maps evenly, so the
     * compositor's snapshot of a leaf, which knows only a start and a rate, is right.
     */
    private static void mirror(Running root) {
        for (int i = 0; i < root.leaves.size(); i++) {
            Running leaf = root.leaves.get(i);
            long offset = linearOffset(leaf);
            leaf.rate = root.rate;
            if (offset != UNRESOLVED) leaf.start = root.start + offset;
        }
    }

    /** A script's animation of {@code effect} on {@code timeline}, not yet in any list. */
    static Running scripted(KeyframeEffect effect, AnimationTimeline timeline) {
        Running one = new Running();
        one.scripted = true;
        one.effect = effect;
        one.frames = effect.compiled();
        one.named = named(one.frames);
        one.spec = specOf(effect.timing(), effect.composite()).withTimeline(timeline);
        return one;
    }

    // ── Transitions ─────────────────────────────────────────────────────────────────────────────────────────────

    private record TransitionEvent(Styleable element, String property, TransitionPhase phase, double elapsed) {
    }

    /** A transition event's {@code elapsedTime}, in milliseconds. */
    private double elapsedAt(Running one, TransitionPhase phase) {
        long duration = one.spec.duration();
        long into = switch (phase) {
            case RUN, START -> -one.spec.delay();
            case END -> duration;
            case CANCEL -> {
                long local = cur(one, one.pausedAt >= 0 ? one.pausedAt : time.getAsLong());
                yield local == UNRESOLVED ? 0 : local - one.spec.delay();
            }
        };
        return Math.max(0, Math.min(duration, into)) / 1e6;
    }

    /**
     * Offered every change of a property's computed value by the style pass, as Blink's
     * {@code CalculateTransitionUpdateForPropertyHandle}: starts a transition from {@code from} to {@code to} where the
     * element's {@code transition} asks for one, and answers whether it did. One already running on the property runs on
     * from the value it shows. Where none starts, the caller shows {@code to} at once.
     */
    public <T> boolean transition(Styleable element, StyleProperty<T> property, @Nullable T from, @Nullable T to) {
        return transition(element, property, from, to, (List<TransitionSpec>) null);
    }

    /** As the four-argument form, from a colour known more exactly than {@code from} holds it. */
    public <T> boolean transition(Styleable element, StyleProperty<T> property, @Nullable T from, @Nullable T to,
                                  @Nullable StyleColor fromExact) {
        return transition(element, property, from, to, null, fromExact);
    }

    /** As the four-argument form, by {@code specs} where the element's own {@code transition} is not on it yet. */
    public <T> boolean transition(Styleable element, StyleProperty<T> property, @Nullable T from, @Nullable T to,
                                  @Nullable List<TransitionSpec> specs) {
        return transition(element, property, from, to, specs, null);
    }

    private <T> boolean transition(Styleable element, StyleProperty<T> property, @Nullable T from, @Nullable T to,
                                   @Nullable List<TransitionSpec> specs, @Nullable StyleColor fromExact) {
        // Nothing to blend with an unset end: the caller shows the new value, and a stale transition stops
        if (from == null || to == null) {
            cancelTransition(element, property);
            return false;
        }
        if (!property.isAllowTransition() && !transitionsDiscretely(element, property)) {
            cancelTransition(element, property);
            return false;
        }
        TransitionSpec spec = specs == null ? transitionSpec(element, property) : specFor(specs, property);
        from = (T) limit(element, property, from, to);
        to = (T) limit(element, property, to, from);
        // A property that cannot be blended changes at once unless the transition says `allow-discrete`
        boolean flips = (spec == null || spec.material() == null) && flipsOnTheWeb(property, from, to);
        boolean discrete = flips || property.isDiscrete() || property.getInterpolator() == IValueInterpolator.BINARY
                || property instanceof VariableProperty variable && TypedValue.mix(variable.syntax, (String) from, (String) to, 0.5f) == null;
        if (spec != null && spec.durationNanos() <= 0 && springOf(spec.easing()) != null) zeroSpring(property, spec);
        // One with no duration still waits out its delay, as CSS's combined duration has it
        if (spec == null || spec.durationNanos() <= 0 && spec.delayNanos() <= 0 || discrete && !spec.allowDiscrete()) {
            cancelTransition(element, property);
            return false;
        }
        // A pair that does not blend is the discrete case too, unless a material draws it or `interpolate-size` joins them
        if (!spec.allowDiscrete() && spec.material() == null && (keywordAgainstNumber(from, to) || !blends(property, from, to))) {
            cancelTransition(element, property);
            return false;
        }
        long now = time.getAsLong();
        // What an animation is showing is in both the old style and the new, so there is no change to run between
        if (animatedOver(element, property, now)) {
            cancelTransition(element, property);
            return false;
        }
        Object animateFrom = from;
        Animated animated = active.get(element);
        Running inFlight = animated == null ? null : transitionOf(animated, property);
        CgEasing easing = spec.easing();
        long duration = spec.durationNanos(), delay = spec.delayNanos();
        Object reversingStart = null;
        double shortening = 1;
        Carry[] carries = null;
        if (inFlight != null) {
            double progress = transitionProgress(inFlight, now);
            animateFrom = transitionValue(inFlight, progress);
            if (reshaped(animated)) animateFrom = composed(element, animated, property, inFlight.to, now);
            // From the colour it was showing, not the int it showed
            fromExact = inFlight.toExact == null ? null : blendedExact(inFlight, progress);
            CgSpringEasing spring = springOf(easing);
            // A timed transition back to where the last one started runs for as long as that one had run, as the web's
            // reversing rule (Blink's CalculateTransitionUpdateForPropertyHandle)
            if (spring == null && Objects.equals(to, inFlight.reversingStart)) {
                reversingStart = inFlight.to;
                CgEasing was = inFlight.spec.effectEasing();
                double covered = was == null ? progress : was.ease((float) progress);
                shortening = Math.max(0, Math.min(1, Math.abs(covered * inFlight.shortening + (1 - inFlight.shortening))));
                duration = (long) (duration * shortening);
                if (delay < 0) delay = (long) (delay * shortening);
            }
            // A spring, or anything interrupting one, keeps the speed it had: the web drops it
            if (duration > 0 && (spring != null || springOf(inFlight.spec.effectEasing()) != null)) {
                carries = carried(property, inFlight, progress, animateFrom, to, easing, duration);
                if (carries != null && spring != null) easing = withCarry(easing, spring, carries);
            }
            animated.transitions.remove(inFlight);
            transitionCancelled(element, inFlight);
        }
        Running one = new Running();
        one.transitioned = property;
        one.from = animateFrom;
        one.to = to;
        if (property instanceof ColorProperty && !flips) {
            StyleColor toExact = element.getStyle().exactColour(property);
            if (fromExact != null || toExact != null) {
                one.fromExact = fromExact != null ? fromExact : StyleColor.of((Integer) animateFrom);
                one.toExact = toExact != null ? toExact : StyleColor.of((Integer) to);
            }
        }
        one.material = drivenByMaterial(property) ? spec.material() : null;
        one.flips = flips;
        one.start = now;
        one.generated = generation;
        one.playPending = true;
        one.carries = carries;
        one.reversingStart = reversingStart != null ? reversingStart : animateFrom;
        one.shortening = shortening;
        one.spec = new AnimationSpec(property.name, duration, CgEasings.LINEAR, easing, 0,
                delay, 0, 1, false, false, false, true, false, AnimationTimeline.AUTO, AnimationRange.NORMAL,
                Composition.Mode.REPLACE, null);
        one.named = new StyleProperty<?>[] {property};
        if (animated == null) {
            animated = new Animated();
            active.put(element, animated);
        }
        insertTransition(animated, one);
        animated.stale = true;
        // Shown at once: the new value never shows for a frame before the tick samples it
        startSlot(element, property, animateFrom);
        animated.shown.put(property, animateFrom);
        queueRun(element, one);
        return true;
    }

    /** Whether any transition here plays keyframes it was given, which its two values no longer describe. */
    private static boolean reshaped(Animated animated) {
        for (int i = 0; i < animated.transitions.size(); i++) {
            if (animated.transitions.get(i).effect instanceof KeyframeEffect effect && effect.edited) return true;
        }
        return false;
    }

    /** What the transitions show for {@code property} over {@code base}, the value they were running to. */
    private Object composed(Styleable element, Animated animated, StyleProperty<?> property, Object base, long now) {
        List<StyleProperty<?>> heldProperties = new ArrayList<>(sampled);
        List<Object> heldValues = new ArrayList<>(sampledValues);
        sampled.clear();
        sampledValues.clear();
        sampled.add(property);
        sampledValues.add(base);
        for (int i = 0; i < animated.transitions.size(); i++) {
            contribute(element, animated.transitions.get(i), now, false);
        }
        Object value = sampledValues.get(sampled.indexOf(property));
        sampled.clear();
        sampled.addAll(heldProperties);
        sampledValues.clear();
        sampledValues.addAll(heldValues);
        return value;
    }

    /** Whether an animation, CSS's or Java's, has an effect on {@code property} of {@code element} now. */
    private boolean animatedOver(Styleable element, StyleProperty<?> property, long now) {
        Animated animated = active.get(element);
        if (animated == null) return false;
        for (int i = 0; i < animated.running.size(); i++) {
            Running each = animated.running.get(i);
            if (each.cancelled || !names(each, property)) continue;
            List<StyleProperty<?>> heldProperties = new ArrayList<>(sampled);
            List<Object> heldValues = new ArrayList<>(sampledValues);
            sampled.clear();
            sampledValues.clear();
            contribute(element, each, now, false);
            boolean shows = sampled.contains(property);
            sampled.clear();
            sampled.addAll(heldProperties);
            sampledValues.clear();
            sampledValues.addAll(heldValues);
            if (shows) return true;
        }
        return false;
    }

    private static boolean names(Running one, StyleProperty<?> property) {
        for (StyleProperty<?> each : one.named) {
            if (each == property) return true;
        }
        return false;
    }

    @Nullable
    private static Running transitionOf(Animated animated, StyleProperty<?> property) {
        for (int i = 0; i < animated.transitions.size(); i++) {
            if (animated.transitions.get(i).transitioned == property) return animated.transitions.get(i);
        }
        return null;
    }

    private static void insertTransition(Animated animated, Running one) {
        int at = 0;
        while (at < animated.transitions.size() && composedBefore(animated.transitions.get(at), one)) at++;
        animated.transitions.add(at, one);
    }

    private static boolean composedBefore(Running a, Running b) {
        return a.generated != b.generated ? a.generated < b.generated
                : a.transitioned.name.compareTo(b.transitioned.name) < 0;
    }

    /** Stops the transition on {@code property}, which the cascade now shows as it is. */
    private void cancelTransition(Styleable element, StyleProperty<?> property) {
        Animated animated = active.get(element);
        if (animated == null) return;
        Running one = transitionOf(animated, property);
        if (one == null) return;
        animated.transitions.remove(one);
        transitionCancelled(element, one);
        endSlot(element, animated, property);
    }

    private void transitionCancelled(Styleable element, Running one) {
        double elapsed = elapsedAt(one, TransitionPhase.CANCEL);
        // Past its end by the clock, though no frame has said so: it finished, and nothing cancels it
        if (finishedByNow(one)) {
            reachedTransition(element, one, AFTER);
            one.ended = true;
            one.cancelled = false;
            return;
        }
        one.cancelled = true;
        if (one.handle != null) one.handle.cancelledByEngine();
        if (cancelHeardBy(one)) element.transitionEvent(one.transitioned.name, TransitionPhase.CANCEL, elapsed);
    }

    /** Whether cancelling {@code one} is heard: not where it was over or never ran. It is idle from here. */
    private static boolean cancelHeardBy(Running one) {
        byte from = one.at;
        one.at = IDLE;
        return from == BEFORE || from == ACTIVE;
    }

    private boolean finishedByNow(Running one) {
        if (one.rate <= 0 || one.at == IDLE) return false;
        long local = cur(one, one.pausedAt >= 0 ? one.pausedAt : time.getAsLong());
        return local != UNRESOLVED && local >= one.spec.delay() + one.spec.duration();
    }

    private void queueRun(Styleable element, Running one) {
        one.at = BEFORE;
        queue(element, one, TransitionPhase.RUN, elapsedAt(one, TransitionPhase.RUN));
    }

    private void queue(Styleable element, Running one, TransitionPhase phase, double elapsed) {
        transitionEvents.add(new TransitionEvent(element, one.transitioned.name, phase, elapsed));
    }

    /** The events of getting from the phase the last sample found to {@code to}, as CSS Transitions 2 tables them. */
    private void reachedTransition(Styleable element, Running one, byte to) {
        byte from = one.at;
        if (from == to) return;
        one.at = to;
        AnimationSpec spec = one.spec;
        long active = spec.duration(), over = Math.max(spec.delay() + active + spec.delayEnd(), 0);
        double first = Math.max(Math.min(-spec.delay(), active), 0) / 1e6;
        double last = Math.max(Math.min(over - spec.delay(), active), 0) / 1e6;
        if (from == IDLE) queue(element, one, TransitionPhase.RUN, first);
        if (to == ACTIVE) {
            queue(element, one, TransitionPhase.START, from == AFTER ? last : first);
        } else if (to == AFTER) {
            if (from != ACTIVE) queue(element, one, TransitionPhase.START, first);
            queue(element, one, TransitionPhase.END, last);
        } else if (from == ACTIVE) {
            queue(element, one, TransitionPhase.END, first);
        } else if (from == AFTER) {
            queue(element, one, TransitionPhase.START, last);
            queue(element, one, TransitionPhase.END, first);
        }
    }

    /** {@code one} at {@code now}, into {@link #sampled}, and the events it reached since the last. */
    private void sampleTransition(Styleable element, Running one, long now) {
        if (one.spec.timeline().kind() == AnimationTimeline.Kind.NONE) return;
        long local = cur(one, now), delay = one.spec.delay();
        long over = Math.max(delay + one.spec.duration() + one.spec.delayEnd(), 0);
        long opens = Math.max(Math.min(delay, over), 0), closes = Math.max(Math.min(delay + one.spec.duration(), over), 0);
        byte phase = local < opens || one.rate < 0 && local == opens ? BEFORE
                : local > closes || one.rate >= 0 && local == closes ? AFTER : ACTIVE;
        reachedTransition(element, one, phase);
        one.ended = phase == AFTER;
        // Run forward to its end it is over, and taken off; played back to its start it stays
        if (one.ended && one.rate > 0) return;
        long elapsed = local - delay;
        double progress = transitionProgress(one, now);
        // Its keyframes set from Java: it plays them as any animation does, still a transition by its events
        if (!twoValued(one)) {
            double at = keyframeAt(one.spec, elapsed);
            if (!Double.isNaN(at)) values(element, one, at, stepsBefore(one.spec, elapsed));
            return;
        }
        show(one.transitioned, snapped(element, one.transitioned, transitionValue(one, progress)), sampled.indexOf(one.transitioned));
    }

    /** How far through its duration {@code one} is at {@code now}: 0 through its delay. */
    private static double transitionProgress(Running one, long now) {
        return transitionProgress(one.spec, cur(one, one.pausedAt >= 0 ? one.pausedAt : now));
    }

    /** How far through its duration a transition is, {@code elapsed} nanoseconds from its start: 0 through its delay. */
    static double transitionProgress(AnimationSpec spec, long elapsed) {
        elapsed -= spec.delay();
        if (elapsed < 0) return 0;
        if (spec.duration() <= 0) return 1;
        return Math.min(1, elapsed / (double) spec.duration());
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object transitionValue(Running one, double progress) {
        // Only an image property is given a material
        if (one.material != null) {
            CgEasing easing = one.spec.effectEasing();
            float eased = (float) (easing == null ? progress : easing.ease(progress));
            if (progress <= 0) return one.from;
            if (progress >= 1) return one.to;
            return new CgUiImage.Change((CgUiImage) one.from, (CgUiImage) one.to, eased, one.material);
        }
        if (one.flips) {
            CgEasing easing = one.spec.effectEasing();
            return (easing == null ? progress : easing.ease((float) progress)) < 0.5 ? one.from : one.to;
        }
        // A spring's carried speed is blended on the ints
        if (one.toExact != null && one.carries == null) return blendedExact(one, progress).literalArgb();
        return transitionValue(one.transitioned, one.from, one.to, one.carries, one.spec.effectEasing(), progress);
    }

    private static StyleColor blendedExact(Running one, double progress) {
        CgEasing easing = one.spec.effectEasing();
        return StyleColor.lerp(one.fromExact, one.toExact, (float) (easing == null ? progress : easing.ease(progress)));
    }

    /**
     * Whether a browser has nothing between {@code from} and {@code to}, two images. It blends two colours, and fades
     * two {@code url()} pictures, one already fading included, in {@code background-image} and
     * {@code border-image-source}. Any other pair swaps halfway, and transitions only with {@code allow-discrete}.
     */
    private static boolean flipsOnTheWeb(StyleProperty<?> property, Object from, Object to) {
        if (from.equals(to)) return false;
        if (from instanceof LayerList<?> a && to instanceof LayerList<?> b) {
            for (int i = 0, count = Math.max(a.values().size(), b.values().size()); i < count; i++) {
                if (flipsOnTheWeb(property, a.at(i), b.at(i))) return true;
            }
            return false;
        }
        return from instanceof CgUiImage a && to instanceof CgUiImage b
                && !((property == StylePropertyRegistry.BACKGROUND_IMAGE
                        || property == StylePropertyRegistry.BORDER_IMAGE_SOURCE) && fades(a) && fades(b))
                && !(a instanceof CgUiImage.Color && b instanceof CgUiImage.Color);
    }

    private static boolean fades(CgUiImage image) {
        return image instanceof CgUiImage.Picture || image instanceof CgUiImage.Icon
                || image instanceof CgUiImage.CrossFade;
    }

    /**
     * A transition's value {@code progress} through it: {@code from} to {@code to} by {@code easing}, plus each carried
     * speed. Pure, so the compositor samples a promoted transition by it too.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static Object transitionValue(StyleProperty<?> property, Object from, Object to, @Nullable Carry[] carries,
                                  @Nullable CgEasing easing, double progress) {
        float eased = (float) (easing == null ? progress : easing.ease(progress));
        IValueInterpolator lerp = ((StyleProperty) property).getInterpolator();
        Object value = lerp.interpolate(from, to, eased);
        if (carries == null || progress >= 1) return inRange(property, value);
        CgSpringEasing spring = springOf(easing);
        for (Carry carry : carries) {
            double along = spring != null ? spring.response(progress, carry.velocity()) : hermite(progress, carry.velocity());
            if (along == 0) continue;
            // value + (to - from)·along, by interpolation alone: from + 2·((value + from + (to - from)·along) / 2 - from)
            Object onLine = lerp.interpolate(carry.from(), carry.to(), (float) along);
            Object midway = lerp.interpolate(value, onLine, 0.5f);
            value = lerp.interpolate(carry.from(), midway, 2f);
        }
        return inRange(property, value);
    }

    /**
     * The cubic Hermite term {@code h10}: 0 with slope {@code velocity} at the start, 0 with no slope at the end. What
     * carries a spring's speed into a timed transition and lets it go by the end.
     */
    static double hermite(double progress, double velocity) {
        if (progress <= 0 || progress >= 1) return 0;
        double rest = 1 - progress;
        return velocity * progress * rest * rest;
    }

    /** {@link #hermite}'s slope, per whole duration. */
    private static double hermiteVelocity(double progress, double velocity) {
        if (progress < 0 || progress >= 1) return 0;
        return velocity * (1 - progress) * (1 - 3 * progress);
    }

    /** The spring a transition's easing is, through its CSS, or null for any other curve. */
    @Nullable
    static CgSpringEasing springOf(@Nullable CgEasing easing) {
        if (easing instanceof CssTimingFunction css) easing = css.curve();
        return easing instanceof CgSpringEasing spring ? spring : null;
    }

    /** {@code easing}'s spring widened so the largest carried speed settles by the end too, keeping its CSS. */
    private static CgEasing withCarry(CgEasing easing, CgSpringEasing spring, Carry[] carries) {
        double most = 0;
        for (Carry carry : carries) most = Math.max(most, Math.abs(carry.velocity()));
        CgSpringEasing wider = spring.withCarry(most);
        return easing instanceof CssTimingFunction css ? new CssTimingFunction(css.css(), wider) : wider;
    }

    /** At most this many carried terms: the smallest are let go. */
    private static final int CARRIES = 4;

    /**
     * What a transition interrupting {@code old} at {@code progress} carries of its speed, per component: each line
     * {@code old} moves along, at its speed now, in fractions of that line per new duration. A timed new motion also
     * takes away its own starting speed, so the two together leave at exactly {@code old}'s. Null where the values do
     * not add (a keyword, transform lists that do not match): there the web's rule holds, and no speed is kept.
     */
    @Nullable
    private static Carry[] carried(StyleProperty<?> property, Running old, double progress, Object from, Object to,
                                   CgEasing easing, long duration) {
        // Paused, still in its delay, or over: it is not moving
        if (old.spec.duration() <= 0 || old.pausedAt >= 0 || progress <= 0 || progress >= 1) return null;
        double perNew = old.rate * duration / (double) old.spec.duration();
        List<Carry> terms = new ArrayList<>(2 + (old.carries == null ? 0 : old.carries.length));
        CgEasing oldEasing = old.spec.effectEasing();
        terms.add(new Carry(old.from, old.to, (oldEasing == null ? 1 : oldEasing.velocity(progress)) * perNew));
        if (old.carries != null) {
            CgSpringEasing oldSpring = springOf(oldEasing);
            for (Carry carry : old.carries) {
                double slope = oldSpring != null ? oldSpring.responseVelocity(progress, carry.velocity())
                        : hermiteVelocity(progress, carry.velocity());
                terms.add(new Carry(carry.from(), carry.to(), slope * perNew));
            }
        }
        if (springOf(easing) == null) terms.add(new Carry(from, to, -easing.velocity(0)));
        for (Carry term : terms) {
            if (!adds(property, to, term.from()) || !adds(property, to, term.to())) return null;
        }
        if (!adds(property, to, from)) return null;
        terms.removeIf(term -> Math.abs(term.velocity()) < 1e-6);
        if (terms.isEmpty()) return null;
        terms.sort(Comparator.comparingDouble(term -> -Math.abs(term.velocity())));
        return terms.subList(0, Math.min(CARRIES, terms.size())).toArray(new Carry[0]);
    }

    /**
     * Whether {@code a} and {@code b} interpolate as numbers do, one component at a time, so a speed added to one adds to
     * the other: numbers, lengths of one kind, colours, and transform lists of the same functions.
     */
    static boolean adds(StyleProperty<?> property, Object a, Object b) {
        if (a instanceof Float && b instanceof Float) return true;
        if (property instanceof VariableProperty variable) {
            String between = TypedValue.mix(variable.syntax, (String) a, (String) b, 0.5f);
            return between != null && !between.contains("calc(");
        }
        if (property instanceof ColorProperty && a instanceof Integer && b instanceof Integer) return true;
        if (a instanceof TaffyDimension x && b instanceof TaffyDimension y) {
            return x.isLength() && y.isLength() || x.isPercent() && y.isPercent();
        }
        if (a instanceof LengthPercentageAuto x && b instanceof LengthPercentageAuto y) {
            return x.getType() == y.getType() && (x.isLength() || x.isPercent());
        }
        if (a instanceof LengthPercent x && b instanceof LengthPercent y) return x.sameUnit(y);
        if (a instanceof Transform x && b instanceof Transform y) {
            List<Transform.Op> p = x.ops(), q = y.ops();
            if (p.size() != q.size()) return false;
            for (int i = 0; i < p.size(); i++) {
                Transform.Kind kind = p.get(i).kind();
                if (kind != q.get(i).kind() || kind == Transform.Kind.MATRIX_3D || kind == Transform.Kind.PERSPECTIVE
                        || kind == Transform.Kind.ROTATE_AXIS) return false;
                if (!p.get(i).lx().sameUnit(q.get(i).lx()) || !p.get(i).ly().sameUnit(q.get(i).ly())) {
                    return false;
                }
            }
            return true;
        }
        return false;
    }

    /** Names, once each, a spring transition with no time to settle in: it changes at once. */
    private static final Set<String> ZERO_SPRINGS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private static void zeroSpring(StyleProperty<?> property, TransitionSpec spec) {
        String what = property.name + " " + spec.easing();
        if (ZERO_SPRINGS.size() < 256 && ZERO_SPRINGS.add(what)) {
            CrystalGuiCore.LOGGER.warn("transition of {} with spring() has no duration: it changes at once", what);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void startSlot(Styleable element, StyleProperty<?> property, Object value) {
        if (property instanceof VariableProperty) {
            if (element.getStyle().animateVariable(property.name, (String) settled(property, value))) variableMoved.accept(element);
            return;
        }
        element.getStyle().startAnimationSlot((StyleProperty) property, value, 0);
    }

    /** {@code property} back to the cascade at once, and the element's animations sampled again at the next tick. */
    private void endSlot(Styleable element, Animated animated, StyleProperty<?> property) {
        end(element, property);
        animated.shown.remove(property);
        animated.stale = true;
    }

    private void end(Styleable element, StyleProperty<?> property) {
        if (!(property instanceof VariableProperty)) {
            element.getStyle().endAnimationSlot(property);
        } else if (element.getStyle().animateVariable(property.name, null)) {
            variableMoved.accept(element);
        }
    }

    /** The images a transition's {@code material()} can change one into another. */
    private static boolean drivenByMaterial(StyleProperty<?> property) {
        return property == StylePropertyRegistry.BACKGROUND_IMAGE || property == StylePropertyRegistry.OVERLAY
                || property == StylePropertyRegistry.OUTLINE_IMAGE_SOURCE || property == StylePropertyRegistry.MASK_IMAGE;
    }

    /** Whether {@code element}'s {@code transition} would run a change of {@code property}. */
    public static boolean transitions(Styleable element, StyleProperty<?> property) {
        TransitionSpec spec = transitionSpec(element, property);
        return spec != null && spec.durationNanos() > 0;
    }

    /** The {@code transition} entry that covers {@code property}: its own, a shorthand's, else {@code all}'s. */
    @Nullable
    private static TransitionSpec transitionSpec(Styleable element, StyleProperty<?> property) {
        ElementStyle style = element.getStyle();
        List<TransitionSpec> specs = TransitionSpec.overlay(style.getComputed(StylePropertyRegistry.TRANSITION),
                style.getComputed(StylePropertyRegistry.TRANSITION_PROPERTY),
                style.getComputed(StylePropertyRegistry.TRANSITION_DURATION),
                style.getComputed(StylePropertyRegistry.TRANSITION_TIMING_FUNCTION),
                style.getComputed(StylePropertyRegistry.TRANSITION_DELAY),
                style.getComputed(StylePropertyRegistry.TRANSITION_BEHAVIOR));
        return specFor(specs, property);
    }

    /**
     * Whether a property with no transition of its own can still change at the middle of one: any but the
     * {@code transition} and {@code animation} ones can, where the element says {@code allow-discrete}. Asked before
     * the specs are built, as it is asked of every such property that changes.
     */
    private static boolean transitionsDiscretely(Styleable element, StyleProperty<?> property) {
        if (property.name.startsWith("transition") || property.name.startsWith("animation")
                || property == StylePropertyRegistry.INTERPOLATE_SIZE) return false;
        ElementStyle style = element.getStyle();
        List<TransitionSpec> specs = style.getComputed(StylePropertyRegistry.TRANSITION);
        if (specs != null) {
            for (TransitionSpec spec : specs) {
                if (spec.allowDiscrete()) return true;
            }
        }
        List<String> behaviors = style.getComputed(StylePropertyRegistry.TRANSITION_BEHAVIOR);
        return behaviors != null && behaviors.contains("allow-discrete");
    }

    @Nullable
    private static TransitionSpec specFor(List<TransitionSpec> specs, StyleProperty<?> property) {
        // The last entry naming it wins, `all` among them, as CSS has it
        for (int i = specs.size() - 1; i >= 0; i--) {
            String named = specs.get(i).propertyNameOrAll();
            // `transition: margin` animates the four margin longhands, as CSS does for a shorthand
            if (named.equals(property.name) || named.equals(TransitionSpec.ALL)
                    || Shorthands.covers(named, property)) return specs.get(i);
        }
        return null;
    }

    private static boolean keyword(TaffyDimension size) {
        TaffyDimension.Type type = size.getType();
        return type == TaffyDimension.Type.AUTO || type == TaffyDimension.Type.MIN_CONTENT
                || type == TaffyDimension.Type.MAX_CONTENT || type == TaffyDimension.Type.FIT_CONTENT
                || type == TaffyDimension.Type.STRETCH;
    }

    /**
     * On {@code min-*} and {@code max-*}, a sizing keyword against a length as {@code calc-size(keyword, size)} where
     * {@code interpolate-size} allows it, which blends with the length; anything else as it is. Layout measures the
     * keyword, so no end is measured here.
     */
    private static Object limit(Styleable element, StyleProperty<?> property, Object value, Object other) {
        if (property != LayoutProperties.WIDTH && property != LayoutProperties.HEIGHT
                && property != LayoutProperties.MIN_WIDTH && property != LayoutProperties.MIN_HEIGHT
                && property != LayoutProperties.MAX_WIDTH && property != LayoutProperties.MAX_HEIGHT) return value;
        if (!(value instanceof TaffyDimension size) || CalcSize.is(size) || !keyword(size)) return value;
        // A maximum's `auto` is CSS's `none`, which has nothing between it and a length
        if (size.isAuto() && (property == LayoutProperties.MAX_WIDTH || property == LayoutProperties.MAX_HEIGHT)) return value;
        if (!(other instanceof TaffyDimension against) || !(against.isLength() || against.isPercent() || against.isCalc())) {
            return value;
        }
        // A calc-size() blends with a keyword by itself
        if (!CalcSize.is(against)
                && element.getStyle().getComputed(StylePropertyRegistry.INTERPOLATE_SIZE) != InterpolateSize.ALLOW_KEYWORDS) {
            return value;
        }
        String word = size.getType().name().toLowerCase(Locale.ROOT).replace('_', '-');
        return TaffyDimension.calc(new CalcSize("calc-size(" + word + ", size)", size, (basis, container) -> basis, 1));
    }

    private static boolean keywordAgainstNumber(Object from, Object to) {
        // Whether a calc-size() blends with the other end is the interpolator's to say
        return from instanceof TaffyDimension f && to instanceof TaffyDimension t && f.getType() != t.getType()
                && !CalcSize.is(f) && !CalcSize.is(t) && (!numeric(f) || !numeric(t));
    }

    private static boolean numeric(TaffyDimension size) {
        return size.getType() == TaffyDimension.Type.LENGTH || size.getType() == TaffyDimension.Type.PERCENT
                || size.getType().name().equals("CALC");
    }

    /** Whether an animation is made from {@code property}, so a change to it has to reach {@link #changed}. */
    public static boolean reads(StyleProperty<?> property) {
        return READ.contains(property);
    }

    /** The {@code @keyframes} may be other ones now: every animation looks its own up again at the next tick. */
    public void keyframesChanged() {
        changed.addAll(active.keySet());
    }

    /** {@code element}'s {@code animation-*} values may have changed: read at the next tick. */
    public void changed(Styleable element) {
        changed.add(element);
    }

    /** Whether any animation is running on the clock, or waiting out its delay: not paused, finished or scroll-driven. */
    public boolean isAnimating() {
        if (!changed.isEmpty()) return true;
        for (Animated each : active.values()) {
            if (!each.transitions.isEmpty()) return true;
            for (Running one : each.running) {
                if (one.spec.trigger() != null) {
                    if (one.direction != 0) return true;
                } else if (!one.ended && one.pausedAt < 0 && one.spec.timeline().kind() == AnimationTimeline.Kind.AUTO) {
                    return true;
                }
            }
        }
        return false;
    }

    /** One put back keeps the styles it had, so matching it again changes nothing: its animations start again from here. */
    public void onElementAttached(Styleable element) {
        resume(element);
        List<String> names = element.getStyle().getComputed(StylePropertyRegistry.ANIMATION_NAME);
        if (names != null && !names.isEmpty()) changed.add(element);
    }

    public void onElementDetached(Styleable element) {
        changed.remove(element);
        // Mid-tick (an END listener removing its element) the loop's iterator drops the emptied entry instead
        Animated gone = ticking ? active.get(element) : active.remove(element);
        if (gone == null) return;
        gone.gone = true;
        gone.waiting = false;
        // Heard at the next frame, as the web queues them: nothing runs inside the removal
        boolean was = ticking;
        ticking = true;
        List<Running> kept = null;
        for (int i = 0; i < gone.transitions.size(); i++) {
            Running one = gone.transitions.get(i);
            double elapsed = elapsedAt(one, TransitionPhase.CANCEL);
            if (!unsaid(element, one) && cancelHeardBy(one)) queue(element, one, TransitionPhase.CANCEL, elapsed);
            one.cancelled = true;
            if (one.handle != null) one.handle.orphaned();
        }
        gone.transitions.clear();
        for (int i = 0; i < gone.running.size(); i++) {
            Running one = gone.running.get(i);
            // As on the web, one Java made stays with its element and goes on when it's back
            if (one.scripted && one.parent == null && !one.cancelled && !one.replaced) {
                if (kept == null) kept = new ArrayList<>();
                kept.add(one);
                continue;
            }
            cancelHeard(element, one);
            one.cancelled = true;
            if (one.handle != null) one.handle.orphaned();
        }
        ticking = was;
        gone.running.clear();
        gone.parked.clear();
        if (kept != null) element.getStyle().keptAnimations = kept;
        for (StyleProperty<?> property : gone.shown.keySet()) end(element, property);
        gone.shown.clear();
    }

    /**
     * Styles what is marked and makes the animations it names, without ticking: what a browser does when a script asks
     * about them. No-op inside a style pass or a tick.
     *
     * @param element any element of the document
     */
    public void sync(Styleable element) {
        var styles = element.styleEngine();
        if (styles == null || ticking || reading) return;
        styles.flush();
        noticeHidden();
        readChanged(time.getAsLong());
    }

    private boolean reading;

    /** Stops every transition on {@code element}: what it was moving shows its own value at once. */
    public void cancelTransitions(Styleable element) {
        Animated animated = active.get(element);
        if (animated != null) cancelTransitions(element, animated);
    }

    private void cancelTransitions(Styleable element, Animated animated) {
        List<Running> transitions = animated.transitions;
        while (!transitions.isEmpty()) {
            Running one = transitions.remove(transitions.size() - 1);
            // Hidden before anyone heard it run: as on the web, where both are one style change, nothing is said
            if (unsaid(element, one)) {
                one.cancelled = true;
                if (one.handle != null) one.handle.orphaned();
            } else {
                transitionCancelled(element, one);
            }
            endSlot(element, animated, one.transitioned);
        }
    }

    /** Takes back {@code one}'s queued {@code transitionrun}: false where it has already been heard. */
    private boolean unsaid(Styleable element, Running one) {
        return transitionEvents.removeIf(event -> event.element() == element && event.phase() == TransitionPhase.RUN
                && event.property().equals(one.transitioned.name));
    }

    /** {@code display: none} cancels transitions too, unless {@code display} is one of them. */
    private void cancelHiddenTransitions() {
        for (var entry : active.entrySet()) {
            Animated animated = entry.getValue();
            List<Running> transitions = animated.transitions;
            if (transitions.isEmpty() || transitionOf(animated, LayoutProperties.DISPLAY) != null) continue;
            Styleable element = entry.getKey();
            if (!undisplayed(element) && !undisplayedParent(element)) continue;
            cancelTransitions(element, animated);
        }
    }

    private void noticeHidden() {
        for (var entry : active.entrySet()) {
            Animated animated = entry.getValue();
            if (animated.hidden != hidden(entry.getKey(), animated)) changed.add(entry.getKey());
        }
    }

    private void readChanged(long now) {
        if (changed.isEmpty()) return;
        List<Styleable> pending = new ArrayList<>(changed);
        changed.clear();
        reading = true;
        try {
            for (Styleable element : pending) read(element, now);
        } finally {
            reading = false;
        }
    }

    /**
     * Holds back what has just started when frames are slow, while {@code live} answers true. The frame that builds a
     * menu can take far longer than its fade, which would otherwise be shown nearly over, or in two jumps.
     *
     * <ul>
     *   <li>A fade in from nothing waits at its start, painted and barely there, until a frame that painted it was
     *       quick, or for half a second: Chrome's paint holding, for what plays on the document. A compositor's own
     *       animations wait there instead.</li>
     *   <li>Anything else moves at most a thirtieth of a second a frame in its first tenth of a second.</li>
     * </ul>
     *
     * <pre>{@code
     * engine.holdSlowStarts(timeline::followsHost);   // not where a test or a tool sets the time itself
     * }</pre>
     */
    public AnimationEngine holdSlowStarts(BooleanSupplier live) {
        holds = live;
        return this;
    }

    private void holdSlowStarts(long now) {
        long last = ticked;
        ticked = now;
        if (last == Long.MIN_VALUE || !holds.getAsBoolean()) return;
        for (Map.Entry<Styleable, Animated> entry : active.entrySet()) {
            hold(entry.getKey(), entry.getValue().transitions, last, now);
            hold(entry.getKey(), entry.getValue().running, last, now);
        }
        hold(null, groups, last, now);
    }

    private void hold(@Nullable Styleable element, List<Running> list, long last, long now) {
        long frame = now - last, over = frame - SLOW_STEP;
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            if (one.playPending || one.pausedAt >= 0 || one.promoted != null
                    || one.spec.timeline().kind() != AnimationTimeline.Kind.AUTO) continue;
            if (element != null && awaitsReveal(element, one, last, now)) {
                // Its first tick always waits: the frame before this one may not have painted it yet
                if (one.revealHeld == 0 || frame > SLOW_STEP && one.revealHeld < REVEAL_LIMIT) {
                    one.revealHeld += frame;
                    one.start = now - REVEAL_SEEN;
                } else {
                    one.revealHeld = REVEALED;
                    one.start = now - REVEAL_SEEN - Math.min(frame, SLOW_STEP);
                }
            } else if (over > 0 && last - one.start < STARTING) {
                one.start += over;
            }
        }
    }

    /** Whether {@code one} is a fade in from nothing, just started or still waiting, that no compositor will play. */
    private boolean awaitsReveal(Styleable element, Running one, long last, long now) {
        if (one.revealHeld == REVEALED || one.revealHeld == 0 && last - one.start >= STARTING) return false;
        if (!twoValued(one) || one.transitioned != StylePropertyRegistry.OPACITY || one.spec.delay() > 0) return false;
        if (!(one.from instanceof Float from) || from != 0f) return false;
        return !(promotable(element, one, now) && element.canPlayOnCompositor());
    }

    public void tick() {
        generation++;
        long now = time.getAsLong();
        holdSlowStarts(now);
        noticeHidden();
        readChanged(now);
        cancelHiddenTransitions();
        withdrawn.clear();
        for (int i = 0; i < promoted.size(); i++) if (promoted.get(i).pending()) withdrawn.add(promoted.get(i));
        promoted.clear();
        slidingNow.clear();
        startedNow.clear();
        groupStart = null;
        if (!groups.isEmpty()) tickGroups(now);
        if (active.isEmpty()) {
            announcePromotion();
            announceSliding();
            settlePromises();
            if (!holdingEvents) deliverEvents();
            return;
        }
        var entries = active.entrySet().iterator();
        ticking = true;
        try {
            while (entries.hasNext()) {
                var entry = entries.next();
                Animated animated = entry.getValue();
                if (animated.missing != null && now - animated.waitingSince > LATE) {
                    if (animated.waiting) for (String name : animated.missing) unknownKeyframes(entry.getKey(), name);
                    animated.missing = null;
                }
                settle(animated.transitions, now);
                settle(animated.running, now);
                awaitCompositor(animated.transitions, now);
                awaitCompositor(animated.running, now);
                apply(entry.getKey(), animated, now);
                promote(entry.getKey(), animated, now);
                if (animated.transitions.isEmpty() && animated.running.isEmpty() && animated.parked.isEmpty()
                        && animated.shown.isEmpty() && !animated.waiting && !animated.hidden) {
                    entries.remove();
                }
            }
        } finally {
            ticking = false;
        }
        // Taken back before its frame was presented: nothing will start it, so it starts here for whatever waits on it
        for (int i = 0; i < withdrawn.size(); i++) if (!promoted.contains(withdrawn.get(i))) withdrawn.get(i).startAt(now);
        announcePromotion();
        announceSliding();
        // Chromium's synchronized start: what started beside a promoted animation waits for the compositor's start too
        if (groupStart != null) {
            for (int i = 0; i < startedNow.size(); i++) {
                if (startedNow.get(i).promoted == null) startedNow.get(i).waitsFor = groupStart;
            }
        }
        // Ready once nothing is pending: after promotion, which can leave one waiting on the compositor's start
        for (int i = 0; i < settled.size(); i++) {
            Running one = settled.get(i);
            if (one.handle != null) one.handle.readyIfSettled();
        }
        settled.clear();
        settlePromises();
        if (!holdingEvents) deliverEvents();
    }

    private boolean holdingEvents;

    /** While held, a tick keeps what it would say for the next: the boxes counters make have yet to start theirs. */
    public void holdEvents(boolean hold) {
        holdingEvents = hold;
        if (!hold) deliverEvents();
    }

    private void deliverEvents() {
        if (cssEvents.size() > 1) sortEvents();
        for (int i = 0; i < cssEvents.size(); i++) cssEvents.get(i).heard.run();
        cssEvents.clear();
        for (int i = 0; i < transitionEvents.size(); i++) {
            TransitionEvent event = transitionEvents.get(i);
            event.element().transitionEvent(event.property(), event.phase(), event.elapsed());
        }
        transitionEvents.clear();
    }

    /** {@code animationstart} and its kin, held while the tick samples, and a removed element's until the next. */
    private final List<CssEvent> cssEvents = new ArrayList<>();

    /** One held event: {@code at} is when it happened, in nanoseconds against this frame, so 0 is now. */
    private record CssEvent(double at, Running one, Styleable element, Runnable heard) {
    }

    /** As the web orders a frame's events: by when each happened, then by where its element is in the tree. */
    private void sortEvents() {
        Map<Object, Integer> order = new IdentityHashMap<>();
        for (CssEvent each : cssEvents) {
            if (order.containsKey(each.element)) continue;
            Styleable root = each.element;
            while (true) {
                Styleable above = root.generatedFor() != null ? root.generatedFor() : root.getParent();
                if (above == null) break;
                root = above;
            }
            root.treeOrder(order);
        }
        cssEvents.sort(java.util.Comparator.<CssEvent>comparingDouble(each -> each.at)
                .thenComparingInt(each -> order.getOrDefault(each.element, 0)));
    }

    private void emit(Styleable target, Running one, AnimationPhase phase, double activeNanos) {
        // A CSS animation is heard where its style is, whatever its effect has been pointed at
        Styleable element = one.owner != null ? one.owner : target;
        String name = one.spec.name();
        // Java's animations have no name, and no CSS events
        if (name.isEmpty()) return;
        double elapsed = activeNanos / 1e6;
        if (ticking) {
            // To the millisecond: two clocks that agree must not be told apart by their last digits
            long local = cur(one, time.getAsLong());
            double at = local == UNRESOLVED ? 0 : Math.round((one.spec.delay() + activeNanos - local) / 1e6) * 1e6;
            // One animation's own stay in the order it went through them
            for (CssEvent each : cssEvents) if (each.one == one) at = Math.max(at, each.at);
            cssEvents.add(new CssEvent(at, one, element, () -> element.animationEvent(name, phase, elapsed)));
        }
        else element.animationEvent(name, phase, elapsed);
    }

    /**
     * Finished and removed last, as the web settles its promises after the update: a callback may animate or remove
     * elements, which the tick walks.
     */
    private void settlePromises() {
        // By when each finishes, then by composite order; removals after all of them
        for (int i = 1; i < polling.size(); i++) {
            Animation next = polling.get(i);
            int at = i;
            while (at > 0 && next.finishesBefore(polling.get(at - 1))) {
                polling.set(at, polling.get(at - 1));
                at--;
            }
            polling.set(at, next);
        }
        for (int i = 0; i < polling.size(); i++) polling.get(i).poll();
        for (int i = 0; i < polling.size(); i++) polling.get(i).pollRemoved();
        polling.clear();
    }

    /** Each root's pending tasks, its leaves' clocks, and a root that is over taken off with its leaves. */
    private void tickGroups(long now) {
        settle(groups, now);
        for (int i = groups.size() - 1; i >= 0; i--) {
            Running root = groups.get(i);
            mirror(root);
            boolean over = root.rate > 0 ? cur(root, root.pausedAt >= 0 ? root.pausedAt : now) >= endNanos(root)
                    : root.rate < 0 && cur(root, root.pausedAt >= 0 ? root.pausedAt : now) <= 0;
            if (over && !root.spec.forwards() && root.pausedAt < 0 && !root.playPending) {
                root.ended = true;
                groups.remove(i);
                for (int j = 0; j < root.leaves.size(); j++) {
                    Running leaf = root.leaves.get(j);
                    Animated animated = active.get(leaf.home);
                    if (animated != null && animated.running.remove(leaf)) animated.stale = true;
                }
                if (root.handle != null) polling.add(root.handle);
            }
        }
    }

    /** What settled its pending tasks this tick: their ready promises, once promotion has run. */
    private final List<Running> settled = new ArrayList<>();

    /**
     * The web's pending tasks, run at the frame's time as Chromium runs them at its commit: a play starts from the time
     * it holds, a pause holds where it is, a pending rate is taken keeping the time.
     */
    private void settle(List<Running> list, long now) {
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            if (!one.playPending && !one.pausePending && Double.isNaN(one.pendingRate)) continue;
            // With no timeline there is no frame for it to be taken at
            if (one.spec.timeline().kind() == AnimationTimeline.Kind.NONE) continue;
            if (one.playPending && one.aborting) {
                applyPendingRate(one);
                one.playPending = one.aborting = false;
            } else if (one.playPending) {
                // The time it holds: where it was held, else a fresh play's start
                long at = one.pausedAt >= 0 ? cur(one, one.pausedAt) : 0;
                if (!Double.isNaN(one.pendingRate)) {
                    one.rate = one.pendingRate;
                    one.pendingRate = Double.NaN;
                }
                anchor(one, now, at);
                one.pausedAt = -1;
                one.playPending = false;
            } else if (one.pausePending) {
                applyPendingRate(one);
                if (one.pausedAt < 0) {
                    // Held at the time it shows, which past its end is the end
                    long at = timeNanos(one);
                    one.pausedAt = now;
                    anchor(one, now, at);
                }
                one.pausePending = false;
            } else {
                applyPendingRate(one);
            }
            settled.add(one);
        }
    }

    /** Cancels each transition whose property {@code transition} no longer names, finished or running. */
    private void untransition(Styleable element, Animated animated) {
        // Nothing declared is `all 0s`, which still names everything running
        List<TransitionSpec> declared = element.getStyle().getComputed(StylePropertyRegistry.TRANSITION);
        List<String> names = element.getStyle().getComputed(StylePropertyRegistry.TRANSITION_PROPERTY);
        if ((declared == null || declared == StylePropertyRegistry.TRANSITION.initialValue)
                && (names == null || names.isEmpty())) return;
        for (int i = animated.transitions.size() - 1; i >= 0; i--) {
            Running one = animated.transitions.get(i);
            if (one.scripted || one.userPlayState || transitionSpec(element, one.transitioned) != null
                    || transitionsDiscretely(element, one.transitioned)) continue;
            animated.transitions.remove(i);
            one.untied = true;
            one.cancelled = true;
            transitionCancelled(element, one);
            endSlot(element, animated, one.transitioned);
        }
    }

    /** Keeps the animations still named, in their places, and starts the new ones. */
    private void read(Styleable element, long now) {
        List<AnimationSpec> specs = AnimationSpec.of(element.getStyle());
        Animated had = active.get(element);
        if (had == null && specs.isEmpty()) return;
        Animated animated = had == null ? new Animated() : had;
        boolean wasHidden = animated.hidden;
        animated.hidden = !specs.isEmpty() && hidden(element, animated);
        // One that moves `display` starts on an element going out of sight, which it keeps there: a leaving
        if (animated.hidden && !wasHidden && !undisplayedParent(element) && !goneAsPseudo(element)
                && movesDisplay(element, specs)) {
            animated.hidden = false;
        }
        // As Blink: `display: none` cancels them, and shown again they are new ones
        if (animated.hidden) specs = Collections.emptyList();
        List<Running> before = new ArrayList<>();
        List<Running> scripted = new ArrayList<>();
        // One the style let go of and a script played again is its own now, as Java's are
        for (Running each : animated.running) (each.scripted || each.untied ? scripted : before).add(each);
        for (Running each : animated.parked) {
            int at = before.size();
            while (at > 0 && before.get(at - 1).listed > each.listed) at--;
            before.add(at, each);
        }
        animated.parked.clear();
        animated.running.clear();
        // Read again while it waits, it waits from when it first did
        if (!animated.waiting) animated.waitingSince = now;
        animated.waiting = false;
        animated.missing = null;
        // Matched from the end of the list, as the web does: a name added at the front is a new animation
        Running[] matched = new Running[specs.size()];
        for (int at = specs.size() - 1; at >= 0; at--) {
            String name = specs.get(at).name();
            if (keyframes.apply(name) == null) continue;
            for (int i = before.size() - 1; i >= 0; i--) {
                if (before.get(i).spec.name().equals(name)) {
                    matched[at] = before.remove(i);
                    break;
                }
            }
        }
        for (int at = 0; at < specs.size(); at++) {
            AnimationSpec spec = specs.get(at);
            Keyframes frames = keyframes.apply(spec.name());
            if (frames == null) {
                if (animated.missing == null) animated.missing = new ArrayList<>(1);
                animated.waiting = true;
                animated.missing.add(spec.name());
                continue;
            }
            Running one = matched[at];
            boolean made = one == null;
            if (made) {
                one = new Running();
                one.owner = element;
                one.start = now;
                if (spec.paused()) one.pausedAt = now;
                else if (spec.trigger() == null) one.playPending = true;
            } else if (!one.userPlayState && !one.cancelled) {
                // The style plays and pauses it as a script's call does, taken at the frame
                boolean held = one.pausePending || one.pausedAt >= 0 && !one.playPending;
                if (spec.paused() != held) {
                    one.spec = spec;
                    if (spec.paused()) pause(element, one);
                    else resume(element, one, false);
                    one.userPlayState = false;
                    if (one.handle != null) one.handle.renewReady();
                }
            }
            one.spec = one.heldTiming == 0 ? spec : spec.keeping(one.spec, one.heldTiming);
            if (one.effect != null) {
                one.effect.follow(timingOf(one.spec));
                if ((one.heldTiming & AnimationSpec.TIMING) != AnimationSpec.TIMING) one.effect.followComposite(Composite.of(one.spec.composition()));
            }
            if (!one.framesFrozen) {
                if (one.frames != frames) one.named = named(frames);
                one.frames = frames;
                if (one.effect != null) one.effect.follow(frames, one.spec.easing());
            }
            one.listed = at;
            if (one.cancelled) animated.parked.add(one);
            else animated.running.add(one);
        }
        // What is no longer asked for was cancelled, unless it had finished: `animationcancel`
        for (Running gone : before) {
            gone.untied = true;
            if (gone.cancelled) continue;
            cancelHeard(element, gone);
            gone.cancelled = true;
            if (gone.handle != null) gone.handle.cancelledByEngine();
        }
        animated.running.addAll(scripted);
        untransition(element, animated);
        animated.stale = true;
        active.put(element, animated);
    }

    /** Whether {@code element}, or anything it is in, is {@code display: none}: not where its own animation moves {@code display}. */
    private static boolean hidden(Styleable element, Animated animated) {
        return undisplayed(element) && !movesDisplay(element, animated) || undisplayedParent(element) || goneAsPseudo(element);
    }

    /** A pseudo-element its own rules give no box: the web makes none, whatever its animations say of {@code display}. */
    private static boolean goneAsPseudo(Styleable element) {
        return element.generatedFor() != null
                && element.getStyle().getSettled(LayoutProperties.DISPLAY) == TaffyDisplay.NONE;
    }

    private static boolean undisplayedParent(Styleable element) {
        for (Styleable each = above(element); each != null; each = above(each)) {
            if (undisplayed(each)) return true;
        }
        return false;
    }

    /** Its parent, or the element a pseudo-element was made for. */
    private static Styleable above(Styleable element) {
        return element.generatedFor() != null ? element.generatedFor() : element.getParent();
    }

    private static boolean undisplayed(Styleable element) {
        return element.getStyle().getComputed(LayoutProperties.DISPLAY) == TaffyDisplay.NONE;
    }

    private boolean movesDisplay(Styleable element, List<AnimationSpec> specs) {
        for (int i = 0; i < specs.size(); i++) {
            Keyframes frames = keyframes.apply(specs.get(i).name());
            if (frames != null && movesDisplay(element, named(frames))) return true;
        }
        return false;
    }

    /** {@code display} itself, or a variable its {@code display} is made from. */
    private static boolean movesDisplay(Styleable element, StyleProperty<?>[] named) {
        for (StyleProperty<?> each : named) {
            if (each == LayoutProperties.DISPLAY) return true;
            if (each instanceof VariableProperty && element.getStyle().declaredFromVariables(LayoutProperties.DISPLAY)) {
                return true;
            }
        }
        return false;
    }

    private static boolean movesDisplay(Styleable element, Animated animated) {
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            if (!one.ended && movesDisplay(element, one.named)) return true;
        }
        return false;
    }

    static StyleProperty<?>[] named(Keyframes frames) {
        Set<StyleProperty<?>> named = new LinkedHashSet<>();
        for (Keyframes.Frame frame : frames.frames()) {
            for (StyleRule.Declaration declaration : frame.declarations()) named.add(declaration.property());
        }
        return named.toArray(new StyleProperty<?>[0]);
    }

    private void apply(Styleable element, Animated animated, long now) {
        // Nothing moved since the last frame: nothing is worked out again
        boolean still = !animated.stale;
        animated.gone = false;
        for (int i = 0; i < animated.transitions.size(); i++) {
            Running one = animated.transitions.get(i);
            double position = position(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
            still &= position == one.position;
            one.position = position;
        }
        for (int i = 0; i < animated.running.size(); i++) {
            Running one = animated.running.get(i);
            double position = position(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
            still &= position == one.position;
            one.position = position;
        }
        if (animated.gone) return;
        still &= !takeOffReplaced(animated);
        if (still && (animated.shown.isEmpty() || holds(element, animated))) {
            pollHandles(animated);
            return;
        }
        animated.stale = false;
        // Sampled again where the sample itself ends one that a later animation then replaces
        for (boolean again = true, resampled = false; again; resampled = true) {
        sampled.clear();
        sampledValues.clear();
        for (int i = 0; i < animated.transitions.size(); i++) {
            Running one = animated.transitions.get(i);
            sampleTransition(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
        }
        // One whose keyframes read a variable goes after those that may move it, so it has this frame's
        boolean parted = partsByVariables(animated.running);
        for (int pass = 0; pass < (parted ? 2 : 1); pass++) {
            for (int i = 0; i < animated.running.size(); i++) {
                Running one = animated.running.get(i);
                if (parted && readsVariables(one) != (pass == 1)) continue;
                sample(element, one, one.pausedAt >= 0 ? one.pausedAt : now);
            }
        }
        // Again for what this sample finished: its removal is the same frame's
        again = takeOffReplaced(animated) && !resampled;
        }
        pollHandles(animated);
        if (animated.gone) return;
        // A transition run forward to its end is over: the cascade shows where it ended
        for (int i = animated.transitions.size() - 1; i >= 0; i--) {
            Running one = animated.transitions.get(i);
            if (one.ended && one.rate > 0) {
                animated.transitions.remove(i);
            }
        }
        // What no animation shows any more goes back to the cascade
        if (!animated.shown.isEmpty()) {
            var shown = animated.shown.entrySet().iterator();
            while (shown.hasNext()) {
                var had = shown.next();
                if (sampled.contains(had.getKey())) continue;
                shown.remove();
                end(element, had.getKey());
                if (had.getKey() instanceof VariableProperty) continue;
                notify(element, had.getKey(), had.getValue(), element.getStyle().getComputed(had.getKey()));
            }
        }
        for (int i = 0; i < sampled.size(); i++) {
            StyleProperty<?> property = sampled.get(i);
            Object value = inRange(property, sampledValues.get(i));
            // another writer of the slot, a transition, may have taken it since: write again then
            if (Objects.equals(animated.shown.get(property), value)
                    && Objects.equals(showing(element, property), settled(property, value))) continue;
            if (property instanceof VariableProperty) {
                animated.shown.put(property, value);
                startSlot(element, property, value);
                continue;
            }
            Object was = element.getStyle().getComputed(property);
            animated.shown.put(property, value);
            write(element, property, was, value);
        }
    }

    private BiFunction<Styleable, String, String> animationPlace = (element, name) -> null;

    /** Set by the style engine: where the rule that gives an element an animation of a name was written, or null. */
    public void animationPlace(BiFunction<Styleable, String, String> place) {
        this.animationPlace = place;
    }

    private static final Set<String> UNKNOWN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** Says once that no {@code @keyframes} is called {@code name}: CSS plays nothing and says nothing. */
    public void unknownKeyframes(Styleable element, String name) {
        if (UNKNOWN.size() < 256 && UNKNOWN.add(name)) {
            String place = animationPlace.apply(element, name);
            CrystalGuiCore.LOGGER.warn("{}{} plays '{}', and no @keyframes has that name", place == null ? "" : place + ": ",
                    element, name);
        }
    }

    /** How long a stylesheet that brings a missing {@code @keyframes} has before it is called missing. */
    private static final long LATE = 1_000_000_000L;
    private static final long STARTING = 100_000_000L, SLOW_STEP = 33_333_334L;
    /** How long a fade in waits for a quick frame at most, and how far into itself it waits: painted, not yet seen. */
    private static final long REVEAL_LIMIT = 500_000_000L, REVEAL_SEEN = 1_000_000L, REVEALED = -1L;

    /** The handles to poll once this tick's loop is done, so what their promises run cannot change what it walks. */
    private final List<Animation> polling = new ArrayList<>();

    /** Script animations composite in the order they were made, wherever a change of target or effect puts one. */
    private void add(Animated animated, Running one) {
        if (one.order == 0) one.order = ++made;
        int at = animated.running.size();
        while (one.scripted && at > 0 && animated.running.get(at - 1).scripted && animated.running.get(at - 1).order > one.order) at--;
        while (!one.scripted && !one.untied && at > 0) {
            Running last = animated.running.get(at - 1);
            if (!last.scripted && !last.untied && last.listed <= one.listed) break;
            at--;
        }
        animated.running.add(at, one);
    }

    /** Takes off what is over and shows nothing, or that a later animation replaces; true where anything changed. */
    private boolean takeOffReplaced(Animated animated) {
        boolean changed = false;
        for (int i = animated.running.size() - 1; i >= 0; i--) {
            Running one = animated.running.get(i);
            if (one.persisted) continue;
            boolean over = one.scripted && one.ended && !one.spec.forwards() && one.parent == null;
            boolean was = one.replaced;
            one.superseded = replacedBy(animated, i);
            one.replaced = over || one.superseded;
            if (one.replaced && one.scripted) {
                animated.running.remove(i);
                // Heard of once more, after those still running: its removal comes after their finishing
                if (one.handle != null && !was) animated.dropped.add(0, one.handle);
            }
            changed |= was != one.replaced;
        }
        // A transition the CSS let go of and Java played again is replaced like any other
        for (int i = animated.transitions.size() - 1; i >= 0; i--) {
            Running one = animated.transitions.get(i);
            if (!one.untied || one.persisted || !one.ended || !one.spec.forwards()
                    || !heldAbove(animated, 0, one.transitioned)) continue;
            animated.transitions.remove(i);
            one.superseded = one.replaced = true;
            if (one.handle != null) animated.dropped.add(0, one.handle);
            changed = true;
        }
        return changed;
    }

    private void pollHandles(Animated animated) {
        int from = polling.size();
        collectHandles(animated);
        if (ticking) return;
        for (int i = from; i < polling.size(); i++) polling.get(i).poll();
        for (int i = from; i < polling.size(); i++) polling.get(i).pollRemoved();
        while (polling.size() > from) polling.remove(polling.size() - 1);
    }

    private void collectHandles(Animated animated) {
        for (int i = 0; i < animated.transitions.size(); i++) {
            Animation handle = animated.transitions.get(i).handle;
            if (handle != null) polling.add(handle);
        }
        for (int i = 0; i < animated.running.size(); i++) {
            Animation handle = animated.running.get(i).handle;
            if (handle != null) polling.add(handle);
        }
        for (int i = 0; i < animated.parked.size(); i++) {
            Animation handle = animated.parked.get(i).handle;
            if (handle != null) polling.add(handle);
        }
        polling.addAll(animated.dropped);
        animated.dropped.clear();
    }

    /**
     * Whether a later animation holds every property of the one at {@code index}, which is over and holds its end: the
     * web's removal of a replaced animation.
     */
    private static boolean replacedBy(Animated animated, int index) {
        Running one = animated.running.get(index);
        // One the CSS still asks for is never replaced
        if (!(one.scripted || one.untied) || !one.ended || !one.spec.forwards() || one.named.length == 0) return false;
        for (StyleProperty<?> property : one.named) {
            if (!heldAbove(animated, index + 1, property)) return false;
        }
        return true;
    }

    /** Whether one of the animations from {@code first} on is finished and holds {@code property} in its place. */
    private static boolean heldAbove(Animated animated, int first, StyleProperty<?> property) {
        for (int i = first; i < animated.running.size(); i++) {
            Running other = animated.running.get(i);
            if (other.spec.composition() == Composition.Mode.REPLACE && other.ended && other.spec.forwards()
                    && Arrays.asList(other.named).contains(property)) return true;
        }
        return false;
    }

    /** Nanoseconds into {@code one} at {@code ref}, its rate applied. */
    static long cur(Running one, long ref) {
        if (one.parent == null) return one.rate == 0 ? one.stood : (long) ((ref - one.start) * one.rate);
        long inherited = transformed(one.parent, ref);
        return inherited == UNRESOLVED ? UNRESOLVED : inherited - one.childStart;
    }

    /**
     * A group's transformed time: where it is in its iteration, eased by it unclamped, times its iteration duration
     * (Level 2, §2.8.2). Unresolved where the group shows nothing, which clips its children (§2.9.1).
     */
    private static long transformed(Running group, long ref) {
        long local = cur(group, group.parent == null && group.pausedAt >= 0 ? group.pausedAt : ref);
        if (local == UNRESOLVED) return UNRESOLVED;
        double progress = keyframeAt(group.spec, local - group.spec.delay());
        if (Double.isNaN(progress)) return UNRESOLVED;
        double eased = effectEased(group.spec, progress, stepsBefore(group.spec, local - group.spec.delay()));
        return (long) (eased * group.spec.duration());
    }

    /** A group's root: its own clock, with leaves on their elements. */
    private static boolean root(Running one) {
        return one.group != null && one.parent == null;
    }

    /** What {@code one} shows at {@code now}, as one number: its timeline's progress, or its own time. */
    private static double position(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        if (spec.trigger() != null) {
            long held = triggered(element, one, now);
            return one.triggered ? held : -1;
        }
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            double progress = element.timelineProgress(spec.timeline(), spec.range());
            return Double.isNaN(progress) ? -Double.MAX_VALUE : progress;
        }
        long elapsed = cur(one, now) - spec.delay();
        if (elapsed < 0) return -1;
        // Past its end it stays there
        return Math.min(elapsed, EffectTiming.active(spec.duration(), spec.iterations()) + spec.delayEnd());
    }

    /** Whether everything shown is still on the element: a transition may have taken a slot. */
    private static boolean holds(Styleable element, Animated animated) {
        for (Map.Entry<StyleProperty<?>, Object> shown : animated.shown.entrySet()) {
            if (!Objects.equals(showing(element, shown.getKey()), settled(shown.getKey(), shown.getValue()))) return false;
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static <T> void write(Styleable element, StyleProperty<T> property, Object was, Object value) {
        element.getStyle().tickAnimationSlot(property, (T) value, 0);
        element.computedChanged(property, (T) was, (T) value);
    }

    @SuppressWarnings("unchecked")
    private static <T> void notify(Styleable element, StyleProperty<T> property, Object was, Object now) {
        element.computedChanged(property, (T) was, (T) now);
    }

    /** {@code one} at {@code now}, into {@link #sampled}, and the events it reached since the last. */
    private void sample(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO) {
            scrolled(element, one);
            return;
        }
        if (one.parent != null && cur(one, now) == UNRESOLVED) return;
        long elapsed = spec.trigger() == null ? cur(one, now) - spec.delay() : one.held - spec.delay();
        // Not yet triggered: nothing, but for a backwards fill
        if (spec.trigger() != null && !one.triggered) elapsed = -1;
        double iterations = spec.iterations();
        double rate = one.rate;
        if (elapsed < 0 || elapsed == 0 && rate < 0) {
            reached(element, one, BEFORE, 0);
        }
        if (elapsed < 0) {
            one.shownIteration = 0;
            double at = keyframeAt(spec, elapsed);
            if (!Double.isNaN(at)) values(element, one, at, stepsBefore(spec, elapsed));
            return;
        }
        double position = spec.duration() <= 0 ? iterations : elapsed / (double) spec.duration();
        double begun = position + spec.iterationStart();
        double active = EffectTiming.active(spec.duration(), iterations);
        // Played backwards, its very end is still inside it
        if (position >= iterations && !(rate < 0 && elapsed == active && active > 0)) {
            // The end event, and the animation being over, wait out `animation-delay-end`
            boolean over = one.at == AFTER || elapsed >= active + spec.delayEnd();
            double total = Math.min(position, iterations) + spec.iterationStart();
            one.shownIteration = Double.isInfinite(total) ? one.iteration : (long) Math.max(0, Math.ceil(total) - 1);
            reached(element, one, over ? AFTER : ACTIVE, one.shownIteration);
            double at = keyframeAt(spec, elapsed);
            if (!Double.isNaN(at)) values(element, one, at, stepsBefore(spec, elapsed));
            return;
        }
        long iteration = (long) begun;
        if (position >= iterations) iteration = Math.max(0, iteration - 1);
        one.shownIteration = iteration;
        if (elapsed > 0 || rate >= 0) reached(element, one, ACTIVE, iteration);
        values(element, one, keyframeAt(spec, elapsed), false);
    }

    /**
     * The events of getting from where the last sample was to {@code to}, as CSS Animations' table has them: each
     * phase it went through, either way, with the active time it happens at.
     */
    private void reached(Styleable element, Running one, byte to, long iteration) {
        AnimationSpec spec = one.spec;
        byte from = one.at;
        long was = one.iteration;
        one.at = to;
        one.ended = to == AFTER;
        if (to != BEFORE) one.iteration = iteration;
        double active = EffectTiming.active(spec.duration(), spec.iterations());
        double first = Math.max(Math.min(-(double) spec.delay(), active), 0);
        double last = Math.max(Math.min(Math.max(spec.delay() + active + spec.delayEnd(), 0) - spec.delay(), active), 0);
        if (from == to) {
            if (to == ACTIVE && was >= 0 && iteration != was) {
                // The boundary crossed: the start of this iteration going forwards, its end going back
                double crossed = ((iteration > was ? iteration : iteration + 1) - spec.iterationStart()) * spec.duration();
                emit(element, one, AnimationPhase.ITERATION, crossed);
            }
            return;
        }
        if (to == ACTIVE) {
            emit(element, one, AnimationPhase.START, from == AFTER ? last : first);
        } else if (to == AFTER) {
            if (from != ACTIVE) emit(element, one, AnimationPhase.START, first);
            emit(element, one, AnimationPhase.END, last);
        } else if (from == ACTIVE) {
            emit(element, one, AnimationPhase.END, first);
        } else if (from == AFTER) {
            emit(element, one, AnimationPhase.START, last);
            emit(element, one, AnimationPhase.END, first);
        }
    }

    /** {@code animationcancel}, where it was waiting to start or running, at the active time it had got to. */
    private void cancelHeard(Styleable element, Running one) {
        byte from = one.at;
        one.at = IDLE;
        if (one.scripted || from != BEFORE && from != ACTIVE) return;
        double active = EffectTiming.active(one.spec.duration(), one.spec.iterations());
        long local = timeNanos(one);
        double reached = local == UNRESOLVED ? 0 : Math.max(Math.min(local - (double) one.spec.delay(), active), 0);
        emit(element, one, AnimationPhase.CANCEL, reached);
    }

    /**
     * Where an animation on the document's clock stands in its keyframes, {@code elapsed} nanoseconds past its delay:
     * its iteration and direction applied, not yet its effect easing; NaN where it has no effect (before its delay
     * without a backwards fill, past its end without a forwards one). Pure, so the compositor samples by it too.
     */
    static double keyframeAt(AnimationSpec spec, long elapsed) {
        return keyframeAt(spec, elapsed, spec.forwards());
    }

    private static double keyframeAt(AnimationSpec spec, long elapsed, boolean forwards) {
        double iterations = spec.iterations();
        if (elapsed < 0) return spec.backwards() ? directed(spec, 0, 0) : Double.NaN;
        double position = spec.duration() <= 0 ? iterations : elapsed / (double) spec.duration();
        // A negative end delay ends the effect short of its last play, and it fills from there
        boolean cut = spec.delayEnd() < 0 && spec.duration() > 0
                && elapsed >= EffectTiming.active(spec.duration(), iterations) + spec.delayEnd();
        if (position >= iterations || cut) {
            if (!forwards) return Double.NaN;
            // The end of the last iteration, part of one for a fractional count
            double total = Math.min(position, iterations) + spec.iterationStart();
            if (Double.isInfinite(total)) {
                // No time, repeated for ever: the end of an iteration, and an alternating one runs forwards there
                double part = spec.iterationStart() % 1;
                return directed(spec, spec.alternate() && spec.reverse() ? 1 : 0, part == 0 ? 1 : part);
            }
            long last = (long) Math.max(0, Math.ceil(total) - 1);
            return directed(spec, last, total == 0 ? 0 : total - last);
        }
        double begun = position + spec.iterationStart();
        long iteration = (long) begun;
        return directed(spec, iteration, begun - iteration);
    }

    /**
     * {@code at} through the animation's effect easing, as {@link #values} applies it.
     *
     * @param notBegun what {@link #stepsBefore} says: a {@code steps()} easing has not jumped yet
     */
    static double effectEased(AnimationSpec spec, double at, boolean notBegun) {
        CgEasing easing = spec.effectEasing();
        if (easing == null) return at;
        return AnimationEffect.eased(easing, Math.max(0, Math.min(1, at)), notBegun);
    }

    /**
     * Whether an animation {@code elapsed} nanoseconds past its delay stands where its effect has not started from: the
     * delay of one running forwards, or the end of one whose last play ran backwards.
     */
    static boolean stepsBefore(AnimationSpec spec, long elapsed) {
        if (elapsed < 0) return !spec.reverse();
        double iterations = spec.iterations();
        if (Double.isInfinite(iterations) || spec.duration() > 0 && elapsed / (double) spec.duration() < iterations) {
            return false;
        }
        double total = iterations + spec.iterationStart();
        long last = (long) Math.max(0, Math.ceil(total) - 1);
        return spec.reverse() ^ (spec.alternate() && (last & 1) == 1);
    }

    /** Moves a triggered animation to {@code now} and acts on its trigger: the nanoseconds it is in. */
    private static long triggered(Styleable element, Running one, long now) {
        AnimationSpec spec = one.spec;
        double active = EffectTiming.active(spec.duration(), spec.iterations());
        long total = Double.isInfinite(active) ? Long.MAX_VALUE : spec.delay() + (long) active + spec.delayEnd();
        if (one.direction != 0 && !spec.paused()) {
            one.held = Math.max(0, Math.min(total, one.held + (now - one.moved) * one.direction));
            if (one.direction > 0 && one.held >= total || one.direction < 0 && one.held <= 0) one.direction = 0;
        }
        one.moved = now;
        TimelineTrigger object = spec.trigger().object();
        int state = object != null ? object.state(one.active, element) : element.triggerState(spec.trigger().name(), one.active);
        if (state >= 0 && state == 1 != one.active) {
            one.active = state == 1;
            act(one, one.active ? spec.trigger().in() : spec.trigger().out(), total);
        }
        return one.held;
    }

    private static void act(Running one, AnimationTrigger.Action action, long total) {
        switch (action) {
            case NONE -> {
            }
            case PLAY, PLAY_FORWARDS -> one.direction = 1;
            case PLAY_ONCE -> one.direction = one.triggered ? one.direction : 1;
            case PLAY_BACKWARDS -> one.direction = -1;
            case PAUSE -> one.direction = 0;
            case RESET -> {
                one.held = 0;
                one.direction = 0;
                one.triggered = false;
                one.ended = false;
                one.iteration = -1;
                one.at = IDLE;
                return;
            }
            case REPLAY -> {
                one.held = 0;
                one.direction = 1;
                one.ended = false;
                one.iteration = -1;
                one.at = IDLE;
            }
        }
        if (action != AnimationTrigger.Action.NONE && action != AnimationTrigger.Action.PAUSE) one.triggered = true;
        // Finished one way and told to go the same way: from the start of that way
        if (action == AnimationTrigger.Action.PLAY && one.held >= total) one.held = 0;
    }

    /** {@code one} where its timeline is, its iterations spread over the range. */
    private void scrolled(Styleable element, Running one) {
        AnimationSpec spec = one.spec;
        if (spec.timeline().kind() == AnimationTimeline.Kind.NONE) {
            cancelHeard(element, one);
            return;
        }
        one.resolved = one.frames.ranged() ? placed(element, one) : null;
        double progress = one.position;
        if (progress == -Double.MAX_VALUE) return;
        if (progress >= 0) scrolledEvents(element, one, progress);
        scrolledValues(element, one);
    }

    private void scrolledEvents(Styleable element, Running one, double progress) {
        reached(element, one, progress > 1 ? AFTER : ACTIVE, 0);
    }

    private void scrolledValues(Styleable element, Running one) {
        AnimationSpec spec = one.spec;
        double progress = one.position;
        if (progress == -Double.MAX_VALUE) return;
        double iterations = Double.isInfinite(spec.iterations()) ? 1 : spec.iterations();
        if (progress < 0) {
            if (spec.backwards()) values(element, one, directed(spec, 0, 0), !spec.reverse());
            return;
        }
        if (progress > 1) {
            if (!spec.forwards()) return;
            progress = 1;
        }
        double position = progress * iterations;
        long iteration = (long) Math.max(0, Math.min(Math.ceil(iterations) - 1, Math.floor(position)));
        one.shownIteration = iteration;
        values(element, one, directed(spec, iteration, position - iteration), false);
    }

    /** {@code one}'s frames, those named by a timeline range put where that range falls in the animation's, in order. */
    private static Keyframes placed(Styleable element, Running one) {
        List<Keyframes.Frame> out = new ArrayList<>(one.frames.frames().size());
        for (Keyframes.Frame frame : one.frames.frames()) {
            float offset = frame.offset();
            if (frame.phase() != null) {
                double at = element.edgeProgress(one.spec.timeline(), one.spec.range(),
                        new AnimationRange.Edge(frame.phase(), new CssLength(frame.offset() * 100f, CssLength.Unit.PERCENT)));
                // Where there is no timeline yet, the frame sits where the animation starts
                offset = Double.isNaN(at) ? 0f : (float) Math.max(0, Math.min(1, at));
            }
            out.add(new Keyframes.Frame(offset, frame.declarations(), frame.easing(), frame.composition(), null));
        }
        out.sort(java.util.Comparator.comparingDouble(Keyframes.Frame::offset));
        return new Keyframes(one.frames.name(), out);
    }

    private static double directed(AnimationSpec spec, long iteration, double progress) {
        boolean backwards = spec.reverse() ^ (spec.alternate() && (iteration & 1) == 1);
        return backwards ? 1 - progress : progress;
    }

    private void values(Styleable element, Running one, double at, boolean notBegun) {
        at = effectEased(one.spec, at, notBegun);
        for (StyleProperty<?> named : one.named) {
            StyleProperty<?> property = typed(named);
            // A transition beats !important, an animation loses to it
            if (one.transitioned == null && element.getStyle().declaredImportant(property)) continue;
            int had = sampled.indexOf(property);
            Object under = had < 0 ? underlying(element, property) : sampledValues.get(had);
            boolean accumulates = one.shownIteration > 0 && one.effect != null
                    && one.effect.iterationComposite() == Composite.ACCUMULATE;
            boolean after = accumulates && addsAfter(element, one, property);
            Object value = between(element, one.resolved != null ? one.resolved : one.frames, one.spec, property, at, under,
                    one.transitioned != null, notBegun, accumulates && !after ? one : null);
            if (value == null) continue;
            if (after) value = accumulated(element, one, property, value);
            show(property, value, had);
        }
    }

    /**
     * Whether the iterations are added to the blend rather than to each end of it. The two are one sum except where a
     * channel stops at 255, which only the first gets right, or two ends do not add alike, which only the second does.
     */
    private boolean addsAfter(Styleable element, Running one, StyleProperty<?> property) {
        if (property instanceof ColorProperty || property instanceof VariableProperty) return true;
        Object end = null;
        List<Keyframes.Frame> frames = (one.resolved != null ? one.resolved : one.frames).frames();
        for (int i = frames.size() - 1; i >= 0 && end == null; i--) end = declared(element, frames.get(i), property);
        if (end instanceof StyleColor || end instanceof ShadowList) return true;
        if (!(end instanceof FilterList list)) return false;
        for (int i = 0; i < frames.size(); i++) {
            Object at = declared(element, frames.get(i), property);
            if (at != null && !(at instanceof FilterList other && other.accumulatesWith(list))) return false;
        }
        return true;
    }

    /** {@code value} on the end of each iteration before this one. */
    private Object accumulated(Styleable element, Running one, StyleProperty<?> property, Object value) {
        Object end = null;
        for (Keyframes.Frame frame : (one.resolved != null ? one.resolved : one.frames).frames()) {
            Object at = declared(element, frame, property);
            if (at != null) end = at;
        }
        if (end == null) return value;
        // No screen shows the difference past here, and an animation that repeats for ever has no other end
        for (long i = Math.min(one.shownIteration, 1000); i > 0; i--) value = Composition.combine(Composition.Mode.ACCUMULATE, property, end, value);
        return value;
    }

    /** {@code value} for {@code property} this pass, at {@code had} in {@link #sampled} or added: a later animation wins. */
    private void show(StyleProperty<?> property, Object value, int had) {
        if (had < 0) {
            sampled.add(property);
            sampledValues.add(value);
        } else {
            sampledValues.set(had, value);
        }
    }

    /**
     * {@code property} at {@code at} between the frames that set it. Each frame's value is composed with
     * {@code under} by that frame's {@code animation-composition} (the animation's own where it has none), and the
     * interval it starts eases by that frame's {@code animation-timing-function}.
     */
    @Nullable
    private <T> T between(Styleable element, Keyframes frames, AnimationSpec spec, StyleProperty<T> property,
                                 double at, @Nullable Object under, boolean transition, boolean notBegun,
                                 @Nullable Running accumulating) {
        float fromAt = 0, toAt = 1;
        // The outermost of several keyframes at 0 or 1, which alone show past that end
        T first = null, last = null;
        int atStart = 0, atEnd = 0;
        T from = null, to = null;
        // The two ends as written, where they are added to what is under
        T rawFrom = null, rawTo = null;
        Keyframes.Frame fromFrame = null, toFrame = null;
        boolean added = false;
        // An easing that overshoots carries the first or last interval on past its end, as Web Animations does
        double within = at < 0 ? 0 : at >= 1 ? Math.nextDown(1f) : at;
        for (Keyframes.Frame frame : frames.frames()) {
            T value = declared(element, frame, property);
            if (value == null) continue;
            boolean composes = (frame.composition() == null ? spec.composition()
                    : Composition.Mode.of(frame.composition())) != Composition.Mode.REPLACE;
            added |= composes;
            T written = composes ? value : null;
            value = composed(element, spec, frame, property, under, value);
            // Each end accumulates, and then they are blended
            if (accumulating != null) value = (T) accumulated(element, accumulating, property, value);
            if (frame.offset() == 0f && atStart++ == 0) first = value;
            if (frame.offset() == 1f) {
                atEnd++;
                last = value;
            }
            if (frame.offset() > within) {
                if (to != null) continue;
            }
            if (frame.offset() <= within) {
                from = value;
                rawFrom = written;
                fromAt = frame.offset();
                fromFrame = frame;
            }
            if (frame.offset() > within) {
                to = value;
                rawTo = written;
                toFrame = frame;
                toAt = frame.offset();
                if (at < 1) break;
            }
        }
        if (at < 0 && atStart > 1) return first;
        if (at >= 1 && atEnd > 1) return last;
        @SuppressWarnings("unchecked") T base = (T) under;
        if (from == null) from = base;
        if (to == null) to = base;
        if (from == null || to == null) return from != null ? from : to;
        if (toAt <= fromAt) return to;
        // A keyword added to what is under it stays a keyword
        if (!added) {
            from = (T) limit(element, property, from, to);
            to = (T) limit(element, property, to, from);
        }
        CgEasing easing = fromFrame != null && fromFrame.easing() != null ? fromFrame.easing() : spec.easing();
        // In double: an offset such as 0.2 is not the same as a float and as its difference from 1
        double x = (at - fromAt) / ((double) toAt - fromAt);
        // Past an end the curve carries on at the slope it had there, as CSS's does; an easing alone would hold
        float local = (float) (x < 0 ? x * easing.velocity(0) : x > 1 ? 1 + (x - 1) * easing.velocity(1)
                : AnimationEffect.eased(easing, x, notBegun));
        // An animation below its start shows the start, where a transition of `display` shows the other end
        if (at < 0 && property.isDiscrete()) return from;
        // An animation of `display` is at its first value until it has moved; a transition's box is up from the start
        if (!transition && local <= 0 && property == LayoutProperties.DISPLAY) return from;
        if (flipsOnTheWeb(property, from, to)) return local < 0.5f ? from : to;
        // `auto` and a length have nothing between them, as for a transition
        if (keywordAgainstNumber(from, to)) return local < 0.5f ? from : to;
        if (accumulating == null && rawFrom != null && rawTo != null && Composition.ofColours(property, rawFrom)) {
            return composed(element, spec, toFrame, property, under,
                    property.getInterpolator().interpolate(rawFrom, rawTo, local));
        }
        if (property instanceof ColorProperty && !added) {
            StyleColor exactFrom = exact(element, fromFrame, property), exactTo = exact(element, toFrame, property);
            if (exactFrom != null || exactTo != null) {
                StyleColor blended = StyleColor.lerp(exactFrom != null ? exactFrom : StyleColor.of((Integer) from),
                        exactTo != null ? exactTo : StyleColor.of((Integer) to), local);
                return (T) (Integer) blended.literalArgb();
            }
        }
        T mixed = property.getInterpolator().interpolate(from, to, local);
        // As a browser has it, calc(infinity) stays infinite through an animation, where a transition starts it finite
        if (!transition) mixed = endless(from, to, mixed);
        return snapped(element, property, mixed);
    }

    /** Whether a property reads no negative value: asked of its parser once. */
    private static final Map<StyleProperty<?>, Boolean> NEVER_NEGATIVE = new ConcurrentHashMap<>();

    /** A blend carried past its ends, held to what the property takes, as CSS clamps one. */
    @SuppressWarnings("unchecked")
    private static <T> T inRange(StyleProperty<?> property, T value) {
        if (value instanceof Float number) {
            float held = number;
            if (property instanceof FloatProperty ranged) held = Math.max(ranged.getMin(), Math.min(ranged.getMax(), held));
            if (held < 0f && !property.isNegativeCoded() && neverNegative(property, "1")) held = 0f;
            return held == number ? value : (T) Float.valueOf(held);
        }
        if (value instanceof TaffyDimension size && (size.isLength() || size.getType() == TaffyDimension.Type.PERCENT)
                && size.getValue() < 0f && neverNegative(property, "1px")) {
            return (T) (size.isLength() ? TaffyDimension.length(0f) : TaffyDimension.percent(0f));
        }
        if (value instanceof LengthPercent length && !length.isCalc() && length.value < 0f && neverNegative(property, "1px")) {
            return (T) (length.percent ? LengthPercent.percent(0f) : LengthPercent.px(0f));
        }
        if (value instanceof LengthPercentage length && !length.isCalc() && length.getValue() < 0f
                && neverNegative(property, "1px")) {
            return (T) (length.isPercent() ? LengthPercentage.percent(0f) : LengthPercentage.length(0f));
        }
        if (value instanceof LengthPercentageAuto length && length.isLength() && length.getValue() < 0f
                && neverNegative(property, "1px")) {
            return (T) LengthPercentageAuto.length(0f);
        }
        return value;
    }

    /** Whether it reads {@code positive} and refuses its negative. */
    private static boolean neverNegative(StyleProperty<?> property, String positive) {
        return NEVER_NEGATIVE.computeIfAbsent(property, asked -> asked.valueParser.parse(positive).compute() != null
                && asked.valueParser.parse("-" + positive).compute() == null);
    }

    @SuppressWarnings("unchecked")
    private static <T> T composed(Styleable element, AnimationSpec spec, Keyframes.Frame frame, StyleProperty<T> property,
                                  @Nullable Object under, T value) {
        Composition.Mode mode = frame.composition() == null ? spec.composition() : Composition.Mode.of(frame.composition());
        if (mode == Composition.Mode.REPLACE) return value;
        T sum = (T) Composition.combine(mode, property, under, value);
        // A keyword takes a length only where the element lets keywords be sized
        if (sum == value && value instanceof TaffyDimension over && under instanceof TaffyDimension below
                && element.getStyle().getComputed(StylePropertyRegistry.INTERPOLATE_SIZE) == InterpolateSize.ALLOW_KEYWORDS) {
            TaffyDimension sized = Composition.onKeyword(property, below, over);
            if (sized != null) return (T) sized;
        }
        return sum;
    }

    private static <T> T underlying(Styleable element, StyleProperty<T> property) {
        if (property instanceof VariableProperty) {
            StyleEnvironment settled = element.getStyle().settledEnvironment();
            return settled == null ? null : (T) settled.get(property.name);
        }
        return element.getStyle().getSettled(property);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    /**
     * Holds an animation waiting for the compositor's start at its own start, and gives it that start once the render
     * thread has presented it. Chromium's pending start (PendingAnimations::Update). After that it follows the start the
     * compositor moves on past stalls ({@link CompositorAnimation#skip}), so the two end together.
     */
    private static void awaitCompositor(List<Running> list, long now) {
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            CompositorAnimation waits = one.waitsFor;
            if (waits == null) {
                followCompositor(one);
                continue;
            }
            long start = waits.startNanos();
            if (start == CompositorAnimation.PENDING) {
                one.start = now;
            } else {
                adoptStart(one, start);
                one.waitsFor = null;
                if (one.handle != null) one.handle.readyIfSettled();
            }
        }
    }

    /** A promoted animation's start, moved on by the compositor; a start the document changed itself remakes the picture. */
    private static void followCompositor(Running one) {
        CompositorAnimation promoted = one.promoted;
        if (promoted == null || one.madeStart != one.start) return;
        long start = promoted.startNanos();
        if (start == CompositorAnimation.PENDING || start == one.start) return;
        adoptStart(one, start);
        one.madeStart = start;
    }

    private static void adoptStart(Running one, long start) {
        one.start = start;
        one.adoptedStart = start;
        if (one.parent != null) {
            long offset = linearOffset(one);
            if (offset != UNRESOLVED) rootOf(one).start = start - offset;
        }
    }

    /** Promotes what Chromium's rule allows on {@code element}, and makes its picture where it has changed. */
    private void promote(Styleable element, Animated animated, long now) {
        Arrays.fill(moving, 0);
        countMoving(animated.transitions);
        countMoving(animated.running);
        promoteAll(element, animated.transitions, now);
        promoteAll(element, animated.running, now);
        if (slides(animated.transitions, now) || slides(animated.running, now)) slidingNow.add(element);
    }

    /**
     * Whether {@code element} is being moved by an animation the document plays itself, so it is painted afresh at a
     * new place each frame. Its text is drawn off the pixel grid meanwhile, as one snapped there would step.
     */
    public boolean sliding(Styleable element) {
        return slidingBefore.contains(element);
    }

    private boolean slides(List<Running> list, long now) {
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            if (one.cancelled || one.promoted != null || one.pausedAt >= 0 || one.rate == 0) continue;
            if (!moves(one, StylePropertyRegistry.TRANSLATE) && !moves(one, StylePropertyRegistry.TRANSFORM)
                    && !moves(one, StylePropertyRegistry.SCALE)
                    && !moves(one, StylePropertyRegistry.OFFSET_DISTANCE)) continue;
            long end = endNanos(one.spec);
            if (end == Long.MAX_VALUE || cur(one, now) < end) return true;
        }
        return false;
    }

    /** Has each element that started or stopped sliding painted again: the last, to land its text on the grid. */
    private void announceSliding() {
        if (!slidingNow.isEmpty()) {
            for (Styleable each : slidingNow) if (!slidingBefore.contains(each)) each.compositorChanged();
        }
        if (!slidingBefore.isEmpty()) {
            for (Styleable each : slidingBefore) if (!slidingNow.contains(each)) each.compositorChanged();
        }
        Set<Styleable> spare = slidingBefore;
        slidingBefore = slidingNow;
        slidingNow = spare;
    }

    /** How many of an element's animations move each compositable property, this tick. Reused. */
    private final int[] moving = new int[CompositorAnimation.COMPOSITABLE.length];

    private void countMoving(List<Running> list) {
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            if (one.cancelled) continue;
            for (int p = 0; p < moving.length; p++) {
                if (moves(one, CompositorAnimation.COMPOSITABLE[p])) moving[p]++;
            }
        }
    }

    /** Whether another of the element's animations moves a property {@code one} moves: Chromium's incompatible animations. */
    private boolean shares(Running one) {
        for (int p = 0; p < moving.length; p++) {
            if (moving[p] > 1 && moves(one, CompositorAnimation.COMPOSITABLE[p])) return true;
        }
        return false;
    }

    private static boolean moves(Running one, StyleProperty<?> property) {
        if (twoValued(one)) return one.transitioned == property;
        if (one.named == null) return false;
        for (StyleProperty<?> each : one.named) {
            if (each == property) return true;
        }
        return false;
    }

    private void promoteAll(Styleable element, List<Running> list, long now) {
        for (int i = 0; i < list.size(); i++) {
            Running one = list.get(i);
            // Started this tick: one with a picture already started or waits for its start, whatever its start reads now (a
            // compositor's start adopted can equal this tick's time)
            boolean fresh = one.start == now && one.waitsFor == null && one.promoted == null;
            // Two moving one property: neither, as Chromium cancels the compositor's copies of incompatible animations
            boolean eligible = !shares(one) && promotable(element, one, now);
            // Chromium decides compositing after layout: a play whose element has no box yet keeps its start pending a
            // tick or two for it, so an opening window's heavy first frame is not spent inside the flight
            if (eligible && fresh && !element.laidOut() && one.layoutWaits < 2) {
                one.layoutWaits++;
                one.playPending = true;
                continue;
            }
            if (!eligible || !element.canPlayOnCompositor()) {
                one.promoted = null;
                if (fresh) startedNow.add(one);
                continue;
            }
            if (one.promoted == null || madeFromChanged(one)) {
                // A start the compositor has already given it is the animation's: a snapshot made again takes it, not a
                // second pending start, which would replay the flight from its beginning
                CompositorAnimation was = one.waitsFor;
                if (was != null && !was.pending()) {
                    one.start = was.startNanos();
                    one.waitsFor = null;
                }
                boolean pending = fresh || one.waitsFor != null;
                CompositorAnimation old = one.promoted;
                one.promoted = picture(element, one, pending ? CompositorAnimation.PENDING : one.start);
                if (old != null && !pending && one.start == one.adoptedStart) one.promoted.replacing(old);
                if (pending) {
                    one.waitsFor = one.promoted;
                    if (groupStart == null) groupStart = one.promoted;
                }
                one.madeSpec = one.spec;
                one.madeFrames = one.resolved != null ? one.resolved : one.frames;
                one.madeFrom = one.from;
                one.madeTo = one.to;
                one.madeCarries = one.carries;
                one.madeStart = one.start;
                one.madeRate = one.rate;
            }
            if (fresh) startedNow.add(one);
            promoted.add(one.promoted);
        }
    }

    /**
     * A transition still playing its two values: one whose keyframes Java set plays those instead, on the document and on
     * the compositor alike, as an animation would.
     */
    private static boolean twoValued(Running one) {
        return one.transitioned != null && (one.effect == null || !one.effect.edited);
    }

    private static boolean madeFromChanged(Running one) {
        Object frames = one.resolved != null ? one.resolved : one.frames;
        return one.madeSpec != one.spec || one.madeFrames != frames || one.madeFrom != one.from || one.madeTo != one.to
                || one.madeCarries != one.carries || one.madeRate != one.rate
                || one.waitsFor == null && one.madeStart != one.start;
    }

    /**
     * Chromium's rule (CheckCanStartAnimationOnCompositor): a playing animation on the document's clock at a non-zero
     * rate, in a document a compositor presents at rate 1, on an element with a picture it can move, of transform and
     * opacity alone, every keyframe replacing what is under it, and not yet over.
     */
    /**
     * Tells each element whose compositor state flipped this tick, once: a retarget that swaps one promoted animation
     * for another leaves its box as it was, so it records nothing again.
     */
    private void announcePromotion() {
        List<Styleable> now = spareElements;
        Set<Styleable> nowSet = spareSet;
        now.clear();
        nowSet.clear();
        promotedBy.clear();
        promotedFading.clear();
        for (int i = 0; i < promoted.size(); i++) {
            CompositorAnimation each = promoted.get(i);
            Styleable target = each.target();
            if (nowSet.add(target)) now.add(target);
            promotedBy.putIfAbsent(target, each);
            if (each.movesOpacity()) promotedFading.put(target, Boolean.TRUE);
        }
        for (int i = 0; i < now.size(); i++) if (!promotedSet.contains(now.get(i))) now.get(i).compositorChanged();
        for (int i = 0; i < promotedElements.size(); i++) {
            if (!nowSet.contains(promotedElements.get(i))) promotedElements.get(i).compositorChanged();
        }
        spareElements = promotedElements;
        spareSet = promotedSet;
        promotedElements = now;
        promotedSet = nowSet;
    }

    /** Off, every animation plays on the document: Chromium's {@code --disable-threaded-animation}, for an A/B. */
    private static final boolean PROMOTES = !"false".equals(System.getProperty("crystalgui.animation.compositor"));

    private boolean promotable(Styleable element, Running one, long now) {
        if (!PROMOTES || !presented.getAsBoolean() || documentRate.getAsDouble() != 1) return false;
        if (one.parent != null) {
            Running root = rootOf(one);
            if (root.pausedAt >= 0 || root.playPending || linearOffset(one) == UNRESOLVED) return false;
        }
        if (one.cancelled || one.pausedAt >= 0 || one.rate == 0) return false;
        AnimationSpec spec = one.spec;
        if (spec.timeline().kind() != AnimationTimeline.Kind.AUTO || spec.trigger() != null) return false;
        if (twoValued(one)) {
            return one.material == null && CompositorAnimation.compositable(one.transitioned) && !one.ended;
        }
        if (one.named == null || one.named.length == 0) return false;
        for (StyleProperty<?> property : one.named) {
            if (!CompositorAnimation.compositable(property) || element.getStyle().declaredImportant(property)) return false;
        }
        if (spec.composition() != Composition.Mode.REPLACE) return false;
        Keyframes frames = one.resolved != null ? one.resolved : one.frames;
        for (Keyframes.Frame frame : frames.frames()) {
            if (frame.composition() != null && Composition.Mode.of(frame.composition()) != Composition.Mode.REPLACE) {
                return false;
            }
        }
        long end = endNanos(spec);
        return end == Long.MAX_VALUE || cur(one, now) < end;
    }

    /** The compositor's picture of {@code one} on {@code element}, its tracks resolved for the element now. */
    private CompositorAnimation picture(Styleable element, Running one, long start) {
        CompositorAnimation.Track transform = track(element, one, StylePropertyRegistry.TRANSFORM);
        CompositorAnimation.Track translate = track(element, one, StylePropertyRegistry.TRANSLATE);
        CompositorAnimation.Track rotate = track(element, one, StylePropertyRegistry.ROTATE);
        CompositorAnimation.Track scale = track(element, one, StylePropertyRegistry.SCALE);
        CompositorAnimation.Track opacity = track(element, one, StylePropertyRegistry.OPACITY);
        CompositorAnimation.Transition transition = !twoValued(one) ? null
                : new CompositorAnimation.Transition(one.transitioned, one.from, one.to, one.carries);
        return new CompositorAnimation(element, one.spec, transition, start, one.rate, transform, translate,
                rotate, scale, opacity);
    }

    /** {@code property}'s keyframes in {@code one}, the element's own value at each end a frame leaves open. */
    private CompositorAnimation.Track track(Styleable element, Running one, StyleProperty<?> property) {
        Object base = underlying(element, property);
        boolean moves = twoValued(one) ? one.transitioned == property : Arrays.asList(one.named).contains(property);
        if (!moves || twoValued(one)) return CompositorAnimation.Track.held(property, base);
        Keyframes frames = one.resolved != null ? one.resolved : one.frames;
        List<Float> offsets = new ArrayList<>();
        List<Object> values = new ArrayList<>();
        List<CgEasing> easings = new ArrayList<>();
        for (Keyframes.Frame frame : frames.frames()) {
            Object value = declared(element, frame, property);
            if (value == null) continue;
            offsets.add(frame.offset());
            values.add(value);
            easings.add(frame.easing());
        }
        // As between(): a start or an end no frame sets is the element's own value, eased by the animation's easing
        if (offsets.isEmpty() || offsets.get(0) > 0f) {
            offsets.add(0, 0f);
            values.add(0, base);
            easings.add(0, null);
        }
        if (offsets.get(offsets.size() - 1) < 1f) {
            offsets.add(1f);
            values.add(base);
            easings.add(null);
        }
        float[] at = new float[offsets.size()];
        for (int i = 0; i < at.length; i++) at[i] = offsets.get(i);
        return new CompositorAnimation.Track(property, at, values.toArray(), easings.toArray(new CgEasing[0]), base);
    }

    /** What {@code calc(infinity * 1px)} comes to. */
    private static final float ENDLESS = 33554400f;

    /** {@code mixed} taken as far as a length goes, where it is some share of one that already is. */
    @SuppressWarnings("unchecked")
    private static <T> T endless(Object from, Object to, T mixed) {
        if (mixed instanceof LengthPercentageAuto length && length.isLength() && length.getValue() != 0f
                && (endless(from) || endless(to))) {
            return (T) LengthPercentageAuto.length(Math.copySign(ENDLESS, length.getValue()));
        }
        return mixed;
    }

    private static boolean endless(Object value) {
        return value instanceof LengthPercentageAuto length && length.isLength() && Math.abs(length.getValue()) >= ENDLESS;
    }

    /**
     * {@code value} in whole pixels, where a browser computes it so and the element asks for them: a gap line's width.
     * The two properties are read, not {@code wholePixels()}: that builds the computed style, and this can be in the
     * style pass.
     */
    private static <T> T snapped(Styleable element, StyleProperty<?> property, T value) {
        T whole = GapDecoration.wholeWidths(property, value);
        // The same instance for every property but a line's width, so the styles are asked for those two alone
        if (whole == value) return value;
        boolean wanted = element.getStyle().getComputed(LayoutProperties.PIXEL_SNAP) != PixelSnap.NONE;
        return wanted ? whole : value;
    }

    /** The colour {@code frame} gives {@code property} as written, or the element's own where there is no frame. */
    @Nullable
    private StyleColor exact(Styleable element, @Nullable Keyframes.Frame frame, StyleProperty<?> property) {
        if (frame == null) return element.getStyle().exactColour(property);
        StyleColor found = null;
        for (StyleRule.Declaration declaration : frame.declarations()) {
            if (declaration.property() != property) continue;
            StyleValue<?> value = declaration.value();
            if (value instanceof DeferredValue<?> deferred) value = deferred.resolve(environmentNow(element, property.name));
            if (value instanceof ColorValue colour) {
                found = colour.modern();
            } else if (value instanceof CurrentColorValue<?> current && current.rawValue.trim().equalsIgnoreCase("currentcolor")) {
                Styleable of = property == StylePropertyRegistry.COLOR ? element.inheritsFrom() : element;
                found = of == null ? null : of.getStyle().exactColour(StylePropertyRegistry.COLOR);
            } else if (value instanceof CurrentColorValue<?> current) {
                Styleable of = property == StylePropertyRegistry.COLOR ? element.inheritsFrom() : element;
                Integer argb = of == null ? null : of.getStyle().getComputed(StylePropertyRegistry.COLOR);
                Object made = argb == null ? null : current.against(argb, false);
                StyleColor written = made instanceof Integer colour ? StyleColor.written(current.rawValue, colour) : null;
                found = written != null && written.modern() ? written : null;
            } else {
                found = null;
            }
        }
        return found;
    }

    private <T> T declared(Styleable element, Keyframes.Frame frame, StyleProperty<T> property) {
        // Not animatable: how keywords are sized is what decides how everything else animates
        if (property == StylePropertyRegistry.INTERPOLATE_SIZE) return null;
        T found = null;
        for (StyleRule.Declaration declaration : frame.declarations()) {
            if (declaration.property() instanceof VariableProperty && declaration.property().name.equals(property.name)) {
                String raw = declaration.value().rawValue;
                String worked = VarText.mayReference(raw) ? environmentNow(element, property.name).work(raw) : raw;
                if (worked != null) found = (T) TypedValue.compute(((VariableProperty) (StyleProperty<?>) property).syntax, absolute.apply(worked));
                continue;
            }
            if (declaration.property() != property) continue;
            StyleValue<?> value = declaration.value();
            if (value instanceof DeferredValue<?> deferred) value = deferred.resolve(environmentNow(element, property.name));
            if (value instanceof ViewportValue<?> viewport) value = sizedNow.apply(element, viewport);
            if (value == null) continue;
            if (value instanceof CssWideValue<?> wide) {
                found = keyword(element, property, wide.keyword());
            } else if (value instanceof FontRelative<?> relative && relative.isFontRelative()) {
                // The size in effect, as the style pass resolves an `em` against: an element need not set its own.
                // On `font-size` itself it is the inherited one.
                Styleable of = property == StylePropertyRegistry.FONT_SIZE && element.inheritsFrom() != null
                        ? element.inheritsFrom() : element;
                found = (T) relative.resolveAgainst(of.getStyle().getGeneralGroup().fontSize());
            } else if (value instanceof FontWeightValue weight && weight.isRelative()) {
                Styleable parent = element.inheritsFrom();
                found = (T) weight.against(parent == null ? FontWeight.NORMAL : parent.getStyle().getGeneralGroup().fontWeight());
            } else if (value instanceof CurrentColorValue colour) {
                // On `color` itself it is the inherited one
                Styleable of = property == StylePropertyRegistry.COLOR ? element.inheritsFrom() : element;
                Integer argb = of == null ? null : of.getStyle().getComputed(StylePropertyRegistry.COLOR);
                found = (T) (argb != null ? colour.against(argb, element.getStyle().environment().darkScheme()) : value.compute());
            } else {
                found = (T) value.compute();
                if (property == StylePropertyRegistry.FONT_FAMILY && found != null) {
                    found = (T) FontShorthand.systemFamily((List<String>) found);
                }
            }
        }
        return found;
    }

    /** What a CSS-wide keyword in a keyframe comes to on {@code element}. */
    @Nullable
    private static <T> T keyword(Styleable element, StyleProperty<T> property, CssWide keyword) {
        // Under an animation, a layer back is what the element settles to without it
        if (keyword == CssWide.REVERT_LAYER) return element.getStyle().getSettled(property);
        if (keyword == CssWide.REVERT) {
            StyleSlot<T> under = element.getStyle().candidateAt(property, StyleOrigin.USER_AGENT);
            if (under == null) under = element.getStyle().candidateAt(property, StyleOrigin.DEFAULT);
            if (under != null && !under.unset()) return under.value();
            keyword = CssWide.UNSET;
        }
        if (keyword == CssWide.INHERIT || keyword == CssWide.UNSET && property.isInheritable()) {
            Styleable parent = element.inheritsFrom();
            T inherited = parent == null ? null : parent.getStyle().getComputed(property);
            if (inherited != null) return inherited;
        }
        T medium = medium(element, property);
        return medium != null ? medium : property.initialValue;
    }

    /** A border width's initial value on the web, {@code medium}, where the side has a line; null otherwise. */
    @SuppressWarnings("unchecked")
    private static <T> T medium(Styleable element, StyleProperty<T> property) {
        StyleProperty<BorderStyle> side = property == LayoutProperties.BORDER_TOP ? StylePropertyRegistry.BORDER_TOP_STYLE
                : property == LayoutProperties.BORDER_RIGHT ? StylePropertyRegistry.BORDER_RIGHT_STYLE
                : property == LayoutProperties.BORDER_BOTTOM ? StylePropertyRegistry.BORDER_BOTTOM_STYLE
                : property == LayoutProperties.BORDER_LEFT ? StylePropertyRegistry.BORDER_LEFT_STYLE : null;
        if (side == null) return null;
        BorderStyle line = element.getStyle().getComputed(side);
        return line == BorderStyle.NONE || line == BorderStyle.HIDDEN ? null : (T) LengthPercentageAuto.length(3f);
    }

    /**
     * Whether there is anything between {@code from} and {@code to}: one that only ever answers with an end does not
     * blend. Asked past the ends too, since two whole numbers next to each other round to an end between them.
     */
    private static <T> boolean blends(StyleProperty<T> property, T from, T to) {
        if (property instanceof VariableProperty) return true;
        // Chrome counts two pictures here as blending, though they only swap
        if (property == WebCompat.LIST_STYLE_IMAGE) return !"none".equals(from) && !"none".equals(to);
        // Two track lists that pair up are blended even where no one track of them is
        if (from instanceof GridTemplate a && to instanceof GridTemplate b) return GridTemplate.pairsUp(a, b);
        if (from instanceof ClipPath a && to instanceof ClipPath b) return ClipPathProperty.pairsUp(a, b);
        if (from instanceof OffsetPath a && to instanceof OffsetPath b) return OffsetPath.pairsUp(a, b);
        IValueInterpolator<T> lerp = property.getInterpolator();
        return !(from.equals(lerp.interpolate(from, to, 0.25f)) && to.equals(lerp.interpolate(from, to, 0.75f))
                && from.equals(lerp.interpolate(from, to, -1f)) && to.equals(lerp.interpolate(from, to, 2f)));
    }
}
