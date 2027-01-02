package com.crystalgui.ui.dom;

import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.media.CgMediaHost;
import com.crystalgui.ui.service.TextSelection;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.core.async.Broadcast;
import com.crystalgui.core.async.Published;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.async.UiThread;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.signal.Connection;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.sheet.PageDeclarations;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.DocumentTimeline;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxTree;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.ui.service.Dismiss;
import com.crystalgui.ui.service.Focus;
import com.crystalgui.ui.service.Fullscreen;
import com.crystalgui.ui.service.Input;
import com.crystalgui.ui.service.Lifecycle;
import dev.vfyjxf.taffy.style.TaffyPosition;
import com.crystalgui.core.CrystalGuiCore;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Queue;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import lombok.Getter;

/**
 * The root of a tree, and the owner of what a tree has exactly one of: the frame thread, the id index, the cascade,
 * the box tree, the services and the lifecycle queue.
 *
 * <pre>{@code
 * UIDocument document = new UIDocument();
 * document.append(root);
 * document.frame(delta, width, height);   // animation, style, layout, input: nothing drawn
 * document.paint(ctx);                    // into a frame its owner opened
 * }</pre>
 *
 * <ul>
 *   <li>The thread that runs the first frame owns the tree: every mutation entry calls {@link #require}, and any
 *       other thread is refused. A tree nothing frames (a test, a server) is free.</li>
 *   <li>{@code connected}, {@code disconnected} and {@code slotChanged} run after the outermost mutation, in queued
 *       order, with slots assigned first. A callback may mutate; an observer notification may not.</li>
 *   <li>A host normally runs a document through a viewport ({@code CgUiViewport}), not by calling {@link #frame} itself.</li>
 * </ul>
 */
public final class UIDocument extends UIElement {

    /**
     * Widget state that outlives its widget, or null when the host persists none. Held here because attaching and
     * detaching, the moments a widget's state is read, are only seen by the document.
     */
    @Nullable
    private SessionState<?> sessionState;

    public void setSessionState(@Nullable SessionState<?> state) {
        this.sessionState = state;
    }

    @Nullable
    public SessionState<?> sessionState() {
        return sessionState;
    }

    /**
     * This surface's own commands, beside {@code Commands.process()}: what a palette lists for this surface, so
     * one window's verbs never show in another's picker.
     */
    @Getter
    private final Commands commands = new Commands();

    @Nullable
    private volatile Thread frameThread;

    private final Map<String, UIElement> byId = new HashMap<>();

    /** The cascade over this tree. Sheets are installed here, for the whole tree or for a subtree. */
    private final StyleEngine styles = new StyleEngine(this::allNodes);

    private int depth;
    private boolean notifying;
    private boolean draining;
    private final ArrayDeque<Runnable> callbacks = new ArrayDeque<>();
    private final Set<ShadowRoot> dirtyShadowRoots = new LinkedHashSet<>();
    private final List<StructureListener> structureListeners = new ArrayList<>();
    /** The root of a tree, which owns the frame thread, the id index and the observer. */
    public static final Name NAME = Name.of("document");

    @Nullable
    private BoxTree boxes;
    @Nullable
    private Input input;
    @Nullable
    private Focus focus;
    @Nullable
    private FrameScheduler scheduler;
    @Nullable
    private Lifecycle lifecycle;
    @Nullable
    private Dismiss dismiss;
    private Fullscreen fullscreen;

    public UIDocument() {
        super(NAME);
        this.document = this;
        // Before any node is styled: services register more than names (a resize handle), and a tree built in
        // process decodes nothing that would bootstrap them. Idempotent.
        UIElementRegistry.bootstrap();
        // The engine hands what Chromium's rule allows to the compositor that presents this document, if one does
        styles.animations().compositor(this::compositesMotion,
                () -> timeline().paused() ? 0 : timeline().playbackRate());
    }

    /** Whether a compositor presents this document's frames and plays its promoted animations. */
    private boolean compositesMotion() {
        Owner by = owner;
        return by != null && by.compositesMotion();
    }

    // ── The frame thread ─────────────────────────────────────────────────────

    /**
     * Claims the current thread as the one that runs frames for this tree. {@link #frame} claims it on the first
     * frame; a test that mutates before any frame calls this to arm the check.
     */
    public UIDocument markFrameThread() {
        frameThread = Thread.currentThread();
        return this;
    }

    // ── The owner ────────────────────────────────────────────────────────────

    /**
     * Who runs a document's thread: a viewport, which frames it and feeds it input. Application code never implements
     * one; it reaches the document's thread through {@link #execute}.
     *
     * <pre>{@code
     * UIDocument.Ownership owned = document.own(new UIDocument.Owner() {
     *     public boolean isCurrent() { return sequence.isCurrent(); }
     *     public void execute(Runnable work) { sequence.execute(work); }
     *     public String name() { return sequence.name(); }
     * });
     * Runnable readings = owned.readExtracts();   // the host's side of a frame
     * owned.release();                            // the viewport closed
     * }</pre>
     */
    public interface Owner {
        /** Whether the calling code is on the document's thread now. */
        boolean isCurrent();

        /** Runs {@code work} on the document's thread, after what is queued there. */
        void execute(Runnable work);

        /**
         * Runs {@code work} on the document's thread now if the calling thread holds it further up its stack, waiting for
         * the caller: a posted task would then never run. Answers whether it ran.
         */
        default boolean runHeld(Runnable work) {
            return false;
        }

        /** For messages: what runs the document. */
        String name();

        /** Whether a compositor moves and fades between the document's frames, so animations may be handed to it. */
        default boolean compositesMotion() {
            return false;
        }
    }

    /**
     * What {@link #own} hands its caller, and nobody else: the host's side of the document.
     *
     * <ul>
     *   <li>{@link #readExtracts} runs on the host's thread, at its frame, never the document's.</li>
     *   <li>After {@link #release} it does nothing; the document is free to be owned again.</li>
     * </ul>
     */
    public final class Ownership {
        private final Owner by;

