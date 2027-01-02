package com.crystalgui.ui.dom;

import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import java.util.Arrays;
import com.crystalgui.ui.box.ScrollStates;
import com.crystalgui.ui.box.ScrollTimelines;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.property.visual.BackgroundAttachment;
import com.crystalgui.style.property.visual.ContainerType;
import com.crystalgui.ui.box.ScrollState;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.visual.text.CounterChanges;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.ScrollTimeline;
import com.crystalgui.style.animation.Timeline;
import com.crystalgui.style.animation.ViewTimeline;
import com.crystalgui.style.transition.TransitionEvent;
import com.crystalgui.style.transition.ViewTransitionScope;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.style.animation.AnimationPhase;
import java.util.Locale;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.contract.SlotBindings;
import com.crystalgui.ui.contract.State;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.Resize;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.LayoutGroup;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.ElementStyle;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.StyleScope;
import com.crystalgui.style.invalidation.InvalidationReach;
import com.crystalgui.style.invalidation.InvalidationSet;
import com.crystalgui.style.invalidation.UpReach;
import com.crystalgui.style.invalidation.UpReaches;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.compat.WebCompat;
import dev.vfyjxf.taffy.style.TaffyPosition;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.ui.event.EventListenerGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.event.EventTarget;
import com.crystalgui.ui.event.UIEvent;
import com.crystalgui.ui.event.FocusEvent;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.Input;
import com.crystalgui.ui.input.keymap.KeyStroke;
import com.crystalgui.style.property.visual.OverscrollBehavior;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.input.KeyClaim;

import java.util.Collection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.EnumMap;
import com.crystalgui.style.PseudoClasses;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.style.theme.ResolvedTheme;
import org.joml.Vector2f;

/**
 * A node of the new engine's tree: <b>identity, attributes, children, a shadow root, events</b> — and
 * nothing else.
 *
 * <p>No geometry, no layout id, no world matrix, no scroll offset, no keymap, no settings, no network
 * field, no internal flag. What is about being on screen belongs to a {@code Box}; what is about
 * style belongs to the style pass; what a peer needs is read from outside through the seam. The old
 * {@code UIElement} carried all of it in 3,571 lines and 22 concern sections (audit §1), and the
 * three-tree design (§12) is the decision not to.</p>
 *
 * <h3>Two trees in one</h3>
 *
 * <p>The <b>light tree</b> is {@link #parent()} and {@link #children()}: what authors build, what the
 * codec describes and what the mirror observes. A composite builds its parts into a
 * {@link #attachShadow() shadow root} instead, and its content is placed in the shadow tree's
 * {@link UISlot}s. The <b>composed tree</b> — {@link #composedParent()}, {@link #composedChildren()} —
 * is light and shadow flattened through the slots, and is what layout, paint and hit-testing walk.
 * Nothing inside a shadow tree is ever described or observed; nothing outside it can reach in with a
 * selector. {@code describedChildren}, {@code markAsInternal} and the rest of the internal-child
 * machinery have no counterpart.</p>
 *
 * <h3>Mutation</h3>
 *
 * <p>{@link #append}, {@link #insertAt}, {@link #remove}, {@link #moveTo} and {@link #attachShadow} are
 * the structural entries; {@link #setId}, the class methods and {@link #set} are the attribute
 * entries. Every one asserts the document's frame thread, reports to the observer synchronously, and
 * queues lifecycle callbacks on the document to run <em>after</em> the mutation completes — never
 * during it. A mutation attempted from inside an observer notification is refused; one from inside a
 * lifecycle callback is an ordinary new mutation. A reparent is one {@code moved}, which the old tree
 * could not spell (M2).</p>
 */
public class UIElement extends UINode implements EventTarget, Styleable {
    
    /**
     * A plain container — the {@code <div>} of this engine, and what the no-argument constructor
     * makes.
     *
     * <p>Named {@code element} rather than {@code node} because it is what a <em>stylesheet</em>
     * writes: this is the tag a type selector matches, and {@code element { }} is the rule an author
     * means. The Java type is a node because a document and a shadow root are ones too.</p>
     */
    public static final Name NAME = Name.of("element");

    private String id = "";

    /** The box tree's hook: this node's own box, or null when it has none (5.3). */
    @Nullable
    private Box box;
    private final Set<String> classes = new LinkedHashSet<>();
    private final Set<String> classesView = Collections.unmodifiableSet(classes);
    private final Map<Attribute<?>, Object> attributes = new HashMap<>();
    /** {@link Attribute#SCROLL_EXEMPT}, which composing and painting ask of every box. */
    private boolean scrollExempt;


    private float scrollLeft;
    private float scrollTop;
    @Nullable
    private ScrollState scrollState;

    /** The cascade's store for this node, created on first use. */
    @Nullable
    private ElementStyle style;
    /** Interaction state the services set and the pseudo-classes read. Not attributes: nobody authors these. */
    private boolean hovered;
    private boolean pressed;
    private boolean focused;
    private boolean focusVisible;
    private boolean focusWithin;

    /** The listener groups, one per event type, created on first use. */
    public final EventListenerGroup.Map<UIElement> events = new EventListenerGroup.Map<>(this);

    // ── The pre-bound groups ─────────────────────────────────────────────────
    //
    // The same sixteen fields UIElement declares, with the same names, because 82 call sites across
    // the widget layer read them (`.onMouseDown` alone is 53) and every one kept is a site the M6
    // codemod never has to touch. A field is also how a reader finds out what a node can be told:
    // `events.getGroup(MouseEvent.Down.class)` is discoverable only if you already know the answer.

    public final EventListenerGroup<UIElement, MouseEvent.Down> onMouseDown = events.getGroup(MouseEvent.Down.class);
    public final EventListenerGroup<UIElement, MouseEvent.Up> onMouseUp = events.getGroup(MouseEvent.Up.class);
    public final EventListenerGroup<UIElement, MouseEvent.Scroll> onMouseScroll = events.getGroup(MouseEvent.Scroll.class);

    /**
     * A CSS animation of this element started, began another iteration or ended.
     *
     * <pre>{@code
     * toast.onAnimation.connect(event -> {
     *     if (event.phase() == AnimationPhase.END) toast.removeSelf();
     * });
     * }</pre>
     */
    public final Signal.Value<AnimationEvent> onAnimation = new Signal.Value<>();

    @Override
    public void animationEvent(String name, AnimationPhase phase, double elapsedTime) {
        UIElement origin = pseudoOrigin();
        if (origin != null) origin.onAnimation.emit(new AnimationEvent(name, phase, generatedName(), elapsedTime));
        else onAnimation.emit(new AnimationEvent(name, phase, null, elapsedTime));
    }

    /** The element this {@code ::before}, {@code ::after} or {@code ::marker} says its events on, as the web does. */
    @Nullable
    private UIElement pseudoOrigin() {
        return generatedFor() instanceof UIElement origin && (generatedName().equals("::before")
                || generatedName().equals("::after") || generatedName().equals("::marker")) ? origin : null;
    }

    /**
     * Animates this element from Java, as the web's {@code element.animate()}: the keyframes over the timing, running at once.
     *
     * <pre>{@code
     * card.animate(List.of(Keyframe.at(0).set("opacity", "0"), Keyframe.at(1).set("opacity", "1")), EffectTiming.of(300));
     * card.animate(List.of(Keyframe.of().set("transform", "scale(1.1)")), EffectTiming.of(600).iterations(Double.POSITIVE_INFINITY)
     *         .direction(EffectTiming.Direction.ALTERNATE));
     * }</pre>
     *
     * <p>It plays after the CSS animations, so it wins a property both move. With no fill it leaves nothing behind when it ends.</p>
     *
     * <p>Before the element is in a document, as in a page's constructor, it waits: it plays as the element is first
     * shown.</p>
     */
    public Animation animate(List<Keyframe> keyframes, EffectTiming timing) {
        return animate(new KeyframeEffect(this, keyframes, timing));
    }

    /** As {@link #animate(List, EffectTiming)}, once over {@code ms} milliseconds. */
    public Animation animate(List<Keyframe> keyframes, double ms) {
        return animate(keyframes, EffectTiming.of(ms));
    }

    /**
     * As {@link #animate(List, EffectTiming)}, once over {@code ms} milliseconds, its keyframes one after another.
     *
     * <pre>{@code
     * count.animate(600, Keyframe.at(0).set("color", "gold"), Keyframe.at(1).set("color", "white"));
     * }</pre>
     */
    public Animation animate(double ms, Keyframe... keyframes) {
        return animate(Arrays.asList(keyframes), EffectTiming.of(ms));
    }

    /**
     * As {@link #animate(List, EffectTiming)}, for an effect already made: on its target, or the pseudo-element it
     * names ({@link KeyframeEffect#pseudoElement()}).
     */
    public Animation animate(KeyframeEffect effect) {
        return animate(effect, AnimationTimeline.AUTO);
    }

    /**
     * As {@link #animate(KeyframeEffect)}, its progress following {@code timeline}: a {@link ScrollTimeline} or
     * {@link ViewTimeline} made from Java, or the document's clock.
     *
     * <pre>{@code
     * bar.animate(new KeyframeEffect(bar, grow, EffectTiming.of(1)), new ScrollTimeline(list, AnimationTimeline.Axis.BLOCK));
     * }</pre>
     */
    public Animation animate(KeyframeEffect effect, Timeline timeline) {
        return timeline.adopt(animate(effect, timeline.spec()));
    }

    private Animation animate(KeyframeEffect effect, AnimationTimeline timeline) {
        UIDocument owner = document();
        if (owner != null) return owner.styles().animate(effect.effectTarget(), effect, timeline);
        Animation waiting = new Animation(effect, timeline);
        waiting.play();
        return waiting;
    }

    /**
     * The CSS animation {@code name} on this element: what {@code @keyframes} calls it.
     *
     * <pre>{@code
     * ball.getAnimation("run").pause();
     * ball.getAnimation("run").currentTime(1200);
     * }</pre>
     *
     * <ul>
     *   <li>One that's over is still found, so {@code play()} replays it.</li>
     *   <li>Where the element does not play it now, an idle one that shows nothing whatever is asked of it, never null.</li>
     *   <li>A name no {@code @keyframes} has is said once in the log.</li>
     *   <li>Ask for it each time: the CSS can start another by that name.</li>
     * </ul>
     */
    public Animation getAnimation(String name) {
        List<Animation> all = heldAnimations();
        for (int i = all.size() - 1; i >= 0; i--) {
            if (name.equals(all.get(i).animationName())) return all.get(i);
        }
        UIDocument owner = document();
        if (owner != null && owner.styles().keyframes(name) == null) owner.styles().animations().unknownKeyframes(this, name);
        return Animation.idle(this);
    }

    /**
     * As {@link #getAnimations()}, for {@code "::before"}, {@code "::after"} or {@code "::marker"} of this element.
     *
     * @throws IllegalArgumentException for what is no pseudo-element's name
     */
    public List<Animation> getAnimations(String pseudoElement) {
        if (pseudoElement.equals(":before") || pseudoElement.equals(":after")) pseudoElement = ":" + pseudoElement;
        if (!pseudoElement.startsWith("::")) throw new IllegalArgumentException("Not a pseudo-element: '" + pseudoElement + "'");
        for (Object child : composedChildren()) {
            if (child instanceof UIElement made && made.generatedFor() == this && pseudoElement.equals(made.generatedName())) {
                return made.getAnimations();
            }
        }
        return List.of();
    }

    /**
     * Where this element's middle is, in {@code other}'s own pixels from its top-left corner: what it takes to send one
     * element to another.
     *
     * <pre>{@code
     * Vector2f from = item.centreIn(page), to = bag.centreIn(page);
     * copy.animate(450, Keyframe.at(1).set("translate", (to.x - from.x) + "px " + (to.y - from.y) + "px"));
     * }</pre>
     *
     * <p>{@code (0, 0)} until both have been laid out: ask in a press or later, never in a constructor.</p>
     */
    public Vector2f centreIn(UIElement other) {
        return Box.centreIn(box(), other.box());
    }

    /** Its own animations with the finished ones that show nothing, which {@link #getAnimations()} leaves out. */
    protected final List<Animation> heldAnimations() {
        UIDocument owner = document();
        return owner == null ? List.of() : owner.styles().everyAnimationOf(this);
    }

    /**
     * The animations on this element still playing, waiting or filling, in the web's order: transitions, CSS
     * animations, then those made from Java. One that's over and shows nothing isn't in it, as on the web.
     */
    public List<Animation> getAnimations() {
        return getAnimations(false);
    }

    /**
     * As {@link #getAnimations()}; {@code subtree} adds those on everything inside, {@code ::before} and {@code ::after}
     * included: transitions and CSS animations in tree order, then Java's in the order they were made. As on the web it
     * stops at a shadow tree, whose {@link ShadowRoot#getAnimations()} has its own.
     */
    public List<Animation> getAnimations(boolean subtree) {
        UIDocument owner = document();
        if (owner != null) owner.styles().animations().sync(this);
        List<Animation> out = new ArrayList<>();
        collectAnimations(out, subtree, false);
        if (subtree) {
            out.sort(Animation.COMPOSITE_ORDER);
            orderByOwner(out);
        }
        return out;
    }

    /** {@code getAnimations(true)} with what is in shadow trees too: what a widget waits on for its own parts. */
    protected List<Animation> getAnimationsWithParts() {
        List<Animation> out = new ArrayList<>();
        collectAnimations(out, true, true);
        out.sort(Animation.COMPOSITE_ORDER);
        return out;
    }

    /** CSS animations in the tree order of the elements that made them, where an effect has moved one off its own. */
    private void orderByOwner(List<Animation> out) {
        boolean moved = false;
        for (Animation each : out) moved |= each.owningElement() != null && each.owningElement() != each.target();
        if (!moved) return;
        Map<Object, Integer> order = new IdentityHashMap<>();
        treeOrder(order);
        out.sort(Animation.COMPOSITE_ORDER.thenComparingInt(each -> order.getOrDefault(each.owningElement(), 0)));
    }

    @Override
    public void treeOrder(Map<Object, Integer> into) {
        into.put(this, into.size());
        // As the web composites them: ::marker, ::before and ::after, ahead of the children
        for (String pseudo : new String[] {"::marker", "::before", "::after"}) {
            for (Object child : composedChildren()) {
                if (child instanceof UIElement made && made.generatedFor() == this && pseudo.equals(made.generatedName())) {
                    made.treeOrder(into);
                }
            }
        }
        for (Object child : composedChildren()) {
            if (child instanceof UIElement made && made.generatedFor() == this) {
                if (!into.containsKey(made)) made.treeOrder(into);
            }
        }
        for (UINode child : children()) {
            if (child instanceof UIElement each) each.treeOrder(into);
        }
    }

    private void collectAnimations(List<Animation> out, boolean subtree, boolean shadows) {
        UIDocument owner = document();
        if (owner == null) return;
        out.addAll(owner.styles().animationsOf(this));
        if (!subtree) return;
        if (shadows) {
            for (Object child : composedChildren()) {
                if (child instanceof UIElement each) each.collectAnimations(out, true, true);
            }
            return;
        }
        for (Object child : composedChildren()) {
            if (child instanceof UIElement made && made.generatedFor() == this) made.collectAnimations(out, true, false);
        }
        for (UINode child : children()) {
            if (child instanceof UIElement each) each.collectAnimations(out, true, false);
        }
    }

    /**
     * Runs {@code update} and animates what it changed inside this element only, which needs
     * {@code view-transition-scope: all}. The document's transition and other elements' are not touched.
     *
     * <pre>{@code
     * panel.generalStyle(g -> g.set(StylePropertyRegistry.VIEW_TRANSITION_SCOPE, ViewTransitionScope.ALL));   // or CSS
     * panel.startViewTransition(() -> list.insertAt(0, row));
     * }</pre>
     *
     * @throws IllegalStateException when the element is not a scope, or is not in a document
     */
    public ViewTransition startViewTransition(Runnable update, String... types) {
        UIDocument owner = document();
        if (owner == null) throw new IllegalStateException("<" + name + "> is not in a document");
        if (computedStyle().get(StylePropertyRegistry.VIEW_TRANSITION_SCOPE) != ViewTransitionScope.ALL) {
            throw new IllegalStateException("<" + name + "> has no view-transition-scope: all, so it has no transitions of its own");
        }
        return owner.startViewTransition(this, update, types);
    }

    /** The view transition running inside this element, or null. */
    @Nullable
    public ViewTransition activeViewTransition() {
        UIDocument owner = document();
        return owner == null ? null : owner.viewTransitionOn(this);
    }

