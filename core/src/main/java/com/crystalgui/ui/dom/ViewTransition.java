package com.crystalgui.ui.dom;

import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.service.AnchoredPlacement;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * CSS view transitions: change the tree, and what has a {@code view-transition-name} moves and fades from how it
 * looked to how it looks.
 *
 * <pre>{@code
 * card.generalStyle(g -> ...);                       // or CSS: .card { view-transition-name: card; }
 * document.startViewTransition(() -> grid.append(card));
 * }</pre>
 *
 * <p>The old picture is taken at the next paint, then {@code update} runs. Each name gets temporary elements that CSS
 * reaches as {@code ::view-transition-group(name)}, {@code -old(name)} and {@code -new(name)}: the group's
 * {@code animation-duration}, {@code -delay} and {@code -timing-function} time the move, old fades out over the new
 * element, and animations on {@code -new} play on the element itself.</p>
 *
 * <p>While one runs, {@code :root:active-view-transition} matches, and {@code :active-view-transition-type(slide)} for
 * each type {@code startViewTransition} was given.</p>
 *
 * <ul>
 *   <li><b>{@code update} runs a frame or two later</b>, not in this call.</li>
 *   <li>Everything without a name of its own cross-fades together, as {@code root}.</li>
 *   <li>The moving element is the real one: a container that clips it still does.</li>
 *   <li>Two elements with one name, before or after the update: no transition runs, and the update still does.</li>
 * </ul>
 */
public final class ViewTransition {

    private enum State { CAPTURING, SWAPPED, RUNNING, DONE }

    /** One name's before and after. */
    public static final class Capture {
        final String name;
        final List<String> classes;
        /** How it looked, null for a name only the new tree has. */
        @Nullable
        final CgKeptLayer picture;
        /** How it looks now, drawn again each frame while it runs; null for the root, which is drawn live. */
        @Nullable
        final CgKeptLayer live;
        @Nullable
        final AnchoredPlacement.Rect before;
        /** The name of the group this one is nested in, or null for one under {@code ::view-transition}. */
        @Nullable
        String parent;
        @Nullable
        UIElement element;
        @Nullable
        AnchoredPlacement.Rect after;
        @Nullable
        UIElement group, pair, children, incoming;
        /** What the group's box was last given, so a still frame writes nothing. */
        @Nullable
        AnchoredPlacement.Rect written;

        Capture(String name, UIElement element, @Nullable AnchoredPlacement.Rect before, @Nullable String parent,
                boolean root) {
            this.name = name;
            this.element = element;
            this.before = before;
            this.parent = parent;
            this.classes = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_CLASS);
            this.picture = before == null ? null : new CgKeptLayer().keep(true);
            this.live = root ? null : new CgKeptLayer().keep(true);
        }

        /** The element as it is now; during the capture, the one being photographed. */
        @Nullable
        public UIElement element() {
            return element;
        }

        /** Where its old picture is drawn. */
        @Nullable
        public CgKeptLayer picture() {
            return picture;
        }