        private Ownership(Owner by) {
            this.by = by;
        }

        /** The extracts' readings for this frame, taken on the calling thread; null when none is registered. */
        @Nullable
        public Runnable readExtracts() {
            return owner == by ? extracts.read() : null;
        }

        /** Gives the document back: from now on the thread that next runs a frame owns it. */
        public void release() {
            if (owner != by) return;
            owner = null;
            frameThread = null;
            released = true;
            end();
        }
    }

    @Nullable
    private volatile Owner owner;
    @Nullable
    private volatile CgPlacement soundsAt;

    /** Where this document's sounds come from: a panel's place in the world, or null for the player's ears. */
    public void soundsAt(@Nullable CgPlacement at) {
        soundsAt = at;
    }

    @Nullable
    public CgPlacement soundsAt() {
        return soundsAt;
    }

    /**
     * Gives this document to {@code owner}: from now on it is touched only on the owner's thread, which
     * {@link #require} asks rather than a thread. Once: a viewport owns one document.
     *
     * @throws IllegalStateException if another owner holds it
     */
    public Ownership own(Owner owner) {
        Objects.requireNonNull(owner, "owner");
        if (this.owner != null) throw new IllegalStateException("The document is already owned by " + this.owner.name());
        this.owner = owner;
        frameThread = null;
        released = false;
        // Given back once and owned again: what it plays starts over
        synchronized (this) {
            media = null;
        }
        return new Ownership(owner);
    }

    /** Set when an owner gives the document back, until another owns it. */
    private volatile boolean released;

    /**
     * Whether its owner gave it back (a closed viewport) and nothing owns it since: work polled for it from elsewhere,
     * a host-frame hook, stops here. Any thread.
     *
     * <pre>{@code
     * if (document.isReleased()) { hook.disconnect(); return; }   // the application closed with the node still in it
     * }</pre>
     */
    public boolean isReleased() {
        return released;
    }

    private final List<Runnable> ends = new CopyOnWriteArrayList<>();

    /**
     * Runs {@code work} each time this document {@link #end}s: its application stopped working, or its owner gave it
     * back. The tree is left standing, so what an element holds outside it, such as a playing player, is let go here.
     *
     * <pre>{@code
     * whileConnected(() -> document().onEnd(this::silence));
     * }</pre>
     *
     * <ul>
     *   <li>It may run on another thread than the document's, which may be gone: do only thread-safe work.</li>
     * </ul>
     */
    public Connection onEnd(Runnable work) {
        ends.add(work);
        return () -> ends.remove(work);
    }

    /** The document is not going to be used again. Any thread. */
    public void end() {
        media().close();
        for (Runnable work : ends) {
            try {
                work.run();
            } catch (RuntimeException failed) {
                CrystalGuiCore.LOGGER.error("[cgui] ending a document", failed);
            }
        }
    }

    /** Whether the calling code is on this document's thread: its owner's, else the one that framed it. */
    public boolean isCurrent() {
        Owner by = owner;
        if (by != null) return by.isCurrent();
        Thread known = frameThread;
        return known == null || known == Thread.currentThread();
    }

    /** {@link Owner#runHeld}: for a caller about to wait for this document, which may be waiting for it. */
    public boolean runHeld(Runnable work) {
        Owner by = owner;
        return by != null && by.runHeld(work);
    }

    /**
     * Runs {@code work} on this document: at once on its thread, else after what is queued there, or at the start of
     * its next frame when nothing owns it. From any thread.
     *
     * <pre>{@code
     * connection.onWindow(spec -> document.execute(() -> desktop.open(spec)));
     * }</pre>
     */
    public void execute(Runnable work) {
        if (isCurrent()) {
            // Still named the running one, when another document's code asked
            try (Running ignored = current() == this ? null : makeCurrent()) {
                work.run();
            }
            return;
        }
        Owner by = owner;
        if (by == null) {
            post(work);
            return;
        }
        by.execute(() -> {
            try (Running ignored = makeCurrent()) {
                work.run();
            }
        });
    }

    // ── Locals ───────────────────────────────────────────────────────────────

    /**
     * State a feature keeps per document, without the document knowing the feature (Blink's
     * {@code Supplement<Document>}): made on first use, gone with the document, touched on its thread.
     *
     * <pre>{@code
     * public static final UIDocument.Local<InspectorSubject> SUBJECT =
     *         UIDocument.Local.of("inspector-subject", document -> new InspectorSubject());
     *
     * InspectorSubject subject = element.document().local(SUBJECT);
     * }</pre>
     *
     * <ul>
     *   <li>One key per kind of state, held in a {@code static final}: the key's identity is the slot.</li>
     *   <li>The value is the document's, so it holds no node of another document and crosses no sequence.</li>
     * </ul>
     *
     * @param <T> what the document keeps
     */
    public static final class Local<T> {
        private final String name;
        private final Function<UIDocument, T> make;

        private Local(String name, Function<UIDocument, T> make) {
            this.name = name;
            this.make = make;
        }

        /** A slot named {@code name}, filled by {@code make} the first time a document is asked. */
        public static <T> Local<T> of(String name, Function<UIDocument, T> make) {
            return new Local<>(Objects.requireNonNull(name, "name"), Objects.requireNonNull(make, "make"));
        }

        @Override
        public String toString() {
            return "Local(" + name + ")";
        }
    }

    /** Made on first use: most documents keep none. */
    @Nullable
    private Map<Local<?>, Object> locals;

    /** This document's value for {@code key}, made on first ask. On the document's thread. */
    @SuppressWarnings("unchecked")
    public <T> T local(Local<T> key) {
        require("A document local");
        if (locals == null) locals = new IdentityHashMap<>();
        Object held = locals.get(key);
        if (held == null) {
            held = Objects.requireNonNull(key.make.apply(this), key.name);
            locals.put(key, held);
        }
        return (T) held;
    }