    /**
     * Fires as each {@code transition} on this element is created, begins, ends or is cancelled: CSS's
     * {@code transitionrun}, {@code transitionstart}, {@code transitionend} and {@code transitioncancel}.
     *
     * <pre>{@code
     * panel.onTransition.connect(event -> {
     *     if (event.phase() == TransitionPhase.END && event.property().equals("opacity")) panel.removeSelf();
     * });
     * }</pre>
     */
    public final Signal.Value<TransitionEvent> onTransition = new Signal.Value<>();

    @Override
    public void transitionEvent(String property, TransitionPhase phase, double elapsedTime) {
        UIElement origin = pseudoOrigin();
        if (origin != null) origin.onTransition.emit(new TransitionEvent(property, phase, generatedName(), elapsedTime));
        else onTransition.emit(new TransitionEvent(property, phase, null, elapsedTime));
    }

    @Override
    public double[] viewOffsets(AnimationTimeline timeline) {
        return ScrollTimelines.viewOffsets(this, timeline);
    }

    @Override
    public double edgeProgress(AnimationTimeline timeline, AnimationRange range, AnimationRange.Edge edge) {
        return ScrollTimelines.edgeProgress(this, timeline, range, edge);
    }

    @Override
    public boolean canPlayOnCompositor() {
        Box box = box();
        // Inside a kept picture it lands in that picture, which the compositor moves whole or not at all
        if (box == null || box.insideKeptSurface()) return false;
        // What the compositor's matrix, about the border box's origin, cannot say: Chromium's
        // kTransformRelatedPropertyCannotBeAcceleratedOnTarget
        ComputedStyle style = computedStyle();
        return style.get(StylePropertyRegistry.OFFSET_PATH).isNone() && !style.get(StylePropertyRegistry.TRANSFORM_BOX).isContent()
                && style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_Z) == 0f;
    }

    @Override
    public boolean laidOut() {
        return box() != null;
    }

    @Override
    public void compositorChanged() {
        Box box = box();
        if (box == null) return;
        // Under a movable node for the animation's life, or back out of it: one recording each way
        box.reclassify();
        Box host = box.host();
        (host != null ? host : box).requestRepaint();
    }

    @Override
    public double timelineProgress(AnimationTimeline timeline, AnimationRange range) {
        return ScrollTimelines.progress(this, timeline, range);
    }

    @Override
    public int triggerState(String name, boolean wasActive) {
        return ScrollTimelines.trigger(this, name, wasActive);
    }

    public final EventListenerGroup<UIElement, MouseEvent.Move> onMouseMove = events.getGroup(MouseEvent.Move.class);
    public final EventListenerGroup<UIElement, MouseEvent.Enter> onMouseEnter = events.getGroup(MouseEvent.Enter.class);
    public final EventListenerGroup<UIElement, MouseEvent.Leave> onMouseLeave = events.getGroup(MouseEvent.Leave.class);

    public final EventListenerGroup<UIElement, KeyboardEvent.Down> onKeyDown = events.getGroup(KeyboardEvent.Down.class);
    public final EventListenerGroup<UIElement, KeyboardEvent.Up> onKeyUp = events.getGroup(KeyboardEvent.Up.class);

    public final EventListenerGroup<UIElement, DragEvent.Enter> onDragEnter = events.getGroup(DragEvent.Enter.class);
    public final EventListenerGroup<UIElement, DragEvent.Leave> onDragLeave = events.getGroup(DragEvent.Leave.class);
    public final EventListenerGroup<UIElement, DragEvent.Over> onDragOver = events.getGroup(DragEvent.Over.class);
    public final EventListenerGroup<UIElement, DragEvent.Drop> onDrop = events.getGroup(DragEvent.Drop.class);
    public final EventListenerGroup<UIElement, DragEvent.Cancel> onDragCancel = events.getGroup(DragEvent.Cancel.class);

    public final EventListenerGroup<UIElement, FocusEvent.Focus> onFocus = events.getGroup(FocusEvent.Focus.class);
    public final EventListenerGroup<UIElement, FocusEvent.Blur> onBlur = events.getGroup(FocusEvent.Blur.class);

    public UIElement() {
        this(NAME);
    }

    public UIElement(Name name) {
        super(name);
    }

    // ── The fluent tree writers, narrowed ────────────────────────────────────
    //
    // COVARIANT OVERRIDES, and they exist for one reason: 198 call sites chain off `append`. The
    // base does the work and answers a node, because a shadow root appends too; an element's own
    // append answers an element, so `panel.append(a).append(b)` still reads as it always did. Java
    // dispatches the base's internal `insertAt` call virtually, so a widget that overrides insertAt
    // is still the one that runs.

    @Override
    public UIElement append(UIElement child) {
        super.append(child);
        return this;
    }

    @Override
    public UIElement append(UIElement... nodes) {
        super.append(nodes);
        return this;
    }

    @Override
    public UIElement insertAt(int index, UIElement child) {
        super.insertAt(index, child);
        return this;
    }

    /**
     * Moves this node under {@code newParent} at {@code index} — one {@code moved} on the wire, the
     * instance and everything it holds intact.
     *
     * <p>The index is read <b>after</b> this node is taken out of its current position, which is the
     * only reading under which "move it to position 2" means the same thing from either side. A node
     * with no parent is inserted rather than moved. Crossing a shadow boundary is a {@code removed} or
     * an {@code inserted} as seen from the light tree, because that is what the light tree saw.</p>
     */
    public UIElement moveTo(UINode newParent, int index) {
        Objects.requireNonNull(newParent, "parent");
        if (parent == null) {
            newParent.insertAt(index, this);
            return this;
        }
        newParent.refuseAsChild(this);
        // From a tree that isn't in a document, the new one has to settle it: its slots are assigned then
        Mutation m = (document != null ? this : newParent).beginMutation("moving <" + name + ">");
        try {
            UINode old = parent;
            TreeObserver<UIElement> before = observer;
            UIDocument oldDocument = document;
            int was = old.children.indexOf(this);
            old.children.remove(was);
            old.childMoved(this, was, false);
            int at = clampIndex(index, newParent.children.size());
            newParent.children.add(at, this);
            newParent.childMoved(this, at, true);
            parent = newParent;
            inheritanceMoved();
            UIDocument newDocument = newParent.document();
            if (oldDocument != newDocument) {
                if (oldDocument != null) detachedKeepingParent();
                attachedTo(newParent);
            } else {
                relinked(newParent);
                // What matches, which sheets reach it and what it inherits all come from its parents. In its shadow
                // trees too, as a scope can end between the old parent and the new.
                if (document != null) {
                    for (UIElement node : UIDocument.nodesIn(this)) {
                        // A reorder stops what runs, as on the web, and matches nothing
                        if (old == newParent) {
                            document.styles().animations().cancelTransitions(node);
                            continue;
                        }
                        document.styles().onElementMoved(node);
                        document.styles().markDirty(node);
                        if (node instanceof UISlot slot) slot.markSlotted(document.styles());
                    }
                }
            }
            slotsChanged(old);
            slotsChanged(newParent);
            if (oldDocument != null && oldDocument != document) oldDocument.fireStructureChanged();
            structureChanged();
            TreeObserver<UIElement> after = observer;
            UIElement self = this;
            UIElement into = newParent.asElement();
            if (before != null && after == before && into != null) {
                m.observe(() -> TreeObserver.Dispatch.moved(before, self, into, at));
            } else {
                UIElement from = old.asElement();
                if (before != null && from != null) {
                    m.observe(() -> TreeObserver.Dispatch.removed(before, self, from));
                }
                if (after != null && into != null) reportInserted(self, into, at, m);
            }
        } finally {
            m.end();
        }
        return this;
    }

    public final void removeSelf() {
        if (parent != null) parent.remove(this);
    }

    // ── Exiting: a removal that waits for the element's exit animations ──────────────────────────────────────

    /** {@code :state(exiting)}, which the element holds while it plays its exit. */
    private static final String EXITING = "exiting";
    private boolean exitOnRemove;
    @Nullable
    private Connection exit;
    private boolean inertBeforeExit;
    /** In the removal its exit ends with: {@link #startsExit} lets it go. */
    private boolean leaving;

    /**
     * Lets {@link #remove} wait for this element's exit animations before it leaves the tree, as Framer Motion's
     * {@code AnimatePresence}: on removal it holds {@code :state(exiting)}, which the stylesheet animates, and is inert:
     * no pointer, no keys, and focus leaves it; once nothing with an end runs on it or inside it, it goes.
     *
     * <pre>{@code
     * toast.exitOnRemove(true);
     * // .toast:state(exiting) { animation: toast-out 200ms ease-in forwards; }
     * toast.removeSelf();                          // fades out, then leaves
     * }</pre>
     *
     * An exit from Java is an animation started before the removal:
     *
     * <pre>{@code
     * card.animate(List.of(Keyframe.at(1).set("opacity", "0")), EffectTiming.of(250));
     * card.removeSelf();                           // leaves when the fade ends
     * }</pre>
     *
     * <ul>
     *   <li>Added back while it exits, it stays: the exit is cancelled.</li>
     *   <li>Its parent leaving takes it at once: only the element removed plays its exit.</li>
     *   <li>Nothing animating on removal: it leaves after the next frame's style pass.</li>
     *   <li>An animation that repeats for ever does not hold it.</li>
     * </ul>
     */
    public UIElement exitOnRemove(boolean on) {
        exitOnRemove = on;
        return this;
    }

    /** Whether it is playing its exit: removed, and still in the tree until its exit animations end. */
    public final boolean isExiting() {
        return exit != null;
    }

    /** Starts its exit where {@link #exitOnRemove} asked for one; whether it did, or one was already running. */
    boolean startsExit() {
        UIDocument document = document();
        if (!exitOnRemove || leaving || document == null) return false;
        if (exit != null) return true;
        // Inert, as Focus and hit-testing both read it, and focus leaves it as a removal's would
        inertBeforeExit = get(Attribute.INERT);
        setInert(true);
        document.focus().forget(this);
        // Everything with an end inside it holds an exit, an animation Java started before the removal too
        exit = playState(EXITING, this::finishExit, true);
        return true;
    }

    /**
     * Holds {@code :state(name)} on this element and runs {@code done} once the animations it started have ended, on it
     * or inside it: the stylesheet decides what the state plays, Java only what follows it.
     *
     * <pre>{@code
     * // window:state(closing) { animation: window-close 200ms ease-out both; }
     * Connection closing = frame.playState("closing", frame::destroy);
     * closing.disconnect();      // stopped: the state goes and done does not run
     * }</pre>
     *
     * A motion that holds its end, until something else takes over:
     *
     * <pre>{@code
     * Connection leaving = bar.playState("leaving", () -> {});   // stays at its end, with its state, once done
     * leaving.disconnect();                                      // back at rest
     * }</pre>
     *
     * <ul>
     *   <li>The state stays once done, so a {@code both}-filled end holds, until the connection is disconnected.</li>
     *   <li>Nothing animating once a style pass has seen it: done runs that frame, so a theme with no motion still
     *       gets its continuation.</li>
     *   <li>Only what the state started holds it: an animation already running inside it, or one that repeats for
     *       ever, does not.</li>
     *   <li>Off a document, done runs at once and nothing is held. Its wait goes with the element, as a hook does.</li>
     * </ul>
     */
    public Connection playState(String name, @Nullable Runnable done) {
        return playState(name, done, false);
    }

    /** As {@link #playState(String, Runnable)}; with {@code everything}, waits on whatever with an end runs inside it. */
    private Connection playState(String name, @Nullable Runnable done, boolean everything) {
        UIDocument document = document();
        if (document == null) {
            if (done != null) done.run();
            return Connection.DISCONNECTED;
        }
        // What already plays inside it is not the state's: a window's own content animating does not hold its close
        Set<Animation> before = everything ? null : Collections.newSetFromMap(new IdentityHashMap<>());
        if (before != null) before.addAll(getAnimationsWithParts());
        setState(name, true);
        List<Animation> started = new ArrayList<>();
        int[] ticks = {0};
        boolean[] ran = {false};
        // THE WAIT OUTLIVES A DETACH, and is taken up again on the way back: a desktop put away takes its windows out of
        // the tree, and a window closing then must still be destroyed
        Connection waiting = whileConnected(() -> ran[0] ? Connection.DISCONNECTED
                : document().scheduler().every(this, (delta, self) -> {
            // Hooks run before the frame's style pass: the second tick is the first after one has seen the state, so
            // its animations have started
            if (++ticks[0] == 1) return;
            if (ticks[0] == 2 && before != null) {
                for (Animation each : getAnimationsWithParts()) if (!before.contains(each)) started.add(each);
            }
            if (before == null ? animationsPlaying() : anyPlaying(started)) return;
            self.disconnect();
            ran[0] = true;
            if (done != null) done.run();
        }));
        return () -> {
            waiting.disconnect();
            setState(name, false);
        };
    }

    /** Back as it was before its exit began. */
    void cancelExit() {
        if (exit == null) return;
        Connection was = exit;
        exit = null;
        was.disconnect();
        setInert(inertBeforeExit);
    }

    /** Its exit is over: it leaves the tree. */
    void finishExit() {
        if (exit == null) return;
        cancelExit();
        UINode from = parent;
        if (from == null) return;
        // Through remove(), so a container that keeps its own list of children hears of it
        leaving = true;
        try {
            from.remove(this);
        } finally {
            leaving = false;
        }
    }

    /** Running, towards an end it will reach: an endless one holds nothing up. */
    private static boolean playsToAnEnd(Animation animation) {
        if (animation.playState() != Animation.PlayState.RUNNING || animation.overallProgress() == null) return false;
        // Zero for one with no end on the clock, as the web answers, so the end is asked for too
        return animation.timeline().kind() != AnimationTimeline.Kind.AUTO
                || animation.effect().computedTiming().endTime() < Double.POSITIVE_INFINITY;
    }

    private static boolean anyPlaying(List<Animation> animations) {
        for (int i = 0; i < animations.size(); i++) {
            if (playsToAnEnd(animations.get(i))) return true;
        }
        return false;
    }

    private boolean animationsPlaying() {
        for (Animation each : getAnimationsWithParts()) {
            if (playsToAnEnd(each)) return true;
        }
        return false;
    }

    @Override
    public UIElement setOnlyChild(@Nullable UIElement wanted) {
        super.setOnlyChild(wanted);
        return this;
    }

    /** This node and every composed descendant, depth-first, parents before children. */
    public final Iterable<UIElement> composedSubtree() {
        return () -> new Iterator<UIElement>() {
            private final Deque<UIElement> pending = new ArrayDeque<>();

            {
                pending.push(UIElement.this);
            }

            private void push(UIElement node) {
                List<UIElement> kids = node.composedChildren();
                for (int i = kids.size() - 1; i >= 0; i--) pending.push(kids.get(i));
            }

            @Override
            public boolean hasNext() {
                return !pending.isEmpty();
            }

            @Override
            public UIElement next() {
                if (pending.isEmpty()) throw new NoSuchElementException();
                UIElement next = pending.pop();
                push(next);
                return next;
            }
        };
    }

    // ── Identity ─────────────────────────────────────────────────────────────


    public final String id() {
        return id;
    }

    public UIElement setId(String id) {
        String value = id == null ? "" : id;
        if (value.equals(this.id)) return this;
        Mutation m = beginMutation("setting an id");
        try {
            UIDocument doc = document;
            if (doc != null) doc.unindex(this);
            String had = this.id;
            this.id = value;
            if (doc != null) doc.index(this);
            invalidateStyleMatch();
            StyleEngine engine = styleEngine();
            if (engine != null) {
                markBeside(engine, engine.reachOfId(had));
                markBeside(engine, engine.reachOfId(value));
                besideAttribute("id");
            }
            m.observe(() -> TreeObserver.Dispatch.attributeChanged(observer, this));
        } finally {
            m.end();
        }
        return this;
    }

    // ── CommandTarget / KeymapScope: how a command finds its subject (M6.3) ─────





    // ── SettingsScope: a value resolves by walking OUT through the tree ─────────





    /**
     * The node a command or a data lookup was invoked from, or {@code null} when it was not a node.
     *
     * <p>{@code CommandContext.source()} is an {@code Object} on purpose — {@code core.command} may
     * name no UI type — so every consumer that wants to walk the tree has to narrow it. Narrowed once
     * here rather than as an {@code instanceof} chain per command file, which is what the old engine
     * ended up with before it did the same.</p>
     */
    @Nullable
    public static UIElement sourceOf(@Nullable CommandContext context) {
        return context != null && context.source() instanceof UIElement node ? node : null;
    }

    /** @see #sourceOf(CommandContext) */
    @Nullable
    public static UIElement sourceOf(@Nullable DataContext context) {
        return context != null && context.source() instanceof UIElement node ? node : null;
    }

    public final Set<String> classes() {
        return classesView;
    }

    public final boolean hasClass(String className) {
        return classes.contains(className);
    }

    public UIElement addClass(String className) {
        if (className == null || className.isEmpty() || classes.contains(className)) return this;
        Mutation m = beginMutation("adding a class");
        try {
            classes.add(className);
            invalidateClassMatch(className);
            classAttributeChanged();
            m.observe(() -> TreeObserver.Dispatch.attributeChanged(observer, this));
        } finally {
            m.end();
        }
        return this;
    }

    public UIElement removeClass(String className) {
        if (!classes.contains(className)) return this;
        Mutation m = beginMutation("removing a class");
        try {
            classes.remove(className);
            invalidateClassMatch(className);
            classAttributeChanged();
            m.observe(() -> TreeObserver.Dispatch.attributeChanged(observer, this));
        } finally {
            m.end();
        }
        return this;
    }

    /** {@code [class^=…]} reads the list whole, so no one class says what a change can reach. */
    private void classAttributeChanged() {
        if (document == null || !document.styles().readsAttribute("class")) return;
        StyleEngine engine = changedHere();
        if (engine == null) return;
        markReach(engine, engine.reachOfAttribute("class", this));
        UpReaches up = engine.reachUp();
        if (up != null) markUp(engine, up, up.any());
    }

    /** Tells the cascade that what {@link #attributeText} answers for {@code name} changed. */
    protected final void attributeTextChanged(String name) {
        if (document == null) return;
        invalidateStyleMatch();
        besideAttribute(name);
    }

    /** What a rule on attribute {@code name} reaches past what {@link #invalidateStyleMatch} marks: this element's siblings. */
    private void besideAttribute(String name) {
        StyleEngine engine = styleEngine();
        if (engine != null) markBeside(engine, engine.reachOfAttribute(name, this));
    }

    /**
     * Puts this and everything inside it in a theme, whatever is around it: its shadow tree, and popups it opens, too.
     * On a document, it is the theme of all of it.
     *
     * <pre>{@code
     * board.setTheme("crystalgui:crystal-light");     // the quest board is light, in any theme
     * rare.setTheme("mymod:midnight");                // a panel on the board, in another
     * board.setTheme(null);                           // the board is in the theme around it again; rare still is not
     * }</pre>
     *
     * <ul>
     *   <li>An id that no theme has yet counts as none until one is registered ({@code ThemeRegistry}).</li>
     *   <li>A player who chose a high-contrast theme sees that one everywhere.</li>
     *   <li>The player's own values for theme variables apply in every theme.</li>
     *   <li>A CSS variable set above this element keeps its value inside it, unless the theme has that variable.</li>
     *   <li>Its code editors use the theme's {@code @editor-scheme}, if it or a theme it extends has one, else the
     *       player's.</li>
     *   <li>It is an attribute, so it is saved and sent with the element, as {@code theme}.</li>
     * </ul>
     *
     * @param id a theme's id, or null for the theme of whatever this is in
     */
    public UIElement setTheme(@Nullable String id) {
        return set(Attribute.THEME, id == null ? "" : id);
    }

    /** The theme this is in: one set on it or above it, else the player's. Up to date once its document has styled it. */
    public final ResolvedTheme theme() {
        return getStyle().environment().theme();
    }

    /**
     * Defines a CSS variable on this element, for it and everything inside it: CSS's {@code style.setProperty}.
     *
     * <pre>{@code
     * card.setVariable("--accent", "#9B6CFF");                 // what a rule for .price { color: var(--accent); } uses
     * card.setVariable("--edge", "var(--accent, #444444)");    // worked out here, as in a stylesheet
     * card.setVariable("--accent", null);                      // whatever its rules or what is above it define again
     * }</pre>
     *
     * <ul>
     *   <li>It beats a rule's, unless the rule's is {@code !important}, and it beats this element's theme.</li>
     *   <li>No rule is matched: only what uses the variable is worked out again, at the document's next frame.</li>
     *   <li>It is part of the inline style, so it is saved and sent with the element.</li>
     * </ul>
     *
     * @param name  starting with {@code --}
     * @param value any CSS text, or null to take it away
     * @throws IllegalArgumentException for a name that does not start with {@code --}, or a malformed {@code var()}
     */
    public UIElement setVariable(String name, @Nullable String value) {
        getStyle().setInlineVariable(name, value);
        return this;
    }

    /**
     * What a CSS variable is on this element, wherever it was set, or null when it has no value here.
     *
     * <pre>{@code
     * String accent = card.variable("--accent");       // "#9B6CFF", never "var(--other)"
     * }</pre>
     *
     * <p>Up to date once its document has styled it: after {@link #setVariable}, that is its next frame.</p>
     */
    @Nullable
    public final String variable(String name) {
        return getStyle().environment().get(name);
    }

    public UIElement toggleClass(String className, boolean on) {
        return on ? addClass(className) : removeClass(className);
    }

    // ── Attributes ───────────────────────────────────────────────────────────

    /** The value, or the key's initial when nothing has set it. Never null for a non-null initial. */
    public final <T> T get(Attribute<T> key) {
        Object value = attributes.get(key);
        return value == null ? key.initial() : key.type().cast(value);
    }

    /** Whether something has set this key, as opposed to the node answering the initial. */
    public final boolean has(Attribute<?> key) {
        return attributes.containsKey(key);
    }

    /** Sets, reporting one {@code attributeChanged}; a value equal to the current one reports nothing. */
    @Override
    @Nullable
    public String attributeText(String name) {
        // Neither is a declared attribute: the id, and the classes in the order they were added
        if (name.equals("id")) return id.isEmpty() ? null : id;
        if (name.equals("class")) return classes.isEmpty() ? null : String.join(" ", classes);
        Attribute<?> key = Attribute.named(name);
        if (key == null) return null;
        Object value = get(key);
        if (value instanceof Enum<?> named) return named.name().toLowerCase(Locale.ROOT).replace('_', '-');
        return value == null ? null : value.toString();
    }

    public <T> UIElement set(Attribute<T> key, T value) {
        Objects.requireNonNull(key, "key");
        Object current = attributes.containsKey(key) ? attributes.get(key) : key.initial();
        if (Objects.equals(current, value)) return this;
        Mutation m = beginMutation("setting attribute '" + key.name() + "'");
        try {
            if (Objects.equals(value, key.initial())) attributes.remove(key);
            else attributes.put(key, value);
            if (key == Attribute.SCROLL_EXEMPT) scrollExempt = get(Attribute.SCROLL_EXEMPT);
            if (key == Attribute.SLOT) {
                slotsChanged(parent);
                structureChanged();
            }
            // HIDDEN decides whether a box EXISTS, so it is a structural fact in exactly the way
            // `display: none` is -- and the box tree only walks the composed tree on frames the node
            // tree reported a change, so without this a hidden node keeps its box until something
            // unrelated dirties the structure.
            if (key == Attribute.HIDDEN) displayChanged();
            // SCROLL_EXEMPT is read while world matrices are composed, and changes none of the
            // geometry -- so it is a transform invalidation and not a relayout.
            if (key == Attribute.SCROLL_EXEMPT && box != null) box.tree().transformsChanged(box);
            if (key != Attribute.THEME) invalidateStyleMatch();
            else if (document != null) document.styles().onThemeSet(this);
            if (key == Attribute.THEME && document != null && document.styles().readsAttribute(key.name())) invalidateStyleMatch();
            besideAttribute(key.name());
            if (key == Attribute.LANG) {
                for (UIElement at : composedSubtree()) at.languageChanged();
            }
            attributeSet(key);
            m.observe(() -> TreeObserver.Dispatch.attributeChanged(observer, this));
        } finally {
            m.end();
        }
        return this;
    }

    /**
     * The language here, a BCP 47 tag: the nearest {@link Attribute#LANG} up the composed tree; empty where none
     * says.
     */
    public final String contentLanguage() {
        for (UIElement at = this; at != null; at = at.composedParent()) {
            String lang = at.get(Attribute.LANG);
            if (!lang.isEmpty()) return lang;
        }
        return "";
    }

    /** {@link #contentLanguage} may have changed, here or above. */
    protected void languageChanged() {
    }

    /** After {@link #set} changed {@code key}, for an element whose drawing reads attributes. */
    protected void attributeSet(Attribute<?> key) {
        if (document != null) document.countersStale(this);
        if (generatedBefore != null || generatedAfter != null) generatedContentChanged();     // content: attr()
    }

    /**
     * Whether a {@code ::before} or {@code ::after} here gets an element of its own, laid out before or after the
     * children. Not where an element draws its content itself: text splices the strings into its own.
     */
    @Override
    public boolean generatesBoxes() {
        return pseudoName == null && !(this instanceof Measurable) && !(this instanceof UISlot);
    }

    @Override
    public void variablesChanged() {
        repaint();
        UIDocument owner = document();
        if (owner != null) owner.styles().animations().underlyingChanged(this);
    }

    @Override
    public void highlightStylesChanged() {
        // ::selection is drawn by the text below, not by the element the rule matched
        UIDocument document = document();
        // Only one already made has anything drawn; making one here would wire it from whatever thread is styling
        if (document != null && document.selectionIfMade() != null) document.selectionIfMade().coloursChanged();
    }

    @Override
    public void generatedContentChanged() {
        if (!generatesBoxes() || document == null) return;
        generatedBefore = generate(generatedBefore, GeneratedContent.BEFORE);
        generatedAfter = generate(generatedAfter, GeneratedContent.AFTER);
        generatedMarker = generate(generatedMarker, GeneratedContent.MARKER);
    }

    /** {@link CounterWalk}'s: this contains style, and what was in force around it when its contents were counted. */
    boolean countsAlone;
    @Nullable
    CounterWalk.Around countedWithin;

    @Override
    public void restyled() {
        if (document == null) return;
        document.countersStale(this);
        // Itself is counted out there, or it has just stopped or started counting alone
        if (countsAlone) document.countersStale(composedParent() == null ? document : composedParent());
    }

    /** The text {@link CounterWalk} counted for a list item's {@code ::marker}. */
    @Nullable
    private String countedMarkerText;

    /** Takes the marker a list item counts to, null for none; whether it moved. */
    boolean countedListMarker(@Nullable String text) {
        if (Objects.equals(countedMarkerText, text)) return false;
        countedMarkerText = text;
        return true;
    }

    /** The element this is the {@code ::backdrop} of, and the backdrop this has. */
    @Nullable
    private UIElement backdropFor, backdrop;

    /** Makes {@code behind} this element's {@code ::backdrop}: it takes those rules besides its own. */
    protected void setBackdrop(UIElement behind) {
        backdrop = behind;
        behind.backdropFor = this;
    }

    @Override
    @Nullable
    public Styleable backdropOf() {
        return backdropFor;
    }

    /** Whether this generated box shows a picture. */
    private String pseudoShape;

    /** What {@code counter()} and the quote words come to here, as {@link CounterWalk} last found them. */
    @Nullable
    private String countedBefore, countedAfter;

    /** The string {@code pseudo}'s {@code content} writes here, or null for none. */
    @Nullable
    protected String generatedString(String pseudo, GeneratedContent content) {
        if (!content.counts()) return content.text(this::attributeText);
        return GeneratedContent.BEFORE.equals(pseudo) ? countedBefore : countedAfter;
    }

    /** Takes what {@code pseudo} counts to; whether it moved. */
    boolean counted(String pseudo, @Nullable String text) {
        boolean before = GeneratedContent.BEFORE.equals(pseudo);
        if (Objects.equals(before ? countedBefore : countedAfter, text)) return false;
        if (before) countedBefore = text;
        else countedAfter = text;
        return true;
    }

    @Nullable
    private UIElement generatedBox(String pseudo) {
        return GeneratedContent.BEFORE.equals(pseudo) ? generatedBefore
                : GeneratedContent.AFTER.equals(pseudo) ? generatedAfter : generatedMarker;
    }

    /** {@code pseudo}'s {@code content} now: what an animation on its box shows, else what the rules in {@code style} say. */
    final GeneratedContent pseudoContent(String pseudo, HighlightStyle style) {
        if (style.isEmpty()) return GeneratedContent.NONE;
        UIElement box = generatedBox(pseudo);
        if (box != null && box.getStyle().isAnimated(StylePropertyRegistry.CONTENT)) {
            GeneratedContent shown = box.computedStyle().get(StylePropertyRegistry.CONTENT);
            // Taking the box away would end the animation that said so
            if (shown != GeneratedContent.NONE) return shown;
        }
        return style.get(StylePropertyRegistry.CONTENT, GeneratedContent.NONE);
    }

    /** One of {@code pseudo}'s {@code counter-*} now: its box's own, whose variables can be animated, once it has been styled. */
    final CounterChanges pseudoCounters(String pseudo, HighlightStyle style, StyleProperty<CounterChanges> property) {
        UIElement box = generatedBox(pseudo);
        return box != null && box.getStyle().containsCandidate(property, slot -> true) ? box.computedStyle().get(property)
                : style.get(property, CounterChanges.NONE);
    }

    /** {@code had}, made, kept or removed as {@code pseudo}'s {@code content} now says. */
    @Nullable
    private UIElement generate(@Nullable UIElement had, String pseudo) {
        HighlightStyle style = document.styles().highlightStyle(this, pseudo);
        GeneratedContent wanted = pseudoContent(pseudo, style);
        String picture = wanted.picture();
        List<GeneratedContent> runs = wanted.runs();
        String content = picture != null ? picture : runs != null ? "" : generatedString(pseudo, wanted);
        StringBuilder kinds = new StringBuilder();
        if (runs == null) kinds.append(picture != null ? 'p' : 't');
        else for (GeneratedContent run : runs) kinds.append(run.picture() != null ? 'p' : 't');
        String shape = kinds.toString();
        if (GeneratedContent.MARKER.equals(pseudo)) {
            // A list item's marker is its count unless a rule writes one; nothing else has a marker
            if (countedMarkerText == null) content = null;
            else if (wanted == GeneratedContent.NONE) content = countedMarkerText;
        }
        UIElement made = had;
        // A box that shows the other kind of content is made again
        if (made != null && (content == null || !shape.equals(made.pseudoShape))) {
            if (made == generatedBefore) generatedBefore = null;
            else if (made == generatedAfter) generatedAfter = null;
            else generatedMarker = null;
            // Its events are still its owner's once it is gone
            made.generatedOrigin = this;
            generatedRoot.remove(made);
            structureChanged();
            made = null;
        }
        if (content == null) return null;
        if (made == null) {
            made = runs == null ? GeneratedBox.create(picture != null) : generatedRow(runs);
            if (made == null) return null;
            made.pseudoShape = shape;
            made.pseudoName = pseudo;
            if (generatedRoot == null) {
                generatedRoot = new ShadowRoot(this, false);
                generatedRoot.propagate(document, true, null);
            }
            // The field first: the new element is matched against this one the moment it joins
            if (GeneratedContent.BEFORE.equals(pseudo)) generatedBefore = made;
            else if (GeneratedContent.AFTER.equals(pseudo)) generatedAfter = made;
            else generatedMarker = made;
            generatedRoot.append(made);
            structureChanged();
        }
        // A marker's trailing space is its gap from the text: not one to be trimmed away
        if (GeneratedContent.MARKER.equals(pseudo) && content.endsWith(" ")) {
            content = content.substring(0, content.length() - 1) + '\u00A0';
        }
        if (runs == null) ((GeneratedBox) made).generate(content);
        else fillRow(made, pseudo, wanted, runs);
        // Inside, a marker is the item's first word; outside, the default rule hangs it before the item
        if (GeneratedContent.MARKER.equals(pseudo)) {
            boolean inside = "inside".equals(computedStyle().get(WebCompat.LIST_STYLE_POSITION));
            if (inside) made.layout(l -> l.positionType(TaffyPosition.RELATIVE).rightAuto());
            else made.getStyle().clearInline();
        }
        return made;
    }

    /** A box for pictures beside text: a row of one box each. Null where no widget layer is loaded. */
    @Nullable
    private static UIElement generatedRow(List<GeneratedContent> runs) {
        UIElement row = new UIElement();
        for (GeneratedContent run : runs) {
            UIElement part = GeneratedBox.create(run.picture() != null);
            if (part == null) return null;
            row.append(part);
        }
        StyleGroup.defaultPipeline(row.getStyle().getLayoutGroup(),
                layout -> layout.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW).alignItems(AlignItems.CENTER));
        return row;
    }

    private void fillRow(UIElement row, String pseudo, GeneratedContent wanted, List<GeneratedContent> runs) {
        // Counters are counted for the content as a whole, so the first text shows all of it
        String counted = wanted.counts() ? generatedString(pseudo, wanted) : null;
        boolean first = true;
        for (int i = 0; i < runs.size(); i++) {
            GeneratedContent run = runs.get(i);
            String shown = run.picture();
            if (shown == null) {
                shown = !wanted.counts() ? run.text(this::attributeText) : first && counted != null ? counted : "";
                first = false;
            }
            ((GeneratedBox) row.children().get(i)).generate(shown == null ? "" : shown);
        }
    }

    @Override
    @Nullable
    public Styleable generatedFor() {
        if (generatedOrigin != null) return generatedOrigin;
        return pseudoName != null && parent instanceof ShadowRoot root ? root.host() : null;
    }

    @Override
    public boolean isPseudo(String name) {
        if (pseudoName == null) return false;
        if (name.equals(pseudoName)) return true;
        if (!pseudoName.startsWith("::scroll-button(")) return false;
        boolean first = pseudoName.endsWith("(up)") || pseudoName.endsWith("(left)");
        return name.equals("::scroll-button(*)")
                || pagesAlong && name.equals(first ? "::scroll-button(prev)" : "::scroll-button(next)");
    }

    // ── Carousel controls. @see ScrollControls ──────────────────────────────

    @Nullable
    private ScrollControls scrollControls;
    @Nullable
    private PseudoClasses target;
    private boolean linked;

    @Override
    public void scrollControlsChanged() {
        scrollControls = ScrollControls.update(this, scrollControls);
    }

    @Override
    public boolean hasScrollControls() {
        return scrollControls != null;
    }

    /** Its {@code ::scroll-marker-group} and {@code ::scroll-button()}s, or null. For the box tree. */
    @Nullable
    public final ScrollControls scrollControls() {
        return scrollControls;
    }

    /** Hosts {@code control} out of sight of anything walking this element's children, as a {@code ::before} is. */
    final void addControl(UIElement control, String pseudo) {
        control.pseudoName = pseudo;
        if (generatedRoot == null) {
            generatedRoot = new ShadowRoot(this, false);
            generatedRoot.propagate(document, true, null);
        }
        generatedRoot.append(control);
    }

    final void removeControl(UIElement control) {
        if (generatedRoot != null) generatedRoot.remove(control);
    }

    /** For a scroll button: whether it goes the way its container's content runs, as {@code prev} and {@code next} do. */
    private boolean pagesAlong;

    final void setPagesAlong(boolean along) {
        if (pagesAlong == along) return;
        pagesAlong = along;
        StyleEngine engine = styleEngine();
        if (engine != null) engine.markDirty(this);
    }

    /** True the first time, so a link is listened to once. */
    final boolean followsLink() {
        if (linked) return false;
        return linked = true;
    }

    final void setTarget(@Nullable PseudoClasses state) {
        if (target == state) return;
        PseudoClasses was = target;
        target = state;
        if (was != null) invalidateStateMatch(was);
        if (state != null) invalidateStateMatch(state);
    }

    @Override
    public boolean isTargetCurrent() {
        return target == PseudoClasses.TARGET_CURRENT;
    }

    @Override
    public boolean isTargetBefore() {
        return target == PseudoClasses.TARGET_BEFORE;
    }

    @Override
    public boolean isTargetAfter() {
        return target == PseudoClasses.TARGET_AFTER;
    }

    @Override
    @Nullable
    public String generatedName() {
        return pseudoName;
    }

    @Override
    @Nullable
    public Styleable containerAbove(String name) {
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
            ComputedStyle style = at.computedStyle();
            ContainerType type = style.get(StylePropertyRegistry.CONTAINER_TYPE);
            if (type == ContainerType.NORMAL || type == ContainerType.ANCHORED) continue;
            if (name.isEmpty() || List.of(style.get(StylePropertyRegistry.CONTAINER_NAME).split("\\s+")).contains(name)) {
                return at;
            }
        }
        return null;
    }

    @Override
    @Nullable
    public Styleable scrollStateContainerAbove(String name) {
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
            ComputedStyle style = at.computedStyle();
            if (!style.get(StylePropertyRegistry.CONTAINER_TYPE).scrollState()) continue;
            if (name.isEmpty() || List.of(style.get(StylePropertyRegistry.CONTAINER_NAME).split("\\s+")).contains(name)) {
                return at;
            }
        }
        return null;
    }

    @Override
    public boolean scrollStateHolds(String feature, String value) {
        return ScrollStates.holds(this, feature, value);
    }

    @Override
    public long scrollStateSignature() {
        return ScrollStates.signature(this);
    }

    @Override
    public float[] contentSize() {
        Box laid = box();
        return laid == null ? new float[] {Float.NaN, Float.NaN} : new float[] {laid.contentBoxWidth(),
                laid.height() - laid.border().top - laid.border().bottom - laid.padding().top - laid.padding().bottom};
    }

    @Override
    public boolean markContents(StyleEngine engine) {
        if (document == null) return false;
        for (UIElement inside : composedSubtree()) {
            if (inside != this) engine.markDirty(inside);
        }
        return true;
    }

    /** Every key something has set on this node, for the codec. */
    public final Set<Attribute<?>> setAttributes() {
        return Collections.unmodifiableSet(attributes.keySet());
    }
    
    // ── Shadow tree ──────────────────────────────────────────────────────────

    public ShadowRoot attachShadow() {
        return attachShadow(false);
    }

    /**
     * @param delegatesFocus whether focusing this host focuses the first focusable thing inside its
     *                       shadow tree — the composite's answer to "a focusable container is a wall"
     */
    public ShadowRoot attachShadow(boolean delegatesFocus) {
        if (shadowRoot != null) throw new IllegalStateException("<" + name + "> already has a shadow root");
        Mutation m = beginMutation("attaching a shadow root to <" + name + ">");
        try {
            ShadowRoot root = new ShadowRoot(this, delegatesFocus);
            shadowRoot = root;
            root.propagate(document, true, null);
            root.markSlotsDirty();
            structureChanged();
        } finally {
            m.end();
        }
        return shadowRoot;
    }

    @Nullable
    public final ShadowRoot shadowRoot() {
        return shadowRoot;
    }

    // ── Styleable: what the cascade asks (plan/engine-core.md D5.2) ───────────────────

    @Override
    public final String getId() {
        return id;
    }

    @Override
    public final Collection<String> getClasses() {
        return classesView;
    }

    /** The qualified name, {@code namespace:local}. */
    @Override
    public final String tagName() {
        return name.toString();
    }

    /** A type selector may spell a default-namespace kind bare: {@code button} matches {@code crystalgui:button}. */
    @Override
    public final boolean matchesType(String identity) {
        return name.toString().equals(identity)
                || (name.namespace().equals(Name.DEFAULT_NAMESPACE) && name.local().equals(identity));
    }

    @Override
    public final Collection<String> typeKeys() {
        return name.typeKeys();
    }

    /** The light parent: what a combinator walks. Null at a document and at a shadow root. */
    @Override
    @Nullable
    public final Styleable getParent() {
        return parentElement();
    }

    /**
     * How many columns of a table this covers, as a cell or a column. CSS has no property for it: a class whose elements
     * can cover several answers it, and marks its style dirty when that changes.
     */
    public int columnSpan() {
        return 1;
    }

    /** How many rows of a table this covers, as a cell. */
    public int rowSpan() {
        return 1;
    }

    /** Not the top of a shadow tree, which has no light parent either: {@code :root} never matches in one. */
    @Override
    public boolean isRoot() {
        return getParent() == null && !(parent() instanceof ShadowRoot);
    }

    /** Whether this is the engine's own, such as a resize handle: its parent has it as a child, and CSS does not. */
    boolean ambient;

    /** Whether this is the engine's own child, such as a resize handle or a run of words. */
    public final boolean isAmbient() {
        return ambient;
    }

    private boolean textNode;

    /** Makes this words of whatever it is put in. Before it is put anywhere. @see #isTextNode */
    protected final void becomeTextNode() {
        textNode = true;
        ambient = true;
    }

    @Override
    public final boolean isTextNode() {
        return textNode;
    }

    @Override
    public final List<UIElement> styledChildren() {
        return countedChildren();
    }

    @Override
    public final List<UIElement> shadowChildren() {
        return shadowRoot == null ? Collections.emptyList() : shadowRoot.countedChildren();
    }

    @Override
    public final List<UIElement> siblings() {
        return parent == null || ambient ? Collections.singletonList(this) : parent.countedChildren();
    }

    /** Whether it has text of its own. Kept, as workers read it and a text's own property can run other code. */
    private boolean hasText;

    @Override
    public final boolean hasContents() {
        return hasText || hasCountedChildren();
    }

    /**
     * Says whether this element has text of its own, so that {@code :empty} knows. A class that draws text calls it
     * whenever that changes:
     *
     * <pre>{@code
     * title.changed.connect((from, to) -> setHasText(!to.isEmpty()));
     * }</pre>
     */
    protected final void setHasText(boolean value) {
        if (hasText == value) return;
        hasText = value;
        if (!hasCountedChildren()) contentsChanged();
    }

    /** The composed parent: what an inherited value comes from, which crosses into a shadow tree. */
    @Override
    @Nullable
    public Styleable inheritsFrom() {
        return composedParent();
    }

    @Override
    @Nullable
    public final String themeId() {
        String id = get(Attribute.THEME);
        return id.isEmpty() ? null : id;
    }

    @Override
    public final void onThemeLightChanged() {
        repaint();
    }

    @Override
    public final void forEachInheritor(Consumer<? super Styleable> each) {
        for (UIElement child : composedChildren()) {
            if (!child.frozen) each.accept(child);
        }
    }

    @Override
    @Nullable
    public final StyleScope ownShadow() {
        return shadowRoot;
    }

    @Override
    @Nullable
    public final Styleable slottedInto() {
        UISlot slot = assignedSlot;
        // Only a host assigns its children, so one that moved away still holds the slot it was in
        return slot != null && parent != null && parent.shadowRoot != null
                && slot.containingShadowRoot() == parent.shadowRoot ? slot : null;
    }

    @Override
    @Nullable
    public final Styleable shadowHost() {
        ShadowRoot root = containingShadowRoot();
        return root == null ? null : root.host();
    }

    @Override
    @Nullable
    public final String partName() {
        String part = get(Attribute.PART);
        return part.isEmpty() ? null : part;
    }

    @Override
    public boolean isEnabled() {
        return get(Attribute.ENABLED);
    }

    /** A widget's own; a plain node is never checked. */
    @Override
    public boolean isChecked() {
        return false;
    }

    @Override
    public boolean isBlank() {
        return false;
    }

    /** {@code :invalid}: while {@link Attribute#INVALID} holds a reason. A widget that validates itself adds its own. */
    @Override
    public boolean isInvalid() {
        return !get(Attribute.INVALID).isEmpty();
    }

    // ── Binding a slot ──────────────────────────────────────────────────────

    /**
     * Shows {@code property} in {@code slot}, following it while this element is in a document.
     *
     * <pre>{@code
     * label.bind(UIText.TEXT, player.name);
     * bar.bind(Slider.VALUE, furnace.progress);
     * }</pre>
     *
     * <ul>
     *   <li>{@code slot} is one this element's contract declares, or a superclass's; another throws.</li>
     *   <li>A polled property ({@code Property.derived}) is re-read after each layout while on screen.</li>
     * </ul>
     *
     * @return what ends the binding
     */
    public final <W extends UIElement, V> Connection bind(State<W, V> slot, Property<V> property) {
        return SlotBindings.bind(this, slot, property, false);
    }

    /**
     * {@link #bind}, and what the user does to {@code slot} is offered back to {@code property}: a press to its release
     * is one step of the property's history ({@code editedIn}), and a value it refuses marks this element
     * {@code :invalid}, the reason its tooltip.
     *
     * <pre>{@code
     * volume.bindBidirectional(Slider.VALUE, settings.volume.editedIn(history));   // a drag is one undo step
     * name.bindBidirectional(TextField.VALUE, Property.of("").refusedBy(v -> v.isBlank() ? "Required" : null));
     * }</pre>
     */
    public final <W extends UIElement, V> Connection bindBidirectional(State<W, V> slot, Property<V> property) {
        return SlotBindings.bind(this, slot, property, true);
    }

    /** What two-way bindings hear when this element reports its state; null until one listens. */
    @Nullable
    private List<Runnable> stateReported;

    /** Runs {@code listener} each time this element reports a change of its contracted state. On its thread. */
    public final Connection onStateReported(Runnable listener) {
        if (stateReported == null) stateReported = new ArrayList<>(1);
        stateReported.add(listener);
        return () -> {
            if (stateReported != null) stateReported.remove(listener);
        };
    }

    private void stateReported() {
        List<Runnable> listening = stateReported;
        if (listening == null || listening.isEmpty()) return;
        for (Runnable each : listening.toArray(new Runnable[0])) each.run();
    }

    /** Pseudo-states this element has been forced into. Null while nothing is forced, which is almost
     * always -- a map per element would cost every element in the tree for a devtools feature. */
    @Nullable
    private Map<PseudoClasses, Boolean> forcedStates;

    /**
     * Forces a pseudo-state on or off, or clears the override with {@code null}.
     *
     * <pre>{@code
     * button.forceState(PseudoClasses.HOVER, true);    // the :hover rules apply, with no pointer
     * button.forceState(PseudoClasses.HOVER, null);    // and the pointer decides again
     * }</pre>
     *
     * <p><b>FALSE is not the same as null.</b> False forces the state OFF against a real pointer sitting
     * on the element, which is what makes a hover rule inspectable in both directions.</p>
     *
     * <p>Invalidates the match, so the cascade re-runs on the next frame rather than on the next thing
     * that happens to touch this element.</p>
     */
    public UIElement forceState(PseudoClasses pseudo, @Nullable Boolean forced) {
        if (pseudo == null) return this;
        if (forced == null) {
            if (forcedStates == null || forcedStates.remove(pseudo) == null) return this;
            if (forcedStates.isEmpty()) forcedStates = null;
        } else {
            if (forcedStates == null) forcedStates = new EnumMap<>(PseudoClasses.class);
            if (forced.equals(forcedStates.put(pseudo, forced))) return this;
        }
        invalidateStyleMatch();
        return this;
    }

    @Override
    @Nullable
    public Boolean forcedState(PseudoClasses pseudo) {
        return forcedStates == null ? null : forcedStates.get(pseudo);
    }

    @Override
    public final boolean isHovered() {
        return hovered;
    }

    @Override
    public final boolean isPressed() {
        return pressed;
    }

    /** Whether this element is focused, or keeps looking it while a right-click menu opened over it holds the focus. */
    @Override
    public final boolean isFocused() {
        return focused || focusLookHeld;
    }

    @Override
    public final boolean isFocusVisible() {
        return focusVisible || (focusLookHeld && focusLookVisible);
    }

    /** @see #holdFocusLook */
    private boolean focusLookHeld;
    private boolean focusLookVisible;

    /**
     * Keeps {@code :focus}, and {@code :focus-visible} where {@code ringed}, on this element while focus is lent to a
     * menu opened over it, as a Windows or Qt text box keeps its look under its right-click menu. Released with
     * {@code false}. The focus itself is the menu's: keys go there, and {@code Focus.focused()} answers the menu.
     *
     * <pre>{@code
     * field.holdFocusLook(true, field.isFocusVisible());   // as the menu opens
     * field.holdFocusLook(false, false);                   // as it closes
     * }</pre>
     */
    public final void holdFocusLook(boolean hold, boolean ringed) {
        boolean wasFocused = isFocused(), wasVisible = isFocusVisible();
        if (hold != focusLookHeld) {
            // AND ITS ANCESTORS' :focus-within, as real focus gives them: a search box draws its ring around the field
            for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
                boolean was = at.isFocusWithin();
                at.focusWithinHeld += hold ? 1 : -1;
                if (was != at.isFocusWithin()) at.invalidateStateMatch(PseudoClasses.FOCUS_WITHIN);
            }
        }
        focusLookHeld = hold;
        focusLookVisible = hold && ringed;
        if (wasFocused != isFocused()) {
            invalidateStateMatch(PseudoClasses.FOCUS);
            invalidateStateMatch(PseudoClasses.FOCUS_WITHIN);
        }
        if (wasVisible != isFocusVisible()) invalidateStateMatch(PseudoClasses.FOCUS_VISIBLE);
    }

    /**
     * <b>Focused, or containing what is</b> — the CSS definition, and the {@code or} is load-bearing.
     *
     * <p>{@code Focus} sets the flag walking up from the focus owner's {@code composedParent}, so the
     * owner itself never carries it. Reading the flag alone therefore answered "a DESCENDANT has focus",
     * which is a different question and silently wrong for any container that takes focus itself: a
     * click on the inspector's body focuses its {@code ViewContainer} (it is {@code FocusPolicy.CLICK}),
     * and {@code viewcontainer:focus-within tab:checked} then failed to match — so the panel had focus
     * and its tab still went grey, which reads as the tint being broken rather than as the predicate
     * asking the wrong thing.</p>
     */
    @Override
    public final boolean isFocusWithin() {
        return focusWithin || focused || focusLookHeld || focusWithinHeld > 0;
    }

    /** How many held focus looks are inside this element. @see #holdFocusLook */
    private int focusWithinHeld;

    /** The store: every candidate at every origin. An author writes inline through it; the engine never writes. */
    @Override
    public final ElementStyle getStyle() {
        if (style == null) style = new ElementStyle(this);
        return style;
    }

    /** The cascade's frozen answer for this node — what the box tree and the paint pass read. */
    public final ComputedStyle computedStyle() {
        return getStyle().computed();
    }

    @Override
    @Nullable
    public final StyleEngine styleEngine() {
        return document == null ? null : document.styles();
    }

    @Override
    public void onStyleChanged() {
    }

    /**
     * This node's own box, or null when it has none: off the tree, or {@code display: none}. Set by
     * the document's box tree during its sync; a mirror (a thumbnail's second box) is never it.
     */
    @Nullable
    public final Box box() {
        return box;
    }

    /** The box tree's, and nobody else's. */
    public final void setBox(@Nullable Box box) {
        this.box = box;
    }

    /**
     * Custom drawing beyond the box model, called by the box painter after this node's background
     * and before its children -- what a text run, an icon or a canvas overrides. The box model
     * itself (background, border, overlay, outline, clip, opacity) is the PAINTER's and needs no
     * override; geometry comes from {@code box}, in the box's own space (the origin is this box's
     * top-left corner).
     */
    public void paintContent(CgUiPaintContext ctx, Box box) {
    }

    /**
     * The document this element shows in its box, as an {@code <iframe>} does, or null: painted by {@link #paintDocument},
     * after {@link #paintContent}. Painted there and not in {@code paintContent}, its boxes keep what they drew from one
     * frame to the next.
     *
     * <pre>{@code
     * public UIDocument shownDocument() { return inner; }
     *
     * public void paintDocument(CgUiPaintContext ctx, Box box) {
     *     ctx.canvas().save().clip(0f, 0f, box.width(), box.height());
     *     inner.paint(ctx);
     *     ctx.canvas().restore();
     * }
     * }</pre>
     */
    @Nullable
    public UIDocument shownDocument() {
        return null;
    }

    /** Draws {@link #shownDocument}, in this box's own space, and nothing else. */
    public void paintDocument(CgUiPaintContext ctx, Box box) {
    }

    /** As {@link #paintContent}, after the children and before {@code overlay}/{@code outline}. */
    public void paintDecoration(CgUiPaintContext ctx, Box box) {
    }

    /**
     * How far {@link #paintContent}/{@link #paintDecoration} draw OUTSIDE this element's border box,
     * as four positive margins in the element's own space.
     *
     * <p>The box model's own overspill â€” an outline, a mask offset â€” is read from the cascade and needs
     * no declaration. This is for a node that draws by hand: a selection frame with handles at its
     * corners, a glow, a wire leaving the node it starts at.</p>
     *
     * <pre>{@code
     * // Eight 8px handles centred on the corners: 4px of each sits outside.
     * @Override public InkOverflow inkOverflow() { return InkOverflow.uniform(4f); }
     * }</pre>
     *
     * <p><b>What it costs to leave unstated.</b> The painter allocates a layer at the size of the ink
     * it was told about, so an undeclared overspill inside an {@code opacity} or masked ancestor is
     * clipped away â€” and only there, which reads as the effect breaking the widget rather than as a
     * missing declaration here. Nothing outside a layer is affected, so this is invisible until it is
     * not.</p>
     *
     * @return the four margins; {@link InkOverflow#NONE} for a node that stays inside its box, which
     *         is nearly all of them
     */
    public InkOverflow inkOverflow() {
        return InkOverflow.NONE;
    }

    /**
     * Says this element will paint differently on the next frame, for a reason the engine cannot see.
     *
     * <pre>{@code
     * private void blinkCaret() {
     *     caretVisible = !caretVisible;
     *     repaint();                      // nothing else changed; the tree would not know
     * }
     * }</pre>
     *
     * <p>Geometry, style, transforms and scroll are already noticed — a change to any of them damages
     * this element by itself and needs no call. This is for state that only {@link #paintContent} or
     * {@link #paintDecoration} reads.</p>
     *
     * <p>Cheap and idempotent: several calls between two frames cost one. Free before the element has a
     * box, since a node outside a document is not painting anything yet.</p>
     */
    public void repaint() {
        Box box = box();
        if (box != null) box.requestRepaint();
    }

    /**
     * Whether this class draws anything of its own — whether it overrides either paint hook.
     *
     * <p>Derived rather than declared, and asked once per class. A flag for every widget to override is
     * a flag somebody eventually forgets, and what forgetting costs here is a widget that draws nothing
     * under a fade, or one that freezes inside a kept layer. Neither fails loudly.</p>
     */
    public final boolean paintsItsOwnContent() {
        return PAINTS_ITS_OWN.get(getClass());
    }

    private static final ClassValue<Boolean> PAINTS_ITS_OWN = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            return declarerOf(type, "paintContent") != UIElement.class
                    || declarerOf(type, "paintDecoration") != UIElement.class;
        }
    };

    /** Which class in {@code type}'s ancestry actually declares one of the two paint hooks. */
    private static Class<?> declarerOf(Class<?> type, String hook) {
        try {
            return type.getMethod(hook, CgUiPaintContext.class, Box.class).getDeclaringClass();
        } catch (NoSuchMethodException never) {
            throw new AssertionError(hook + " is public on UIElement", never);
        }
    }

    /**
     * Whether what this node paints can change without the box tree noticing.
     *
     * <p>The engine sees geometry, style, transforms and scroll. It does not see a caret blinking, a
     * canvas being rewritten, or a live preview — so anything painting by hand is assumed dynamic, and
     * a subtree containing one is never kept between frames.</p>
     *
     * <pre>{@code
     * // A label's picture is a function of its text and its style, and both are things the tree sees --
     * // as long as every other route into what it draws calls repaint().
     * @Override public boolean paintsDynamically() { return false; }
     * }</pre>
     *
     * <p>Overriding this to {@code false} is a promise that every change to what {@link #paintContent}
     * draws either goes through the cascade, changes the box, or calls {@link #repaint}. Breaking the
     * promise shows up as a frozen widget, and only inside a fade or a rounded clip.</p>
     */
    public boolean paintsDynamically() {
        return paintsItsOwnContent();
    }

    /**
     * Whether this element's widget draws scrollbars of its own, so it gets none of the engine's and keeps no room for
     * one. @see com.crystalgui.ui.box.Scrollbars
     */
    public boolean drawsOwnScrollbars() {
        return false;
    }

    /** A layout-affecting value changed: the box under it must be laid out again. */
    @Override
    public void markTreeDirty() {
        if (box != null) box.markLayoutDirty();
    }

    /** {@code text-box-trim} changed on this element or above it: an element that draws text measures again. */
    protected void blockTrimChanged() {
    }

    /**
     * A font-size change resolves this subtree's {@code em}s again: each was worked out from a size that may have
     * moved. The rules they came from still match.
     */
    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue) {
        StyleEngine animated = styleEngine();
        if (animated != null) animated.animations().parentChanged(this);
        // NOT ON THE FIRST RESOLUTION: nothing below was resolved against a size that did not exist yet, and a
        // subtree joining the document is matched parents first in one pass anyway. Walking it here matched
        // every joining subtree twice -- a tooltip or a popup, 600 elements, on a random hover.
        if (property == StylePropertyRegistry.FONT_SIZE && oldValue != null) {
            StyleEngine engine = styleEngine();
            if (engine != null) {
                for (UIElement node : composedSubtree()) engine.markFontRelative(node);
                if (getParent() == null) engine.rootFontSized(getStyle().getGeneralGroup().fontSize());
            }
        }
        // A keyword's size below is of 13px or 16 by the family it inherits
        if (property == StylePropertyRegistry.FONT_FAMILY && oldValue != null) {
            StyleEngine engine = styleEngine();
            if (engine != null) {
                for (UIElement node : composedSubtree()) engine.markUnresolved(node);
            }
        }
        // `ex` and `ch` are of the font and `lh` of the line, and cost nothing in a document that writes none
        if (property == StylePropertyRegistry.FONT_FAMILY || property == StylePropertyRegistry.FONT_SIZE_ADJUST
                || property == StylePropertyRegistry.LINE_HEIGHT) {
            StyleEngine engine = styleEngine();
            if (engine != null && engine.usesFontUnits()) {
                // The match that sets a first font resolved against the one before; what is below is not matched yet
                if (oldValue == null) engine.markFontUnits(this);
                else {
                    for (UIElement node : composedSubtree()) engine.markFontUnits(node);
                }
            }
        }
        // A block's trim reaches the first and last lines inside it
        if (property == StylePropertyRegistry.TEXT_BOX_TRIM && oldValue != null) {
            for (UIElement node : composedSubtree()) node.blockTrimChanged();
        }
        // `currentcolor` here and below is of the colour that moved
        if (property == StylePropertyRegistry.COLOR && oldValue != null) {
            StyleEngine engine = styleEngine();
            if (engine != null) {
                for (UIElement node : composedSubtree()) engine.markColorRelative(node);
            }
        }
        if (property == LayoutProperties.DIRECTION || property == LayoutProperties.WRITING_MODE) {
            StyleEngine engine = styleEngine();
            if (engine != null) {
                for (UIElement node : composedSubtree()) engine.markFlowRelative(node);
            }
        }
        // `bolder` and `lighter` below are of the weight that moved
        if (property == StylePropertyRegistry.FONT_WEIGHT && oldValue != null) {
            StyleEngine engine = styleEngine();
            if (engine != null) {
                for (UIElement node : composedSubtree()) engine.markWeightRelative(node);
            }
        }
        // A generated box's own animation can change what its owner writes in it
        if (pseudoName != null && oldValue != null && document != null && generatedFor() instanceof UIElement owner) {
            boolean content = property == StylePropertyRegistry.CONTENT;
            if (content) owner.generatedContentChanged();
            if (content || property == StylePropertyRegistry.COUNTER_RESET || property == StylePropertyRegistry.COUNTER_SET
                    || property == StylePropertyRegistry.COUNTER_INCREMENT) document.countersStale(owner);
        }
        // A list item made or unmade: its marker is counted again
        if (property == StylePropertyRegistry.INLINE_DISPLAY && document != null) document.countersStale(this);
        // display: none is a structural fact -- a box exists or it does not.
        if (property == LayoutProperties.DISPLAY || property == LayoutProperties.FLOW_DISPLAY) displayChanged();
        // The box tree hosts siblings in `order`, so a change re-hosts them
        if (property == StylePropertyRegistry.ORDER) structureChanged();
        // The other display changes rebuild the tree. A show or hide stays local unless the children have an order
        if (property == LayoutProperties.DISPLAY
                && (oldValue == null || oldValue != TaffyDisplay.NONE && newValue != TaffyDisplay.NONE || hostsOrdered())) {
            structureChanged();
        }
        // It takes the contents' boxes away, so it changes what the box tree walks. auto starts with them out, and the
        // first layout says whether it is near
        if (property == WebCompat.CONTENT_VISIBILITY) {
            leavesOut = "auto".equals(newValue);
            skipContents(leavesOut || "hidden".equals(newValue));
        }
        // Decorations are drawn by the text below, whose own style doesn't change with them
        // The line is read alone: computedStyle() here would build the whole style on every colour change
        var decoration = property == StylePropertyRegistry.COLOR
                ? getStyle().getComputed(StylePropertyRegistry.TEXT_DECORATION_LINE) : null;
        if (property == StylePropertyRegistry.TEXT_DECORATION_LINE
                || property == StylePropertyRegistry.TEXT_DECORATION_COLOR
                || decoration != null && !decoration.isEmpty()) {
            for (UIElement node : composedSubtree()) {
                node.repaint();
                Box drawn = node.box();
                if (drawn != null) drawn.redecorated();
            }
        }
        // RESIZE IS AMBIENT, like overflow making any element a scroll container. The engine says WHEN
        // the handles should exist; the widget layer supplies them. @see ResizeHandles
        if (property == StylePropertyRegistry.RESIZE) {
            ResizeHandles.apply(this, (Resize) newValue);
        }
    }

    /**
     * A press landed inside this scope and a modal ate it — this node decides what that means.
     *
     * <p>Called on the scope the modal BLOCKS, not on the modal, because the interesting answers
     * belong to the scope: a window raises itself and flashes the dialog responsible, which is what
     * Windows does and the only way a modally blocked window is distinguishable from a hung one. The
     * engine cannot do either itself — it may not name a compositor or a dialog — so it reports the
     * press and the modal that absorbed it, and layers above decide.</p>
     *
     * <p>Default is to do nothing, which is right for a scope with nothing to raise.</p>
     *
     * @param modal the modal that absorbed the press
     */
    public void pressBlocked(UIElement modal) {
    }

    /**
     * A press outside this modal was swallowed: what says so to the user, such as a dialog's pulse and sound. Called
     * on the modal, whatever scope it blocks. Nothing by default.
     */
    public void refusedPress() {
    }

    /** Whether {@code content-visibility} gives what is inside no boxes now. */
    private boolean skipsContents;
    /** Whether it is {@code auto}, whose skipped contents are not styled either, and whether a style pass passed any by. */
    private boolean leavesOut, passedBy;
    private float rememberedWidth = Float.NaN, rememberedHeight = Float.NaN;

    /** Whether {@code content-visibility} leaves this element's contents without boxes now. */
    public final boolean skipsContents() {
        return skipsContents;
    }

    /** Whether its contents are left out while they are far from the view: {@code content-visibility: auto}. */
    public final boolean leavesOutContents() {
        return leavesOut;
    }

    /** The box tree's: whether the contents are left out from now on. */
    public final void skipContents(boolean skip) {
        if (skipsContents == skip) return;
        skipsContents = skip;
        if (!skip && passedBy) {
            passedBy = false;
            StyleEngine engine = styleEngine();
            for (UIElement inside : engine == null ? List.<UIElement>of() : composedSubtree()) {
                if (inside != this) engine.markDirty(inside);
            }
        }
        if (box != null) box.tree().standFor(box);
        // Each of them alone, so that the box tree builds or drops those and walks nothing else
        for (UIElement child : composedChildren()) child.displayChanged();
    }

    /** The size of the contents when they were last shown, on one axis in CSS pixels; NaN before that. */
    public final float rememberedSize(boolean width) {
        return width ? rememberedWidth : rememberedHeight;
    }

    /** The box tree's, as it leaves the contents out. */
    public final void rememberSize(float width, float height) {
        rememberedWidth = width;
        rememberedHeight = height;
    }

    @Override
    public final boolean leavesOutStyle() {
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
            if (at.skipsContents && at.leavesOut) {
                at.passedBy = true;
                return true;
            }
        }
        return false;
    }

    /**
     * Asks the engine to re-run selector matching for this node on the next style pass.
     *
     * <p>A FROZEN node matches nothing: it is not live, so re-matching is work for a subtree nobody
     * can see, and its state cannot have moved in a way anyone reads.</p>
     */
    public final void invalidateStyleMatch() {
        StyleEngine engine = styleEngine();
        if (engine == null) return;
        if (!frozen) markSubtreeDirty(engine);
        markBeside(engine, engine.reachBeside(this));
        UpReaches up = engine.reachUp();
        if (up != null) markUp(engine, up, up.any());
    }

    /**
     * Marks this node and everything a rule could reach THROUGH it.
     *
     * <p><b>Descendants too, and the old engine said why.</b> A descendant selector can key off this
     * node's own state or classes — {@code checkbox:checked::part(mark)},
     * {@code configuratorgroup:state(collapsed) > .config-group-content} — so a change here decides
     * which rules apply further down. Marking only this node leaves every descendant holding the
     * match it made under the PREVIOUS state, permanently.</p>
     *
     * <p>It is not a subtle failure. A {@code ConfiguratorGroup} folds by adding a class and letting
     * the sheet set {@code display: none} on its content; without the walk the class went on, the
     * group re-matched, and the content kept {@code display: flex} — a foldout that would not
     * fold, with every observable correct. M6.1 added the SHADOW half of this walk for {@code ::part}
     * rules and it REPLACED the light half rather than joining it, which is why this was latent from
     * 5.2 until the first widget whose LAYOUT depended on such a rule.</p>
     *
     * <p>Frozen subtrees are skipped, as {@link #invalidateStyleMatch} skips a frozen node: a frozen
     * subtree matches nothing until it thaws, and thawing re-matches it.</p>
     */
    private void markSubtreeDirty(StyleEngine engine) {
        // A NODE THAT HAS LEFT THE TREE IS NOT RE-MATCHED, and the walk still descends past it: a
        // detach clears its children's document BEFORE the parent's, so the parent is the one still
        // holding a document while its subtree is already out.
        //
        // Not an optimisation. `Focus.forget` blurs on the way out, which invalidates the match on the
        // detaching frame and marks its whole subtree -- AFTER each of those nodes has already been
        // handed to `StyleEngine.onElementDetached`. They went back into `dirtyMatch` for a tree they
        // had left, and were styled against a document they were no longer in -- invisibly, because
        // styling something nobody draws produces no wrong pixel and no error.
        if (document != null) engine.markDirty(this);
        markThrough(engine);
        for (UIElement child : children) {
            if (!child.frozen) child.markSubtreeDirty(engine);
        }
    }

    /**
     * {@code state} changed here: this re-matches, and so does what a rule reaches THROUGH it.
     *
     * <p><b>Not the subtree.</b> Hover changes as fast as the mouse moves, and focus-within flips on every ancestor of
     * the focused element, so walking it all re-matched a thousand elements on crossing one panel. Only a rule that
     * names the state above what it chooses can change something below: {@code InvalidationSets}.</p>
     */
    protected final void invalidateStateMatch(PseudoClasses state) {
        StyleEngine engine = changedHere();
        if (engine == null) return;
        markReach(engine, engine.reachOfState(state, this));
        UpReaches up = engine.reachUp();
        if (up != null) markUp(engine, up, up.ofState(state));
    }

    /** As {@link #invalidateStateMatch}, for {@code changed} going on or off this. */
    private void invalidateClassMatch(String changed) {
        StyleEngine engine = changedHere();
        if (engine == null) return;
        markReach(engine, engine.reachOfClass(changed));
        UpReaches up = engine.reachUp();
        if (up != null) markUp(engine, up, up.ofClass(changed));
    }

    /** This became {@code :empty}, or stopped being. Nothing is marked when no rule asks. */
    final void contentsChanged() {
        StyleEngine engine = styleEngine();
        if (engine == null || !engine.readsEmpty()) return;
        changedHere();
        markReach(engine, engine.reachOfEmpty(this));
        UpReaches up = engine.reachUp();
        if (up != null) markUp(engine, up, up.ofEmpty());
    }

    /** Marks this and what rules get to through it, unless it is frozen, and answers its engine; null when nothing styles it. */
    @Nullable
    private StyleEngine changedHere() {
        StyleEngine engine = styleEngine();
        if (engine == null || frozen) return engine;
        engine.markDirty(this);
        markThrough(engine);
        return engine;
    }

    /**
     * Marks what a change on this reaches. Null is nothing, and then nothing is walked. Thawing matches everything
     * below a frozen element, so nothing there is marked, but its siblings can be on screen.
     */
    private void markReach(StyleEngine engine, @Nullable InvalidationReach reach) {
        if (reach == null) return;
        if (!frozen) markBelow(engine, reach.below());
        markBeside(engine, reach);
    }

    private void markBelow(StyleEngine engine, @Nullable InvalidationSet below) {
        if (below == null) return;
        for (UIElement child : children) {
            if (!child.frozen) child.markReachable(engine, below);
        }
    }

    /** Marks what {@code reach} has of this element's siblings, or leaves it to the next pass if it has no end. */
    private void markBeside(StyleEngine engine, @Nullable InvalidationReach reach) {
        if (reach == null || reach.span() == 0 || parent == null || ambient) return;
        List<UIElement> siblings = parent.countedChildren();
        int next = reach.span() == InvalidationReach.ALL ? 0 : siblings.indexOf(this) + 1;
        if (reach.span() >= InvalidationReach.ALL_AFTER) {
            engine.siblingsReached(parent, next, reach);
            return;
        }
        int end = Math.min(siblings.size(), next + reach.span());
        for (int i = next; i < end; i++) {
            UIElement sibling = siblings.get(i);
            sibling.markReached(engine, reach.siblings() != null && reach.siblings().reaches(sibling),
                    reach.belowSiblings());
        }
    }

    /** A change on this to what a {@code :has()} reads: goes up to the containers it can change. */
    private void markUp(StyleEngine engine, UpReaches reaches, @Nullable UpReach up) {
        if (up != null) markUp(engine, reaches, up, this, null);
    }

    /**
     * Marks what {@code up} has from each container a {@code :has()} could be on, for a change at {@code from}: each
     * element above it, to the top of its tree, and that tree's host, for {@code :host:has()}; and as many before it, and
     * before each above it, as {@link UpReaches#siblings} says. Stops at one in {@code walked}, which was walked already.
     */
    static void markUp(StyleEngine engine, UpReaches reaches, UpReach up, UINode from, @Nullable Set<Object> walked) {
        for (UINode at = from; ; ) {
            UINode parent = at.parent;
            if (parent == null) return;
            int distance = reaches.siblings();
            if (distance > 0 && at instanceof UIElement element && !element.ambient) {
                List<UIElement> siblings = parent.countedChildren();
                int index = siblings.indexOf(at);
                for (int i = Math.max(0, index - distance); i < index; i++) markContainer(engine, up, siblings.get(i));
            }
            if (parent instanceof ShadowRoot root) {
                markContainer(engine, up, root.host());
                return;
            }
            if (walked != null && !walked.add(parent)) return;
            UIElement container = parent.asElement();
            if (container == null) return;
            markContainer(engine, up, container);
            at = parent;
        }
    }

    /** Marks what {@code up} has from {@code container}: itself, and what the rule reaches below and beside it. */
    static void markContainer(StyleEngine engine, @Nullable UpReach up, UIElement container) {
        UpReach.Target target = up == null ? null : up.of(container);
        if (target == null || container.styleEngine() != engine) return;
        container.markReached(engine, target.itself(), null);
        container.markReach(engine, target.reach());
    }

    /** Marks this element, when {@code itself}, and what {@code below} reaches. */
    final void markReached(StyleEngine engine, boolean itself, @Nullable InvalidationSet below) {
        // A whole family can be on its way out when one of them changes
        if (frozen || styleEngine() != engine) return;
        if (itself) {
            engine.markDirty(this);
            markThrough(engine);
        }
        markBelow(engine, below);
    }

    private void markReachable(StyleEngine engine, InvalidationSet reachable) {
        if (document != null && reachable.reaches(this)) {
            engine.markDirty(this);
            markThrough(engine);
        }
        for (UIElement child : children) {
            if (!child.frozen) child.markReachable(engine, reachable);
        }
    }

    /**
     * Marks what rules get to through this element, when what it is or what is around it changed: its exposed parts,
     * what {@code :host(...)} rules choose in its own shadow tree, and, if it is a slot, what is in it.
     */
    private void markThrough(StyleEngine engine) {
        if (backdrop != null && backdrop.styleEngine() == engine) engine.markDirty(backdrop);
        if (shadowRoot != null) {
            markExposedParts(shadowRoot, engine);
            InvalidationSet below = engine.reachBelowHost();
            if (below != null) {
                for (UIElement child : shadowRoot.children) {
                    if (!child.frozen) child.markReachable(engine, below);
                }
            }
        }
        if (this instanceof UISlot slot) slot.markSlotted(engine);
        if (generatedRoot != null) {
            for (UIElement box : generatedRoot.children) engine.markDirty(box);
        }
    }

    /**
     * Re-matches this node's own shadow parts, because a {@code ::part} rule is indexed under the
     * <b>host</b>.
     *
     * <p>{@code checkbox:checked::part(mark)} is a rule about the mark whose every selectable input —
     * the type, the classes, the state — belongs to the checkbox. So when the host re-matches, the
     * parts have to as well: nothing about the mark itself changed, and without this the mark keeps
     * the styles it matched when the host was last in some other state.</p>
     *
     * <p>It presents as the widget being unstyled in exactly one state, which is the failure the old
     * engine records three times over — once each for {@code :checked}, {@code :disabled} and
     * {@code :hover}, once per widget that met it, and each time repaired with a class the widget
     * flipped itself. Here it is the engine's business: a part is not something a widget should have
     * to remember to invalidate.</p>
     *
     * <p>Only nodes carrying a {@code part} name are marked — an unexposed node in a shadow tree is
     * unreachable from outside by construction, so nothing about the host can have changed what
     * matches it. A nested shadow root ends the walk: reaching into one needs {@code exportparts},
     * which does not exist yet, so there is nothing there for an outer rule to match.</p>
     */
    private static void markExposedParts(UINode at, StyleEngine engine) {
        for (UIElement child : at.children) {
            if (!child.frozen && !child.get(Attribute.PART).isEmpty()) engine.markDirty(child);
            if (child.shadowRoot == null) markExposedParts(child, engine);
        }
    }

    // ── Interaction state: the services write it, the cascade reads it (5.5) ─

    /** The input service's. A change is a pseudo-class change, so it re-matches. */
    public final void setHovered(boolean value) {
        if (hovered != value) { hovered = value; invalidateStateMatch(PseudoClasses.HOVER); }
    }

    /** The input service's. */
    public final void setPressed(boolean value) {
        if (pressed != value) { pressed = value; invalidateStateMatch(PseudoClasses.ACTIVE); }
    }

    /**
     * The focus service's. {@code visible} is what {@code :focus-visible} reads: a ring, which
     * keyboard and programmatic focus earn and a click does not — unless the node takes typing,
     * where a caret alone is a weak affordance.
     */
    public final void setFocused(boolean value, boolean visible) {
        setFocused(value);
        setFocusVisible(value && visible);
    }

    /**
     * Focus, and with it the ring -- a bare {@code setFocused} is PROGRAMMATIC by definition, and
     * programmatic focus rings, exactly as {@code requestFocus} does. Only the pointer path suppresses
     * it, and that goes through {@link #setFocused(boolean, boolean)}.
     *
     * <p><b>The ring cannot outlive the focus.</b> Leaving {@code focusVisible} alone here let a blurred
     * node keep {@code :focus-visible}, so an outline stayed on something that no longer had focus --
     * and nothing would clear it until that node was focused and blurred again through the service.</p>
     */
    public final void setFocused(boolean value) {
        if (focused != value) {
            focused = value;
            invalidateStateMatch(PseudoClasses.FOCUS);
            invalidateStateMatch(PseudoClasses.FOCUS_WITHIN);       // which this is part of: isFocusWithin()
        }
        setFocusVisible(value);
    }

    public final void setFocusVisible(boolean value) {
        if (focusVisible != value) { focusVisible = value; invalidateStateMatch(PseudoClasses.FOCUS_VISIBLE); }
    }

    /** The focus service's: an ancestor of the focus owner. */
    public final void setFocusWithin(boolean value) {
        if (focusWithin != value) { focusWithin = value; invalidateStateMatch(PseudoClasses.FOCUS_WITHIN); }
    }

    // ── States of an element's own ───────────────────────────────────────────

    /** Replaced on each change, as a worker may be reading it. */
    private Set<String> customStates = Collections.emptySet();

    /**
     * Turns a state of this element's own on or off. CSS reads it with {@code :state()}, as the web's
     * {@code ElementInternals.states}.
     *
     * <pre>{@code
     * public class QuestSlot extends UIElement {
     *     public void lock(boolean locked) {
     *         setState("locked", locked);
     *     }
     * }
     * }</pre>
     * <pre>{@code
     * questslot:state(locked)             { opacity: 0.5; }
     * questslot:not(:state(locked)):hover { border-color: gold; }
     * .board::part(slot):state(locked)    { opacity: 0.5; }
     * }</pre>
     *
     * <p>An element that is built from others can set theirs:</p>
     * <pre>{@code
     * row.setState("selected", row == chosen);     // .quest-row:state(selected)
     * }</pre>
     *
     * <ul>
     *   <li>Set a state only on your own elements and the ones you made. Another class's states are its own.</li>
     *   <li>The name has no colon, and is a CSS name: letters, numbers, {@code -} and {@code _}, not starting with a
     *       number.</li>
     *   <li>It is never saved or sent, as {@code :hover} is not. Set it on each side from what is.</li>
     *   <li>It has nothing to do with the built-in states: {@code setState("hover", true)} is {@code :state(hover)}.</li>
     * </ul>
     *
     * @throws IllegalArgumentException for a name that is not a CSS name
     */
    public final void setState(String name, boolean on) {
        // Before the name is checked, which makes objects: a widget may say the same every frame
        if (customStates.contains(name) == on) return;
        if (!CssSyntax.isName(name)) {
            throw new IllegalArgumentException("a state's name is a CSS name with no colon, such as 'locked': " + name);
        }
        Mutation m = beginMutation("changing a state");
        try {
            Set<String> next = new HashSet<>(customStates);
            if (on) next.add(name);
            else next.remove(name);
            customStates = next.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(next);
            StyleEngine engine = changedHere();
            if (engine != null) {
                markReach(engine, engine.reachOfCustomState(name, this));
                UpReaches up = engine.reachUp();
                if (up != null) markUp(engine, up, up.ofCustomState(name));
            }
        } finally {
            m.end();
        }
    }

    /** Whether the state {@code name}, which this element's own class sets, is on: {@code :state(name)}. */
    public final boolean hasState(String name) {
        return customStates.contains(name);
    }

    @Override
    public final Set<String> customStates() {
        return customStates;
    }

    // ── Focus policy, typing, chords ─────────────────────────────────────────

    /** Whether and how this node takes focus. */
    public final FocusPolicy focusPolicy() {
        return get(Attribute.FOCUS_POLICY);
    }

    public final UIElement setFocusPolicy(FocusPolicy policy) {
        return set(Attribute.FOCUS_POLICY, policy);
    }

    /**
     * Whether typing goes into this node — a text field, an editor. Space is then a character
     * rather than an activation, and focusing it rings however it was focused.
     */
    public boolean consumesTextInput() {
        return false;
    }

    /**
     * Where this node's text caret is, so an input method can open its candidate list beside it —
     * {@code {x, y, width, height}} in surface pixels, or null when there is no caret to show.
     *
     * <pre>{@code
     * float[] area = document.input().textInputArea();   // asks the focus owner
     * }</pre>
     *
     * <p>Only the focus owner is asked, and a host that can place an IME window reads it each frame.</p>
     */
    @Nullable
    public float[] textInputArea() {
        return null;
    }

    /**
     * Whether this node wants a MODIFIED chord for itself, before the keymap sees it.
     *
     * <p>The inverse of the old engine's yield lists: a widget stated which chords it would GIVE UP
     * ({@code TextEditor}'s own comment says the native keys must yield to a modified chord) and
     * forgetting one — Tab — made {@code Ctrl+Tab} indent a line while the window switcher never
     * heard the chord, with nothing failing, because an indent is a perfectly good thing for Tab to
     * do. A widget knows what it wants; it cannot know what every host might bind.</p>
     */
    public boolean claimsChord(int key, int modifiers) {
        return false;
    }

    /**
     * Whether this node takes a key press for itself, so the host must not see it: the declared twin of a
     * key-down listener that stops propagation. Asked of the focused node and its ancestors when the host
     * asks whether a key is ours ({@code KeyClaims}), which cannot run listeners once documents run on
     * their own threads.
     *
     * <pre>{@code
     * @Override
     * public boolean claimsKey(int key, char typed, int modifiers) {
     *     return key == CgKeyCodes.KEY_HOME || key == CgKeyCodes.KEY_END   // what onKeyDown handles
     *             || super.claimsKey(key, typed, modifiers);
     * }
     * }</pre>
     *
     * <p>A class whose listener sits on an element it does not own declares through {@link #claimKeys}
     * instead. An override that drops {@code super} loses those.</p>
     */
    public boolean claimsKey(int key, char typed, int modifiers) {
        return keyClaims != null && keyClaims.claims(key, typed, modifiers);
    }

    /** Claims made from outside, added to by {@link #claimKeys}. */
    @Nullable
    private KeyClaim keyClaims;

    /**
     * Declares keys a listener attached to this element takes, beside the listener.
     *
     * <pre>{@code
     * field.events.getGroup(KeyboardEvent.Down.class).attachListener(this::fieldKey);
     * field.claimKeys((key, typed, modifiers) -> key == CgKeyCodes.KEY_RETURN || key == CgKeyCodes.KEY_ESCAPE);
     * }</pre>
     */
    public UIElement claimKeys(KeyClaim claim) {
        KeyClaim before = keyClaims;
        keyClaims = before == null ? claim
                : (key, typed, modifiers) -> before.claims(key, typed, modifiers) || claim.claims(key, typed, modifiers);
        return this;
    }

    // ── The attribute-backed state, under the names the widget layer already uses ──
    //
    // Each is one line over `set`, and each keeps a family of call sites mechanical for M6: 171 for
    // hit-test, 74 for `setDisplayed`, and every `setEnabled` in the layer. The attribute is the
    // storage and the method is the door -- a widget should not have to know which key it is.

    /** {@code :disabled} when false, and the input service refuses it. */
    public UIElement setEnabled(boolean enabled) {
        return set(Attribute.ENABLED, enabled);
    }

    /** Whether hit-testing may land here. Subtree-wide, like {@code pointer-events: none}. */
    public UIElement setHitTest(boolean hitTest) {
        return set(Attribute.HIT_TEST, hitTest);
    }

    /**
     * Whether the pointer at a surface point is on this element though outside its box: an area whose shape is not its
     * box, as an image map's {@code <area>} (Blink's {@code HTMLAreaElement::PointInArea}). Hit-testing asks it where
     * the box missed, so the element takes the pointer, {@code :hover} and the events there. False by default.
     *
     * <pre>{@code
     * @Override
     * public boolean hitsOutsideBox(float worldX, float worldY) {
     *     return region.contains(worldX, worldY);      // surface pixels, as the pointer's
     * }
     * }</pre>
     *
     * <ul>
     *   <li>Document thread, per pointer move: answer from what is already known, never compute a pick here.</li>
     *   <li>A clipping ancestor still bounds it: outside that ancestor's box the question is never asked.</li>
     * </ul>
     */
    public boolean hitsOutsideBox(float worldX, float worldY) {
        return false;
    }

    /**
     * The child whose background this element paints across its whole box instead of the child, as a browser's
     * canvas paints the root element's (CSS Backgrounds 3 §2.11.2): content that overflows and is scrolled to never
     * shows a gap in another colour. Null by default; a window's viewport answers its content.
     *
     * <pre>{@code
     * @Override
     * public UIElement backgroundFrom() {
     *     return content;              // a direct child; it paints its border, never its background
     * }
     * }</pre>
     *
     * <ul>
     *   <li>Only a direct child is honoured, or one further in that says it is {@link #backgroundTaken}.</li>
     *   <li>The colour and image move; the child's border, backdrop and shadow stay its own.</li>
     *   <li>Call {@link #repaint()} when the child's computed style changes, which this element cannot see.</li>
     * </ul>
     */
    @Nullable
    public UIElement backgroundFrom() {
        return null;
    }

    /** Whether something around this that is not its parent paints its background, by {@link #backgroundFrom}. */
    public boolean backgroundTaken() {
        return false;
    }

    /**
     * What the images of a background painted {@linkplain #backgroundFrom for another} are placed by, tiling on past it: null
     * for this element's own box. A browser's canvas places them by the root element's.
     */
    @Nullable
    public UIElement backgroundArea() {
        return null;
    }

    private boolean backdropBehind;

    /**
     * Whether what shows this element's document draws its {@code backdrop-filter} behind it, so its own paint leaves
     * that out: a window does, for the page that fills it. Its background is still its own.
     */
    public final boolean isBackdropBehind() {
        return backdropBehind;
    }

    /** @see #isBackdropBehind */
    public final void setBackdropBehind(boolean behind) {
        setBackdropBehind(behind, null);
    }

    /**
     * {@link #setBackdropBehind(boolean)}, except over {@code ownOver}: {x, y, width, height} rectangles in this box's
     * CSS pixels where this element's picture holds something of its own to filter, such as a popup under a menu.
     *
     * <pre>{@code
     * menu.setBackdropBehind(true, new float[][] {{0f, 0f, 120f, 40f}});   // blurs the popup under its top left
     * }</pre>
     */
    public final void setBackdropBehind(boolean behind, @Nullable float[][] ownOver) {
        float[][] over = behind ? ownOver : null;
        if (backdropBehind == behind && Arrays.deepEquals(backdropOver, over)) return;
        backdropBehind = behind;
        backdropOver = over;
        repaint();
    }

    /** Where a backdrop drawn {@linkplain #isBackdropBehind behind} is still this element's too; null for nowhere. */
    @Nullable
    public final float[][] backdropOver() {
        return backdropOver;
    }

    private float[][] backdropOver;

    public final boolean isHitTest() {
        return get(Attribute.HIT_TEST);
    }

    /**
     * Whether a press on scenery inside this subtree leaves focus alone. @see Attribute#RETAINS_FOCUS
     *
     * <pre>{@code
     * popup.setRetainsFocus(true);   // clicking its caption does not take the caret out of its field
     * }</pre>
     */
    public UIElement setRetainsFocus(boolean retains) {
        return set(Attribute.RETAINS_FOCUS, retains);
    }

    public final boolean retainsFocus() {
        return get(Attribute.RETAINS_FOCUS);
    }

    /** The HTML {@code inert} attribute: keeps its box, stops being interactive. Subtree-wide. */
    public UIElement setInert(boolean inert) {
        return set(Attribute.INERT, inert);
    }

    public final boolean isInertAttribute() {
        return get(Attribute.INERT);
    }

    /** Says only this node's box may appear or go: the box tree re-syncs this subtree rather than the document. */
    private boolean hostsOrdered() {
        Box box = box();
        if (box == null) return false;
        for (Box child : box.children()) {
            Integer order = child.node().getStyle().getComputed(StylePropertyRegistry.ORDER);
            if (order != null && order != 0) return true;
        }
        return false;
    }

    private void displayChanged() {
        UIDocument doc = document();
        if (doc != null) doc.fireStructureChanged(this);
    }

    /**
     * Shown or not — the old engine's {@code setDisplayed}, which wrote {@code display} at
     * {@code IMPORTANT} from 74 sites. @see Attribute#HIDDEN
     */
    public UIElement setDisplayed(boolean displayed) {
        boolean was = isDisplayed();
        set(Attribute.HIDDEN, !displayed);
        // Shown again, as after display: none: its next style is a first one, so nothing transitions from what it held
        // while hidden, and @starting-style applies
        UIDocument at = document();
        if (displayed && !was && at != null) at.styles().arriving(this);
        return this;
    }

    public final boolean isDisplayed() {
        return !get(Attribute.HIDDEN);
    }

    /**
     * What a pointer at world point {@code (worldX, worldY)}, which fell on this element's box, is over: this element, or
     * one of its descendants that have no box of their own. An {@code svg} answers the shape under the point.
     */
    public UIElement refineHit(float worldX, float worldY) {
        return this;
    }

    /**
     * Whether the element has a box of its own. An element that says no is styled and sits in the tree but is never laid
     * out or painted by the box tree: whatever holds it draws it, as an {@code svg} element draws its shapes.
     */
    public boolean hasLayoutBox() {
        return true;
    }

    /** @see Attribute#SCROLL_EXEMPT */
    public UIElement setScrollExempt(boolean exempt) {
        return set(Attribute.SCROLL_EXEMPT, exempt);
    }

    public final boolean isScrollExempt() {
        return scrollExempt;
    }

    // ── Class helpers ────────────────────────────────────────────────────────

    /**
     * Swaps whichever class starting with {@code prefix} is present for {@code next} (or none).
     *
     * <p>The recycled-row rule as a method: a template is a different row every time a view reuses
     * it, so ADDING {@code filetype-java} without removing {@code filetype-md} leaves both on the
     * node and the cascade resolves whichever happens to win — which reads as a random colour rather
     * than a stale class.</p>
     */
    public final UIElement swapPrefixedClass(String prefix, @Nullable String next) {
        List<String> stale = new ArrayList<>(1);
        for (String c : classes()) {
            if (c.startsWith(prefix) && !c.equals(next)) stale.add(c);
        }
        for (String c : stale) removeClass(c);
        if (next != null) addClass(next);
        return this;
    }

    // ── Default actions ──────────────────────────────────────────────────────

    /**
     * A widget's OWN behaviour for an event — what {@code preventDefault()} suppresses.
     *
     * <p>Fires in the TARGET phase only, and only when nothing called {@code preventDefault()}. That
     * is the whole distinction from an ordinary listener: a caller who attaches to {@code onMouseUp}
     * is watching, while a widget's activation IS the event's default action, and a listener that
     * cancels it must be able to.</p>
     */
    protected final <T extends UIEvent> void attachDefaultListener(
            EventListenerGroup<UIElement, T> group, UIEvent.Listener<UIElement, T> defaultAction) {
        group.attachDefaultListener(defaultAction);
    }

    // ── Dismissal ────────────────────────────────────────────────────────────

    /**
     * The <b>close-watcher</b> hook: something asked this node to close. Returns whether it did.
     *
     * <p>A general node hook rather than something wired only to a dialog, because the web's
     * {@code CloseWatcher} is a general primitive — a modal, a popover, a window frame and a mode all
     * answer it, and the cascade in {@link com.crystalgui.ui.service.Dismiss} asks whichever is on
     * top. Returning false means "not mine", and Escape carries on down the stack.</p>
     */
    public boolean requestClose() {
        return false;
    }

    /**
     * The element that opened this one, while it is open — the web's {@code window.opener}, GTK's
     * transient-for.
     *
     * <p>Whatever this element holds then answers to the opener rather than to wherever it is attached:
     * both walks outward — commands, keys, data, undo, and settings — step to it (see
     * {@link UINode#commandParent}), and light dismiss counts the opener as part of what it opened.</p>
     *
     * <pre>{@code
     * popup.setOpener(button);   // on show: Mod+Z inside the popup reaches the button's editor
     * popup.setOpener(null);     // on hide: back to where it is attached
     * }</pre>
     *
     * <p>{@code Popover} does both for itself. Clear it when the relationship ends, or the element keeps
     * answering to something it no longer belongs to.</p>
     */
    @Nullable
    public final UIElement opener() {
        return opener;
    }

    /** @see #opener() */
    public final UIElement setOpener(@Nullable UIElement opener) {
        if (this.opener == opener) return this;
        this.opener = opener;
        // It takes the opener's starting CSS values
        invalidateStyleMatch();
        return this;
    }

    // ── Scroll: per NODE, not per box ────────────────────────────────────────

    /**
     * How far this node's content is scrolled. On the node rather than on its box, deliberately: a
     * box is dropped when the subtree is frozen and rebuilt when it comes back, and an offset that
     * died with it would have to be captured and restored — which is the machinery freezing exists
     * to remove. A mirror of this subtree shows the same offset, which is right.
     */
    /**
     * Whether this node is a SCROLL CONTAINER -- CSS's own predicate, which {@code hidden}
     * satisfies and {@code clip} does not.
     *
     * <p>That pair is the whole reason both values exist: {@code overflow: hidden} establishes a
     * container and {@code scrollTop} works on it, it simply shows no bars, while {@code clip} is
     * the value that genuinely refuses to scroll.</p>
     *
     * <p><b>On the node rather than the box</b>, because it is a fact about the STYLE and nothing
     * about the layout -- so it can be asked of a node that has never been laid out, and of one
     * that is hidden and therefore has no box at all. {@code Box} delegates here.</p>
     */
    public final boolean isScrollContainer() {
        ComputedStyle style = computedStyle();
        return style.get(StylePropertyRegistry.OVERFLOW_X).isScrollContainer()
                || style.get(StylePropertyRegistry.OVERFLOW_Y).isScrollContainer();
    }

    /** Whether the USER may scroll it. {@code hidden} is a container that only code moves. */
    public final boolean allowsUserScrolling() {
        ComputedStyle style = computedStyle();
        return style.get(StylePropertyRegistry.OVERFLOW_X).allowsUserScrolling()
                || style.get(StylePropertyRegistry.OVERFLOW_Y).allowsUserScrolling();
    }

    public final float scrollLeft() {
        return scrollLeft;
    }

    private float scrolledX, scrolledY;

    /** The way the last scroll went across: -1 left, 1 right, 0 before any. */
    public final float lastScrolledX() {
        return scrolledX;
    }

    /** The way the last scroll went down: -1 up, 1 down, 0 before any. */
    public final float lastScrolledY() {
        return scrolledY;
    }

    public final float scrollTop() {
        return scrollTop;
    }

    /** The box's, once it has clamped against the content it laid out. */
    public final void setScrollOffsets(float left, float top) {
        if (left == scrollLeft && top == scrollTop) return;
        // The way it went, for scroll-state(scrolled: ...)
        if (left != scrollLeft) scrolledX = Math.signum(left - scrollLeft);
        if (top != scrollTop) scrolledY = Math.signum(top - scrollTop);
        this.scrollLeft = left;
        this.scrollTop = top;
        if (box != null && box.hasScrollbars()) repaint();
        // What the box hosts moves, which only a recompose of this box shows. Widgets write offsets
        // directly during a thumb drag, so the box's own setter is not the only way in.
        Box box = box();
        if (box != null) box.tree().transformsChanged(box);
        // A `local` background moves with the contents, so this element's own picture changed too
        if (box != null && computedStyle().get(StylePropertyRegistry.BACKGROUND_ATTACHMENT).values()
                .contains(BackgroundAttachment.LOCAL)) repaint();
    }

    /**
     * How far this node's content extends, when the LAID-OUT content is not the answer — a negative
     * return means "read the box", which is the default and what every ordinary node wants.
     *
     * <p>This exists for one shape and it is not an optimisation: a VIRTUALISED view realises a
     * dozen rows of ten thousand, so the boxes under it describe the window rather than the content.
     * A list overrides this with {@code model.size() * rowHeight}, and its scrollbar thumb, its
     * maximum offset and its wheel travel are all correct with nothing else to wire — the old engine
     * spelled the same thing as a {@code getScrollHeight} override and its javadoc says exactly why
     * the children cannot be asked.</p>
     *
     * @param horizontal the width when true, the height when false
     */
    public float scrollExtent(boolean horizontal) {
        return -1f;
    }

    /**
     * Scrolls this node's content to an offset, as the web's {@code scrollTo}: snapped by {@code scroll-snap-type} and
     * eased by {@code scroll-behavior}.
     *
     * <pre>{@code
     * list.scrollTo(0f, 0f);        // back to the top
     * strip.scrollBy(40f, 0f);      // one wheel notch right, to the next snap point if it snaps
     * }</pre>
     *
     * <p>A scrollbar thumb drag calls {@link Box#setScroll} instead: easing toward a thumb the hand is holding makes
     * it lag by the animation's duration.</p>
     */
    public final void scrollTo(float left, float top) {
        if (box() != null) scrollState().scroll(left, top, false);
    }

    /**
     * Scrolls by an amount from where the scroll is heading, so notches in quick succession add up. A snapping
     * container goes on to the next point that way, and stops at a {@code scroll-snap-stop: always}.
     */
    public final void scrollBy(float left, float top) {
        if (box() == null) return;
        ScrollState state = scrollState();
        state.scroll(state.aimLeft() + left, state.aimTop() + top, true);
    }

    /**
     * The wheel's default on this element: scrolls it where its {@code overflow} is {@code auto} or {@code scroll},
     * and takes the event when it moved, so what is outside does not also move. {@code Input} calls it after the
     * element's own listeners; one that calls {@code preventDefault} stops it. Shift scrolls sideways, as does a plain
     * wheel where that is the only way; with Ctrl or Super the wheel is left to the keymap.
     */
    public final void wheelScroll(MouseEvent.Scroll event) {
        Box shown = box();
        if (shown == null || !isEnabled()) return;
        int held = Input.modifiersNow();
        if (KeyStroke.hasMod(held) || CgModifiers.hasCtrl(held) || CgModifiers.hasSuper(held)) return;
        boolean down = takesWheel(false) && shown.maxScrollTop() > 0f;
        float across = takesWheel(true) ? shown.maxScrollLeft() - shown.minScrollLeft() : 0f;
        boolean horizontal = CgModifiers.hasShift(held) || !down && across > 0f;
        if (!(horizontal ? across > 0f : down)) return;

        // One gesture belongs to one view: a view further out holding it lets this one pass it on; this one holding
        // it keeps it even at the end. @see Input#wheelLatch
        UIDocument window = document();
        UIElement latched = window == null ? null : window.input().wheelLatch();
        if (latched != null && latched != this && isComposedAncestor(latched)) return;

        float view = horizontal ? shown.clientWidth() : shown.clientHeight();
        float delta = event.getScroll() * Math.min(wheelStep(), Math.max(1f, view * WHEEL_MOST_OF_VIEW));
        float before = aim(horizontal);
        if (horizontal) scrollBy(delta, 0f);
        else scrollBy(0f, delta);
        boolean moved = aim(horizontal) != before;

        // Claimed when it moved, when the gesture is already ours, or when overscroll is contained here; otherwise it
        // chains outwards, as browsers do between gestures
        OverscrollBehavior overscroll = getStyle().computed().get(horizontal
                ? StylePropertyRegistry.OVERSCROLL_BEHAVIOR_X : StylePropertyRegistry.OVERSCROLL_BEHAVIOR_Y);
        if (moved || latched == this || overscroll != null && overscroll != OverscrollBehavior.AUTO) {
            if (window != null && (moved || latched == this)) window.input().latchWheel(this);
            event.preventDefault();
            event.stopPropagation();
        }
    }

    /** Whether the wheel may scroll this axis. A scroll view takes it however its overflow is set. */
    protected boolean takesWheel(boolean horizontal) {
        return computedStyle().get(horizontal ? StylePropertyRegistry.OVERFLOW_X : StylePropertyRegistry.OVERFLOW_Y)
                .allowsUserScrolling();
    }

    /**
     * How far one wheel notch scrolls, in pixels: Chrome's 100. A view with lines of its own answers three of those.
     *
     * <pre>{@code
     * @Override protected float wheelStep() {
     *     return 3 * lineHeight();
     * }
     * }</pre>
     */
    protected float wheelStep() {
        return 100f;
    }

    private boolean isComposedAncestor(UIElement candidate) {
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) {
            if (at == candidate) return true;
        }
        return false;
    }

    /* Where this axis is heading */
    private float aim(boolean horizontal) {
        if (horizontal) return scrolled() ? scrollState.aimLeft() : scrollLeft();
        return scrolled() ? scrollState.aimTop() : scrollTop();
    }

    /** How far a notch goes at most, as a share of the view, so what was at its edge stays in sight: Chromium's. */
    private static final float WHEEL_MOST_OF_VIEW = 0.875f;

    /** What this node's scrolling remembers between frames, made on first use. */
    public final ScrollState scrollState() {
        if (scrollState == null) scrollState = new ScrollState(this);
        return scrollState;
    }

    /** Whether {@link #scrollState} has been made: nothing has scrolled or snapped here otherwise. */
    public final boolean scrolled() {
        return scrollState != null;
    }

    // ── The fluent style writers ─────────────────────────────────────────────

    /**
     * Configures this node's layout group, writing at whatever origin the group is currently on
     * (INLINE unless a pipeline says otherwise) — {@code node.layout(l -> l.width(100f))}.
     *
     * <p>Kept from {@code UIElement} with the same name and the same shape because 185 call sites in
     * the widget layer read it, and because it is the ordinary way a widget states geometry it owns.
     * It is <b>not</b> a way for a widget to state its own SIZE from measured content — that is what
     * {@link com.crystalgui.ui.box.Measurable} is for, and writing a measured height back into the
     * cascade is exactly the feedback loop the three-tree design removes.</p>
     */
    public UIElement layout(Consumer<LayoutGroup> configurator) {
        configurator.accept(getStyle().getLayoutGroup());
        return this;
    }

    /** As {@link #layout}, for the visual group — {@code background}, {@code opacity}, {@code color}. */
    public UIElement generalStyle(Consumer<GeneralGroup> configurator) {
        configurator.accept(getStyle().getGeneralGroup());
        return this;
    }

    /** As {@link #layout}, for the whole store, when a caller needs both groups. */
    public UIElement style(Consumer<ElementStyle> configurator) {
        configurator.accept(getStyle());
        return this;
    }

    // ── Coordinates ──────────────────────────────────────────────────────────

    /**
     * Converts a point in <b>surface</b> pixels — what the platform reports and what a
     * {@code MouseEvent} carries — into this node's own space, with <b>this box's origin at
     * {@code (0, 0)}</b>.
     *
     * <p>Through the box's world matrix, so every transform and every ancestor's scroll is applied.
     * Returns the point unchanged when the node has no box yet, which is the honest answer for a node
     * nothing has laid out: the alternative is a plausible number computed from an identity matrix.</p>
     *
     * <h3>The origin is at zero, and the old engine's was not</h3>
     *
     * <p>{@code screenToLocal} converted out of surface pixels into the element's layout space and did
     * <em>not</em> subtract the element's own origin, so its answer was an absolute layout coordinate
     * comparable to {@code getRuntimeCache().getX()}. That is a genuinely useful thing and it is also
     * the single most reliably-misread method in the old engine: read as "relative to the element" — as
     * its own name says — it invites adding the origin back, which is what {@code snapZoneAt} did, so
     * the snap zone a drag reported was displaced by however far along the desktop the window was and
     * armed at roughly double speed. It never presents as a conversion, because it is wrong by a
     * different amount every time.</p>
     *
     * <p>Putting the origin at zero removes the question. A caller wanting the absolute coordinate adds
     * {@code box().x()} deliberately, and one wanting the offset within the node — which is nearly
     * everybody: a caret index, a slider fraction, a drag delta — needs nothing.</p>
     */
    public final Vector2f toLocal(float surfaceX, float surfaceY) {
        Box b = box;
        if (b == null) return new Vector2f(surfaceX, surfaceY);
        return Transform2D.apply(b.worldToLocal(), surfaceX, surfaceY);
    }

    /**
     * Whether a point in <b>surface</b> pixels lands inside this node's border box.
     *
     * <p>Geometry only: it says nothing about whether a press would actually be <em>delivered</em>
     * here — {@code hit-test: none}, an inert subtree, a modal in another scope and anything painted
     * over the top all make this true and the hit false. That is what it is for. A slider discarding
     * a synthesized keyboard press whose coordinates are wherever the mouse happens to be is asking
     * "is the pointer over me", not "would the pointer reach me".</p>
     *
     * <p>False for a node with no box, which is a node nothing has laid out — no point is over it.</p>
     */
    public final boolean containsSurfacePoint(float surfaceX, float surfaceY) {
        Box b = box;
        if (b == null) return false;
        Vector2f local = Transform2D.apply(b.worldToLocal(), surfaceX, surfaceY);
        // HALF-OPEN, exactly as `Box.hitTest` is. Two predicates that disagree about a point on the
        // far edge is the engine's own worst failure wearing a smaller hat: a box at x=0 of width 200
        // covers pixels 0..199, and an inclusive bound makes it and its neighbour both claim 200 --
        // so `containsSurfacePoint` says yes where a real click resolves to the other one.
        return local.x() >= 0f && local.y() >= 0f && local.x() < b.width() && local.y() < b.height();
    }

    // ── Reporting a state change ─────────────────────────────────────────────

    /**
     * Reports that this widget's serializable state changed — re-read at flush time.
     *
     * <p><b>Attributed to the nearest node the far side has heard of</b>, which on this engine is the
     * nearest node <em>outside</em> every enclosing shadow tree. A {@code Button}'s label is a
     * {@link com.crystalgui.ui.box.UIText} in the button's shadow root and never travels as a node
     * of its own, so {@code button.setText(...)} has to dirty the <em>Button</em>, whose contract
     * carries the text. The old engine walked out of internal children for exactly this and said so;
     * the shadow boundary is the same boundary, spelled by the engine instead of by a flag.</p>
     *
     * <p>The walk is a loop rather than one hop because shadow trees nest: a widget built out of
     * other widgets puts its parts inside <em>their</em> shadow roots, and stopping at the first host
     * would dirty a node that is itself invisible to a peer.</p>
     *
     * <h3>Why this is not optional, and why nothing would have said so</h3>
     *
     * <p>A shadow subtree inherits a {@code null} observer (see {@link #attachedTo}), which is right
     * for structure and for attributes — a part being inserted or gaining a class is genuinely not
     * something a peer can act on. State is the exception, and without this walk the report is
     * dropped at the boundary: the widget is correct locally, the server's tree is correct, the dirty
     * set is simply never filled, and a viewer keeps whatever the description said forever. That is
     * one step earlier than the defect {@code AGENTS.md} already records as <i>"a dirty set that is
     * cleared without being encoded is indistinguishable from one that was never filled"</i>, and it
     * is silent in the same way — no error at any layer.</p>
     */
    protected final void notifyStateChanged() {
        UIElement target = this;
        // A BINDING ON ANY HOST OF THE WALK HEARS IT: the widget itself, and the widget built out of it.
        target.stateReported();
        for (ShadowRoot root = target.containingShadowRoot(); root != null;
                root = target.containingShadowRoot()) {
            target = root.host();
            target.stateReported();
        }
        TreeObserver.Dispatch.stateChanged(target.observer, target);
    }

    @Override
    public String toString() {
        return "<" + name + (id.isEmpty() ? "" : " #" + id) + (classes.isEmpty() ? "" : " ." + String.join(".", classes)) + ">";
    }

    // ── Being resized ────────────────────────────────────────────────────────
    //
    // AMBIENT, like scrolling. `resize` is a CSS property that applies to elements generally, so a node
    // grows handles because a sheet says so -- see ResizeHandles -- and everything a drag needs to ask
    // it is answered here, correctly, by default. A widget that positions itself some other way
    // overrides one method; nothing has to be implemented, registered or looked up to be resizable.

    /** On a node whose WIDTH the reader has taken. @see #markUserSized */
    public static final String USER_SIZED_WIDTH_STATE = "user-sized-width";

    /** On a node whose HEIGHT the reader has taken. @see #markUserSized */
    public static final String USER_SIZED_HEIGHT_STATE = "user-sized-height";

    /**
     * The box a resize is kept inside, or {@code null} for no clamp.
     *
     * <p>Only meaningful for an out-of-flow node, which is the same set that has leading handles at
     * all — for anything in flow, {@code left}/{@code top} are a relative nudge rather than a position
     * and there is nothing to clamp against.</p>
     *
     * <p><b>A promoted node answers what it was promoted INTO</b>, not the parent it still hangs from.
     * Promotion re-parents the BOX and leaves the node where it was appended, so the two are different
     * elements — and {@link #resizeOriginTop} reads the box. Answering the node's parent measured a
     * bound in one space against an origin in another: a dialog opened from a panel could not be grown
     * past {@code panelHeight - itsOwnYOnScreen}, a ceiling with no relation to the dialog, the panel or
     * any height it had been given, and one that MOVED when the window did.</p>
     */
    @Nullable
    public UIElement resizeContainingBlock() {
        UIDocument document = document();
        if (document != null && document.isPromoted(this)) {
            UIElement host = document.promotionHost(this);
            return host != null ? host : document.topLayerNodeIfPresent();
        }
        return parentElement();
    }

    /**
     * The smallest, in pixels, layout may squeeze this element to on an axis: a floor the box tree applies as its
     * {@code min-width}/{@code min-height} when it is not stated higher. Zero (none) by default.
     *
     * <pre>{@code
     * @Override public float layoutFloor(boolean vertical) { return minimumSize(vertical); }   // a split, a dock
     * }</pre>
     *
     * <p>For a composite whose parts state floors of their own: without it a flex parent squeezes it below them and
     * they overflow, clipped, losing their rounded corners. Read again whenever a style or the tree changes, for an element whose
     * {@link #hasLayoutFloor} says so.</p>
     */
    public float layoutFloor(boolean vertical) {
        return 0f;
    }

    /** Whether {@link #layoutFloor} is this element's to answer: return true with an override of it. */
    public boolean hasLayoutFloor() {
        return false;
    }

    /**
     * Whether a leading edge may move this node's origin — i.e. whether it is out of flow.
     *
     * <p>{@code false} keeps the trailing three handles — bottom, right and the corner — which is
     * CSS's own default grabber, and drops the five that would have to reposition anything. A top or
     * left handle has to shift the origin as it resizes, or the opposite edge would travel instead of
     * staying put, and that only works where {@code left}/{@code top} genuinely place the box. On an
     * in-flow node they are a <em>relative offset</em>: the box slides but its flow position does not,
     * so it silently overlaps the sibling above while everything below carries on as if nothing moved.
     * Refusing the handle is the faithful answer, because <b>CSS {@code resize} never moves a box at
     * all</b> — eight handles are our extension, and it applies where it is meaningful.</p>
     *
     * <p><b>It also decides whether a resize is CLAMPED to the containing block</b>, which is the half
     * that is silent when this answers wrongly. Returning {@code true} unconditionally — as the port
     * first did — bounds an in-flow box by its own parent, and a parent sized BY THAT BOX is exactly as
     * tall as it already is: {@code height = min(desired, parent.height() - y)} is then a no-op, so the
     * bottom edge is dead while the right edge, in a full-width row, still works. It reads as one axis
     * of the widget being unwired rather than as a clamp that should never have run.</p>
     */
    public boolean canMoveResizeOrigin() {
        UIDocument document = document();
        if (document != null && document.isPromoted(this)) return true;
        return computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE;
    }

    /**
     * Whether a user resize keeps this box's <b>trailing</b> edges inside its containing block.
     *
     * <p>True for anything that is simply placed somewhere — a panel parked in a corner should not be
     * resizable straight out through it. False for anything that clamps its own position, and the two
     * rules have to agree or the element is more free to be dragged than to be grown:
     * {@link com.crystalgui.core.window.WindowClamp} bounds a window's ORIGIN and says nothing about its
     * far edge, so a window can be dragged half off the bottom of the screen and then refuse to be
     * resized there — the handle simply stops, with the pointer still on it.</p>
     *
     * <pre>{@code
     * // I clamp my own position, so my far edges are nobody else's business
     * public boolean confinesResizeToContainingBlock() { return false; }
     * }</pre>
     *
     * <p>The LEADING edges are bounded either way, and that is not an inconsistency: a leading edge
     * grows by moving the origin, and an origin that is clamped while the size keeps growing means the
     * two disagree — the far edge slides away from the pointer.</p>
     */
    public boolean confinesResizeToContainingBlock() {
        return true;
    }

    /**
     * Where this node's left edge sits within its containing block.
     *
     * <p><b>The box, never a written inset.</b> The old engine read the {@code left} inset and answered
     * {@code 0} for {@code auto}, which is the teleport-to-the-corner bug: {@code auto} means "wherever
     * the static position put it", and that is only zero for a box with no inset on that axis at all —
     * a panel anchored by {@code right}/{@code bottom} has an {@code auto} {@code left} and is nowhere
     * near it. {@code Box.x()} is the offset from the host's border-box origin, which is exactly the
     * {@code left} a leading drag has to write back.</p>
     */
    public float resizeOriginLeft() {
        Box box = box();
        return box == null ? 0f : box.x();
    }

    /** @see #resizeOriginLeft */
    public float resizeOriginTop() {
        Box box = box();
        return box == null ? 0f : box.y();
    }

    /**
     * Moves the origin, so a leading edge pins the opposite one.
     *
     * <p><b>The one method a widget overrides.</b> Written at INLINE, the origin CSS gives a user
     * resize, so an author's {@code !important} still wins — and that is right for any node that
     * positions itself with {@code left}/{@code top}. A node whose position is owned by something else
     * says so here instead: an anchored popup hands it to its own move, so placement stops competing
     * for the property, and a window clamps it to the work area.</p>
     */
    public void applyResizeOrigin(float left, float top) {
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.left(left).top(top));
    }

    /**
     * A drag has claimed an axis, and anything that sizes this node itself must stand down.
     *
     * <p><b>Records only; it never clears anything.</b> A resize writes at INLINE, per spec, and a
     * widget that sizes itself writes higher — so without this the handle would look dead on that axis:
     * the drag writes a width and the widget writes over it on the next frame. Withdrawing the widget's
     * own declarations instead would beat an AUTHOR's {@code !important} in the same stroke, because
     * those share one origin bucket.</p>
     *
     * <p><b>The classes ARE the state</b>, which is why this needs no field. A sheet can see it —
     * that is what lets a documentation popup release its width floor and ceiling the moment the
     * reader takes hold of an edge — and state a node flips from its own code belongs on a class
     * rather than a pseudo-class.</p>
     */
    public void markUserSized(boolean width, boolean height) {
        if (width) setState(USER_SIZED_WIDTH_STATE, true);
        if (height) setState(USER_SIZED_HEIGHT_STATE, true);
    }

    /** @see #markUserSized */
    public boolean isUserSizedWidth() {
        return hasState(USER_SIZED_WIDTH_STATE);
    }

    /** @see #markUserSized */
    public boolean isUserSizedHeight() {
        return hasState(USER_SIZED_HEIGHT_STATE);
    }

    /**
     * Forgets both, for a node that has been given genuinely new content to size to.
     *
     * <p><b>And the size itself, which is the whole of what "clear" means.</b> A resize writes
     * {@code width}/{@code height} at INLINE, so dropping the classes alone leaves that size winning
     * every cascade for the rest of the node's life: the sheet's floor and ceiling come back and
     * neither can be seen underneath it. On screen the node reopens at whatever it was last dragged to
     * — for a documentation popup, the previous SYMBOL's size.</p>
     *
     * <p>Withdrawn rather than written back: writing the resting value would be a second INLINE
     * candidate outranking the sheet for good.</p>
     */
    public void clearUserSizing() {
        if (!isUserSizedWidth() && !isUserSizedHeight()) return;
        setState(USER_SIZED_WIDTH_STATE, false);
        setState(USER_SIZED_HEIGHT_STATE, false);
        getStyle().removeCandidates(LayoutProperties.WIDTH, slot -> slot.origin() == StyleOrigin.INLINE);
        getStyle().removeCandidates(LayoutProperties.HEIGHT, slot -> slot.origin() == StyleOrigin.INLINE);
    }

    /**
     * The drag settled on this geometry — called LAST, so an override sees the size the resize
     * actually achieved rather than the one it asked for.
     */
    public void onUserResize(int handleDx, int handleDy, float width, float height) {
    }
}
