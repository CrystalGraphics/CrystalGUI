package com.crystalgui.ui.dom;

import java.util.AbstractList;
import java.util.function.Consumer;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsScope;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.style.property.layout.FlowDisplay;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.StyleScope;
import com.crystalgui.style.invalidation.SiblingChanges;
import com.crystalgui.style.invalidation.SiblingGroup;
import com.crystalgui.style.invalidation.UpReach;
import com.crystalgui.style.invalidation.UpReaches;
import com.crystalgui.ui.input.keymap.KeymapScope;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.Objects;
import java.util.function.Supplier;
import javax.annotation.Nullable;

/**
 * A node of the tree: <b>identity, a place among children, and the walks out</b> — and nothing else.
 *
 * <p>The DOM's {@code Node}, and the reason it exists here is the DOM's own: not everything in a tree
 * is an element. {@link ShadowRoot} is a {@code DocumentFragment} — it has children, a document and a
 * lifecycle, and it has no id, no classes, no attributes, no style, no box and no events. Before the
 * split it inherited all of those, so {@code shadowRoot.addClass(...)} compiled and the cascade
 * dutifully matched what it wrote.</p>
 *
 * <p><b>Every child is an element.</b> {@code ShadowRoot} and {@link UIDocument} are the only nodes
 * that are not, and both are roots — either can be a parent, neither can ever be a child. That is why
 * {@link #children()} answers {@code UIElement} while {@link #parent()} answers {@code UINode}, and
 * why {@link #parentElement()} exists for the common case, exactly as {@code parentNode} and
 * {@code parentElement} differ on the web.</p>
 *
 * <h3>What is here and what is not</h3>
 *
 * <p>Here: the light tree, the composed tree, the lifecycle callbacks, the observer wiring the mirror
 * reads, and the two interfaces that walk <em>outward</em> — {@link KeymapScope} and
 * {@link SettingsScope}. A shadow root must be transparent to both, which is what
 * {@link ShadowRoot#commandParent()} answering its host is for: encapsulation governs which rules
 * match a node, never which questions it may ask outward.</p>
 *
 * <p>Not here: everything a stylesheet, a box or an event needs. That is {@link UIElement}.</p>
 */
public abstract class UINode implements KeymapScope, SettingsScope, StyleScope, SiblingGroup {

    protected UINode(Name name) {
        this.name = Objects.requireNonNull(name, "name");
    }

    final Name name;

    @Nullable
    UINode parent;

    /** What opened this node, which the walks outward step to instead of {@link #parent}. @see UIElement#opener */
    @Nullable
    UIElement opener;


    /**
     * <b>{@code UIElement}, not {@code UINode}, and that is the narrower and truer type.</b>
     *
     * <p>{@link ShadowRoot} and {@link UIDocument} are the only nodes that are not elements, and both
     * are ROOTS — either can be a parent, neither can ever be a child. So every child really is an
     * element, and typing this {@code List<UINode>} would be strictly weaker: it would claim a shadow
     * root can be appended, which is what {@code refuseAsChild} used to check at run time and what
     * the signature now makes impossible.</p>
     *
     * <p>The web draws the same line for the same reason. {@code Node.childNodes} is a {@code NodeList}
     * only because there are Text and Comment nodes; {@code ParentNode.children} is an
     * {@code HTMLCollection} of <em>Elements</em>. This engine has no text node — text is a widget
     * over a box — so there is nothing left that is a child and not an element.</p>
     */
    final List<UIElement> children = new ArrayList<>();

    final List<UIElement> childrenView = Collections.unmodifiableList(children);

    /**
     * The shadow tree this node hosts, or null.
     *
     * <p>The FIELD is here and {@code attachShadow()} is on {@link UIElement}, which is the split
     * doing its job rather than a leak: the composed tree is defined in terms of shadow roots — a
     * host's composed children ARE its shadow tree's, and {@code retarget} walks out through them —
     * so every walk that reads this is a node's. What a shadow root must not be able to do is HOST
     * one, and it cannot, because the entry point is an element's.</p>
     */
    @Nullable
    ShadowRoot shadowRoot;
    /**
     * Holds the boxes made for {@code ::before} and {@code ::after}, apart from every tree a program walks: a second
     * shadow root, so what happens in it is retargeted to this element. Null until one is made.
     */
    ShadowRoot generatedRoot;
    UIElement generatedBefore, generatedAfter, generatedMarker;
    /** The element a {@code ::scroll-marker} stands for, and the marker an element has. @see ScrollControls */
    @Nullable
    UIElement generatedOrigin, scrollMarker;
    /** What its {@code ::scroll-marker}'s counters come to. @see CounterWalk */
    @Nullable
    String countedMarker;
    /** {@code ::before} or {@code ::after} where this is such a box. */
    String pseudoName;
    private List<UIElement> flatWithGenerated;

    boolean structural;

    @Nullable
    UISlot assignedSlot;

    /** The document this node is connected to, or null while detached. A document is its own. */
    @Nullable
    UIDocument document;

    /** Whether an ancestor link crosses into a shadow tree — such a node is never observed. */
    boolean inShadow;

    /**
     * An observer installed on THIS node by a source over it.
     *
     * <p>Bound to {@code UIElement} for the reason above one level on: the mirror describes the LIGHT
     * TREE, and {@code inserted(N node, N parent, int)} needs both ends describable. A shadow root is
     * never described — its {@code observer} is null by construction — which is why the two reporting
     * sites reach for {@link #asElement()} rather than widening the seam.</p>
     */
    @Nullable
    TreeObserver<UIElement> ownObserver;

    /** The observer this node reports to: its own, or the nearest ancestor's. Null in shadow. */
    @Nullable
    TreeObserver<UIElement> observer;

    boolean frozen;

    // ── Identity ────────────────────────────────────────────────────────────────

    public final Name name() {
        return name;
    }

    // ── KeymapScope and SettingsScope: the two walks OUT ────────────────────────