    /**
     * Runs {@code work} on this document later, never at once: after what is queued on its owner, or at the start of
     * its next frame while nothing owns it. From any thread. What a {@code Broadcast} delivers through, so an event
     * never runs inside the post that caused it.
     */
    public void later(Runnable work) {
        Owner by = owner;
        if (by == null) {
            post(work);
            return;
        }
        by.execute(() -> {
            try (Running ignored = makeCurrent()) {
                work.run();
            }
        });
    }

    static {
        PageDeclarations.askedBy(() -> {
            UIDocument running = current();
            return running == null ? null : running.styles;
        });
        // A subscriber made inside a running document is told on that document, wherever it runs by then.
        Broadcast.deliverThrough(() -> {
            UIDocument running = UIDocument.RUNNING.get();
            return running == null ? null : running::later;
        });
    }

    // ── Reading the host ─────────────────────────────────────────────────────

    private final Extracts extracts = new Extracts(this);
    /** Answers from other threads, run on this document at the start of its next frame. */
    private final Queue<Runnable> inbox = new ConcurrentLinkedQueue<>();

    /** Registers an extract; the public form is {@link UINode#extract}, which ties it to a node's time in the tree. */
    <T> Connection addExtract(CgHostThread thread, Supplier<T> read, Consumer<T> use) {
        return extracts.add(Objects.requireNonNull(thread, "thread"), Objects.requireNonNull(read, "read"),
                Objects.requireNonNull(use, "use"));
    }

    /** Runs {@code work} on this document at the start of its next frame. From any thread. */
    public void post(Runnable work) {
        inbox.add(work);
    }

    /** The first frame claims its thread, as does a frame after the claiming thread died. */
    private void claimFrameThread() {
        if (owner != null) {
            require("A frame");
            return;
        }
        Thread owner = frameThread;
        if (owner == Thread.currentThread()) return;
        if (owner == null || !owner.isAlive()) {
            markFrameThread();
            return;
        }
        require("A frame");
    }

    @Nullable
    Thread frameThread() {
        return frameThread;
    }

    /** Refuses a caller on any thread but the document's: its owner's, else the frame thread once one is claimed. */
    public void require(String what) {
        Owner by = owner;
        if (by == null) {
            UiThread.require(what, frameThread);
            return;
        }
        if (!UiThread.isEnforcing() || by.isCurrent()) return;
        UiSequence running = UiSequence.current();
        throw new IllegalStateException(what + " must happen on the document's thread (" + by.name() + "), not on "
                + (running == null ? "thread " + Thread.currentThread().getName() : running.name())
                + ". Post it there: document.execute(...).");
    }

    // ── The running document ─────────────────────────────────────────────────

    private static final ThreadLocal<UIDocument> RUNNING = new ThreadLocal<>();

    static {
        // What is played while a document's code runs is that document's
        CgMediaHost.resolveWith(() -> {
            UIDocument running = RUNNING.get();
            return running == null ? null : running.media();
        });
    }

    private CgMediaHost media;
    private volatile boolean activated;

    /**
     * Whether somebody has acted on this document: pressed or typed in it, or opened the application it belongs to. What
     * may make noise unasked, as an autoplaying video, waits for it, as a browser's page does.
     */
    public boolean userActivated() {
        return activated;
    }

    /** Says somebody acted on this document, for a host that opens it on their press. */
    public void userActivate() {
        activated = true;
    }

    /**
     * What this document's code plays: its players and sounds, under one mute and volume, ended when it {@link #end}s.
     * {@code CgMedia.open} and {@code CgSounds} file them here themselves while the document is {@link #current()}.
     *
     * <pre>{@code
     * if (document.media().audible()) tab.mark(Speaker.SHOWN);
     * document.media().muted(true);
     * }</pre>
     */
    public synchronized CgMediaHost media() {
        if (media == null) media = new CgMediaHost();
        return media;
    }

    /** The document whose frame, input event or task is running on this thread, or null. */
    @Nullable
    public static UIDocument current() {
        return RUNNING.get();
    }

    /** A scope in which this document is {@link #current()}; closing restores the previous one. */
    public interface Running extends AutoCloseable {
        @Override
        void close();
    }

    /**
     * Makes this document {@link #current()} on this thread until the scope closes. Scopes nest.
     *
     * <pre>{@code
     * try (UIDocument.Running ignored = document.makeCurrent()) {
     *     document.input().consumeMouseEvent(event);
     * }
     * }</pre>
     */
    public Running makeCurrent() {
        UIDocument previous = RUNNING.get();
        RUNNING.set(this);
        UiThread.enter();
        return () -> {
            UiThread.exit();
            RUNNING.set(previous);
        };
    }

    // ── Style ────────────────────────────────────────────────────────────────

    public StyleEngine styles() {
        return styles;
    }

    /** The document's box tree, built on first use: layout, world matrices, hit-testing. */
    public BoxTree boxes() {
        if (boxes == null) boxes = new BoxTree(this);
        return boxes;
    }

    // ── Services ─────────────────────────────────────────────────────────────

    /** Platform events in, tree events out: the hit test, the dispatch, the mode stack. */
    public Input input() {
        if (input == null) input = new Input(this);
        return input;
    }

    /** One focus owner, one traversal, one inertness predicate — over focus navigation scopes. */
    @Nullable
    private TextSelection selection;

    @Nullable
    TextSelection selectionIfMade() {
        return selection;
    }

    /** The text a player has selected in this document. */
    public TextSelection selection() {
        // Made on first use, which is on this document's thread: a press asks for it
        if (selection == null) selection = new TextSelection(this);
        return selection;
    }

    /** A text's words changed, so what holds offsets into them moves with them. */
    public void textChanged() {
        if (selection != null) selection.pageChanged();
    }