        /** Where its new picture is drawn. */
        @Nullable
        public CgKeptLayer live() {
            return live;
        }
    }

    /** One name's element in a tree, and where its group goes. */
    private record Named(UIElement element, @Nullable String parent) {
    }

    /** How the old element looked: the picture taken before the update. */
    private static final class Old extends UIElement {
        static final Name NAME = Name.of("view-transition-old");
        private final CgKeptLayer picture;

        Old(CgKeptLayer picture) {
            super(NAME);
            this.picture = picture;
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            if (picture.hasPicture()) ctx.canvas().picture(picture, 0f, 0f, box.width(), box.height());
        }

        @Override
        public boolean paintsDynamically() {
            return true;
        }
    }

    /** How the new element looks: the picture drawn from it each frame. */
    private static final class Fresh extends UIElement {
        static final Name NAME = Name.of("view-transition-new");
        private final CgKeptLayer picture;

        Fresh(@Nullable CgKeptLayer picture) {
            super(NAME);
            this.picture = picture;
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            if (picture != null && picture.hasPicture()) ctx.canvas().picture(picture, 0f, 0f, box.width(), box.height());
        }

        @Override
        public boolean paintsDynamically() {
            return true;
        }
    }

    private static final Name OVERLAY = Name.of("view-transition");
    private static final Name GROUP = Name.of("view-transition-group");
    private static final Name PAIR = Name.of("view-transition-image-pair");
    private static final Name CHILDREN = Name.of("view-transition-group-children");

    /** Fired once, when the animation is over or was skipped. */
    public final Signal.Value<ViewTransition> onFinished = new Signal.Value<>();
    /** Fired once, when the new state is laid out and the animation is about to run; never if it was skipped. */
    public final Signal.Value<ViewTransition> onReady = new Signal.Value<>();
    /** Fired once, when the update has run: the new state is in the tree, with or without an animation. */
    public final Signal.Value<ViewTransition> onUpdateCallbackDone = new Signal.Value<>();
    /** Fired once, if no animation will run: it was skipped, or a name was on two elements. */
    public final Signal.Value<ViewTransition> onSkipped = new Signal.Value<>();

    private final UIDocument document;
    /** The element it covers: the document, or one with {@code view-transition-scope: all}. */
    private final UIElement scope;
    private final Runnable update;
    private final Map<String, Capture> captures = new LinkedHashMap<>();
    private final UIElement overlay = new UIElement(OVERLAY);
    private State state = State.CAPTURING;
    private boolean photographed;
    private int waited;
    private long started;

    /** The states the document holds while this runs: {@code :active-view-transition} and its types'. */
    private final List<String> states = new ArrayList<>();

    ViewTransition(UIDocument document, UIElement scope, Runnable update, String... given) {
        this.document = document;
        this.scope = scope;
        this.overlay.addClass("_vt-overlay");
        this.update = update;
        states.add("active-view-transition");
        for (String type : given) {
            states.add("view-transition-type-" + type);
            typeNames.add(type);
        }
        for (String each : states) scope.setState(each, true);
        Map<String, Named> before = named();
        duplicated = duplicate;
        for (Map.Entry<String, Named> each : before.entrySet()) {
            UIElement element = each.getValue().element();
            AnchoredPlacement.Rect rect = AnchoredPlacement.anchorRectInRoot(element, document);
            if (rect != null && !duplicated) {
                captures.put(each.getKey(), new Capture(each.getKey(), element, rect, each.getValue().parent(),
                        element == scope));
            }
        }
        document.scheduler().every(document, (delta, self) -> { if (!beforeStyle()) self.disconnect(); });
        document.scheduler().afterLayout(document, (delta, self) -> { if (!afterLayout()) self.disconnect(); });
    }

    /** Stops animating: the update still runs. */
    public void skipTransition() {
        if (state == State.CAPTURING) runUpdate();
        skipped();
        finish();
    }

    private void runUpdate() {
        update.run();
        onUpdateCallbackDone.emit(this);
    }

    private void skipped() {
        if (ready || skippedSent) return;
        skippedSent = true;
        onSkipped.emit(this);
    }

    private boolean ready, skippedSent;
    private int waitingFor;
    private boolean done;

    /**
     * The types this transition has, which {@code :active-view-transition-type()} reads: change them while it runs.
     *
     * <pre>{@code
     * ViewTransition transition = document.startViewTransition(() -> show(next), "forwards");
     * transition.types().add("quick");      // a rule for :active-view-transition-type(quick) matches from the next frame
     * }</pre>
     */
    public java.util.Set<String> types() {
        return types;
    }

    private final java.util.Set<String> types = new java.util.AbstractSet<>() {
        @Override
        public boolean add(String type) {
            if (state == State.DONE || !typeNames.add(type)) return false;
            states.add("view-transition-type-" + type);
            scope.setState("view-transition-type-" + type, true);
            return true;
        }

        @Override
        public boolean remove(Object type) {
            if (!typeNames.remove(type)) return false;
            states.remove("view-transition-type-" + type);
            scope.setState("view-transition-type-" + type, false);
            return true;
        }

        @Override
        public java.util.Iterator<String> iterator() {
            java.util.Iterator<String> each = new ArrayList<>(typeNames).iterator();
            return new java.util.Iterator<>() {
                String last;

                @Override
                public boolean hasNext() {
                    return each.hasNext();
                }

                @Override
                public String next() {
                    return last = each.next();
                }

                @Override
                public void remove() {
                    types.remove(last);
                }
            };
        }

        @Override
        public int size() {
            return typeNames.size();
        }
    };
    private final java.util.Set<String> typeNames = new java.util.LinkedHashSet<>();

    /** The element the transition covers: the document, or the element it was started on. */
    public UIElement transitionRoot() {
        return scope;
    }

    /**
     * Keeps the transition from finishing until {@code work} has completed, as the web's {@code waitUntil} does.
     *
     * <pre>{@code
     * transition.waitUntil(loadImages());      // a CompletableFuture<?>: the pictures stay up till it is done
     * }</pre>
     */
    public void waitUntil(java.util.concurrent.CompletionStage<?> work) {
        if (state == State.DONE) return;
        waitingFor++;
        work.whenComplete((value, error) -> document.execute(() -> {
            waitingFor--;
            if (done && waitingFor == 0) finish();
        }));
    }

    public boolean isFinished() {
        return state == State.DONE;
    }

    /** What the painter has to photograph now, empty once it has. */
    public List<Capture> pending() {
        return state == State.CAPTURING && !photographed ? new ArrayList<>(captures.values()) : List.of();
    }

    /** The painter has taken every {@link #pending} picture. */
    public void photographed() {
        photographed = true;
    }

    /** Every capture, named elements and not. */
    public List<Capture> allCaptures() {
        return new ArrayList<>(captures.values());
    }

    /** The captures whose new picture the painter draws again this frame: each is its element, seen alone. */
    public List<Capture> liveCaptures() {
        if (state != State.RUNNING) return List.of();
        List<Capture> out = new ArrayList<>(captures.size());
        for (Capture capture : captures.values()) {
            if (capture.live != null && capture.incoming != null && capture.element != null
                    && capture.element.box() != null) {
                out.add(capture);
            }
        }
        return out;
    }

    /** The real elements a picture of them stands in for while this runs: the page does not paint them. */
    @Nullable
    public Set<Box> hiddenBoxes() {
        List<Capture> live = liveCaptures();
        if (live.isEmpty()) return null;
        Set<Box> out = new HashSet<>();
        for (Capture capture : live) out.add(capture.element.box());
        return out;
    }

    private boolean beforeStyle() {
        if (state == State.CAPTURING && duplicated) {
            // Two elements with one name: nothing to animate, but the page still changes
            runUpdate();
            skipped();
            finish();
            return false;
        }
        if (state == State.CAPTURING) {
            // A document nothing paints, on a server or in a test, goes ahead without pictures
            if (!photographed && ++waited < 3) return true;
            runUpdate();
            for (Capture capture : captures.values()) {
                capture.element = null;
                group(capture);
            }
            scope.append(overlay);
            // The document's covers everything; an element's lies in it, over what it holds
            if (scope == document) document.promote(overlay);
            state = State.SWAPPED;
        } else if (state == State.SWAPPED && started != 0L) {
            for (Capture capture : captures.values()) {
                if (capture.after == null) continue;
                if (capture.group == null) group(capture);
                capture.incoming = new Fresh(capture.live);
                dress(capture.incoming, capture);
                capture.pair.append(capture.incoming);
            }
            state = State.RUNNING;
            ready = true;
            onReady.emit(this);
        }
        return state != State.DONE;
    }

    /** The group of {@code capture}, in the one it is nested in, or under {@code ::view-transition}. */
    private void group(Capture capture) {
        UIElement group = new UIElement(GROUP);
        capture.group = group;
        capture.pair = new UIElement(PAIR);
        dress(group, capture);
        dress(capture.pair, capture);
        group.append(capture.pair);
        AnchoredPlacement.Rect at = capture.before != null ? capture.before : capture.after;
        if (capture.before != null) {
            Old old = new Old(capture.picture);
            dress(old, capture);
            capture.pair.append(old);
        }
        Capture parent = capture.parent == null ? null : captures.get(capture.parent);
        if (parent != null && parent.group != null) {
            if (parent.children == null) {
                parent.children = new UIElement(CHILDREN);
                dress(parent.children, parent);
                parent.group.append(parent.children);
            }
            parent.children.append(group);
        } else {
            capture.parent = null;
            overlay.append(group);
        }
        if (at != null) size(capture, relative(at, capture.parent == null ? null : captures.get(capture.parent), true));
    }

    /** {@code rect} as the group's box has it: relative to its parent group's, where it has one. */
    private AnchoredPlacement.Rect relative(AnchoredPlacement.Rect rect, @Nullable Capture parent, boolean before) {
        AnchoredPlacement.Rect in = parent == null ? null : before && parent.before != null ? parent.before
                : parent.after != null ? parent.after : parent.before;
        return in == null ? rect : new AnchoredPlacement.Rect(rect.x() - in.x(), rect.y() - in.y(), rect.width(), rect.height());
    }

    /** {@code rect}, from the document's corner, from the scope's. */
    private AnchoredPlacement.Rect inScope(AnchoredPlacement.Rect rect) {
        if (scope == document) return rect;
        AnchoredPlacement.Rect origin = AnchoredPlacement.anchorRectInRoot(scope, document);
        return origin == null ? rect : new AnchoredPlacement.Rect(rect.x() - origin.x(), rect.y() - origin.y(),
                rect.width(), rect.height());
    }

    private void size(Capture capture, AnchoredPlacement.Rect given) {
        AnchoredPlacement.Rect rect = capture.parent == null ? inScope(given) : given;
        if (rect.equals(capture.written)) return;
        capture.written = rect;
        StyleGroup.inlinePipeline(capture.group.getStyle().getLayoutGroup(),
                l -> l.left(rect.x()).top(rect.y()).width(rect.width()).height(rect.height()));
    }

    /** What an animation on one of the temporary elements tells the scope it ran on: the pseudo-element's name. */
    private void dress(UIElement element, Capture capture) {
        String kind = element == capture.group ? "group" : element == capture.pair ? "image-pair"
                : element == capture.children ? "group-children" : element instanceof Old ? "old" : "new";
        element.onAnimation.connect(event -> scope.onAnimation.emit(new AnimationEvent(event.name(), event.phase(),
                "::view-transition-" + kind + "(" + capture.name + ")")));
        element.addClass("_vt-" + capture.name);
        for (String name : capture.classes) element.addClass("_vtc-" + name);
    }

    private boolean afterLayout() {
        if (state == State.SWAPPED && started == 0L) {
            Map<String, Named> after = named();
            if (duplicate) {
                skipped();
                finish();
                return false;
            }
            for (Map.Entry<String, Named> each : after.entrySet()) {
                UIElement element = each.getValue().element();
                AnchoredPlacement.Rect rect = AnchoredPlacement.anchorRectInRoot(element, document);
                if (rect == null) continue;
                Capture capture = captures.get(each.getKey());
                if (capture == null) {
                    captures.put(each.getKey(), capture = new Capture(each.getKey(), element, null,
                            each.getValue().parent(), element == scope));
                }
                capture.element = element;
                capture.after = rect;
            }
            started = document.timeline().nanos();
            // Already where it was, so the frame of the update does not show it where it is going
            place(0L);
        } else if (state == State.RUNNING) {
            long elapsed = document.timeline().nanos() - started;
            if (place(elapsed)) {
                done = true;
                if (waitingFor == 0) finish();
            }
        } else if (state == State.SWAPPED) {
            place(0L);
        }
        return state != State.DONE;
    }

    /** Everything where it is {@code elapsed} nanoseconds in; true once every part is done. */
    private boolean place(long elapsed) {
        boolean done = true;
        Map<String, AnchoredPlacement.Rect> shown = new HashMap<>();
        for (Capture capture : captures.values()) {
            UIElement group = capture.group;
            long duration = time(group, StylePropertyRegistry.ANIMATION_DURATION, 250_000_000L);
            long delay = time(group, StylePropertyRegistry.ANIMATION_DELAY, 0L);
            double linear = duration <= 0 ? 1 : Math.max(0, Math.min(1, (elapsed - delay) / (double) duration));
            float t = (float) easing(group).ease(linear);
            done &= elapsed >= delay + duration;
            AnchoredPlacement.Rect from = capture.before != null ? capture.before : capture.after;
            AnchoredPlacement.Rect to = capture.after != null ? capture.after : capture.before;
            AnchoredPlacement.Rect now = new AnchoredPlacement.Rect(lerp(from.x(), to.x(), t), lerp(from.y(), to.y(), t),
                    lerp(from.width(), to.width(), t), lerp(from.height(), to.height(), t));
            Capture parent = capture.parent == null ? null : captures.get(capture.parent);
            AnchoredPlacement.Rect in = parent == null ? null : shown.get(parent.name);
            if (group != null && in != null) {
                // A nested group moves from where it was in its parent to where it is in it, by its own time, and
                // rides with the parent: its place is the parent's now, plus that
                AnchoredPlacement.Rect pFrom = parent.before != null ? parent.before : parent.after;
                AnchoredPlacement.Rect pTo = parent.after != null ? parent.after : parent.before;
                float rx = lerp(from.x() - pFrom.x(), to.x() - pTo.x(), t), ry = lerp(from.y() - pFrom.y(), to.y() - pTo.y(), t);
                size(capture, new AnchoredPlacement.Rect(rx, ry, now.width(), now.height()));
                now = new AnchoredPlacement.Rect(in.x() + rx, in.y() + ry, now.width(), now.height());
            } else if (group != null) {
                size(capture, now);
            }
            shown.put(capture.name, now);
            Box live = capture.element == null ? null : capture.element.box();
            // The root is the whole surface: it fades under its old picture, and never moves
            if (live == null || capture.element == scope) continue;
            // A named element is shown by its picture; until it is drawn, it stays where it is
            if (capture.incoming == null && capture.before == null) live.setOpacity(0f);
        }
        return done;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static long time(@Nullable UIElement group, com.crystalgui.style.property.StyleProperty<List<String>> property,
                             long otherwise) {
        if (group == null) return otherwise;
        String first = group.computedStyle().get(property).get(0);
        if (first.equalsIgnoreCase("auto")) return otherwise;
        return TransitionSpec.parseTime(first, first);
    }

    private static CgEasing easing(@Nullable UIElement group) {
        String first = group == null ? "ease"
                : group.computedStyle().get(StylePropertyRegistry.ANIMATION_TIMING_FUNCTION).get(0);
        return TransitionSpec.parseTimingFunction(first);
    }

    private void finish() {
        if (state == State.DONE) return;
        state = State.DONE;
        for (String each : states) scope.setState(each, false);
        for (Capture capture : captures.values()) {
            if (capture.picture != null) capture.picture.keep(false);
            if (capture.live != null) capture.live.keep(false);
            Box live = capture.element == null ? null : capture.element.box();
            if (live == null || capture.element == scope) continue;
            live.setOpacity(null);
        }
        if (overlay.parent() != null) {
            if (scope == document) document.demote(overlay);
            scope.remove(overlay);
        }
        document.finished(this);
        onFinished.emit(this);
    }

    /**
     * What has a {@code view-transition-name} and a box now, by name, with the group each goes in. A name on two
     * elements sets {@code duplicate}.
     */
    private Map<String, Named> named() {
        Map<String, Named> out = new LinkedHashMap<>();
        duplicate = false;
        collect(scope, out, new ArrayList<>());
        return out;
    }

    /** The names this transition made up for elements that are followed by themselves. */
    private final Map<UIElement, Integer> matched = new IdentityHashMap<>();
    /** Whether the last {@link #named} found one name on two elements. */
    private boolean duplicate;
    /** The old state had one: this runs no animation. */
    private boolean duplicated;

    /** @param above the named elements the walk is inside, nearest last */
    private void collect(UIElement element, Map<String, Named> out, List<String[]> above) {
        if (element == overlay || element.box() == null) return;
        String name = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME);
        if (name.equals("auto") && !element.getId().isEmpty()) name = element.getId();
        else if (name.equals("auto") || name.equals("match-element")) {
            name = "match-element-" + matched.computeIfAbsent(element, each -> matched.size());
        }
        boolean named = !name.equals("none");
        if (named) {
            String mode = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_GROUP);
            String parent = null;
            for (int i = above.size() - 1; i >= 0 && parent == null; i--) {
                String[] each = above.get(i);
                if (mode.equals("nearest") ? each[1].equals("contain") : !mode.equals("normal") && !mode.equals("contain")
                        && each[0].equals(mode)) {
                    parent = each[0];
                }
            }
            if (out.putIfAbsent(name, new Named(element, parent)) != null) duplicate = true;
            above.add(new String[] {name, mode});
        }
        // What lies in another scope is that scope's own to transition
        boolean other = element != scope && element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_SCOPE)
                == ViewTransitionScope.ALL;
        if (!other) {
            for (Object child : element.composedChildren()) {
                if (child instanceof UIElement each) collect(each, out, above);
            }
        }
        if (named) above.remove(above.size() - 1);
    }
}