    /**
     * This node's own keymap, created on first ask.
     *
     * <p><b>Lazy, and null until asked</b>, which is what {@link #keymapOrNull()} answers: a keymap
     * per node would be a map on every one of thousands, for the handful that bind anything. The
     * same reasoning {@code SettingsScope} records for its own store.</p>
     *
     * <p>The walk that reads these was already here -- {@code KeymapResolver} and {@code Keymap} both
     * climb {@code commandParent()} asking each scope for one -- and NOTHING implemented it, so every
     * scope answered null and a widget-scoped binding could never resolve. Live machinery with no
     * supplier: nothing failed, the shortcut simply did nothing, which reads as the binding being
     * wrong rather than as there being nowhere to put it.</p>
     */
    public Keymap keymap() {
        // THROUGH `keymapOrNull()`, so a widget that already keeps its own -- TextEditor, GraphView,
        // ProjectFileTree all do, and they override that one -- hands back the keymap its commands
        // are actually bound in. Creating a second one here instead would answer an EMPTY keymap to
        // anyone asking the widget for its bindings, while the real ones still resolved: the widget
        // works and every query about it lies.
        Keymap existing = keymapOrNull();
        if (existing != null) return existing;
        if (keymap == null) keymap = new Keymap();
        return keymap;
    }

    /** The keymap this node ALREADY has, without making one. @see #keymap() */
    @Override
    @Nullable
    public Keymap keymapOrNull() {
        return keymap;
    }

    @Nullable Keymap keymap;