    public Focus focus() {
        if (focus == null) focus = new Focus(this);
        return focus;
    }

    /** The document's frame callbacks: work each frame, after layout, on the next frame, and timers on its time. */
    public FrameScheduler scheduler() {
        if (scheduler == null) scheduler = new FrameScheduler(() -> timeline().nanos());
        return scheduler;
    }

    // ── The top layer ────────────────────────────────────────────────────────

    /** Where anchored popups may go, when that is more than the document. @see #setPopupBounds */
    @Nullable
    private AnchoredPlacement.Rect popupBounds;

    /**
     * Lets anchored popups (menus, tooltips, lists, pickers) go past the document's own box: they flip, clamp and fit
     * against {@code bounds}, in the document's CSS pixels from its top-left, which may start left of or above it. Null,
     * the default, is the document itself. For a host that shows the top layer over more than the document is, such as a
     * desktop showing an application's popups past its window. Document thread.
     *
     * <pre>{@code
     * // the window at (200, 100) of a 1920 x 1040 work area
     * document.setPopupBounds(new AnchoredPlacement.Rect(-200, -100, 1920, 1040));
     * }</pre>
     *
     * <p>The host must draw and hit-test what lands outside. Dialogs and whatever else centres in the document keep to
     * it.</p>
     */
    public void setPopupBounds(@Nullable AnchoredPlacement.Rect bounds) {
        popupBounds = bounds;
    }

    /** @see #setPopupBounds */
    @Nullable
    public AnchoredPlacement.Rect popupBounds() {
        return popupBounds;
    }

    /** @see #topLayer() */
    public static final Name TOP_LAYER = Name.of("top-layer");

    @Nullable
    private UIElement topLayerNode;

    /**
     * Promoted nodes in the order they were promoted, each against the host it asked for — or {@code this} for the
     * top layer, which may not be built yet when the promotion is made.
     */
    private final LinkedHashMap<UIElement, UIElement> promoted = new LinkedHashMap<>();

    /**
     * Promotes {@code node} into the top layer, or raises it if already promoted: the web's {@code showPopover()}, a
     * call rather than a property.
     *
     * <pre>{@code
     * document.promote(popup);     // above everything, out of every overflow clip
     * document.promote(popup);     // again: raised to the top
     * document.demote(popup);      // back in flow
     * }</pre>
     *
     * <p>Recorded on the node, never on its box: a box is rebuilt whenever its subtree is hidden or restructured, and
     * the box tree re-applies this set on every sync.</p>
     */
    public void promote(UIElement node) {
        promote(node, null);
    }

    /**
     * Promotes {@code node} into {@code host} rather than the top layer: for what belongs above its panel but under a
     * compositor's chrome, as a dialog under the taskbar. Hosting decides the containing block and the paint order
     * together.
     *
     * <pre>{@code
     * document.promote(dialog, document.workArea());
     * }</pre>
     *
     * @param host where to host it, or null (or the document) for the top layer
     */
    public void promote(UIElement node, @Nullable UIElement host) {
        Objects.requireNonNull(node, "node");
        if (node == this) throw new IllegalArgumentException("the document cannot be promoted");
        // The document means the top layer, which is what makes `this` safe as the stored sentinel.
        UIElement into = host == null ? this : host;
        if (into == this) topLayerNode();
        promoted.remove(node);
        promoted.put(node, into);
        fireStructureChanged();
    }

    /**
     * {@link #promote(UIElement)} beneath everything already promoted: for what covers the page and not the menus
     * over it, as a window filling the screen.
     *
     * <pre>{@code
     * document.promoteBeneath(window);   // over every window and the taskbar, under the popups
     * }</pre>
     */
    public void promoteBeneath(UIElement node) {
        LinkedHashMap<UIElement, UIElement> above = new LinkedHashMap<>(promoted);
        above.remove(node);
        promoted.clear();
        promote(node);
        promoted.putAll(above);
    }

    /** Where {@code node} was promoted to; null for the top layer, and when it is not promoted. */
    @Nullable
    public UIElement promotionHost(UIElement node) {
        UIElement host = promoted.get(node);
        return host == this ? null : host;
    }

    /** Takes {@code node} out of the top layer, restoring ordinary layout, paint and hit-testing. */
    public void demote(UIElement node) {
        if (promoted.remove(node) != null) fireStructureChanged();
    }

    public boolean isPromoted(UIElement node) {
        return promoted.containsKey(node);
    }

    /** What is promoted, bottom-most first. The box tree's, on every sync. */
    public Collection<UIElement> promotedNodes() {
        return Collections.unmodifiableCollection(promoted.keySet());
    }

    /** The layer's node if one has been built, never building it. The box tree's, per sync. */
    @Nullable
    public UIElement topLayerNodeIfPresent() {
        return topLayerNode;
    }

    /**
     * Keeps the top layer the last child, whatever is appended after it: paint and hit-test order read sibling order,
     * and a desktop appended after the layer would draw over every popup and take its clicks. {@code append} funnels
     * through here.
     */
    @Override
    public UIElement insertAt(int index, UIElement child) {
        super.insertAt(index, child);
        if (topLayerNode != null && child != topLayerNode && topLayerNode.parent() == this) {
            List<UIElement> kids = children();
            // moveTo reads its index AFTER the node is taken out, so the post-removal end is size() - 1.
            if (kids.get(kids.size() - 1) != topLayerNode) topLayerNode.moveTo(this, kids.size() - 1);
        }
        return this;
    }

    /**
     * Builds the top layer as {@code node}, a {@link #TOP_LAYER} element of the caller's own kind, in place of a plain
     * one: for a document whose popups something else shows, as a surface.
     *
     * <pre>{@code
     * document.useTopLayer(new PopupLayer());   // before anything is promoted
     * }</pre>
     *
     * <p>Throws once the layer exists: call it straight after the document is made.</p>
     */
    public void useTopLayer(UIElement node) {
        if (topLayerNode != null) throw new IllegalStateException("the top layer is already built");
        topLayerNode = Objects.requireNonNull(node, "node");
        append(node);
        styleTopLayer(node);
    }

