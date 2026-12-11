package com.crystalgui.ui.dom;

import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.service.AnchoredPlacement;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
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
 *   <li>Two elements with one name: the second is not named.</li>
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
        @Nullable
        final AnchoredPlacement.Rect before;
        @Nullable
        UIElement element;
        @Nullable
        AnchoredPlacement.Rect after;
        @Nullable
        UIElement group, incoming;

        Capture(String name, UIElement element, @Nullable AnchoredPlacement.Rect before) {
            this.name = name;
            this.element = element;
            this.before = before;
            this.classes = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_CLASS);
            this.picture = before == null ? null : new CgKeptLayer().keep(true);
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

    private static final Name OVERLAY = Name.of("view-transition");
    private static final Name GROUP = Name.of("view-transition-group");
    private static final Name NEW = Name.of("view-transition-new");

    /** Fired once, when the animation is over or was skipped. */
    public final Signal.Value<ViewTransition> onFinished = new Signal.Value<>();

    private final UIDocument document;
    private final Runnable update;
    private final Map<String, Capture> captures = new LinkedHashMap<>();
    private final UIElement overlay = new UIElement(OVERLAY);
    private State state = State.CAPTURING;
    private boolean photographed;
    private int waited;
    private long started;

    /** The states the document holds while this runs: {@code :active-view-transition} and its types'. */
    private final List<String> states = new ArrayList<>();

    ViewTransition(UIDocument document, Runnable update, String... types) {
        this.document = document;
        this.update = update;
        states.add("active-view-transition");
        for (String type : types) states.add("view-transition-type-" + type);
        for (String each : states) document.setState(each, true);
        for (Map.Entry<String, UIElement> each : named().entrySet()) {
            AnchoredPlacement.Rect rect = AnchoredPlacement.anchorRectInRoot(each.getValue(), document);
            if (rect != null) captures.put(each.getKey(), new Capture(each.getKey(), each.getValue(), rect));
        }
        document.animation().every(document, delta -> beforeStyle());
        document.animation().afterLayout(document, delta -> afterLayout());
    }

    /** Stops animating: the update still runs. */
    public void skipTransition() {
        if (state == State.CAPTURING) update.run();
        finish();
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

    private boolean beforeStyle() {
        if (state == State.CAPTURING) {
            // A document nothing paints, on a server or in a test, goes ahead without pictures
            if (!photographed && ++waited < 3) return true;
            update.run();
            for (Capture capture : captures.values()) {
                capture.element = null;
                group(capture);
            }
            document.append(overlay);
            document.promote(overlay);
            state = State.SWAPPED;
        } else if (state == State.SWAPPED && started != 0L) {
            for (Capture capture : captures.values()) {
                if (capture.after == null) continue;
                if (capture.group == null) group(capture);
                capture.incoming = new UIElement(NEW);
                dress(capture.incoming, capture);
                if (capture.before == null) capture.incoming.addClass("_vt-entering");
                capture.group.append(capture.incoming);
            }
            state = State.RUNNING;
        }
        return state != State.DONE;
    }

    private void group(Capture capture) {
        UIElement group = new UIElement(GROUP);
        dress(group, capture);
        AnchoredPlacement.Rect at = capture.before;
        if (at != null) {
            StyleGroup.inlinePipeline(group.getStyle().getLayoutGroup(),
                    l -> l.left(at.x()).top(at.y()).width(at.width()).height(at.height()));
            Old old = new Old(capture.picture);
            dress(old, capture);
            group.append(old);
        }
        capture.group = group;
        overlay.append(group);
    }

    private static void dress(UIElement element, Capture capture) {
        element.addClass("_vt-" + capture.name);
        for (String name : capture.classes) element.addClass("_vtc-" + name);
    }

    private boolean afterLayout() {
        if (state == State.SWAPPED && started == 0L) {
            for (Map.Entry<String, UIElement> each : named().entrySet()) {
                AnchoredPlacement.Rect rect = AnchoredPlacement.anchorRectInRoot(each.getValue(), document);
                if (rect == null) continue;
                Capture capture = captures.get(each.getKey());
                if (capture == null) {
                    captures.put(each.getKey(), capture = new Capture(each.getKey(), each.getValue(), null));
                }
                capture.element = each.getValue();
                capture.after = rect;
            }
            started = TransitionEngine.now();
            // Already where it was, so the frame of the update does not show it where it is going
            place(0L);
        } else if (state == State.RUNNING) {
            long elapsed = TransitionEngine.now() - started;
            if (place(elapsed)) finish();
        } else if (state == State.SWAPPED) {
            place(0L);
        }
        return state != State.DONE;
    }

    /** Everything where it is {@code elapsed} nanoseconds in; true once every part is done. */
    private boolean place(long elapsed) {
        boolean done = true;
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
            if (group != null && group.box() != null && capture.before != null) move(group.box(), capture.before, now);
            Box live = capture.element == null ? null : capture.element.box();
            // The root is the whole surface: it fades, and never moves
            if (live == null || capture.element == document) continue;
            move(live, to, now);
            UIElement incoming = capture.incoming;
            if (incoming != null) {
                float opacity = incoming.computedStyle().get(StylePropertyRegistry.OPACITY);
                live.setOpacity(opacity < 1f ? opacity : null);
            } else if (capture.before == null) {
                live.setOpacity(0f);
            }
        }
        return done;
    }

    /** Draws {@code box}, laid out at {@code laid}, over {@code shown}. */
    private static void move(Box box, AnchoredPlacement.Rect laid, AnchoredPlacement.Rect shown) {
        float dx = shown.x() - laid.x(), dy = shown.y() - laid.y();
        float sx = laid.width() > 0f ? shown.width() / laid.width() : 1f;
        float sy = laid.height() > 0f ? shown.height() / laid.height() : 1f;
        box.setTransformOrigin(0f, 0f);
        box.setTransform(Transform.of(Transform.Op.translate(LengthPercent.px(dx), LengthPercent.px(dy)),
                Transform.Op.scale(sx, sy)));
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
        for (String each : states) document.setState(each, false);
        for (Capture capture : captures.values()) {
            if (capture.picture != null) capture.picture.keep(false);
            Box live = capture.element == null ? null : capture.element.box();
            if (live == null || capture.element == document) continue;
            live.setTransform(null);
            live.setTransformOrigin(null, null);
            live.setOpacity(null);
        }
        if (overlay.parent() != null) {
            document.demote(overlay);
            document.remove(overlay);
        }
        document.finished(this);
        onFinished.emit(this);
    }

    /** What has a {@code view-transition-name} and a box now, the first of each name. */
    private Map<String, UIElement> named() {
        Map<String, UIElement> out = new LinkedHashMap<>();
        collect(document, out);
        return out;
    }

    /** The names this transition made up for elements that are followed by themselves. */
    private final Map<UIElement, Integer> matched = new IdentityHashMap<>();

    private void collect(UIElement element, Map<String, UIElement> out) {
        if (element == overlay || element.box() == null) return;
        String name = element.computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_NAME);
        if (name.equals("auto") && !element.getId().isEmpty()) name = element.getId();
        else if (name.equals("auto") || name.equals("match-element")) {
            name = "match-element-" + matched.computeIfAbsent(element, each -> matched.size());
        }
        if (!name.equals("none")) out.putIfAbsent(name, element);
        for (Object child : element.composedChildren()) {
            if (child instanceof UIElement each) collect(each, out);
        }
    }
}