    /**
     * {@inheritDoc}
     *
     * <p>The LIGHT parent, deliberately. A command's subject is what the author built, and a
     * widget's own parts are not subjects — a press on a button's label resolves to the button, not
     * to the label, which is what makes {@code DataContext} answer the same thing however deep the
     * gesture landed.</p>
     *
     * <p><b>Except while something opened this node</b> ({@link UIElement#opener}), when it is the opener:
     * a popup is attached wherever it could be, which passes over every element that refuses children, so
     * a field lent to a toolbar's overflow sat outside the editor it edits and Mod+Z in it reached nothing.
     * IntelliJ's popup takes its data context from the component that showed it for the same reason.</p>
     */
    @Override
    @Nullable
    public KeymapScope commandParent() {
        return opener != null ? opener : parent;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>The DOCUMENT's, because that is where a document-level provider is registered and this
     * node is what gets asked.</b> {@code DataContext.fromWindow} calls this on the element a command
     * was invoked FROM, never on the document — so a node answering its own (empty) list means a
     * provider registered through {@link UIDocument#addDataProvider} is never consulted by anything,
     * and the two that exist ({@code Desktop}, {@code Crystal}) were both silently inert.</p>
     *
     * <p>This javadoc used to say the new engine had no such consumer yet, which was true when it was
     * written and stopped being true without the sentence changing. The failure is the shape that
     * makes it: the provider registers, the command resolves, and it resolves to nothing.</p>
     *
     * <p>{@link UIDocument} overrides this with its own list, so there is no recursion — and a
     * detached node has no document and correctly answers with nothing.</p>
     */
    @Override
    public List<DataProvider> scopeProviders() {
        UIDocument host = document();
        return host == null || host == this ? List.of() : host.scopeProviders();
    }

    @Nullable
    Settings settings;

    /**
     * This node's own settings, created on first ask.
     *
     * <p>VS Code resolves a setting's scope by URI; this resolves it by the TREE, which is why the
     * scope chain is the parent chain and every node is a scope rather than only the few that
     * happen to own a store today.</p>
     */
    @Override
    public Settings settings() {
        if (settings == null) settings = new Settings();
        return settings;
    }

    /**
     * The store <b>if one exists</b>, without bringing one into being.
     *
     * <p>Load-bearing, not an optimisation: {@code resolveRaw} visits every ancestor on every read,
     * so a walk that went through {@link #settings()} would allocate an empty store for each one and
     * keep it — turning a read into a write and giving the whole tree a store per node.</p>
     */
    @Override
    @Nullable
    public Settings settingsOrNull() {
        return settings;
    }

    /** The enclosing scope is the same step {@link #commandParent()} takes, opener included. */
    @Override
    @Nullable
    public SettingsScope settingsParent() {
        return opener != null ? opener : parent;
    }

    // ── Light tree ──────────────────────────────────────────────────────────────

    /**
     * This node as an element, or {@code null} for a {@link ShadowRoot}.
     *
     * <p>Used only where a mutation has to be REPORTED. {@code TreeObserver<N>} binds {@code N} to
     * {@code UIElement} and that is right: the mirror describes the light tree, and a shadow root is
     * never in one — its {@code observer} is null by construction. So the null branch here is exactly
     * the shadow case, where reporting is already a no-op.</p>
     */
    @Nullable
    final UIElement asElement() {
        return this instanceof UIElement element ? element : null;
    }

    /**
     * The parent as an ELEMENT, or {@code null} when there is none or it is a {@link ShadowRoot}.
     *
     * <p>The web's {@code parentElement} beside {@code parentNode}, and the reason both exist is the
     * same here: a shadow root is a parent and is not an element, so a walk that wants to ask its
     * parent something an element answers has to say which question it is asking. A null here means
     * "the walk reached a shadow boundary", which is nearly always the right place to stop.</p>
     */
    @Nullable
    public final UIElement parentElement() {
        return parent == null ? null : parent.asElement();
    }

    /**
     * {@inheritDoc}
     *
     * <p>The light parent INCLUDING a shadow root — deliberately not {@code getParent()}, which stops
     * at a shadow boundary so an outside combinator cannot reach in. A sheet scoped to a composite's
     * shadow root has to be findable from the parts inside it.</p>
     */
    @Override
    @Nullable
    public final StyleScope styleScopeParent() {
        return parent;
    }

    /** The parent NODE: an element, a shadow root, a document, or null. @see #parentElement() */
    @Nullable
    public final UINode parent() {
        return parent;
    }

    /**
     * What a peer is told about, and where a described child goes.
     *
     * <p>Usually the light children, and for most widgets that is the end of it: a composite's own
     * parts live in a shadow tree, which nothing here ever hands out because nothing there is a light
     * child of anything. That is the mechanism, and it covers 23 of the 44 widgets.</p>
     *
     * <p>The other 21 may not have a shadow tree — a sheet reaches through their structure and
     * {@code ::part()} cannot spell a part under a part — so their scaffolding IS light children, and
     * without these two hooks it is described: the far side rebuilds the parts in its constructor and
     * then appends a second copy of every one of them. {@code TabView} is the case that found it, and
     * it also needs the other half, because a described {@code Tab} must be PLACED (its button in the
     * rail, its content in the panes) rather than appended anywhere.</p>
     *
     * <p>Refusing here is how a composite says a child is not one of its kind, which is the whole of
     * what the old engine's {@code acceptsPublicChildren} did at this seam.</p>
     */
    public List<UIElement> describedChildren() {
        return children();
    }

    /** @see #describedChildren() */
    public void adoptDescribedChild(UIElement child) {
        append(child);
    }

    /** The light children — what authors, the codec and the mirror see. Read-only. */
    /**
     * Changes whenever a light child is inserted, removed or moved here: a caller keeping something derived from
     * {@link #children()} rebuilds it when this differs from the value it last saw, instead of every frame.
     *
     * <pre>{@code
     * if (content.childRevision() != seen) { rebuild(content.children()); seen = content.childRevision(); }
     * }</pre>
     */
    public final int childRevision() {
        return childRevision;
    }

    /** @see #childRevision() */
    int childRevision;

    public final List<UIElement> children() {
        return childrenView;
    }

    public final int childCount() {
        return children.size();
    }

    /** How many children are the engine's own, such as resize handles: CSS counts none of them. */
    private int ambientChildren;

    /** The children CSS counts, as they were at a {@link #childRevision}. */
    private record Counted(int revision, List<UIElement> children) {
    }

    /** Null until there is an ambient child. Workers read it, and two making the same one at once does no harm. */
    @Nullable
    private Counted counted;

    /** Whether CSS counts any child: {@code :empty} needs none. */
    final boolean hasCountedChildren() {
        return children.size() > ambientChildren;
    }

    /** The children CSS counts: siblings to each other, and what {@code :nth-child()} numbers. */
    final List<UIElement> countedChildren() {
        if (ambientChildren == 0) return children;
        Counted known = counted;
        if (known == null || known.revision() != childRevision) {
            List<UIElement> out = new ArrayList<>(children.size());
            for (UIElement child : children) {
                if (!child.ambient) out.add(child);
            }
            known = new Counted(childRevision, out);
            counted = known;
        }
        return known.children();
    }

    /**
     * Called once {@code child} is in the list, at {@code index}, or once it is out of it, from there. Tells the
     * cascade which children are as they were.
     */
    final void childMoved(UIElement child, int index, boolean came) {
        childRevision++;
        if (child.ambient) {
            ambientChildren += came ? 1 : -1;
            return;
        }
        UIDocument doc = document;
        if (doc == null) return;
        doc.countersStale(this);
        // With ambient children among them, these are not the positions CSS counts
        if (ambientChildren > 0) doc.styles().childrenMoved(this, 0, 0);
        else doc.styles().childrenMoved(this, index, children.size() - index - (came ? 1 : 0));
        doc.styles().childrenChangedBelow(this, index);
        UIElement self = asElement();
        if (self != null && children.size() - ambientChildren == (came ? 1 : 0)) self.contentsChanged();
    }

    @Override
    public final void invalidateSiblings(StyleEngine engine, SiblingChanges changes) {
        if (document == null || document.styles() != engine) return;
        List<UIElement> siblings = countedChildren();
        int count = siblings.size();
        for (int i = 0; i < count; i++) {
            UIElement child = siblings.get(i);
            child.markReached(engine, engine.reachesSibling(changes, i, count, child),
                    engine.reachBelowSibling(changes, i, count, child));
        }
    }

    @Override
    public final void childrenChangedUp(StyleEngine engine, Set<Object> walked, int first, int last) {
        UpReaches reaches = engine.reachUp();
        if (reaches == null || document == null || document.styles() != engine) return;
        UpReach any = reaches.any();
        UIElement self = asElement();
        if (self != null) UIElement.markContainer(engine, any, self);
        // At the top of a shadow tree, for :host:has()
        if (this instanceof ShadowRoot root) UIElement.markContainer(engine, any, root.host());
        // Removing .b changes .a:has(+ .b), and neither is above it: those before a change, as far as an entry starts back
        int distance = reaches.siblings();
        if (distance > 0) {
            List<UIElement> children = countedChildren();
            // With the engine's own handles among them, positions aren't the ones CSS counts
            int from = ambientChildren > 0 ? 0 : Math.max(0, first - distance);
            int to = ambientChildren > 0 ? children.size() : Math.min(children.size(), last);
            for (int i = from; i < to; i++) UIElement.markContainer(engine, any, children.get(i));
        }
        UIElement.markUp(engine, reaches, any, this, walked);
    }

    public final int indexOf(UIElement child) {
        return children.indexOf(child);
    }

    /** The document this node is connected to, or null. */
    @Nullable
    public final UIDocument document() {
        return document;
    }

    /**
     * How many links up the COMPOSED tree the document is — the document itself is 0.
     *
     * <p>Composed rather than light, because it answers "which of these is innermost", and a part
     * inside a widget is innermost even though the light tree stops at the widget. The old engine
     * memoised this in a cache cell; the walk is a handful of pointer follows and the widgets that
     * ask do so once per frame at most.</p>
     */
    public final int depth() {
        int depth = 0;
        for (UIElement at = composedParent(); at != null; at = at.composedParent()) depth++;
        return depth;
    }

    public final boolean isConnected() {
        return document != null;
    }

    /** Whether {@code other} is this node or a light-tree descendant of it. */
    public final boolean contains(@Nullable UINode other) {
        for (UINode at = other; at != null; at = at.parent) {
            if (at == this) return true;
        }
        return false;
    }

    /** The top of the light-parent chain: a document, a shadow root, or a detached subtree's root. */
    public final UINode root() {
        UINode at = this;
        while (at.parent != null) at = at.parent;
        return at;
    }

    public UINode append(UIElement child) {
        return insertAt(children.size(), child);
    }

    public UINode append(UIElement... nodes) {
        for (UIElement child : nodes) append(child);
        return this;
    }

    /**
     * Inserts, or — for a child that already has a parent — {@linkplain #moveTo moves}, which is what
     * the DOM's {@code insertBefore} does and what keeps the observer's stream one {@code moved}
     * rather than a {@code removed} followed by an {@code inserted}.
     */
    public UINode insertAt(int index, UIElement child) {
        Objects.requireNonNull(child, "child");
        if (child.parent != null) {
            // Added back while it plays its exit: it stays
            child.cancelExit();
            child.moveTo(this, index);
            return this;
        }
        refuseAsChild(child);
        Mutation m = beginMutation("inserting <" + child.name + ">");
        try {
            int at = clampIndex(index, children.size());
            children.add(at, child);
            childMoved(child, at, true);
            child.parent = this;
            inheritanceMoved();
            child.attachedTo(this);
            slotsChanged(this);
            structureChanged();
            UIElement host = asElement();
            if (host != null) reportInserted(child, host, at, m);
        } finally {
            m.end();
        }
        return this;
    }

    /**
     * Removes a light child. False if it was not one. A child that {@linkplain UIElement#exitOnRemove exits on removal}
     * stays until its exit animations have finished.
     */
    public boolean remove(UIElement child) {
        if (child == null || child.parent != this) return false;
        if (child.startsExit()) return true;
        return removeNow(child);
    }

    /** Removes a light child at once, whatever exit it would play. */
    private boolean removeNow(UIElement child) {
        if (child.parent != this) return false;
        Mutation m = beginMutation("removing <" + child.name + ">");
        try {
            // REPORTED BEFORE THE LINK IS CLEARED: the receiver anchors the change on the parent, which
            // has to be nameable while the change is being reported.
            TreeObserver<UIElement> to = child.observer;
            UIElement host = asElement();
            if (host != null) m.observe(() -> TreeObserver.Dispatch.removed(to, child, host));
            int at = children.indexOf(child);
            children.remove(at);
            childMoved(child, at, false);
            child.ambient = child.isTextNode();
            child.parent = null;
            inheritanceMoved();
            child.detached();
            slotsChanged(this);
            structureChanged();
        } finally {
            m.end();
        }
        return true;
    }


    public final void removeAll() {
        // A snapshot: a child playing its exit stays in the list until it has
        UIElement[] now = children.toArray(new UIElement[0]);
        for (int i = now.length - 1; i >= 0; i--) remove(now[i]);
    }


    /**
     * AN INSERTION NAMES EVERY NODE, PARENTS FIRST; a removal names only the subtree root. Asymmetric
     * on purpose: the receiver has nothing yet, so each node has to arrive against a parent it has
     * already heard of. Each node reports to its own effective observer, which is the grafted root's
     * unless a source was installed lower down.
     */
    static void reportInserted(UIElement node, UIElement parent, int index, Mutation m) {
        TreeObserver<UIElement> to = node.observer;
        if (to != null) m.observe(() -> TreeObserver.Dispatch.inserted(to, node, parent, index));
        List<UIElement> kids = node.children;
        for (int i = 0; i < kids.size(); i++) reportInserted(kids.get(i), node, i, m);
    }

    void refuseAsChild(UIElement child) {
        // Through shadow roots to their hosts: a host inside its own shadow tree recursed until the stack overflowed
        for (UINode at = this; at != null; at = at instanceof ShadowRoot root ? root.host() : at.parent) {
            if (at == child) throw new IllegalArgumentException("A node cannot contain itself");
        }
        if (child instanceof UIDocument) throw new IllegalArgumentException("A document is a root, never a child");
        // A SHADOW ROOT WAS REFUSED HERE AND NO LONGER CAN BE PASSED. It is a UINode and not a
        // UIElement, so `refuseAsChild(UIElement)` cannot receive one and `append` cannot be handed
        // one -- the check moved from run time to the signature. A document is still checked because
        // UIDocument IS a UIElement, deliberately: ours is the root element as well as the document.
        // ONLY WHAT DECLARED ITSELF FIXED, never anything merely slotless. An unslotted light child
        // is the web's own state and three tests pin it; a widget that called
        // `refusePublicChildren()` has promised more than that. See that method.
        if (!structural && refusesPublicChildren) {
            throw new UnsupportedOperationException("<" + name + "> takes no public children, so <"
                    + child.name + "> would never be composed. Use the widget's own accessors.");
        }
    }

    static int clampIndex(int index, int size) {
        return index < 0 || index > size ? size : index;
    }

    /** Attaches a shadow root. A node has at most one; asking twice is an error rather than a second root. */
    /**
     * Whether a CALLER may append to this node.
     *
     * <p>Derived from the shadow tree by default, so it cannot be forgotten on a new widget: a host
     * with no DEFAULT slot has nowhere to put a light child, and that child would sit in the light
     * tree, in no composed tree, with no box, no paint and no promotion -- with nothing anywhere
     * reporting a problem.</p>
     *
     * <p><b>Override it where the derivation cannot see the answer.</b> A composite whose sheets
     * reach through its structure may not have a shadow tree at all (M6.1 measured 21 of 44 that
     * cannot), so its parts are ordinary light children and the default says yes. {@code SplitView}
     * and {@code TabView} are exactly that: fixed structure, no shadow root, typed accessors as the
     * way in. They declare it, as the old engine's {@code acceptsPublicChildren} did.</p>
     */
    public boolean acceptsPublicChildren() {
        if (refusesPublicChildren) return false;
        return shadowRoot == null || shadowRoot.slot("") != null;
    }

    /**
     * <b>A widget declares that its structure is fixed; it is not derived from the slots.</b>
     *
     * <p>Deriving it was the first attempt and it conflates two different things. A shadow host with
     * no default slot is the WEB's ordinary state -- the light child is in the light tree, out of the
     * composed tree, and legal -- and three tests pin that behaviour directly. A {@code TabView}
     * refusing a stray child is a stronger promise, made by the widget about itself, and the reason
     * it is worth making is that the alternative is silent: the child gets no box, no paint and no
     * promotion, with nothing anywhere reporting a problem, or -- worse, for a {@link
     * com.crystalgui.widget.scroll.ListView} -- is recycled out of existence on the next refresh.</p>
     *
     * <p>So it is said out loud, in the constructor of the widget that means it, exactly as the old
     * engine's overridable {@code acceptsPublicChildren} did. Give the widget a named accessor for
     * its content instead of opening the tree.</p>
     */
    protected final void refusePublicChildren() {
        refusesPublicChildren = true;
    }

    boolean refusesPublicChildren;

    /**
     * Appends AMBIENT engine furniture — resize handles — past a widget's refusal of public children.
     *
     * <p>Package-private and reached only through {@link ResizeHandles}, which is the seam that says
     * WHEN handles exist. {@code resize} is a CSS property that applies to elements generally, so the
     * cascade grows handles on whatever a sheet names — including a {@code Dialog}, which refuses
     * public children because its structure is fixed. Those handles are not a caller's children and
     * the refusal was never about them: it exists so a caller's content cannot vanish among a widget's
     * parts. Adding them through the public {@code append} threw, and the whole gallery died on the
     * first dialog it built.</p>
     */
    final UINode appendAmbient(UIElement child) {
        child.ambient = true;
        return insertStructuralAt(children.size(), child);
    }

    /** Appends a part the WIDGET owns, past its own refusal of public children. */
    protected final UINode appendStructural(UIElement child) {
        return insertStructuralAt(children.size(), child);
    }

    /**
     * Inserts a part the WIDGET owns, past its own refusal of public children -- this engine's
     * {@code addInternalChild}, minus the flag: what makes a part a part here is that the widget
     * put it there, not a bit stored on it.
     */
    protected final UINode insertStructuralAt(int index, UIElement child) {
        boolean was = structural;
        structural = true;
        try {
            return insertAt(index, child);
        } finally {
            structural = was;
        }
    }

    // ── Composed tree ───────────────────────────────────────────────────────────

    /** The slot this node is assigned to inside its parent's shadow tree, or null. */
    @Nullable
    public final UISlot assignedSlot() {
        // Only a host assigns its children, so one that moved away still holds the slot it was in.
        if (parent == null || parent.shadowRoot == null) return null;
        parent.shadowRoot.ensureAssigned();
        return assignedSlot;
    }

    /** Whether this node is inside some shadow tree, at any depth. */
    public final boolean isInShadowTree() {
        return inShadow;
    }

    /** The shadow root this node is inside, or null. */
    @Nullable
    public final ShadowRoot containingShadowRoot() {
        for (UINode at = this; at != null; at = at.parent) {
            if (at instanceof ShadowRoot) return (ShadowRoot) at;
        }
        return null;
    }

    /**
     * The parent in the flat tree: the slot this node is assigned to; the host, for a shadow root's
     * child; null for a light child that its parent's shadow tree slots nowhere (it is not rendered).
     */
    @Nullable
    public UIElement composedParent() {
        UISlot slot = assignedSlot();
        if (slot != null) return slot;
        if (parent == null) return null;
        if (parent instanceof ShadowRoot) return ((ShadowRoot) parent).host();
        if (parent.shadowRoot != null) return null;
        return parentElement();
    }

    /**
     * The children in the flat tree: the shadow tree's children when this node has one (the shadow
     * root itself is transparent), otherwise the light children. A {@link UISlot} answers its assigned
     * nodes, or its fallback.
     */
    public List<UIElement> composedChildren() {
        if (generatedRoot != null) return flatWithGenerated();
        if (shadowRoot != null) return shadowRoot.children();
        return childrenView;
    }

    /** {@code [::before, the flat children, ::after]}, as a view: what boxes, paint and hit tests walk. */
    private List<UIElement> flatWithGenerated() {
        if (flatWithGenerated == null) {
            flatWithGenerated = new AbstractList<UIElement>() {
                private List<UIElement> flat() {
                    return shadowRoot != null ? shadowRoot.children() : childrenView;
                }

                @Override
                public int size() {
                    return flat().size() + (generatedMarker == null ? 0 : 1) + (generatedBefore == null ? 0 : 1)
                            + (generatedAfter == null ? 0 : 1);
                }

                @Override
                public UIElement get(int index) {
                    int at = index;
                    if (generatedMarker != null) {
                        if (at == 0) return generatedMarker;
                        at--;
                    }
                    if (generatedBefore != null) {
                        if (at == 0) return generatedBefore;
                        at--;
                    }
                    List<UIElement> flat = flat();
                    if (at == flat.size() && generatedAfter != null) return generatedAfter;
                    return flat.get(at);
                }
            };
        }
        return flatWithGenerated;
    }


    /**
     * Retargets {@code target} for an observer at {@code relativeTo}: while the target's root is a
     * shadow root that {@code relativeTo} is not inside, the target is that root's host. What an
     * event's target and a focus query answer from outside a composite — the spec's algorithm.
     */
    public static UIElement retarget(UIElement target, @Nullable UINode relativeTo) {
        UIElement at = target;
        while (true) {
            UINode root = at.root();
            if (!(root instanceof ShadowRoot)) return at;
            if (relativeTo != null && isShadowIncludingInclusiveAncestor(root, relativeTo)) return at;
            at = ((ShadowRoot) root).host();
        }
    }

    /** Whether {@code ancestor} is {@code node} or above it, crossing from a shadow root to its host. */
    public static boolean isShadowIncludingInclusiveAncestor(UINode ancestor, UINode node) {
        for (UINode at = node; at != null; at = at.shadowIncludingParent()) {
            if (at == ancestor) return true;
        }
        return false;
    }

    @Nullable
    private UINode shadowIncludingParent() {
        if (parent != null) return parent;
        return this instanceof ShadowRoot ? ((ShadowRoot) this).host() : null;
    }

    // ── Lifecycle hooks ─────────────────────────────────────────────────────────

    /** Runs after this node joined a document, after the mutation that joined it; parents first. */
    protected void connected() {
    }

    /** Runs after this node left its document, after the mutation that removed it; children first. */
    protected void disconnected() {
    }

    // ── Subscriptions that follow the tree ──────────────────────────────────────

    /** Re-subscribed on every attach; each one's connection is dropped on every detach. */
    @Nullable
    private List<Subscription> subscriptions;

    /** One {@link #whileConnected} registration, and what it is subscribed to during the current attach. */
    private static final class Subscription {
        final Supplier<Connection> subscribe;
        Connection current = Connection.DISCONNECTED;

        Subscription(Supplier<Connection> subscribe) {
            this.subscribe = subscribe;
        }

        void start() {
            current = subscribe.get();
        }

        void stop() {
            current.disconnect();
            current = Connection.DISCONNECTED;
        }
    }

    /** Run after the subscriptions, on every attach. */
    @Nullable
    private List<Runnable> onConnected;

    /**
     * Holds a subscription for exactly as long as this node is in a tree — <b>declare it in the
     * constructor</b> and never think about it again.
     *
     * <pre>{@code
     * public MyPanel(Model model) {
     *     whileConnected(() -> model.onChanged.connect(this::refresh));
     *     whileConnected(() -> tree.onSelectionChanged.connect(this::choose));
     *     onConnected(this::refresh);            // catch up on what moved while it was out
     * }
     * }</pre>
     *
     * <p>The supplier runs again on every attach, so what it returns is a fresh connection each time.
     * Capture the signal, not the connection.</p>
     *
     * <p><b>Why this exists rather than a {@code ConnectionGroup} you disconnect yourself.</b>
     * {@link #disconnected} drops the connections a node holds — it must, since one outliving its node
     * is what the ownership rule exists to prevent — so a subscription made once in a constructor is
     * gone the first time the node leaves the tree, and nothing remakes it. Nodes leave for ordinary
     * reasons: a dock hiding a tool window, a layout rebuilding, a panel being replaced behind a tab.
     * The failure is total and silent — every subscription goes at once, so it reads as the widget
     * dying rather than as one feature breaking, and it stays dead until the process restarts.</p>
     *
     * <p>Safe to call once the node is already attached: it subscribes on the spot as well as on every
     * attach after.</p>
     *
     * <p><b>Ended early by what it returns</b>, for a subscription that lives shorter than the node — one a
     * refilled form hangs on a row it reuses:</p>
     *
     * <pre>{@code
     * row.decorations().add(row.whileConnected(() -> text.changed.connect(this::describe)));
     * }</pre>
     *
     * @return ends the registration: disconnects it now and stops it being made on any later attach
     */
    /**
     * Reads the game on its client thread each frame, and hands the answer to {@code use} on this node's document
     * whenever it changes. Reads while this node is in a document and stops when it leaves.
     *
     * <pre>{@code
     * // in a widget's constructor
     * extract(() -> player.getHealth(), health -> bar.setFraction(health / 20f));
     * extract(() -> List.copyOf(player.getInventory().items), slots::show);
     * }</pre>
     *
     * @see #extract(CgHostThread, Supplier, Consumer)
     */
    public final <T> Connection extract(Supplier<T> read, Consumer<T> use) {
        return extract(CgHostThread.CLIENT, read, use);
    }

    /**
     * {@link #extract(Supplier, Consumer)} on a thread of your choosing.
     *
     * <pre>{@code
     * extract(CgHostThread.SERVER, () -> level.getDayTime(), clock::setTime);    // the integrated server's world
     * extract(CgHostThread.RENDER, () -> camera.position(), compass::point);     // where frames are drawn
     * }</pre>
     *
     * <ul>
     *   <li>{@code read} runs on {@code thread} and must answer a snapshot -- a copy, never a live view -- since the
     *       document reads it later, on its own thread.</li>
     *   <li>{@code use} runs on the document, where the tree may be touched, and only when the answer is not
     *       {@code equals} to the last.</li>
     *   <li>Instant when the thread is the one the frame is drawn on: read as the frame starts, used in that frame.
     *       Otherwise one read is in flight at a time and its answer lands at the start of a later frame.</li>
     *   <li>A read that throws is skipped for that frame, and the error logged once. {@link CgHostThread#SERVER} reads
     *       nothing while no server runs here.</li>
     * </ul>
     */
    public final <T> Connection extract(CgHostThread thread, Supplier<T> read, Consumer<T> use) {
        Objects.requireNonNull(thread, "thread");
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(use, "use");
        return whileConnected(() -> document().addExtract(thread, read, use));
    }

    public final Connection whileConnected(Supplier<Connection> subscribe) {
        Objects.requireNonNull(subscribe, "subscribe");
        if (subscriptions == null) subscriptions = new ArrayList<>();
        Subscription subscription = new Subscription(subscribe);
        subscriptions.add(subscription);
        if (isConnected()) {
            try (UIDocument.Running ignored = runningIn()) {
                subscription.start();
            }
        }
        return () -> {
            if (subscriptions != null) subscriptions.remove(subscription);
            subscription.stop();
        };
    }

    /**
     * Runs on every attach, after {@link #whileConnected}'s subscriptions are live.
     *
     * <p>For the catching-up half: a node that comes back is showing what it left with, and whatever it
     * follows may have moved with nothing listening. Also the place for anything the document owns — a
     * per-frame hook, a data provider — since those are dropped on detach too.</p>
     *
     * <pre>{@code
     * onConnected(() -> document().scheduler().every(this, delta -> tick()));
     * }</pre>
     */
    public final void onConnected(Runnable action) {
        Objects.requireNonNull(action, "action");
        if (onConnected == null) onConnected = new ArrayList<>();
        onConnected.add(action);
        if (isConnected()) action.run();
    }

    /**
     * Runs the registrations for an attach, then the node's own {@link #connected} hook.
     *
     * <p>Called from the attach itself rather than from {@code connected()}, so a subclass that forgets
     * {@code super.connected()} cannot silently lose its subscriptions — which is the very trap this
     * mechanism exists to close.</p>
     */
    private void enterTree() {
        try (UIDocument.Running ignored = runningIn()) {
            if (subscriptions != null) {
                // BY INDEX, and re-reading the size: an action below may register another subscription,
                // and one added during the walk still belongs to this attach.
                for (int i = 0; i < subscriptions.size(); i++) subscriptions.get(i).start();
            }
            if (onConnected != null) {
                for (int i = 0; i < onConnected.size(); i++) onConnected.get(i).run();
            }
            connected();
        }
    }

    /**
     * Makes this node's document the running one for an attach's hooks, unless it already is: what they subscribe to
     * across sequences is then told on the document, wherever it runs once it has an owner. Null when nothing changes.
     */
    @Nullable
    private UIDocument.Running runningIn() {
        UIDocument mine = document;
        return mine == null || UIDocument.current() == mine ? null : mine.makeCurrent();
    }

    /** The counterpart of {@link #enterTree}; same reason for living here. */
    private void leaveTree() {
        if (subscriptions != null) {
            for (Subscription subscription : subscriptions) subscription.stop();
        }
        disconnected();
    }

    /** Runs when a retained subtree is frozen in place: boxes dropped, hooks stopped, tree intact. */
    protected void frozen() {
    }

    /** Runs when a frozen subtree is brought back. */
    protected void thawed() {
    }

    public final boolean isFrozen() {
        return frozen;
    }

    /** The lifecycle service's. Set across the composed subtree, so every reader is one field read. */
    public final void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    /** The lifecycle service's: runs this node's {@link #frozen()} hook. */
    public final void fireFrozen() {
        frozen();
    }

    /** The lifecycle service's: runs this node's {@link #thawed()} hook. */
    public final void fireThawed() {
        thawed();
    }

    /** Says the composed structure moved — what the box tree listens for. */
    public final void markStructureChanged() {
        structureChanged();
    }

    /** Some node has another composed parent as of now, before {@link #structureChanged} tells everyone else. */
    final void inheritanceMoved() {
        UIDocument doc = document;
        if (doc != null) doc.styles().structureChanged();
    }

    /** Tells the document's box tree that the composed structure moved. */
    final void structureChanged() {
        UIDocument doc = document;
        if (doc == null) return;
        UIElement under = this instanceof ShadowRoot root ? root.host() : asElement();
        // Under an element with no box nothing has one, so the box tree hears of it as it would of that element alone:
        // whatever gives it a box builds all that is in it then. One of display: contents has its children's instead
        boolean unseen = under != null && under.box() == null && doc.boxes().root() != null
                && under.computedStyle().get(LayoutProperties.FLOW_DISPLAY) != FlowDisplay.CONTENTS;
        doc.fireStructureChanged(unseen ? under : null);
    }

    /**
     * Makes {@code wanted} this node's only light child, doing nothing if it already is.
     *
     * <p>The point is the no-op: a container that rebuilds its content on every refresh would
     * otherwise detach and re-attach the same node, which is a removal and an insertion on the wire
     * and a lifecycle round trip for a tree nothing changed about.</p>
     */
    public UINode setOnlyChild(@Nullable UIElement wanted) {
        if (childCount() == 1 && children().get(0) == wanted) return this;
        removeAll();
        if (wanted != null) append(wanted);
        return this;
    }

    // ── Querying -- ParentNode's, so a shadow root can search itself ────────────

    /** The first light descendant matching {@code selector}, in document order, or null. */
    @Nullable
    public final UIElement querySelector(String selector) {
        return NodeQueries.querySelector(this, selector, false);
    }

    /** Every light descendant matching {@code selector}, in document order. */
    public final List<UIElement> querySelectorAll(String selector) {
        return NodeQueries.querySelectorAll(this, selector, false);
    }

    /**
     * The first light descendant with this exact id, or null.
     *
     * <p>Not final: {@link UIDocument} answers it from its id INDEX instead, which is a map lookup
     * where this is a walk — and a document is where the question is nearly always asked.</p>
     */
    @Nullable
    public UIElement getElementById(String id) {
        return NodeQueries.getElementById(this, id, false);
    }

    public final List<UIElement> getElementsByClassName(String className) {
        return NodeQueries.getElementsByClassName(this, className, false);
    }

    /** {@link #querySelector} typed, or null when nothing matched or the match is another kind. */
    @Nullable
    public final <T extends UIElement> T find(String selector, Class<T> type) {
        UIElement found = querySelector(selector);
        return type.isInstance(found) ? type.cast(found) : null;
    }

    /** {@link #find}, but a miss is a programming error rather than a null to carry around. */
    public final <T extends UIElement> T require(String selector, Class<T> type) {
        T found = find(selector, type);
        if (found == null) {
            throw new IllegalStateException("No " + type.getSimpleName() + " matches '" + selector + "' under " + this);
        }
        return found;
    }

    // ── Commands and keys ───────────────────────────────────────────────────────

    /**
     * This KIND's named actions, registered once for the class the first time one joins a document.
     *
     * <p><b>Statics only.</b> The old engine ran this from {@code UIElement}'s instance initialiser,
     * where fields are not assigned yet — so a widget contributing a per-instance thing passed null
     * and the whole feature was dead on arrival with nothing logged, because "no provider" and "a
     * provider that knows nothing" look identical from outside. Running it from
     * {@link #connected()} instead means the node is built, but it is still once per CLASS: register
     * per-instance things in the constructor.</p>
     */
    protected void registerCommands(Commands registry) {
    }

    /** This INSTANCE's chords, element-scoped. Runs on the first attach, after {@link #registerCommands}. */
    protected void bindKeys() {
    }

    /** Whether {@link #bindKeys} has run: the keymap outlives a detach, so a re-attach must not bind it again. */
    private boolean keysBound;

    void runCommandHooks() {
        // KEYED TO THE REGISTRY, never to a static set on this class. A static latch outlives
        // `Commands.resetForTesting()`: the reset empties the registry, the next node of an
        // already-seen class registers nothing, and the command is simply absent -- no throw, no log,
        // just a key that stopped working. `contribute` records the contributor ON the registry, so
        // clearing one clears the other.
        Commands.process().contribute(getClass(), this::registerCommands);
        if (!keysBound) {
            keysBound = true;
            bindKeys();
        }
    }

    /** This node was linked under {@code parent}: take its document, its shadowness, its observer. */
    // ── Wiring: document, observer, shadow flag ─────────────────────────────────

    void attachedTo(UINode parent) {
        boolean shadow = parent.inShadow || parent instanceof ShadowRoot;
        TreeObserver<UIElement> inherited = shadow ? null : parent.observer;
        propagate(parent.document(), shadow, inherited);
    }

    /** This node moved within one document: re-derive shadowness and observer, no lifecycle. */
    void relinked(UINode parent) {
        boolean shadow = parent.inShadow || parent instanceof ShadowRoot;
        TreeObserver<UIElement> inherited = shadow ? null : parent.observer;
        rewire(shadow, inherited);
    }

    void rewire(boolean shadow, @Nullable TreeObserver<UIElement> inherited) {
        inShadow = shadow;
        observer = ownObserver != null && !shadow ? ownObserver : inherited;
        for (UIElement child : children) child.rewire(shadow, observer);
        if (shadowRoot != null) shadowRoot.rewire(true, null);
        if (generatedRoot != null) generatedRoot.rewire(true, null);
    }

    void propagate(@Nullable UIDocument doc, boolean shadow, @Nullable TreeObserver<UIElement> inherited) {
        inShadow = shadow;
        observer = ownObserver != null && !shadow ? ownObserver : inherited;
        boolean joining = doc != null && document == null;
        document = doc;
        UIElement self = asElement();
        if (doc != null && self != null && !self.id().isEmpty()) doc.index(self);
        if (joining) {
            if (self != null) doc.styles().onElementAttached(self);
            // BEFORE connected(), and queued rather than run here: a command's `enabledWhen` may be
            // asked the moment the node is on screen, and a chord bound after the first key press is
            // a chord that did nothing once. Both run in the same drain, so a widget's own
            // connected() sees its commands already registered.
            doc.queue(this::runCommandHooks);
            // SEEDED BEFORE connected(), so a widget's own hook sees the state it is being restored
            // with rather than the state it was constructed with. Queued like the rest: applying a
            // payload runs a widget's setters, and those may mutate.
            doc.queue(() -> {
                SessionState<?> session = doc.sessionState();
                if (session != null && self != null) session.applyTo(self);
            });
            // NOT DELIVERED IF IT HAS SINCE LEFT. These callbacks are queued and drained once the
            // outermost mutation finishes, so a node can be attached and detached again before its own
            // `connected` runs -- and a widget's hook reasonably assumes it has a document, because
            // being connected is what the callback MEANS. Eight of them dereference `document()` on
            // the first line and every one is an NPE out of the drain, which surfaces as a crash in
            // `UIDocument.settle` naming a widget nothing was doing anything to.
            //
            // The DOM's own rule: `connectedCallback` is not delivered to an element that is no longer
            // connected by the time the reactions queue is processed. `disconnected` below needs no
            // such guard -- it is the departure itself, and a node that has come BACK has already
            // queued a fresh `connected` behind it.
            doc.queue(() -> {
                if (isConnected()) enterTree();
            });
        }
        for (UIElement child : children) child.propagate(doc, shadow, observer);
        if (shadowRoot != null) shadowRoot.propagate(doc, true, null);
        if (generatedRoot != null) generatedRoot.propagate(doc, true, null);
    }

    /** This node left the tree: children first, then this one. */
    void detached() {
        detachedKeepingParent();
        rewire(false, ownObserver);
    }

    void detachedKeepingParent() {
        // A COPY: what a departure does synchronously (Dismiss.forget hiding a popover, which removes itself) can
        // take a sibling out of this list mid-walk. One already gone has no document left and walks as a no-op.
        for (UIElement child : children.toArray(new UIElement[0])) child.detachedKeepingParent();
        if (shadowRoot != null) shadowRoot.detachedKeepingParent();
        if (generatedRoot != null) generatedRoot.detachedKeepingParent();
        UIDocument doc = document;
        if (doc != null) {
            // HARVESTED HERE AND NOWHERE ELSE. A hidden tool window is DETACHED, so a save afterwards
            // walks a tree this widget is no longer in and writes nothing -- drag the Run panel's
            // divider, close the panel, quit, and the width is gone. This is the last moment the
            // value exists to be read.
            UIElement self = asElement();
            SessionState<?> session = doc.sessionState();
            if (session != null && self != null) session.captureFrom(self);
            if (self != null) doc.unindex(self);
            // AND A DOCUMENT-LEVEL PROVIDER GOES WITH ITS OWNER. `removeDataProvider`'s own javadoc
            // states the rule -- "a provider whose owner has left the tree must go, or it answers for a
            // corpse" -- and left to each widget it is a rule every one of them got wrong the same way:
            // the obvious `document().removeDataProvider(this)` in `disconnected()` reads correctly and
            // never fires, because a detach QUEUES that callback and nulls the node's document before
            // the queue is drained, so `document()` answers null there every time. The workbench and
            // the application shell both did exactly that, and every one ever attached stayed in
            // `scopeProviders` -- with its whole tree behind it -- for the life of the document.
            if (this instanceof DataProvider) doc.removeDataProvider((DataProvider) this);
            // ANYTHING HOLDING THIS NODE HAS TO BE TOLD, or the reference outlives the tree it made
            // sense in. The old engine's `unregisterElement` did all five and each has an invariant
            // behind it: hover left in a detached subtree makes the next diff walk two trees that
            // never converge; a press target or a pointer capture keeps routing events at something
            // nobody can see; a drag whose SOURCE went converts every coordinate through a transform
            // that no longer means anything; a detached modal leaves the whole document inert with
            // nothing left to interact with; a popover that left the tree goes on taking Escape.
            //
            // Demotion is the fifth and is this engine's own: promotion is recorded on the DOCUMENT,
            // so a node that leaves the tree while promoted stays in that set and is re-hosted the
            // moment it comes back -- which is right for a hide/show and wrong for a close.
            if (self != null) {
                // Its parent left while it played its exit: it goes with it, once the removal is over
                if (self.isExiting()) doc.queue(self::finishExit);
                doc.input().forget(self);
                doc.focus().forget(self);
                doc.scheduler().forget(self);
                doc.dismiss().forget(self);
                doc.fullscreen().forget(self);
                doc.demote(self);
                // THE CASCADE LAST, and the order is load-bearing rather than arbitrary. Every one of
                // the five above can write STATE -- `Focus.forget` clears `:focus` on the way out --
                // and a state change calls `invalidateStyleMatch()`, which marks the element dirty
                // again. Told first, the style engine dropped the element and was handed it straight
                // back: it stayed in `dirtyMatch` for a tree it had left, the next cascade re-matched
                // it, silently, because styling something nobody draws produces no symptom at all.
                doc.styles().onElementDetached(self);
            }
            doc.queue(this::leaveTree);
        }
        document = null;
    }

    /** Installs the observer a source over this node reports to; propagates down the light tree. */
    void setObserver(@Nullable TreeObserver<UIElement> observer) {
        this.ownObserver = observer;
        TreeObserver<UIElement> inherited = parent == null || inShadow ? null : parent.observer;
        rewire(inShadow, inherited);
    }

    /** The shadow context whose slot assignment a change under {@code where} may have moved. */
    static void slotsChanged(@Nullable UINode where) {
        if (where == null) return;
        if (where.shadowRoot != null) where.shadowRoot.markSlotsDirty();
        ShadowRoot enclosing = where.containingShadowRoot();
        if (enclosing != null) enclosing.markSlotsDirty();
    }

    Mutation beginMutation(String what) {
        UIDocument doc = document;
        if (doc != null) {
            doc.require(what);
            doc.enter();
        }
        return new Mutation(doc);
    }

    /** One mutation: observer notifications run at once under the re-entrancy guard; callbacks after. */
    static final class Mutation {
        @Nullable
        private final UIDocument document;

        Mutation(@Nullable UIDocument document) {
            this.document = document;
        }

        void observe(Runnable notification) {
            if (document != null) document.notifyObserver(notification);
            else notification.run();
        }

        void end() {
            if (document != null) document.exit();
        }
    }

    @Override
    public String toString() {
        return "<" + name + ">";
    }
}