    /** The layer's node, built on first use. The box tree resolves its box. */
    public UIElement topLayerNode() {
        if (topLayerNode == null) {
            topLayerNode = new UIElement(TOP_LAYER);
            append(topLayerNode);
            styleTopLayer(topLayerNode);
        }
        return topLayerNode;
    }

    /**
     * The viewport's size: a promoted element's percentages resolve against this node, its host. Written inline and
     * after the append, since a style set on a detached node resolves nothing.
     */
    private static void styleTopLayer(UIElement node) {
        node.layout(l -> l.positionType(TaffyPosition.ABSOLUTE)
                .left(0f)
                .top(0f)
                .widthPercent(100f)
                .heightPercent(100f));
    }

    /**
     * The top layer's box: CSS Position 4's, where a promoted node escapes every {@code overflow: hidden} ancestor.
     * Promote with {@link #promote}.
     *
     * <ul>
     *   <li>It stacks what it hosts by insertion and ignores {@code z-index}, per spec, so promoting again raises.</li>
     *   <li>It takes no hit-test space ({@code base/reset.css}'s {@code top-layer} rule): only what is promoted into it
     *       takes clicks.</li>
     * </ul>
     *
     * @return the host box, or null before the first layout has given the layer one
     */
    @Nullable
    public Box topLayer() {
        Box box = boxes().boxOf(topLayerNode());
        if (box != null) box.setStacksByInsertion(true);
        return box;
    }

    /** Whether anything is promoted. Never builds the layer. */
    public boolean hasTopLayerContent() {
        if (topLayerNode == null) return false;
        Box box = boxes().boxOf(topLayerNode);
        return box != null && !box.children().isEmpty();
    }

    /**
     * Where an overlay lives in the node tree: the nearest ancestor of {@code near} that accepts children, or the
     * document. Promotion decides where it draws; this decides what it inherits from and dies with.
     *
     * <pre>{@code
     * document.overlayHost(clicked);   // a context menu: inherits the clicked panel's colours
     * document.overlayHost(null);      // a command palette: the document's
     * }</pre>
     */
    public UIElement overlayHost(@Nullable UIElement near) {
        for (UIElement node = near; node != null; node = node.parentElement()) {
            if (UIElementRegistry.contractFor(node.name()).acceptsDescribedChildren()) return node;
        }
        return this;
    }

    /**
     * The area a floating overlay may travel in: a compositor's work area when one is declared and still in this
     * tree, else the document. A dialog paints above every window but is not dragged over the taskbar.
     */
    public UIElement workArea() {
        return workArea != null && workArea.document() == this ? workArea : this;
    }

    /** Declared by a compositor about its own work area. @see #workArea() */
    public void setWorkArea(@Nullable UIElement area) {
        this.workArea = area;
    }

    @Nullable
    private UIElement workArea;

    /** Parents an overlay somewhere legal and returns it. Use this rather than a bare append. */
    public <T extends UIElement> T addOverlay(T overlay, @Nullable UIElement near) {
        if (overlay.parent() == null) overlayHost(near).append(overlay);
        return overlay;
    }

    /** How a thing on top goes away: Escape's stack and light dismiss's. Created on first use. */
    public Dismiss dismiss() {
        if (dismiss == null) dismiss = new Dismiss(this);
        return dismiss;
    }

    /** The element filling the screen. Created on first use. */
    public Fullscreen fullscreen() {
        if (fullscreen == null) fullscreen = new Fullscreen(this);
        return fullscreen;
    }

    /** Freeze, thaw, destroy. */
    public Lifecycle lifecycle() {
        if (lifecycle == null) lifecycle = new Lifecycle(this);
        return lifecycle;
    }

    // ── Document-level data providers ───────────────────────────────────────────────────────────

    private final List<DataProvider> scopeProviders = new ArrayList<>();

    /**
     * Registers a provider {@code DataContext} asks last, once nothing in the element chain has answered: for an
     * answer whose owner is not an ancestor of what asks, as the desktop's active window for a command run from the
     * palette.
     *
     * <pre>{@code
     * document.addDataProvider(key -> key == WindowFrame.WINDOW_FRAME ? activeWindow : null);   // as Desktop does
     * }</pre>
     *
     * Remove it when its owner leaves the tree, or it answers for something gone.
     */
    public void addDataProvider(DataProvider provider) {
        if (provider != null && !scopeProviders.contains(provider)) scopeProviders.add(provider);
    }

    /** Drops a provider. */
    public void removeDataProvider(DataProvider provider) {
        scopeProviders.remove(provider);
    }

    @Override
    public List<DataProvider> scopeProviders() {
        return Collections.unmodifiableList(scopeProviders);
    }

    /**
     * A whole frame with nothing drawn: the hover is invalidated, motion advances, the cascade settles, layout runs
     * once, and the pointer is diffed against the layout that just ran. When that diff moves the hover, style and
     * layout run once more, so {@code :hover} lands on the right element this frame. The host paints after.
     */
    public void frame(float deltaSeconds, float width, float height) {
        // A frame reads every published state (registries, settings) at one generation.
        try (Running ignored = makeCurrent(); Published.Pin pinned = Published.pin()) {
            // Owned, this is work inside the host's frame, which alone opens one in the trace.
            if (owner == null) {
                UiTrace.frameBegin();
                runFrame(deltaSeconds, width, height);
            } else {
                long timed = CgTrace.stamp(UiTrace.FRAME);
                runFrame(deltaSeconds, width, height);
                CgTrace.zoneDone(UiTrace.FRAME, "doc:frame", timed);
            }
        }
    }

