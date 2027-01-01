package com.crystalgui.ui.dom;

import com.crystalgui.style.animation.Animation;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.Locale;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.service.AnchoredPlacement;
import org.jetbrains.annotations.Nullable;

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
        /**
         * How it looks now, drawn again each frame while it runs. Null for the root unless a sheet styles its new
         * picture: it is then drawn where it lies.
         */
        @Nullable
        final CgKeptLayer live;
        /** The element the transition covers. */
        final boolean root;
        /** {@link #live}'s version when last asked. @see #newPicturesShown */
        long liveVersion;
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
                boolean root, boolean stylesRoot) {
            this.name = name;
            this.element = element;
            this.before = before;
            this.parent = parent;
            this.classes = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_CLASS);
            this.picture = before == null ? null : new CgKeptLayer().keep(true);
            this.live = root && !stylesRoot ? null : new CgKeptLayer().keep(true);
            this.root = root;
        }

        /** The element as it is now; during the capture, the one being photographed. */
        @Nullable
        public UIElement element() {
            return element;
        }

        /** Its {@code ::view-transition-group()} element, whose box is where it is drawn while the transition runs. */
        @Nullable
        public UIElement group() {
            return group;
        }

        /** The element the transition covers, drawn into {@link #live} in place of the screen. */
        public boolean isRoot() {
            return root;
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

    private static final AtomicLong SERIAL = new AtomicLong();
    private static final Name OVERLAY = Name.of("view-transition");

    /**
     * Whether {@code node} is a transition's {@code ::view-transition} element, which a scoped transition puts in its
     * scope while it runs: for a container that refuses other children.
     *
     * <pre>{@code
     * if (!(child instanceof WindowFrame) && !ViewTransition.isOverlay(child)) throw ...;
     * }</pre>
     */
    public static boolean isOverlay(UINode node) {
        return node instanceof UIElement element && element.hasClass("_vt-overlay");
    }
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
    /** This transition's groups, apart from another's running beside it. */
    private final String transitionClass = "_vtx-" + SERIAL.incrementAndGet();
    /** The groups' moves while it runs: a user-agent sheet, taken away when it ends. */
    @Nullable
    private StyleSheet moves;
    /** The new pictures' animations have been put on the transition's time. @see #align */
    private boolean aligned;
    /** The element it covers: the document, or one with {@code view-transition-scope: all}. */
    private final UIElement scope;
    private final Runnable update;
    private final Map<String, Capture> captures = new LinkedHashMap<>();
    private final UIElement overlay = new UIElement(OVERLAY);
    private State state = State.CAPTURING;
    private boolean captured;
    private boolean photographed;
    private int waited;
    /** How many frames the new pictures may take before the move goes on without one: an element that paints nothing. */
    private static final int NEW_PICTURE_FRAMES = 3;
    private int waitedForNew;
    /** The longest {@link #showNewOnce} holds the old pictures: something that never draws must not keep them. */
    private static final long NEW_READY_NANOS = 500_000_000L;
    @Nullable
    private BooleanSupplier newReady;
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
        document.scheduler().every(document, (delta, self) -> { if (!beforeStyle()) self.disconnect(); });
        document.scheduler().afterLayout(document, (delta, self) -> { if (!afterLayout()) self.disconnect(); });
    }

    /**
     * The old state, once the next frame's style and layout are done, as the web captures it: a class added just
     * before the call can be what names an element.
     */
    private void captureOld() {
        captured = true;
        Map<String, Named> before = named();
        duplicated = duplicate;
        if (duplicated) return;
        for (Map.Entry<String, Named> each : before.entrySet()) {
            UIElement element = each.getValue().element();
            AnchoredPlacement.Rect rect = AnchoredPlacement.anchorRectInRoot(element, document);
            if (rect != null) {
                captures.put(each.getKey(), capture(each.getKey(), element, rect, each.getValue().parent()));
            }
        }
    }

    /**
     * A root's new picture costs a surface the size of the screen, so it has one only where a sheet could style it: a
     * document's transition with a {@code ::view-transition-new()} rule for it.
     */
    private Capture capture(String name, UIElement element, @Nullable AnchoredPlacement.Rect before,
                            @Nullable String parent) {
        boolean root = element == scope;
        boolean styled = root && scope == document && document.styles()
                .stylesViewTransitionNew(name, element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_CLASS));
        return new Capture(name, element, before, parent, root, styled);
    }

    /** The {@code ::view-transition} element, which a picture of the root leaves out. */
    public UIElement overlay() {
        return overlay;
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

    /**
     * Keeps the old pictures up until {@code ready} answers true, for a new state that takes more than one frame to
     * draw. The move plays meanwhile. Half a second after the update what is there is shown, ready or not.
     *
     * <pre>{@code
     * ViewTransition transition = layer.startViewTransition(this::maximise);
     * transition.showNewOnce(() -> portal.drawnToSize());   // asked each frame, once the new picture was drawn
     * }</pre>
     */
    public void showNewOnce(BooleanSupplier ready) {
        newReady = ready;
    }

    public boolean isFinished() {
        return state == State.DONE;
    }

    /** What the painter has to photograph now, empty once it has. */
    public List<Capture> pending() {
        return state == State.CAPTURING && captured && !photographed ? new ArrayList<>(captures.values()) : List.of();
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
        // Once laid out, before they show: the painter draws them after the page, so one shown first would be empty
        if (state == State.SWAPPED && started != 0L) return swapped();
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
        // SWAPPED: updated, its new pictures not drawn until the next frame. The old ones stand in meanwhile, as the web
        // shows nothing of the new state before the transition is ready: shown, the element flashes at its end
        List<Capture> live = state == State.SWAPPED ? swapped() : liveCaptures();
        if (live.isEmpty()) return null;
        Set<Box> out = new HashSet<>();
        for (Capture capture : live) out.add(capture.element.box());
        return out;
    }

    /** The captures found again after the update, while their new pictures are still to come; the root is drawn live. */
    private List<Capture> swapped() {
        List<Capture> out = new ArrayList<>(captures.size());
        for (Capture capture : captures.values()) {
            if (capture.live != null && capture.element != null && capture.element.box() != null) out.add(capture);
        }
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
            // The old pictures stand in until the new ones are drawn; a document nothing paints has none to wait for
            boolean drawn = newPicturesDrawn();
            if (photographed && !drawn && waitedForNew++ < NEW_PICTURE_FRAMES) return true;
            if (photographed && drawn && newReady != null && !(newPicturesShown() & newReady.getAsBoolean())
                    && document.timeline().nanos() - started < NEW_READY_NANOS) return true;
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

    /**
     * Whether each new picture's last drawing is the one it shows. A layer keeps its picture before that while text is
     * missing from the new one, which would be the element as it was before it was ready.
     */
    private boolean newPicturesShown() {
        boolean all = true;
        for (Capture capture : swapped()) {
            long version = capture.live.version();
            if (version == capture.liveVersion) all = false;
            capture.liveVersion = version;
        }
        return all;
    }

    private boolean newPicturesDrawn() {
        for (Capture capture : swapped()) if (!capture.live.hasPicture()) return false;
        return true;
    }

    /** The group of {@code capture}, in the one it is nested in, or under {@code ::view-transition}. */
    private void group(Capture capture) {
        UIElement group = new UIElement(GROUP);
        group.addClass(transitionClass);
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
                "::view-transition-" + kind + "(" + capture.name + ")", event.elapsedTime())));
        element.addClass("_vt-" + capture.name);
        for (String name : capture.classes) element.addClass("_vtc-" + name);
    }

    private boolean afterLayout() {
        if (state == State.CAPTURING && !captured) {
            captureOld();
        } else if (state == State.SWAPPED && started == 0L) {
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
                    captures.put(each.getKey(), capture = capture(each.getKey(), element, null, each.getValue().parent()));
                }
                capture.element = element;
                capture.after = rect;
            }
            started = document.timeline().nanos();
            move();
        } else if (state == State.RUNNING) {
            if (!aligned) align();
            follow();
            // Over when nothing on its pseudo-elements still runs, as Chromium's
            if (!running()) {
                done = true;
                if (waitingFor == 0) finish();
            }
        }
        return state != State.DONE;
    }

    /**
     * Each group that moves gets its new place as its own style and an animation from where it was, as Chromium's
     * generated {@code -ua-view-transition-group-anim-<name>}: a user-agent sheet, so an author's {@code animation} on
     * the group replaces it, and its timing is the group's {@code animation-*}.
     */
    private void move() {
        StringBuilder css = new StringBuilder();
        for (Capture capture : captures.values()) {
            if (capture.group == null) continue;
            AnchoredPlacement.Rect to = capture.after != null ? capture.after : capture.before;
            if (to == null) continue;
            AnchoredPlacement.Rect end = place(capture, to, false);
            size(capture, capture.parent == null ? to : relative(to, captures.get(capture.parent), false));
            if (capture.before == null || capture.after == null) continue;
            AnchoredPlacement.Rect start = place(capture, capture.before, true);
            if (start.equals(end)) continue;
            // The transition's class in the name: two scoped transitions can run at once with the same names
            String name = "-ua-view-transition-group-anim-" + capture.name + "-" + transitionClass;
            css.append("@keyframes ").append(name).append(" { from {").append(" left: ").append(px(start.x()))
                    .append("; top: ").append(px(start.y())).append("; width: ").append(px(start.width()))
                    .append("; height: ").append(px(start.height())).append("; } }\n");
            css.append("view-transition-group.").append(transitionClass).append("._vt-").append(capture.name)
                    .append(" { animation-name: ").append(name).append("; }\n");
        }
        if (css.length() == 0) return;
        moves = StyleSheet.userAgent(css.toString(), "view transition");
        document.styles().addStylesheet(moves);
    }

    /** {@code rect} as {@code capture}'s group box has it: from its parent group's corner, else the scope's. */
    private AnchoredPlacement.Rect place(Capture capture, AnchoredPlacement.Rect rect, boolean before) {
        AnchoredPlacement.Rect in = relative(rect, capture.parent == null ? null : captures.get(capture.parent), before);
        return capture.parent == null ? inScope(in) : in;
    }

    private static String px(float value) {
        return String.format(Locale.ROOT, "%.3fpx", value);
    }

    /**
     * Each group ends where its element is now, not where it first was, as Chromium's: a scrollbar that goes a frame
     * after the update moves what is under it.
     */
    private void follow() {
        for (Capture capture : captures.values()) {
            if (capture.group == null || capture.after == null || capture.element == null || capture.element.box() == null) continue;
            AnchoredPlacement.Rect now = AnchoredPlacement.anchorRectInRoot(capture.element, document);
            if (now == null) continue;
            capture.after = now;
            size(capture, capture.parent == null ? now : relative(now, captures.get(capture.parent), false));
        }
    }

    /**
     * The new pictures' animations from the transition's start, with the others: every pseudo-element's runs from one
     * time, as Chromium's start together. A new picture can only be made the frame after the update, a frame late.
     */
    private void align() {
        aligned = true;
        double since = (document.timeline().nanos() - started) / 1e6;
        for (Capture capture : captures.values()) {
            if (capture.incoming == null) continue;
            for (Animation each : capture.incoming.getAnimations()) each.currentTime(since);
        }
    }

    /** Whether anything on the pseudo-elements still runs: paused counts, as on the web. */
    private boolean running() {
        return running(overlay);
    }

    private static boolean running(UIElement element) {
        for (Animation each : element.getAnimations()) {
            Animation.PlayState state = each.playState();
            if (state == Animation.PlayState.RUNNING
                    || state == Animation.PlayState.PAUSED) {
                return true;
            }
        }
        for (UINode child : element.children()) {
            if (child instanceof UIElement each && running(each)) return true;
        }
        return false;
    }

    private void finish() {
        if (state == State.DONE) return;
        state = State.DONE;
        if (moves != null) document.styles().removeStylesheet(moves);
        for (String each : states) scope.setState(each, false);
        for (Capture capture : captures.values()) {
            if (capture.picture != null) capture.picture.keep(false);
            if (capture.live != null) capture.live.keep(false);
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
    private static final Set<String> SHARED = ConcurrentHashMap.newKeySet();

    /** Says once a name why its transition doesn't run, as browsers do: the page only shows that nothing moved. */
    private static void shared(String name, UIElement first, UIElement second) {
        if (SHARED.size() < 256 && SHARED.add(name)) {
            CrystalGuiCore.LOGGER.warn("view-transition-name '{}' is on two elements at once, {} and {}, so the change isn't animated",
                    name, first, second);
        }
    }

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
            Named first = out.putIfAbsent(name, new Named(element, parent));
            if (first != null) {
                duplicate = true;
                shared(name, first.element(), element);
            }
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