    /**
     * {@link FontFamilyCache#generation()} when text was last measured. Read by a frame only: a dedicated server builds
     * documents and has no fonts.
     */
    private int fontGeneration = -1;

    /** A font changed under text already laid out, as when a web font lands: lay it out and paint it again. */
    private void remeasureForFonts() {
        int now = FontFamilyCache.generation();
        if (now == fontGeneration) return;
        boolean first = fontGeneration == -1;
        fontGeneration = now;
        if (first) return;
        for (UIElement node : composedSubtree()) {
            node.markTreeDirty();
            node.repaint();
        }
    }

    private void runFrame(float deltaSeconds, float width, float height) {
        claimFrameThread();
        // One time for the whole frame: every animation, transition and timer of it reads this
        styles.getTimeline().sample();
        for (Runnable arrived; (arrived = inbox.poll()) != null; ) {
            UiSequence.checkpoint();
            arrived.run();
        }
        // Unowned, the host calls this on its own thread, which is where an extract reads; an owner reads them itself.
        if (owner == null) {
            Runnable delivery = extracts.read();
            if (delivery != null) delivery.run();
        }
        if (JobScheduler.hasShared()) {
            CgTrace.add(UiTrace.FRAME, "jobs-busy", JobScheduler.shared().pendingCount());
            long drained = CgTrace.stamp(UiTrace.FRAME);
            JobScheduler.shared().drain();
            CgTrace.zoneDone(UiTrace.FRAME, "frame:jobs", drained);
        }
        remeasureForFonts();
        input().beginFrame();
        // Readings, not counts: a hook re-registered every frame without its twin dropped shows as growth here.
        CgTrace.counter(UiTrace.FRAME, "anim-hooks", scheduler().hookCount());
        CgTrace.counter(UiTrace.FRAME, "anim-after-layout-hooks", scheduler().afterLayoutCount());
        long timed = CgTrace.stamp(UiTrace.FRAME);
        scheduler().tick(deltaSeconds);
        CgTrace.zoneDone(UiTrace.FRAME, "frame:hooks", timed);
        styles.viewport(width, height);
        calculateStyle(deltaSeconds);
        timed = CgTrace.stamp(UiTrace.FRAME);
        layout(width, height);
        CgTrace.zoneDone(UiTrace.FRAME, "frame:layout", timed);
        // Before endFrame, so a placement made here is what the hover diff and the paint both see.
        timed = CgTrace.stamp(UiTrace.FRAME);
        restyleForContainers(width, height);
        showNearby(width, height, false);
        settleAfterLayout(width, height, deltaSeconds);
        CgTrace.zoneDone(UiTrace.FRAME, "frame:afterLayout", timed);
        timed = CgTrace.stamp(UiTrace.FRAME);
        boolean hoverMoved = input().endFrame();
        CgTrace.zoneDone(UiTrace.FRAME, "frame:input", timed);
        if (hoverMoved) {
            // The hover moved after the cascade ran, so `:hover` would sit on the element the pointer left for a
            // frame (a recycled list row). It settles too: an enter dispatched above can show a tooltip, and this is
            // the tip's first layout, which its placer needs.
            timed = CgTrace.stamp(UiTrace.FRAME);
            calculateStyle(0f);
            layout(width, height);
            settleAfterLayout(width, height, 0f);
            CgTrace.zoneDone(UiTrace.FRAME, "frame:hover", timed);
        }
    }

    /**
     * How many times layout may re-run for what a post-layout hook wrote: one pass makes the box a hook waits for,
     * the next carries the position it writes. Bounded so a hook that answers differently each pass costs a constant.
     */
    public static final int MAX_SETTLE_PASSES = 2;

    /**
     * Re-runs style and layout for what the post-layout hooks wrote: the one place layout feeds back into itself. A
     * node placed from its own measured size (a popup flipping against its width, a dialog centring on its height)
     * places itself in an {@code afterLayout} hook, and this lands that placement in the same frame.
     *
     * <ul>
     *   <li>Style is re-run at zero delta: transitions were ticked once this frame.</li>
     *   <li>The hooks run on every pass, since the pass that creates a box is itself a layout. A placer is a fixed
     *       point and an unchanged candidate dirties nothing, so the loop ends on its own.</li>
     * </ul>
     */
    private void settleAfterLayout(float width, float height, float deltaSeconds) {
        for (int pass = 0; pass < MAX_SETTLE_PASSES; pass++) {
            // Time passes once a frame, however many passes run.
            if (!scheduler().tickAfterLayout(pass == 0 ? deltaSeconds : 0f)) break;
            int before = boxes().layoutPasses();
            calculateStyle(0f);
            layout(width, height);
            // Nothing recomputed: another round of hooks would see the tree they already saw.
            if (boxes().layoutPasses() == before) break;
        }
        // A hook can scroll
        showNearby(width, height, true);
        // For a hook that moved a box without dirtying layout (a compositor transform). Free when nothing moved.
        boxes().composeIfDirty();
    }

    /** Lays the document out at the viewport size: the box tree alone, no cascade. Run style first. */
    public void layout(float width, float height) {
        try (Running ignored = makeCurrent()) {
            boxes().layout(width, height);
        }
    }

    /** A frame's worth of work with nothing drawn: style, then layout. */
    public void update(float width, float height) {
        try (Running ignored = makeCurrent()) {
            styles.viewport(width, height);
            calculateStyle(0f);
            layout(width, height);
            restyleForContainers(width, height);
            showNearby(width, height, false);
        }
    }

    /** Rounds of showing what is near the view: what is shown is seldom its stand-in's size, which brings more near. */
    private static final int MAX_NEARBY_PASSES = 6;

    /** Styles and lays out what {@code content-visibility: auto} had left out and is near the view now. */
    private void showNearby(float width, float height, boolean inViewOnly) {
        for (int pass = 0; pass < MAX_NEARBY_PASSES && boxes().showNearby(inViewOnly || pass > 0); pass++) {
            calculateStyle(0f);
            layout(width, height);
        }
    }

    /** One more style and layout where a {@code @container} was asked about a size the layout then changed. */
    private void restyleForContainers(float width, float height) {
        if (!styles.containersResized()) return;
        calculateStyle(0f);
        layout(width, height);
    }

    /**
     * A number that holds while {@link #paint} would draw what it drew at the last call, or -1 while it has to be
     * painted to know: something paints its own content unannounced, a view transition runs, or art follows the
     * pointer. Call after {@link #frame}.
     *
     * <pre>{@code
     * long version = document.pictureVersion();
     * if (version < 0 || version != drawn) { record(document); drawn = version; }   // else the last picture stands
     * }</pre>
     *
     * <p>What is drawn with a material, or is still loading, changes without this moving: the canvas counts both
     * ({@code CgCanvas#liveDraws}, {@code #degradedDraws}), and whoever keeps a picture asks it too.</p>
     */
    public long pictureVersion() {
        try (Running ignored = makeCurrent()) {
            if (viewTransition != null || !scopedTransitions.isEmpty() || input().pointerArt() != null) return -1L;
            BoxTree boxes = boxes();
            boxes.composeIfDirty();
            return boxes.paintsDynamically() ? -1L : boxes.pictureVersion();
        }
    }

    /**
     * Paints the laid-out document into {@code ctx}, a frame its owner opened: the document owns no paint context, and
     * a viewport opens one for its content.
     */
    public void paint(CgUiPaintContext ctx) {
        try (Running ignored = makeCurrent()) {
            boxes().paint(ctx);
            // Cursor art goes over everything, inside no scissor. @see CursorDecoration
            input().paintCursorDecoration(ctx);
        }
    }

    /** The view transition running, if any. */
    @Nullable
    private ViewTransition viewTransition;

    /**
     * Runs {@code update} and animates what it changed, by each element's {@code view-transition-name}.
     *
     * <pre>{@code
     * document.startViewTransition(() -> list.insertAt(0, row));
     * }</pre>
     *
     * <p>One already running is skipped first. @see ViewTransition</p>
     */
    public ViewTransition startViewTransition(Runnable update) {
        return startViewTransition(update, new String[0]);
    }

    /**
     * {@link #startViewTransition(Runnable)} with types that CSS can tell apart:
     *
     * <pre>{@code
     * document.startViewTransition(() -> show(next), "forwards");
     * // :root:active-view-transition-type(forwards)::view-transition-old(root) { animation-name: leave-left; }
     * }</pre>
     */
    public ViewTransition startViewTransition(Runnable update, String... types) {
        if (viewTransition != null) viewTransition.skipTransition();
        return viewTransition = new ViewTransition(this, this, update, types);
    }

    /**
     * Every animation in the document, the web's {@code document.getAnimations()}: transitions and CSS animations in
     * tree order, then Java's in the order they were made. What is inside a shadow tree, such as a widget's own parts,
     * is on {@link ShadowRoot#getAnimations()}; {@link #getAnimationsWithParts()} has both.
     * {@code getAnimations(false)} is the document element's own.
     */
    @Override
    public List<Animation> getAnimations() {
        return super.getAnimations(true);
    }

    @Override
    public List<Animation> getAnimationsWithParts() {
        return super.getAnimationsWithParts();
    }

    /**
     * The document's time, as the web's {@code document.timeline}: the frame clock read once a frame, with the
     * document's own pause and playback rate. Every animation, transition and view transition here reads it.
     *
     * <pre>{@code
     * double ms = document.timeline().currentTime();
     * document.timeline().playbackRate(0.25);                 // slow motion, the whole document
     * document.timeline().virtualClock(() -> now);            // a test's own time, in nanoseconds
     * }</pre>
     */
    public DocumentTimeline timeline() {
        return styles.getTimeline();
    }

    /**
     * {@code element}'s document's time in seconds, as {@link #scheduler()} counts it: what a motion or a wait written in
     * Java times itself by. The host's for an element in no document.
     *
     * <pre>{@code
     * double started = UIDocument.timeOf(panel);
     * double progress = (UIDocument.timeOf(panel) - started) / 0.25;   // over a quarter of a second
     * }</pre>
     */
    public static double timeOf(UIElement element) {
        UIDocument document = element.document();
        return (document != null ? document.timeline().nanos() : DocumentTimeline.hostNanos()) / 1e9;
    }

    /** The scoped transitions running, by the element they cover. */
    private final Map<UIElement, ViewTransition> scopedTransitions = new IdentityHashMap<>();

    /** An element's own transition: {@link UIElement#startViewTransition}. */
    ViewTransition startViewTransition(UIElement scope, Runnable update, String... types) {
        ViewTransition running = scopedTransitions.get(scope);
        if (running != null) running.skipTransition();
        ViewTransition made = new ViewTransition(this, scope, update, types);
        scopedTransitions.put(scope, made);
        return made;
    }

    /** The scoped transition running on {@code scope}, or null. */
    @Nullable
    ViewTransition viewTransitionOn(UIElement scope) {
        return scopedTransitions.get(scope);
    }

    /** Every view transition running: the document's, and those on elements. */
    public List<ViewTransition> viewTransitions() {
        if (viewTransition == null && scopedTransitions.isEmpty()) return List.of();
        List<ViewTransition> out = new ArrayList<>(scopedTransitions.values());
        if (viewTransition != null) out.add(0, viewTransition);
        return out;
    }

    /** The view transition running, or null. */
    @Nullable
    public ViewTransition viewTransition() {
        return viewTransition;
    }

    void finished(ViewTransition transition) {
        if (viewTransition == transition) viewTransition = null;
        scopedTransitions.values().remove(transition);
    }

    /**
     * Hears every change to the composed structure (an insert, a remove, a move, a shadow root attached, a slot
     * reassigned, a {@code display} toggled), so a tree derived from this one is walked only on frames where
     * something moved.
     *
     * <pre>{@code
     * document.addStructureListener(where -> {
     *     if (where == null) rebuildEverything();
     *     else rebuildUnder(where);   // only where's own box may have appeared or gone
     * });
     * }</pre>
     */
    public void addStructureListener(StructureListener listener) {
        structureListeners.add(listener);
    }

    /** What {@link #addStructureListener} hears. */
    public interface StructureListener {
        /**
         * @param where the one node whose box may have appeared or gone, when nothing else in the composed tree
         *              moved -- a {@code hidden} or {@code display} toggle; null for any other change
         */
        void structureChanged(@Nullable UIElement where);
    }

    void fireStructureChanged() {
        fireStructureChanged(null);
    }

    void fireStructureChanged(@Nullable UIElement where) {
        styles.structureChanged();
        for (StructureListener listener : structureListeners) listener.structureChanged(where);
    }

    /** Runs the style pass: re-matches what is dirty, ticks transitions. */
    public void calculateStyle(float deltaSeconds) {
        try (Running ignored = makeCurrent()) {
            require("the style pass");
            // Read again here for a pass outside a frame; within a frame the clock reads what the frame's start read
            styles.getTimeline().sample();
            styles.calculateStyle(deltaSeconds);
            if (stale.isEmpty()) {
                styles.animations().holdEvents(false);
                return;
            }
            if (!styles.counts()) {
                // Nothing has been counted: once something counts, all of it is. Kept so, and nothing made, each pass
                if (stale.size() != 1 || !stale.contains(this)) {
                    stale.clear();
                    stale.add(this);
                }
                styles.animations().holdEvents(false);
                return;
            }
            // What it generates is new elements, which are stale in turn
            Set<UIElement> changed = new LinkedHashSet<>(stale);
            stale.clear();
            CounterWalk.update(this, changed);
            // A box it made has yet to be matched
            if (styles.hasPendingMatches()) styles.calculateStyle(0f);
            styles.animations().holdEvents(false);
        }
    }

    /** What something changed in since counters were last walked: elements that contain style, and the document. */
    private final Set<UIElement> stale = new LinkedHashSet<>();

    /** {@code at} was restyled, or its attributes or children moved: what counts around it is walked again. */
    void countersStale(UINode at) {
        UINode in = at;
        while (in != this && in != null && !(in instanceof UIElement element && element.countsAlone)) {
            in = in instanceof ShadowRoot root ? root.host() : in.composedParent();
        }
        if (in == null) return;
        stale.add((UIElement) in);
        // A list item not yet counted has no ::marker box, whose animation starts in this frame too
        if (styles.counts()) styles.animations().holdEvents(true);
    }

    /**
     * Every connected element, light and shadow: what a sheet change re-matches. A shadow root is not an element and
     * is walked through, never collected; frozen subtrees are skipped.
     */
    public List<UIElement> allNodes() {
        return nodesIn(this);
    }

    /** {@code top} and everything under it that is live, in the light tree and in shadow trees. */
    static List<UIElement> nodesIn(UINode top) {
        List<UIElement> out = new ArrayList<>();
        collect(top, out);
        return out;
    }

    private static void collect(UINode at, List<UIElement> into) {
        if (at.isFrozen()) return;   // frozen is not live: it matches nothing
        UIElement self = at.asElement();
        if (self != null) into.add(self);
        for (UIElement child : at.children()) collect(child, into);
        if (self != null && self.shadowRoot() != null) collect(self.shadowRoot(), into);
        if (self != null && self.generatedRoot != null) collect(self.generatedRoot, into);
    }

    // ── Ids ──────────────────────────────────────────────────────────────────

    /**
     * The connected node with this id, or null; the first to claim an id keeps it. From the index rather than a walk,
     * and unlike {@link UIElement#getElementById} it reaches inside shadow trees.
     */
    @Override
    @Nullable
    public UIElement getElementById(String id) {
        return byId.get(id);
    }

    void index(UIElement node) {
        // A use's copy keeps its id for selectors and is never what that id names
        if (!node.id().isEmpty() && !node.takesOuterRules()) byId.putIfAbsent(node.id(), node);
    }

    void unindex(UIElement node) {
        if (!node.id().isEmpty() && byId.get(node.id()) == node) byId.remove(node.id());
    }

    // ── Mutation bookkeeping ─────────────────────────────────────────────────

    void enter() {
        if (notifying) {
            throw new IllegalStateException("The tree cannot be mutated from inside an observer notification: "
                    + "the change being reported is still being made, and a second change under it would put "
                    + "the edit script out of order. Mutate from a lifecycle callback instead, which runs after.");
        }
        depth++;
    }

    void exit() {
        if (--depth == 0 && !draining) settle();
    }

    void notifyObserver(Runnable notification) {
        boolean was = notifying;
        notifying = true;
        try {
            notification.run();
        } finally {
            notifying = was;
        }
    }

    void queue(Runnable callback) {
        callbacks.add(callback);
    }

    void slotsDirty(ShadowRoot root) {
        dirtyShadowRoots.add(root);
    }

    /** Whether a mutation is in progress — a callback runs with this false. */
    public boolean isMutating() {
        return depth > 0;
    }

    private void settle() {
        draining = true;
        try {
            while (true) {
                if (!dirtyShadowRoots.isEmpty()) {
                    List<ShadowRoot> roots = new ArrayList<>(dirtyShadowRoots);
                    dirtyShadowRoots.clear();
                    for (ShadowRoot root : roots) root.ensureAssigned();
                    continue;
                }
                Runnable next = callbacks.poll();
                if (next == null) break;
                next.run();
            }
        } finally {
            draining = false;
        }
    }

    @Override
    public String toString() {
        return "<document>";
    }
}
