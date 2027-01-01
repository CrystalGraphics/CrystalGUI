package com.crystalgui.ui.box;

import com.crystalgui.style.property.layout.FlowDisplay;
import com.crystalgui.style.property.layout.WritingMode;
import dev.vfyjxf.taffy.style.GridPlacement;
import dev.vfyjxf.taffy.geometry.TaffyLine;
import com.crystalgui.widget.display.UIImage;
import dev.vfyjxf.taffy.geometry.FloatPoint;
import dev.vfyjxf.taffy.style.TaffyStyle;
import dev.vfyjxf.taffy.style.BoxSizing;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.LengthPercentage;
import dev.vfyjxf.taffy.geometry.TaffyRect;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.AlignItems;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDirection;
import com.crystalgui.style.property.visual.scroll.PositionScheme;
import com.crystalgui.style.ZoomedLengths;
import com.crystalgui.style.property.visual.DrawableAlign;
import org.joml.Matrix3f;
import org.joml.Vector4f;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgui.core.async.UiSequence;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.animation.CompositorAnimation;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.WebkitAxisProperties;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ScrollControls;
import dev.vfyjxf.taffy.util.MeasureFunc;
import dev.vfyjxf.taffy.geometry.FloatSize;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.AvailableSpace;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.tree.Layout;
import dev.vfyjxf.taffy.tree.NodeId;
import dev.vfyjxf.taffy.tree.TaffyTree;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import dev.vfyjxf.taffy.geometry.FloatRect;
import org.joml.Matrix4f;

/**
 * The box tree: one layout tree per {@link UIDocument}, derived from the composed node tree, laid out
 * in ONE pass, with world matrices and hit-testing that need no paint to have happened.
 *
 * <p>What it replaces is the old engine's layout being a property of the element (a Taffy node id
 * on every {@code UIElement}, created at attach and reparented by hand), settled by a
 * {@code while (isLayoutDirty())} loop, with geometry cached in the element and refreshed by the
 * paint — so "clicks land where things were drawn" was a promise kept by two caches agreeing, and
 * hit-testing an unpainted tree read stale matrices (plan/engine-audit.md §1, §2).</p>
 *
 * <h3>The pass</h3>
 *
 * <ol>
 *   <li><b>Sync.</b> When the node tree's structure changed since the last pass, the composed tree
 *   is walked and boxes are created for nodes that have none and destroyed for nodes that are
 *   gone or are {@code display: none}. Hosting is resolved (natural or overridden) and the layout
 *   engine's child lists are rewritten where they differ.</li>
 *   <li><b>Style.</b> Every box whose node's {@link ComputedStyle} is not the one it last applied
 *   is re-mapped through {@link BoxStyle}; an unchanged snapshot costs one reference compare.</li>
 *   <li><b>Layout.</b> {@code computeLayout} runs once if anything is dirty, with every
 *   {@link Measurable} answered inside it. Nothing feeds back into the cascade.</li>
 *   <li><b>Read.</b> Geometry is copied into the boxes and world matrices composed top-down,
 *   scroll and transform included.</li>
 * </ol>
 *
 * <p>A structure change is REPORTED by the node tree ({@link UIDocument#addStructureListener}), so the
 * walk is skipped on frames where nothing moved, and a mutation nothing reported cannot exist —
 * the node tree owns its mutators.</p>
 *
 * <h3>Mirrors</h3>
 *
 * <p>{@link #mirror(UIElement, Box)} lays a subtree out a second time under another host — what a
 * taskbar thumbnail is. The old engine drew a subtree twice and corrupted hit-testing unless the
 * pass said it was a copy, because every element reconciled ONE cached matrix against whatever pose
 * it was last drawn with. A mirror has boxes of its own, so each copy has its own matrices and its
 * own place in the hit order; the node is not told it is drawn twice.</p>
 */
public final class BoxTree {

    private final UIDocument document;
    final TaffyTree taffy = new TaffyTree();

    /** The node's own box, for every node that has one. */
    private final Map<UIElement, Box> boxes = new IdentityHashMap<>();
    private final List<Mirror> mirrors = new ArrayList<>();
    private @Nullable Box root;

    private boolean structureDirty = true;
    /** Nodes whose box alone may have appeared or gone since the last pass. @see #syncToggled */
    private final Set<UIElement> toggled = Collections.newSetFromMap(new IdentityHashMap<>());
    private boolean transformsDirty = true;
    private int hostedSequence;
    private int layoutPasses;
    private int syncPasses;
    /** The {@code display: contents} elements met since the last full walk, and their composed parents. */
    private final Set<UIElement> contentsNodes = Collections.newSetFromMap(new IdentityHashMap<>()),
            contentsHosts = Collections.newSetFromMap(new IdentityHashMap<>());
    private float viewportWidth, viewportHeight;
    /** What the root composes from: world space is the surface's device pixels. */
    private static final Matrix4f SURFACE = new Matrix4f();

    /** This tree's painter and its scratch, so documents painting on two threads share none. */
    final BoxPainter painter = new BoxPainter();
    /** {@link Box#hitTest}'s radii scratch, apart from the painter's: a hit test can run mid-paint. */
    final BoxPainter.Radii hitRadii = new BoxPainter.Radii();
    /** A box's {@code clip-path} rect during a hit test. @see Box#insideClipPath */
    final float[] hitClipPath = new float[ClipGeometry.RECT];

    /** A subtree laid out again under another host. */
    private static final class Mirror {
        final UIElement subtree;
        final Box root;
        final Map<UIElement, Box> realm = new IdentityHashMap<>();

        Mirror(UIElement subtree, Box root) {
            this.subtree = subtree;
            this.root = root;
            realm.put(subtree, root);
        }
    }

    public BoxTree(UIDocument document) {
        this.document = document;
        taffy.disableRounding();
        document.addStructureListener(this::structureChanged);
    }

    // ── Queries ──────────────────────────────────────────────────────────────

    /** The document's box. Null until the first layout. */
    public @Nullable Box root() {
        return root;
    }

    /** The node's own box, or null when it has none — off the tree, or {@code display: none}. */
    public @Nullable Box boxOf(UIElement node) {
        return boxes.get(node);
    }

    /** How many times the layout engine has been asked to compute. The one-pass metric. */
    public int layoutPasses() {
        return layoutPasses;
    }

    /** How many times the composed tree has been walked to rebuild boxes. */
    public int syncPasses() {
        return syncPasses;
    }

    /** The topmost hit-testable box at a world point, or null over nothing. */
    /**
     * What is under a point -- <b>after composing anything that moved</b>.
     *
     * <p>{@code composeIfDirty()} is the load-bearing line. Hit-testing walks {@code worldToLocal},
     * and the engine's own rule is that it and the paint must read the SAME matrix or clicks land
     * somewhere other than what the user sees. Layout and {@code frame()} both compose; a SCROLL
     * does not -- it marks the transforms dirty and returns, because a scroll is layout-free. So a
     * hit test between a scroll and the next frame read the offsets the box had BEFORE the scroll:
     * a row scrolled off the top stayed clickable where it used to be, and the row that had taken
     * its place could not be clicked at all. It is free when nothing moved, which is every hit test
     * in a settled frame.</p>
     */
    public @Nullable Box hitTest(float worldX, float worldY) {
        composeIfDirty();
        return root == null ? null : root.hitTest(worldX, worldY);
    }

    /** As above, passing over what {@code skip} admits — inertness, which the focus service answers. */
    public @Nullable Box hitTest(float worldX, float worldY, Predicate<Box> skip) {
        composeIfDirty();
        return root == null ? null : root.hitTest(worldX, worldY, skip);
    }

    /**
     * As {@link #hitTest(float, float, Predicate)}, reaching into {@code hit-test: false} subtrees.
     *
     * <p>What an editor asks: which element is under the pointer, rather than which one would take the
     * click. @see Box#pick</p>
     */
    public @Nullable Box pick(float worldX, float worldY, Predicate<Box> skip) {
        composeIfDirty();
        return root == null ? null : root.pick(worldX, worldY, skip);
    }

    /** The size, in the surface's device pixels, the document was last laid out at. */
    public float viewportWidth() {
        return viewportWidth;
    }

    /** @see #viewportWidth */
    public float viewportHeight() {
        return viewportHeight;
    }

    // ── Mirrors ──────────────────────────────────────────────────────────────

    /**
     * Lays {@code subtree} out a second time, hosted under {@code host}. The mirror's root box is
     * returned; position it as any hosted box (a {@code left}/{@code top} in its node's style would
     * move the original too, so a caller that wants the copy elsewhere hosts it under a box that is
     * elsewhere, or sets a transform on the returned box).
     */
    public Box mirror(UIElement subtree, Box host) {
        if (host.tree != this) throw new IllegalArgumentException("host belongs to another box tree");
        Box mirrorRoot = new Box(this, subtree, true);
        mirrorRoot.mirrorRoot = true;
        mirrorRoot.hostOverride = host;
        mirrorRoot.hostedSequence = nextHostedSequence();
        mirrorRoot.taffyId = newLeaf(mirrorRoot);
        mirrors.add(new Mirror(subtree, mirrorRoot));
        structureChanged();
        return mirrorRoot;
    }

    /** Takes a mirror down. A no-op for a box that is not a mirror root. */
    public void unmirror(Box mirrorRoot) {
        for (int i = 0; i < mirrors.size(); i++) {
            Mirror mirror = mirrors.get(i);
            if (mirror.root != mirrorRoot) continue;
            for (Box box : new ArrayList<>(mirror.realm.values())) destroy(box);
            mirrors.remove(i);
            structureChanged();
            return;
        }
    }

    // ── The pass ─────────────────────────────────────────────────────────────

    /**
     * Lays the document out at the viewport size, in the surface's device pixels: sync if the structure moved, restyle
     * what changed, compute once if anything is dirty, read the results and compose the world matrices. The document's
     * zoom is its style engine's ({@code StyleEngine.setZoom}), as Blink's frame zoom.
     */
    public void layout(float width, float height) {
        document.require("layout");
        // From the geometry on screen, before anything here can move it
        scrolling.beforeLayout();
        boolean synced = structureDirty || root == null;
        if (!synced && !toggled.isEmpty()) {
            long syncing = CgTrace.stamp(UiTrace.FRAME);
            synced = !syncToggled();
            CgTrace.zoneDone(UiTrace.FRAME, "layout:syncLocal", syncing);
        }
        toggled.clear();
        if (synced) {
            long syncing = CgTrace.stamp(UiTrace.FRAME);
            sync();
            structureDirty = false;
            CgTrace.zoneDone(UiTrace.FRAME, "layout:sync", syncing);
            // EVERYTHING after a sync: a removed box marks nothing, and its host still holds its ink.
            transformsChanged();
        }
        Box root = this.root;
        if (root == null) throw new IllegalStateException("the document has no box");
        boolean viewportMoved = width != viewportWidth || height != viewportHeight;
        viewportWidth = width;
        viewportHeight = height;
        // A SYNC WALKS EVERYTHING: hosting is the restyle's other input and new boxes have no applied style.
        // Otherwise only what dropped its computed style, and below it only while an applied style moved.
        Set<Styleable> dropped = document.styles().takeComputedDropped();
        if (synced || !dropped.isEmpty()) {
            long restyled = CgTrace.stamp(UiTrace.FRAME);
            restyledBoxes = 0;
            if (synced) {
                refreshStyles(root, false);
                for (Mirror mirror : mirrors) refreshStyles(mirror.root, false);
            } else {
                for (Styleable element : dropped) {
                    if (!(element instanceof UIElement node)) continue;
                    Box box = boxes.get(node);
                    if (box != null) refreshStyles(box, true);
                    for (Mirror mirror : mirrors) {
                        Box copy = mirror.realm.get(node);
                        if (copy != null) refreshStyles(copy, true);
                    }
                }
            }
            refreshFloors();
            regroupChildren();
            CgTrace.zoneDone(UiTrace.FRAME, "layout:restyle", restyled);
            CgTrace.add(UiTrace.FRAME, "layout-restyled-boxes", restyledBoxes);
        }
        if (fixedStale) {
            // Which box lays a fixed one out is the sync's to say
            sync();
            fixedStale = false;
            transformsChanged();
        }
        for (Mirror mirror : mirrors) pinMirrorSize(mirror);
        // The document's box IS the viewport, whatever its style says -- written after the style
        // refresh, which would otherwise hand it back its sheet's `auto` on the next restyle. And it
        // is a BLOCK container unless a sheet says otherwise: CSS's root is one, so children stack
        // vertically at their own heights, where a flex row would stretch each to the whole viewport.
        root.bridge.setWidth(TaffyDimension.length(width));
        root.bridge.setHeight(TaffyDimension.length(height));
        if (root.appliedStyle == null || !root.appliedStyle.isSet(LayoutProperties.DISPLAY)) {
            root.bridge.setDisplay(TaffyDisplay.BLOCK);
        }
        if (viewportMoved) taffy.markDirty(root.taffyId);
        boolean measured = !inline.isEmpty() && inline.measureBoxes(taffy, this::read);
        turned.measure(taffy, width, height);
        // Measured, and as big as it was: nothing else is laid out again, and reading it lost its place in the line
        if (measured && !taffy.isDirty(root.taffyId)) inline.place(taffy);
        if (taffy.isDirty(root.taffyId)) {
            long computed = CgTrace.stamp(UiTrace.FRAME);
            if (!shrinking.isEmpty()) shrinking.unpin(taffy);
            if (!calcSizes.isEmpty()) calcSizes.unpin(taffy);
            taffy.computeLayout(root.taffyId,
                    viewport(width, height));
            CgTrace.zoneDone(UiTrace.FRAME, "layout:compute", computed);
            CgTrace.add(UiTrace.FRAME, "layout-computes", 1);
            layoutPasses++;
            long readBack = CgTrace.stamp(UiTrace.FRAME);
            readBoxes = 0;
            readAll();
            if (!inline.isEmpty()) inline.place(taffy);
            applyTurned();
            // Columns and the like learn their sizes from a layout and write them back: bounded, as each pass settles
            // one thing
            for (int pass = 0; !(columns.isEmpty() && shrinking.isEmpty()
                    && calcSizes.isEmpty() && scrollbars.isEmpty() && turned.isEmpty() && inline.isEmpty() && anchors.measuresNothing() && fixed.isEmpty()) && pass < 3
                    && (columns.apply(taffy) | anchors.apply(taffy, () -> computeAgain(width, height))
                    | shrinking.apply(taffy) | calcSizes.apply(taffy) | scrollbars.apply(taffy, pass)
                    | inline.apply(taffy, this::read) | turned.fitAreas(taffy) | fitStands()); pass++) {
                computeAgain(width, height);
            }
            tables.apply();
            for (Box b : ruled) b.tracks = taffy.gridTracks(b.taffyId);
            CgTrace.add(UiTrace.FRAME, "layout-read-boxes", readBoxes);
            CgTrace.zoneDone(UiTrace.FRAME, "layout:read", readBack);
            composeIfDirty();
            scrolling.afterLayout();
        }
        composeIfDirty();
    }

    /** One more layout of what a pass wrote, read back. */
    private void computeAgain(float width, float height) {
        turned.measure(taffy, width, height);
        taffy.computeLayout(root.taffyId, viewport(width, height));
        layoutPasses++;
        readAll();
        if (!inline.isEmpty()) inline.place(taffy);
        applyTurned();
    }

    private void applyTurned() {
        if (turned.isEmpty()) return;
        turned.apply(taffy, this::read);
        // A stand-in under a turned root was laid out just now
        readStands();
    }

    /** The room the root is offered: the viewport, on its side where the root is vertical. */
    private TaffySize<AvailableSpace> viewport(float width, float height) {
        boolean vertical = root.writing != null;
        return TaffySize.of(AvailableSpace.definite(vertical ? height : width),
                AvailableSpace.definite(vertical ? width : height));
    }

    /** Boxes whose computed style changed in this pass's restyle. A trace count. */
    private int restyledBoxes;
    /** Boxes the last compose walked. A trace count. */
    private int composedBoxes;

    /**
     * Whether another {@link #layout} pass would actually compute anything.
     *
     * <p>What a post-layout hook leaves behind when it writes geometry: the style resolves, the
     * property listener reaches {@code TaffyBridge}, and the node is marked dirty — with this frame's
     * layout already over. Asked by {@code UIDocument.frame} so the write lands on the frame that made
     * it rather than the one after.</p>
     */
    public boolean isLayoutDirty() {
        return root == null || structureDirty || !toggled.isEmpty() || taffy.isDirty(root.taffyId);
    }

    /**
     * Re-composes every world matrix if anything has dirtied them since the last pass.
     *
     * <p><b>Called again after the post-layout hooks, and that is not tidiness.</b> The compose is
     * part of {@link #layout}, so a hook that runs after layout and moves a box — which is precisely
     * what {@code Animation.afterLayout} is documented for — wrote into a tree whose matrices were
     * already composed, and the paint that followed drew the box where layout had left it. The move
     * then appeared on the NEXT frame, one frame late, every time.</p>
     *
     * <p>It cost a window's restore animation a visible rest frame: {@code show()} reattaches from an
     * input handler, which is dispatched after layout, so the frame had no box at all; the animation's
     * first write landed after the following frame's compose, and the window painted once at its
     * resting geometry before anything moved.</p>
     *
     * <p>Free when nothing moved — the flag is false and this returns.</p>
     */
    public void composeIfDirty() {
        if (!transformsDirty) {
            if (!repaints.isEmpty()) {
                paintEpoch++;
                composeRepaints();
            }
            return;
        }
        // NO ROOT IS A REAL STATE, not a broken one: a document whose content has been removed has
        // no root box until something is added back, and the dirty flag is set by the removal that
        // emptied it. It became reachable when `hitTest` started composing first -- a press arriving
        // after the tree was torn down is exactly when this is asked, and it is also the one moment
        // nobody is watching for it.
        if (root == null) {
            transformsDirty = false;
            return;
        }
        paintEpoch++;
        // Before the matrices, which a box moved onto its anchor needs: it follows a scroll with no relayout
        if (!anchors.isEmpty()) anchors.place(this);
        long composed = CgTrace.stamp(UiTrace.FRAME);
        composedBoxes = 0;
        compose(root, SURFACE, 0f, 0f, false, false);
        settling++;
        CgTrace.zoneDone(UiTrace.FRAME, "layout:compose", composed);
        CgTrace.add(UiTrace.FRAME, "layout-composed-boxes", composedBoxes);
        transformsDirty = false;
        // A repaint in a subtree the walk skipped still has its flag; it is checked on its own, in this epoch.
        if (!repaints.isEmpty()) composeRepaints();
    }

    /** The {@code position: fixed} boxes. */
    private final List<Box> fixed = new ArrayList<>();
    /** A restyle found a box that has become fixed, or stopped, or a box that now holds fixed ones, or stopped. */
    private boolean fixedStale;

    /** The scroll containers, and what asks them to start somewhere. */
    private final ScrollSettling scrolling = new ScrollSettling();

    /** Vertical boxes. */
    private final TurnedLayout turned = new TurnedLayout();
    /** The tables. */
    private final TableLayout tables = new TableLayout();
    /** The inline runs. */
    final InlineLayout inline = new InlineLayout();

    /** The columned boxes. */
    private final ColumnLayout columns = new ColumnLayout();
    /** The boxes that shrink to the widest line of their text. */
    private final ShrinkToFit shrinking = new ShrinkToFit();
    private final Scrollbars scrollbars = new Scrollbars();
    /** The boxes sized by a {@code calc-size()}, measured by their keyword and pinned. */
    private final CalcSizes calcSizes = new CalcSizes();
    /** Grids drawing gap rules, whose tracks are read after each layout. */
    private final java.util.Set<Box> ruled = new java.util.LinkedHashSet<>();
    /** The boxes whose elements have a floor, which what is inside them can move. */
    private final java.util.Set<Box> floored = new java.util.LinkedHashSet<>();

    /** The boxes that name an anchor or are placed against one. */
    private final AnchorLayout anchors = new AnchorLayout();

    /** Boxes asked to repaint since the last pass. @see Box#requestRepaint */
    private final List<Box> repaints = new ArrayList<>();
    private final List<List<Box>> folds = new ArrayList<>();
    private final Set<Box> folding = Collections.newSetFromMap(new IdentityHashMap<>());

    void repaintRequested(Box box) {
        // An inline item's words are drawn by its container
        if (box.inlineRun != null) repaintRequested(box.inlineRun.container);
        repaints.add(box);
    }

    /**
     * A pass where only repaints were asked. Every matrix still holds, so each queued box is checked on its
     * own and its ink, revision and retainability folded up its hosts: the boxes and their ancestors, not the tree.
     */
    private void composeRepaints() {
        if (root == null) {
            repaints.clear();
            return;
        }
        long started = CgTrace.stamp(UiTrace.FRAME);
        for (int i = 0; i < repaints.size(); i++) {
            Box box = repaints.get(i);
            // A second request for the same box finds its flag already taken; a destroyed box has no node here.
            if (!box.repaintRequested || !taffy.containsNode(box.taffyId)) continue;
            settle(box);
            damageCheck(box);
            queueFold(box);
        }
        for (int depth = folds.size() - 1; depth >= 0; depth--) {
            List<Box> level = folds.get(depth);
            for (int i = 0; i < level.size(); i++) foldSubtree(level.get(i));
            level.clear();
        }
        folding.clear();
        CgTrace.zoneDone(UiTrace.FRAME, "layout:repaint", started);
        CgTrace.add(UiTrace.FRAME, "layout-repainted-boxes", repaints.size());
        repaints.clear();
    }

    /**
     * Each host once, filed by its depth: folded once per box under it instead, a long page's paragraphs cost the square
     * of their number.
     */
    private void queueFold(Box box) {
        int depth = -1;
        for (Box at = box; at != null; at = at.host()) depth++;
        while (folds.size() <= depth) folds.add(new ArrayList<>());
        for (Box at = box; at != null && folding.add(at); at = at.host()) folds.get(depth--).add(at);
    }

    /**
     * Paints the tree through the shared paint context, with whatever pose is on the stack as the
     * surface transform. Layout first -- the painter draws what {@link #layout} composed.
     */
    public void paint(CgUiPaintContext ctx) {
        long timed = CgTrace.stamp(UiTrace.FRAME);
        painter.paint(this, ctx);
        CgTrace.zoneDone(UiTrace.FRAME, "paint:tree", timed);
    }

    // ── Sync ─────────────────────────────────────────────────────────────────

    private void sync() {
        syncPasses++;
        contentsNodes.clear();
        contentsHosts.clear();
        Set<Box> live = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Box> inOrder = new ArrayList<>();
        root = syncNode(document, null, boxes, false, live, inOrder);
        for (Mirror mirror : mirrors) {
            live.add(mirror.root);
            inOrder.add(mirror.root);
            for (UIElement child : mirror.subtree.composedChildren()) {
                syncNode(child, mirror.root, mirror.realm, true, live, inOrder);
            }
        }
        // Boxes nobody walked to are gone -- and anything hosted on one of them goes home.
        reap(boxes.values(), live);
        for (Mirror mirror : mirrors) reap(mirror.realm.values(), live);
        for (Box box : inOrder) {
            if (box.hostOverride != null && !live.contains(box.hostOverride)) {
                box.hostOverride = null;
                box.hostedSequence = 0;
            }
        }
        // THE DOCUMENT'S PROMOTIONS, re-applied on every sync. Recorded on the node rather than
        // written onto a box (@see UIDocument#promote), because a box is rebuilt whenever its
        // subtree is hidden or restructured -- so a host written onto one is lost, and a popup
        // hidden and reshown would come back unpromoted.
        Box topLayer = boxes.get(document.topLayerNodeIfPresent());
        // NOT ONLY THE TOP LAYER. Any node may say it is a holder rather than a surface -- a canvas
        // overlay is the case that needs it -- so the attribute is read here, where every other
        // box-shaped fact about a node is.
        for (Map.Entry<UIElement, Box> entry : boxes.entrySet()) {
            entry.getValue().stackingOnly = entry.getKey().get(Attribute.HIT_TRANSPARENT);
        }
        if (topLayer != null) {
            topLayer.setStacksByInsertion(true);
            topLayer.stackingOnly = true;
        }
        // BOTH DIRECTIONS, and the withdrawal is the half that is easy to miss: this pass is the
        // only writer of a promotion override, so it must also be the only eraser. Applying
        // promotions alone leaves a demoted box hosted where the LAST sync put it -- demote()
        // would appear to do nothing, and only for a node that had been promoted before.
        //
        // Recognised by the FLAG rather than by comparing against the top layer, because a promotion
        // may name any host -- the compositor's work area is the second real answer, for a dialog that
        // must escape its panel and still sit under the taskbar. A mirror's or an owned window's host,
        // set through Box.setHost, carries no flag and is untouched.
        for (Box box : inOrder) {
            if (box.hostedByPromotion && !document.isPromoted(box.node)) {
                box.hostOverride = null;
                box.hostedSequence = 0;
                box.hostedByPromotion = false;
            }
        }
        int sequence = 0;
        for (UIElement node : document.promotedNodes()) {
            Box box = boxes.get(node);
            if (box == null) continue;
            UIElement wanted = document.promotionHost(node);
            Box host = wanted == null ? topLayer : boxes.get(wanted);
            // A HOST THAT IS NOT LAID OUT YET IS NOT AN ERROR, it is a frame too early: the promotion
            // stands and the next sync applies it. Hosting a box on itself, or on one inside it, is
            // refused outright -- a cycle here hangs the compose walk rather than drawing wrongly.
            if (host == null || host == box || hosts(box, host)) continue;
            box.hostOverride = host;
            box.hostedSequence = ++sequence;
            box.hostedByPromotion = true;
        }
        // Hosting: natural children first in document order, then overrides in the order declared.
        pictureChanges++;
        for (Box box : inOrder) box.hosted.clear();
        for (Box box : inOrder) {
            if (box.hostOverride == null && box.naturalHost != null) box.naturalHost.hosted.add(box);
        }
        List<Box> overridden = new ArrayList<>();
        for (Box box : inOrder) {
            if (box.hostOverride != null) overridden.add(box);
        }
        overridden.sort((a, b) -> Integer.compare(a.hostedSequence, b.hostedSequence));
        for (Box box : overridden) box.hostOverride.hosted.add(box);
        placeFixed(inOrder);
        // The layout engine's child lists follow the hosting, rewritten only where they differ. What leaves a list
        // goes first, or taking it out of its old one would take it out of its new one
        for (Box box : inOrder) inCssOrder(box);
        for (Box box : inOrder) setTaffyChildren(box);
        // WHAT STACKS WHERE follows the hosting: a box hosted elsewhere is a stacking context, and every list may
        // have gained or lost a box.
        for (Box box : inOrder) box.reclassify();
        stackingChanged();
    }

    /**
     * Brings the boxes of the {@link #toggled} nodes up to date without walking the document: each one's subtree is
     * built or destroyed under its composed parent's box, that parent's children are rewritten, and only what was
     * built is restyled. False, having changed nothing, when a change reaches past the subtree -- a promotion, a
     * mirror, a box hosted across the boundary, a node that moved -- and the full {@link #sync} must run.
     *
     * <p>What a scrolling list or a growing editor does every frame is exactly this: rows shown and hidden in one
     * layer. The full sync re-hosts, reclassifies, restyles and recomposes the whole document for each of them.</p>
     */
    private boolean syncToggled() {
        List<UIElement> nodes = new ArrayList<>(toggled);
        // Ancestors first: building or destroying one settles every toggled node under it.
        if (nodes.size() > 1) nodes.sort((a, b) -> Integer.compare(composedDepth(a), composedDepth(b)));
        for (UIElement node : nodes) {
            if (!localOnly(node)) return false;
        }
        for (UIElement node : nodes) {
            if (!syncOne(node)) return false;
        }
        stackingChanged();
        return true;
    }

    /** Whether a change to {@code node}'s box stays inside its subtree: no promotion or mirror reaches across it. */
    private boolean localOnly(UIElement node) {
        if (node == document || node.document() != document) return node.document() != document;
        // What a `display: contents` element holds is hosted past it, which only the full walk rebuilds
        UIElement parent = node.composedParent();
        if (contents(node) || contentsNodes.contains(node) || contentsNodes.contains(parent)
                || contentsHosts.contains(parent)) return false;
        for (UIElement promoted : document.promotedNodes()) {
            if (UIElement.isShadowIncludingInclusiveAncestor(node, promoted)) return false;
        }
        for (Mirror mirror : mirrors) {
            if (UIElement.isShadowIncludingInclusiveAncestor(node, mirror.subtree)
                    || UIElement.isShadowIncludingInclusiveAncestor(mirror.subtree, node)) return false;
        }
        return true;
    }

    /** One toggled node's subtree, built or destroyed. False when it turns out not to be local. */
    private boolean syncOne(UIElement node) {
        // Its controls are its siblings' business as much as its own
        if (node.scrollControls() != null) return false;
        Box box = boxes.get(node);
        UIElement parent = node.document() == document ? node.composedParent() : null;
        Box parentBox = parent == null ? null : boxes.get(parent);
        if (box != null && box.naturalHost != parentBox) {
            // It has a box under another host: a move, or its parent's box is going. The parent's own entry, or the
            // full sync, decides it.
            if (parentBox != null) return false;
        }
        if (parentBox != null && box == null) {
            List<Box> built = new ArrayList<>();
            Box created = syncNode(node, parentBox, boxes, false, Collections.newSetFromMap(new IdentityHashMap<>()),
                    built);
            if (created == null) return true;
            for (Box made : built) {
                made.hosted.clear();
                made.stackingOnly = made.node.get(Attribute.HIT_TRANSPARENT);
            }
            for (Box made : built) {
                if (made != created) made.naturalHost.hosted.add(made);
            }
            for (Box made : built) setTaffyChildren(made);
            rehost(parentBox);
            for (Box made : built) made.reclassify();
            // Not a box that stopped being static, or began containing fixed ones: what it holds is as new, and each
            // says for itself where it goes
            for (Box made : built) {
                made.wasStatic = made.isStatic();
                made.containedFixed = made.containsFixed();
            }
            refreshStyles(created, false);
            regroupChildren();
            transformsChanged(parentBox);
            return true;
        }
        if (box != null && (parentBox == null || !boxable(node))) {
            List<Box> gone = new ArrayList<>();
            collectHosted(box, gone);
            for (Box going : gone) {
                if (going.hostOverride != null || going.hostedByPromotion) return false;
                // A fixed box, or one fixed boxes are laid out in: only the full walk keeps that account
                if (going.fixedIn != null || going.holdsFixed != null) return false;
            }
            Box host = box.naturalHost;
            for (Box going : gone) destroy(going);
            if (host != null && boxes.get(host.node) == host) {
                rehost(host);
                transformsChanged(host);
            }
        }
        return true;
    }

    /** {@code display: contents}: no box, and its children laid out in its parent. Text keeps its box. */
    private static boolean contents(UIElement node) {
        return node.computedStyle().get(LayoutProperties.FLOW_DISPLAY) == FlowDisplay.CONTENTS
                && !(node instanceof Measurable);
    }

    /** Whether {@code node} has a box when its parent does. The same questions {@link #syncNode} asks. */
    private boolean boxable(UIElement node) {
        UIElement parent = node.composedParent();
        return node.computedStyle().get(LayoutProperties.DISPLAY) != TaffyDisplay.NONE && node.isDisplayed()
                && !node.isFrozen() && node.hasLayoutBox()
                && (parent == null || !parent.skipsContents());
    }

    /** {@code box}'s hosted list rebuilt: its natural children in composed order, then what is hosted on it. */
    private void rehost(Box box) {
        List<Box> wanted = new ArrayList<>(box.hosted.size() + 1);
        for (UIElement child : box.node.composedChildren()) {
            Box childBox = boxes.get(child);
            if (childBox != null && childBox.hostOverride == null && childBox.naturalHost == box) wanted.add(childBox);
        }
        for (Box hostedBox : box.hosted) {
            if (hostedBox.hostOverride != null) wanted.add(hostedBox);
        }
        pictureChanges++;
        box.hosted.clear();
        box.hosted.addAll(wanted);
        inCssOrder(box);
        setTaffyChildren(box);
    }

    /**
     * Sorts siblings by {@code order}, which layout, painting and hit testing all follow. Stable, and free at 0. Only a
     * flex or grid container has an order, as in a browser.
     */
    private static void inCssOrder(Box box) {
        List<Box> hosted = box.hosted;
        for (int i = 0; i < hosted.size(); i++) {
            if (orderOf(hosted.get(i)) != 0) {
                ComputedStyle style = box.node.computedStyle();
                TaffyDisplay display = style.get(LayoutProperties.DISPLAY);
                if (display != TaffyDisplay.FLEX && display != TaffyDisplay.GRID) return;
                hosted.sort((a, b) -> Integer.compare(orderOf(a), orderOf(b)));
                return;
            }
        }
    }

    // What is hosted from elsewhere keeps the place it was given
    private static int orderOf(Box box) {
        return box.hostOverride != null ? Integer.MAX_VALUE : box.node.computedStyle().get(StylePropertyRegistry.ORDER);
    }

    /** What the layout engine lays out under {@code box}: what it hosts that is not fixed, and what is fixed to it. */
    private void setTaffyChildren(Box box) {
        List<Box> under = box.hosted;
        boolean moved = box.holdsFixed != null;
        for (int i = 0; i < box.hosted.size() && !moved; i++) moved = box.hosted.get(i).fixedIn != null;
        if (moved) {
            under = new ArrayList<>(box.hosted.size() + 1);
            for (Box child : box.hosted) {
                if (child.fixedIn == null) under.add(child);
            }
            if (box.holdsFixed != null) under.addAll(box.holdsFixed);
        }
        NodeId[] wanted = AnonymousTables.wrap(taffy, box, under, inline.children(taffy, box, under));
        if (!turned.isEmpty()) wanted = TurnedLayout.withProxies(under, wanted);
        if (moved) wanted = withStands(box, wanted);
        if (!sameChildren(box.taffyId, wanted)) taffy.setChildren(box.taffyId, wanted);
    }

    /** Finds each {@code position: fixed} box and what it is placed against: the screen, or a box that contains it. */
    private void placeFixed(List<Box> inOrder) {
        fixed.clear();
        for (Box box : inOrder) {
            box.fixedIn = null;
            box.screenFixed = false;
            box.holdsFixed = null;
            box.letsFixedOut = false;
            box.containedFixed = box.containsFixed();
        }
        for (Box box : inOrder) {
            // A copy or a promoted box is placed where it is put
            if (!wantsOut(box)) continue;
            boolean screen = isFixed(box);
            Box in = box.naturalHost;
            while (in != root && !in.containedFixed && (screen || in.isStatic())) in = in.host();
            box.fixedIn = in;
            box.screenFixed = screen;
            if (in.holdsFixed == null) in.holdsFixed = new ArrayList<>(1);
            in.holdsFixed.add(box);
            for (Box between = box.naturalHost; between != in; between = between.host()) between.letsFixedOut = true;
            fixed.add(box);
        }
        for (Box box : inOrder) {
            // Which way it is turned was judged against what laid it out, which may have just changed
            if (box.appliedStyle != null && box != root && box.naturalHost != null
                    && TurnedLayout.orthogonal(box) != (box.proxy != null)) {
                box.appliedStyle = null;
                refreshStyles(box, true);
            }
        }
        regroupChildren();
        for (Box box : inOrder) standIn(box);
    }

    /** Whether {@code box} is laid out under something other than what hosts it. */
    private boolean wantsOut(Box box) {
        if (box == root || box.naturalHost == null || box.hostOverride != null || boxes.get(box.node) != box) return false;
        if (isFixed(box)) return true;
        // A marker hangs beside its own item, whatever the item is placed against
        if (box.node.isPseudo(GeneratedContent.MARKER)) return false;
        // Nor does a resize handle leave the box whose edges it is, static or not
        if (box.node.isAmbient()) return false;
        // An absolute box in a static one
        return box.node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE
                && box.naturalHost.isStatic() && !box.naturalHost.containsFixed();
    }

    private static boolean isFixed(Box box) {
        return box.node.computedStyle().get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.FIXED;
    }

    /**
     * Gives each held box its stand-in, or takes it away: an absolute leaf of the box's size left in its own parent,
     * where the layout engine works out the static position. Today's {@code fixed} boxes have none.
     */
    private void standIn(Box box) {
        boolean wanted = box.fixedIn != null && box.fixedIn != box.naturalHost;
        if (wanted == (box.stand != null)) return;
        if (wanted) {
            box.stand = taffy.newLeaf(standStyle(box));
            box.standFor = null;
        } else {
            if (taffy.containsNode(box.stand)) taffy.remove(box.stand);
            box.stand = null;
        }
    }

    private static TaffyStyle standStyle(Box box) {
        TaffyStyle style = box.bridge.style.copy();
        style.position = TaffyPosition.ABSOLUTE;
        // An axis with an inset has no use for the static position, so it adds nothing to what the parent scrolls
        float width = style.inset.left.isAuto() && style.inset.right.isAuto() ? box.width : 0f;
        float height = style.inset.top.isAuto() && style.inset.bottom.isAuto() ? box.height : 0f;
        style.inset = TaffyRect.all(LengthPercentageAuto.AUTO);
        // The stand-in is in its parent's space, which may be turned another way than the box
        WritingMode space = box.naturalHost.writing;
        style.margin = TurnedLayout.returned(style.margin, box.writing, null);
        style.size = TaffySize.of(TaffyDimension.length(width), TaffyDimension.length(height));
        style.minSize = TaffySize.of(TaffyDimension.AUTO, TaffyDimension.AUTO);
        style.maxSize = TaffySize.of(TaffyDimension.AUTO, TaffyDimension.AUTO);
        style.boxSizing = BoxSizing.BORDER_BOX;
        style.padding = TaffyRect.all(LengthPercentage.ZERO);
        style.border = TaffyRect.all(LengthPercentage.ZERO);
        style.aspectRatio = Float.NaN;
        if (box.naturalHost.bridge.style.display == TaffyDisplay.GRID) gridStand(box, style);
        unsafely(box, style);
        if (space != null) {
            style.margin = TurnedLayout.returned(style.margin, null, space);
            style.size = TaffySize.of(style.size.height, style.size.width);
        }
        return style;
    }

    /**
     * Lays the stand-in out without {@code safe}, which is the containing block's to judge and not the parent's, and
     * notes the axes {@link #safely} then has to. A {@code justify-content} that is {@code safe} stays the parent's.
     */
    private static void unsafely(Box box, TaffyStyle style) {
        box.standSafeX = box.standSafeY = 0;
        TaffyStyle host = box.naturalHost.bridge.style;
        if (box.naturalHost.writing != null || host.direction == TaffyDirection.RTL) return;
        boolean flex = host.display == TaffyDisplay.FLEX;
        boolean column = flex && (host.flexDirection == FlexDirection.COLUMN || host.flexDirection == FlexDirection.COLUMN_REVERSE);
        if (!flex || column) {
            AlignItems across = style.justifySelf != AlignItems.AUTO || flex ? style.justifySelf : host.justifyItems;
            if (flex) across = style.alignSelf != AlignItems.AUTO ? style.alignSelf : host.alignItems;
            box.standSafeX = safeKind(across);
            if (box.standSafeX != 0) {
                if (flex) style.alignSelf = across.keyword();
                else style.justifySelf = across.keyword();
            }
        }
        if (!column) {
            AlignItems down = style.alignSelf != AlignItems.AUTO ? style.alignSelf : host.alignItems;
            box.standSafeY = safeKind(down);
            if (box.standSafeY != 0) style.alignSelf = down.keyword();
        }
    }

    private static final byte SAFE_CENTRE = 1, SAFE_END = 2;

    private static byte safeKind(AlignItems align) {
        if (align == null || !align.isSafe()) return 0;
        AlignItems to = align.keyword();
        return to == AlignItems.CENTER ? SAFE_CENTRE : to == AlignItems.END || to == AlignItems.FLEX_END ? SAFE_END : 0;
    }

    /**
     * CSS Align's {@code safe} against the inset-modified containing block a static position leaves, as Chrome has it:
     * {@code at} where the box fits, else that block's start.
     */
    private static float safely(float at, float size, float before, float after, byte kind, float start, float end) {
        float outer = size + before + after, from = at - before;
        if (kind == SAFE_CENTRE) {
            float centre = from + outer / 2f, half = Math.min(centre - start, end - centre);
            return outer > 2f * half ? centre - half + before : at;
        }
        return kind == SAFE_END && outer > from + outer - start ? start + before : at;
    }

    /**
     * A grid that doesn't hold an absolute child ignores its grid lines, and places it in its content box rather than
     * its padding box.
     */
    private static void gridStand(Box box, TaffyStyle style) {
        style.gridRow = new TaffyLine<>(GridPlacement.AUTO_INSTANCE, GridPlacement.AUTO_INSTANCE);
        style.gridColumn = new TaffyLine<>(GridPlacement.AUTO_INSTANCE, GridPlacement.AUTO_INSTANCE);
        FloatRect in = box.naturalHost.padding;
        TaffyRect<LengthPercentageAuto> own = style.margin;
        style.margin = new TaffyRect<>(past(own.left, in.left), past(own.right, in.right), past(own.top, in.top),
                past(own.bottom, in.bottom));
    }

    /** Sizes each stand-in as the last layout sized its box: true when another layout is needed. */
    private boolean fitStands() {
        boolean changed = false;
        for (int i = 0; i < fixed.size(); i++) {
            Box box = fixed.get(i);
            if (box.stand == null || box.standFor == box.appliedStyle && box.standWidth == box.width
                    && box.standHeight == box.height && box.standHostFor == box.naturalHost.appliedStyle) {
                continue;
            }
            box.standFor = box.appliedStyle;
            box.standHostFor = box.naturalHost.appliedStyle;
            box.standWidth = box.width;
            box.standHeight = box.height;
            taffy.setStyle(box.stand, standStyle(box));
            changed = true;
        }
        return changed;
    }

    private static LengthPercentageAuto past(LengthPercentageAuto margin, float padding) {
        return padding == 0f || !margin.isLength() ? margin : LengthPercentageAuto.length(margin.getValue() + padding);
    }

    /** Takes each stand-in's place from the layout: its box moves when it does, though its own layout didn't. */
    private void readStands() {
        for (int i = 0; i < fixed.size(); i++) {
            Box box = fixed.get(i);
            if (box.stand == null) continue;
            Layout stand = taffy.getLayout(box.stand);
            FloatPoint at = box.naturalHost.writing == null ? stand.location()
                    : TurnedLayout.place(box.naturalHost, stand.location(), stand.size());
            if (at.x == box.standX && at.y == box.standY) continue;
            box.standX = at.x;
            box.standY = at.y;
            transformsChanged(box);
        }
    }

    /** {@code wanted}, with each held child's stand-in where the child would have been. */
    private static NodeId[] withStands(Box box, NodeId[] wanted) {
        List<NodeId> out = null;
        for (int i = 0; i < box.hosted.size(); i++) {
            Box child = box.hosted.get(i);
            if (child.stand == null || child.fixedIn == box) continue;
            if (out == null) out = new ArrayList<>(Arrays.asList(wanted));
            int before = -1;
            for (int j = i + 1; before < 0 && j < box.hosted.size(); j++) before = out.indexOf(box.hosted.get(j).taffyId);
            out.add(before < 0 ? out.size() : before, child.stand);
        }
        return out == null ? wanted : out.toArray(new NodeId[0]);
    }

    /**
     * Puts a held box where it would have been in its own parent, on each axis with both insets auto.
     */
    private static void placeStaticAxes(Box box) {
        ComputedStyle style = box.node.computedStyle();
        boolean across = style.get(LayoutProperties.LEFT).isAuto() && style.get(LayoutProperties.RIGHT).isAuto();
        boolean down = style.get(LayoutProperties.TOP).isAuto() && style.get(LayoutProperties.BOTTOM).isAuto();
        // `position-area` says where it goes, not where it would have been
        if (!across && !down || box.onAnchor) return;
        Box host = box.naturalHost;
        float x = box.standX - host.deviceScrollLeft();
        float y = box.standY - host.deviceScrollTop();
        // By placedIn(), since a box on the way may itself be held elsewhere and counted from there
        for (Box up = host; up != null && up != box.fixedIn; up = up.placedIn()) {
            Box in = up.placedIn();
            x += up.x - (up.screenFixed ? 0f : in.deviceScrollLeft());
            y += up.y - (up.screenFixed ? 0f : in.deviceScrollTop());
        }
        // Its holder's scroll is applied as the box is composed, where it moves it
        if (!box.screenFixed) {
            x += box.fixedIn.deviceScrollLeft();
            y += box.fixedIn.deviceScrollTop();
        }
        Box holder = box.fixedIn;
        if (across) {
            box.x = safely(x, box.width, box.margin.left, box.margin.right, box.standSafeX,
                    holder.border.left, holder.width - holder.border.right);
        }
        if (down) {
            box.y = safely(y, box.height, box.margin.top, box.margin.bottom, box.standSafeY,
                    holder.border.top, holder.height - holder.border.bottom);
        }
    }

    private static void collectHosted(Box box, List<Box> into) {
        into.add(box);
        for (int i = 0; i < box.hosted.size(); i++) collectHosted(box.hosted.get(i), into);
    }

    private static int composedDepth(UIElement node) {
        int depth = 0;
        for (UIElement at = node.composedParent(); at != null; at = at.composedParent()) depth++;
        return depth;
    }

    private @Nullable Box syncNode(UIElement node, @Nullable Box naturalHost, Map<UIElement, Box> realm,
                                   boolean mirror, Set<Box> live, List<Box> inOrder) {
        UiSequence.checkpoint();
        // No box, and none below it -- reaped with everything else not walked to. A FROZEN subtree is
        // the same answer for a different reason: it is still in the tree and is not live, so it lays
        // out nothing, paints nothing and hit-tests nothing until it is thawed.
        if (node != document && node.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) {
            return null;
        }
        // `hidden` is the SAME answer through a different door, and it is structural rather than a
        // stylesheet rule because this selector engine has no attribute selectors -- HTML's own
        // `[hidden] { display: none }` cannot be written here. It is also what the old engine
        // effectively did: `setDisplayed` wrote `display` at IMPORTANT origin from 74 sites, which no
        // author sheet could override either. @see com.crystalgui.ui.dom.Attribute#HIDDEN
        if (node != document && !node.isDisplayed()) return null;
        if (node.isFrozen() || !node.hasLayoutBox()) return null;
        if (node != document && contents(node)) {
            contentsNodes.add(node);
            contentsHosts.add(node.composedParent());
            syncChildren(node, naturalHost, realm, mirror, live, inOrder);
            return null;
        }
        Box box = realm.get(node);
        if (box == null) {
            box = new Box(this, node, mirror);
            box.taffyId = newLeaf(box);
            realm.put(node, box);
            if (!mirror) node.setBox(box);
        }
        box.naturalHost = naturalHost;
        live.add(box);
        inOrder.add(box);
        if ("auto".equals(node.computedStyle().get(WebCompat.CONTENT_VISIBILITY))) nearby.track(node);
        // Contents skipped by content-visibility: no box below it, so nothing there lays out, paints or is hit
        standFor(box);
        if (node.skipsContents()) return box;
        syncChildren(node, box, realm, mirror, live, inOrder);
        return box;
    }

    private void syncChildren(UIElement node, @Nullable Box box, Map<UIElement, Box> realm, boolean mirror,
                              Set<Box> live, List<Box> inOrder) {
        for (UIElement child : node.composedChildren()) {
            // A carousel's controls are laid out beside it, in what lays it out
            ScrollControls controls = child.scrollControls();
            if (controls != null) {
                for (UIElement each : controls.before()) syncNode(each, box, realm, mirror, live, inOrder);
            }
            syncNode(child, box, realm, mirror, live, inOrder);
            if (controls != null) {
                for (UIElement each : controls.after()) syncNode(each, box, realm, mirror, live, inOrder);
            }
        }
    }

    private void reap(Iterable<Box> candidates, Set<Box> live) {
        List<Box> dead = new ArrayList<>();
        for (Box box : candidates) if (!live.contains(box)) dead.add(box);
        for (Box box : dead) destroy(box);
    }

    private void destroy(Box box) {
        // THE HOST THAT LOST A CHILD MUST BE RE-LAID OUT, and nothing else says so.
        //
        // `TaffyTree.remove` takes the node out of its parent's child list and marks NOTHING dirty
        // (unlike `setChildren`, which marks the parent) -- and because it has already updated the
        // list, the `sameChildren` check below skips the `setChildren` that would have. So a subtree
        // that goes away leaves its former siblings exactly where they were until something
        // unrelated dirties layout: a row removed from a list leaves a gap, a hidden panel keeps its
        // space, and both correct themselves the next time anything else moves, which is what makes
        // it read as intermittent. Found by the first `hidden` test in M6.0; it was equally true of
        // an ordinary `remove()` since 5.3 and nothing had removed a node between two layouts.
        Box host = box.host();
        if (host != null && taffy.containsNode(host.taffyId)) taffy.markDirty(host.taffyId);
        if (box.mirror) {
            for (Mirror mirror : mirrors) mirror.realm.remove(box.node, box);
        } else {
            boxes.remove(box.node, box);
            if (box.node.box() == box) box.node.setBox(null);
        }
        if (taffy.containsNode(box.taffyId)) taffy.remove(box.taffyId);
        if (box.stand != null && taffy.containsNode(box.stand)) taffy.remove(box.stand);
        nearby.forget(box.node);
        turned.remove(taffy, box);
        anchors.removed(box);
        scrolling.removed(box);
        columns.removed(box);
        shrinking.removed(box);
        scrollbars.removed(box);
        calcSizes.removed(box);
        ruled.remove(box);
        floored.remove(box);
        tables.removed(box);
        inline.removed(taffy, box);
        AnonymousTables.drop(taffy, box);
        if (box == root) root = null;
    }

    /** What is near enough to the view to have its contents. */
    private final ContentVisibility nearby = new ContentVisibility();

    /**
     * After a layout: gives boxes to what {@code content-visibility: auto} left out and is near the view now, and takes
     * them from what is far. True where style and layout have to run again. {@code inViewOnly}: again in this frame, for
     * what is in the view itself.
     */
    public boolean showNearby(boolean inViewOnly) {
        // Nothing was laid out, scrolled or tracked since it was asked: every place is as it was
        if (nearbyAsked == paintEpoch && !nearby.takeTracked()) return false;
        if (nearby.update(document, inViewOnly)) return true;
        if (!inViewOnly) nearbyAsked = paintEpoch;
        return false;
    }

    /** Measures {@code box} as the contents {@code content-visibility} leaves out of it, or no more. */
    public void standFor(Box box) {
        boolean skipped = box.node.skipsContents();
        if (skipped == box.standsForContents || box.node instanceof Measurable) return;
        box.standsForContents = skipped;
        taffy.setMeasureFunc(box.taffyId, skipped ? intrinsicSize(box) : null);
        taffy.markDirty(box.taffyId);
    }

    /** The size of a box whose contents are skipped: its {@code contain-intrinsic-size}. */
    private static MeasureFunc intrinsicSize(Box box) {
        return (known, available) -> new FloatSize(
                Float.isNaN(known.width) ? ContentVisibility.intrinsic(box.node, true) * box.zoom : known.width,
                Float.isNaN(known.height) ? ContentVisibility.intrinsic(box.node, false) * box.zoom : known.height);
    }

    private NodeId newLeaf(Box box) {
        NodeId id = taffy.newLeaf(box.bridge.style);
        if (box.node instanceof Measurable) {
            Measurable measurable = (Measurable) box.node;
            // Author code, as a page's script: asked and answering in its own CSS pixels, laid out in device pixels
            taffy.setMeasureFunc(id, new MeasureFunc() {
                @Override
                public FloatSize measure(FloatSize known, TaffySize<AvailableSpace> available) {
                    float z = box.zoom;
                    // A picture stays upright in a turned box, so it is asked in screen terms
                    boolean turn = box.writing != null && box.node instanceof UIImage;
                    AvailableSpace across = turn ? available.height : available.width;
                    AvailableSpace down = turn ? available.width : available.height;
                    Measurable.Size size = measurable.measure(new Measurable.Constraints(
                            (turn ? known.height : known.width) / z, (turn ? known.width : known.height) / z,
                            across.isDefinite() ? across.getValue() / z : Float.NaN,
                            down.isDefinite() ? down.getValue() / z : Float.NaN,
                            fitOf(across), fitOf(down)));
                    return turn ? new FloatSize(size.height() * z, size.width() * z)
                            : new FloatSize(size.width() * z, size.height() * z);
                }

                @Override
                public float firstBaseline(float contentWidth) {
                    return measurable.baseline(contentWidth / box.zoom) * box.zoom;
                }

                @Override
                public float lastBaseline(float contentWidth) {
                    return measurable.lastBaseline(contentWidth / box.zoom) * box.zoom;
                }

                @Override
                public boolean replaced() {
                    return measurable.replaced();
                }

                @Override
                public boolean compressible() {
                    return measurable.compressible();
                }
            });
        }
        return id;
    }

    private static Measurable.Fit fitOf(AvailableSpace space) {
        return space.isMinContent() ? Measurable.Fit.MIN_CONTENT : Measurable.Fit.MAX_CONTENT;
    }

    private boolean sameChildren(NodeId parent, NodeId[] wanted) {
        List<NodeId> current = taffy.getChildren(parent);
        if (current.size() != wanted.length) return false;
        for (int i = 0; i < wanted.length; i++) {
            if (!current.get(i).equals(wanted[i])) return false;
        }
        return true;
    }

    // ── Style ────────────────────────────────────────────────────────────────

    /**
     * Gives a mirror root the size its source settled on, so the copy does not re-flow.
     *
     * <p><b>A mirror is a PICTURE of a layout, not a second participant in one.</b> Its root shares the
     * source's node and therefore its computed style, and a style is full of things that resolve
     * against whatever contains the box: {@code max-width: 100%} is on every window in the shipped
     * sheet, and against a thumbnail a hundred pixels wide it squeezed a 200px window down to its own
     * min-content — so the taskbar preview showed a NARROWER window than the one it was picturing, with
     * its text re-wrapped and its content cut off at the bottom. Which reads as a clipped or badly
     * scaled preview, when the picture was in fact drawn perfectly at a size nobody wanted.</p>
     *
     * <p>So the root is pinned to the source's measured border box and its minimums and maximums are
     * cleared: nothing about the host may reach the copy. The scale down to thumbnail size is the
     * caller's TRANSFORM, which is layout-free and cannot reflow anything — see {@link #mirror}.</p>
     *
     * <p>Pinned every pass rather than on a style change, because the source's size moves without its
     * style moving: a window resized by a drag writes insets, and everything inside it settles from
     * layout alone.</p>
     */
    private void pinMirrorSize(Mirror mirror) {
        Box source = boxes.get(mirror.subtree);
        if (source == null) return;
        Box root = mirror.root;
        float width = source.width;
        float height = source.height;
        if (width == root.pinnedWidth && height == root.pinnedHeight) return;
        root.pinnedWidth = width;
        root.pinnedHeight = height;
        root.bridge.setWidth(TaffyDimension.length(width));
        root.bridge.setHeight(TaffyDimension.length(height));
        root.bridge.setMinWidth(TaffyDimension.length(0f));
        root.bridge.setMinHeight(TaffyDimension.length(0f));
        root.bridge.setMaxWidth(TaffyDimension.auto());
        root.bridge.setMaxHeight(TaffyDimension.auto());
        taffy.markDirty(root.taffyId);
    }

    /** Applies the floors that moved with their contents: a pane that came or went, or a part's own minimum. */
    private void refreshFloors() {
        for (Box box : floored) {
            if (box.floorWidth == box.node.layoutFloor(false) && box.floorHeight == box.node.layoutFloor(true)) continue;
            // Its whole style is written again, its own minimum with it
            stale.add(box);
        }
        for (int i = 0; i < stale.size(); i++) {
            stale.get(i).appliedStyle = null;
            refreshStyles(stale.get(i), true);
        }
        stale.clear();
    }

    private final List<Box> stale = new ArrayList<>();

    /** Raises {@code box}'s Taffy minimums to its element's {@link UIElement#layoutFloor}, so a flex parent cannot squeeze it below its parts. */
    private static void applyLayoutFloor(Box box, ComputedStyle computed) {
        if (box.mirrorRoot) return;
        // The element's floor and its own minimum are CSS pixels; Taffy's are device
        float z = computed.effectiveZoom();
        float w = box.node.layoutFloor(false), h = box.node.layoutFloor(true);
        box.floorWidth = w;
        box.floorHeight = h;
        if (w > 0f) {
            TaffyDimension own = computed.get(LayoutProperties.MIN_WIDTH);
            box.bridge.setMinWidth(TaffyDimension.length(z * Math.max(w, own != null && own.isLength() ? own.getValue() : 0f)));
        }
        if (h > 0f) {
            TaffyDimension own = computed.get(LayoutProperties.MIN_HEIGHT);
            box.bridge.setMinHeight(TaffyDimension.length(z * Math.max(h, own != null && own.isLength() ? own.getValue() : 0f)));
        }
    }

    /**
     * What a box can change with no layout: Blink's paint and compositing style differences, for the properties that move
     * on every frame of an animation or a hover. A property is only added once nothing under {@code ui.box}, and no
     * {@code Measurable}, reads it for a size or a place.
     */
    static final StyleProperty<?>[] DRAWN_ONLY = {
            StylePropertyRegistry.OPACITY, StylePropertyRegistry.TRANSFORM, StylePropertyRegistry.TRANSLATE,
            StylePropertyRegistry.ROTATE, StylePropertyRegistry.SCALE, StylePropertyRegistry.COLOR,
            StylePropertyRegistry.BACKGROUND_COLOR, StylePropertyRegistry.BORDER_TOP_COLOR,
            StylePropertyRegistry.BORDER_RIGHT_COLOR, StylePropertyRegistry.BORDER_BOTTOM_COLOR,
            StylePropertyRegistry.BORDER_LEFT_COLOR, StylePropertyRegistry.OUTLINE_COLOR};

    /** The insets, and what {@link #DRAWN_ONLY} has. @see #moveAlone */
    private static final StyleProperty<?>[] PLACE_ONLY = placeOnly();

    private static StyleProperty<?>[] placeOnly() {
        StyleProperty<?>[] all = Arrays.copyOf(DRAWN_ONLY, DRAWN_ONLY.length + 4);
        all[DRAWN_ONLY.length] = LayoutProperties.LEFT;
        all[DRAWN_ONLY.length + 1] = LayoutProperties.TOP;
        all[DRAWN_ONLY.length + 2] = LayoutProperties.RIGHT;
        all[DRAWN_ONLY.length + 3] = LayoutProperties.BOTTOM;
        return all;
    }

    /**
     * Moves an absolutely or relatively positioned box whose insets alone changed, with nothing laid out again: a scrollbar's thumb, or
     * what is dragged about (Blink's positioned movement, {@code LayoutBox::NeedsPositionedMovementLayout}). False, having
     * done nothing, where a layout has to say: its size hangs on its insets, or its host's scroll range on its place.
     */
    private boolean moveAlone(Box box, ComputedStyle computed) {
        Box host = box.host();
        if (host == null || !box.read || box.mirrorRoot || box.fixedIn != null || box.proxy != null || box.writing != null
                || host.writing != null || box.inlineRun != null || !anchors.isEmpty() || wantsOut(box)
                || computed.get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.STICKY || BoxStyle.isStatic(computed)) {
            return false;
        }
        TaffyStyle style = box.bridge.style, around = host.bridge.style;
        boolean absolute = style.position == TaffyPosition.ABSOLUTE;
        if (style.table != null || style.itemIsTable || !host.taffyId.equals(taffy.getParent(box.taffyId))
                || around.display != TaffyDisplay.BLOCK && around.display != TaffyDisplay.FLEX || around.holdsLegend) {
            return false;
        }
        float zoom = computed.effectiveZoom();
        TaffyRect<LengthPercentageAuto> was = style.inset, now = new TaffyRect<>(
                ZoomedLengths.of(computed.get(LayoutProperties.LEFT), zoom), ZoomedLengths.of(computed.get(LayoutProperties.RIGHT), zoom),
                ZoomedLengths.of(computed.get(LayoutProperties.TOP), zoom), ZoomedLengths.of(computed.get(LayoutProperties.BOTTOM), zoom));
        Layout own = taffy.getLayout(box.taffyId), outer = taffy.getLayout(host.taffyId);
        FloatSize of = taffy.insetBasis(box.taffyId);
        float across = moved(was.left, was.right, now.left, now.right, absolute ? style.size.width : null, of.width);
        float down = moved(was.top, was.bottom, now.top, now.bottom, absolute ? style.size.height : null, of.height);
        if (Float.isNaN(across) || Float.isNaN(down)) return false;
        float x = own.location().x + across, y = own.location().y + down;
        // What reaches past its host is part of how far the host scrolls
        if (!within(own, own.location().x, own.location().y, outer) || !within(own, x, y, outer)) return false;
        box.bridge.moved(now);
        if (across != 0f || down != 0f) {
            taffy.setUnroundedLayout(box.taffyId, new Layout(own.order(), new FloatPoint(x, y), own.size(), own.contentSize(),
                    own.scrollbarSize(), own.border(), own.padding(), own.margin()));
            readOwn(box);
        }
        return true;
    }

    /**
     * How far a box goes along an axis it is held to at one end, before and after; NaN where that alone doesn't say.
     * {@code size}: its own, which must not hang on where it is; null for a relative box, whose never does.
     */
    private static float moved(LengthPercentageAuto start, LengthPercentageAuto end, LengthPercentageAuto newStart,
                               LengthPercentageAuto newEnd, @Nullable TaffyDimension size, float room) {
        if (start.equals(newStart) && end.equals(newEnd)) return 0f;
        if (size != null && size.getType() != TaffyDimension.Type.LENGTH && size.getType() != TaffyDimension.Type.PERCENT) return Float.NaN;
        if (end.isAuto() && newEnd.isAuto()) return at(newStart, room) - at(start, room);
        if (start.isAuto() && newStart.isAuto()) return at(end, room) - at(newEnd, room);
        return Float.NaN;
    }

    private static float at(LengthPercentageAuto inset, float room) {
        return inset.isLength() || inset.isPercent() ? inset.resolveToOption(room) : Float.NaN;
    }

    private static boolean within(Layout box, float x, float y, Layout host) {
        float wide = Math.max(box.size().width, box.contentSize().width), tall = Math.max(box.size().height, box.contentSize().height);
        return x >= 0f && y >= 0f && x + wide <= host.size().width + 0.01f && y + tall <= host.size().height + 0.01f;
    }

    /**
     * Brings {@code box}'s applied style up to its computed one, then its children's. {@code changedOnly} stops at
     * a box whose style did not move: its children's answers are keyed on its, so they hold too unless they
     * dropped themselves, and then they are in the dropped set on their own.
     */
    private void refreshStyles(Box box, boolean changedOnly) {
        ComputedStyle computed = box.node.computedStyle();
        // The HOSTING is an input to the layout style as well as the computed style -- see
        // BoxStyle.apply(.., hosted). Promoting a node changes no style of its own, so comparing the
        // computed style alone would leave a freshly promoted popup in flow.
        boolean hosted = box.hostOverride != null;
        if (computed != box.appliedStyle && hosted == box.appliedHosted && box.appliedStyle != null
                && (ComputedStyle.sameExcept(box.appliedStyle, computed, DRAWN_ONLY)
                || !hosted && ComputedStyle.sameExcept(box.appliedStyle, computed, PLACE_ONLY) && moveAlone(box, computed))) {
            // Nothing layout reads moved, so what it wrote and its pins stand
            box.appliedStyle = computed;
            // A transform makes a box the one its fixed descendants are laid out in
            if (!fixed.isEmpty() && box.containsFixed() != box.containedFixed) fixedStale = true;
            restyledBoxes++;
            transformsChanged(box);
            box.reclassify();
        } else if (computed != box.appliedStyle || hosted != box.appliedHosted) {
            box.appliedHosted = hosted;
            // The whole style is written again as on the screen, and turned below
            box.bridge.turned(null);
            box.bridge.gridAxes(TurnedLayout.swapsGrid(box, computed),
                    box.naturalHost != null && box.naturalHost.bridge.swapsGrid());
            BoxStyle.apply(box.bridge, computed, hosted, box.mirrorRoot);
            box.bridge.setSpans(box.node.columnSpan(), box.node.rowSpan());
            // A horizontal subgrid of a vertical grid: its columns are the engine's rows, which stack the container's way
            if (box.bridge.swapsGrid() && !computed.get(LayoutProperties.WRITING_MODE).isVertical()) {
                box.bridge.setGridRowsReversed(TurnedLayout.rightToLeft(box.naturalHost.writing)
                        != (computed.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL));
            }
            // A picture is a replaced element, which a container on the web's layout doesn't stretch
            Box host = box.host();
            box.bridge.style.itemIsReplaced = box.node instanceof UIImage && host != null;
            Fieldsets.style(box, host, computed);
            WritingMode writing = TurnedLayout.writing(box, computed);
            boolean turnedBefore = box.proxy != null;
            boolean sideways = box.writing != null || writing != null;
            // Which way its children are turned hangs on this, though their own styles may not have moved
            if (writing != box.writing) {
                for (int i = 0; i < box.hosted.size(); i++) box.hosted.get(i).appliedStyle = null;
            }
            box.writing = writing;
            if (sideways || turnedBefore || TurnedLayout.orthogonal(box)) turned.styled(taffy, box, computed);
            // Which node the host lays out is the sync's to say
            if (turnedBefore != (box.proxy != null)) fixedStale = true;
            if (box.zoom != computed.effectiveZoom()) {
                box.zoom = computed.effectiveZoom();
                transformsChanged(box);
            }
            applyLayoutFloor(box, computed);
            if (box.node.hasLayoutFloor()) floored.add(box);
            // AND ANY PIN IS GONE WITH IT. `BoxStyle.apply` writes width, height and the minimums and
            // maximums straight from the source's computed style, so re-applying a style silently
            // undoes `pinMirrorSize` -- which then early-outs, because the SOURCE's size has not
            // changed and that is all it was comparing. The mirror was left clamped by
            // `window { max-width: 100% }` against its thumbnail, exactly as it was before the pin
            // existed.
            //
            // It presents as intermittent, which is the tell: the pin holds until the first restyle of
            // that node -- a hover, a selection class, the reveal -- and a switcher tile gets one
            // within a frame or two of opening. Reported as "it sizes fine for the first frame or two,
            // then breaks", and measured as a mirror alternating between its source's size and its
            // host's on otherwise identical inputs.
            box.pinnedWidth = Float.NaN;
            box.pinnedHeight = Float.NaN;
            box.appliedStyle = computed;
            if (wantsOut(box) != (box.fixedIn != null)
                    || !fixed.isEmpty() && box.containsFixed() != box.containedFixed
                    || box.isStatic() != box.wasStatic) {
                fixedStale = true;
            }
            box.wasStatic = box.isStatic();
            anchors.styled(box, computed);
            scrolling.styled(box, computed);
            columns.styled(box, computed);
            shrinking.styled(box, computed);
            scrollbars.styled(box, computed);
            calcSizes.styled(box, computed);
            if (GapRules.watch(taffy, box, computed)) {
                ruled.add(box);
            } else {
                ruled.remove(box);
                box.tracks = null;
            }
            tables.styled(box, computed);
            RubyLayout.styled(taffy, box);
            restyledBoxes++;
            taffy.markDirty(box.taffyId);
            // Text in a line is measured by the line's leaf, not its own node
            if (box.inlineRun != null) inline.changed(taffy, box.inlineRun);
            transformsChanged(box);
            box.reclassify();
        } else if (changedOnly) {
            return;
        }
        for (int ci = 0; ci < box.hosted.size(); ci++) refreshStyles(box.hosted.get(ci), changedOnly);
        // Which children run together is their styles' to say, and this box's
        if (inline.concerns(box)) regroupLater(box);
        // Past any inline elements to the block whose lines this is part of
        Box host = box.naturalHost;
        while (host != null && host.inlineRun != null) host = host.naturalHost;
        if (host != null && inline.concerns(host)) regroupLater(host);
    }

    /** Whose children are to be asked again which of them run together: once each, however many of them were restyled. */
    private final Set<Box> regroup = new LinkedHashSet<>();

    // Last where it is asked for again, so that a box comes after all it hosts
    private void regroupLater(Box box) {
        regroup.remove(box);
        regroup.add(box);
    }

    private void regroupChildren() {
        for (Box box : regroup) setTaffyChildren(box);
        regroup.clear();
    }

    // ── Read + compose ───────────────────────────────────────────────────────

    /**
     * Re-clamps every box's scroll against the content it has just laid out.
     *
     * <p>Runs after the read and before composition, which is the only order that works: the clamp
     * needs the settled content size, and composition bakes the offset into the world matrices. A
     * folder collapsing, a list filtering, a panel narrowing all shrink content under an offset that
     * was legal a frame ago — without this the view sits past its own end, showing a strip of the
     * last rows against a screenful of nothing, with the scrollbar gone.</p>
     *
     * <p>Free when nothing is out of range: {@link Box#clampScroll} compares before it writes.</p>
     */
    /** Boxes the last read copied a layout into. A trace count. */
    private int readBoxes;

    /**
     * Copies what the compute wrote into {@code box} and what it hosts, and clamps their scroll to it. Only where the
     * layout engine wrote something: it writes a node's layout only from a parent that laid itself out again, so a
     * subtree with no new layout anywhere (Yoga's {@code hasNewLayout}, carried up as a dirty descendant) is unchanged
     * and is not visited. A box's scroll range is its own layout's, so the same boxes are the only ones to clamp.
     */
    /** The fixed boxes first: they are laid out where the walk down what hosts them may find nothing changed. */
    private void readAll() {
        for (int i = 0; i < fixed.size(); i++) read(fixed.get(i));
        read(root);
        readStands();
    }

    private void read(Box box) {
        NodeId id = box.taffyId;
        boolean fresh = !box.read;
        if (!fresh && !taffy.needsVisit(id)) return;
        if (fresh || taffy.hasNewLayout(id)) {
            readOwn(box);
            box.clampScroll();
            box.read = true;
            readBoxes++;
        }
        AnonymousTables.moved(taffy, box);
        for (int ci = 0; ci < box.hosted.size(); ci++) read(box.hosted.get(ci));
        taffy.acknowledgeSubtree(id);
    }

    private void readOwn(Box box) {
        Layout layout = taffy.getLayout(box.taffyId);
        float x = layout.location().x, y = layout.location().y;
        Box ruby = box.naturalHost;
        // Under a ruby's column node: a line places these itself, and otherwise the column's place is theirs too
        if (ruby != null && ruby.rubyColumns != null && ruby.inlineRun == null) {
            NodeId column = taffy.getParent(box.taffyId);
            if (column != null && column != ruby.taffyId) {
                x += taffy.getLayout(column).location().x;
                y += taffy.getLayout(column).location().y;
            }
        }
        NodeId table = AnonymousTables.around(box);
        if (table != null) {
            x += taffy.getLayout(table).location().x;
            y += taffy.getLayout(table).location().y;
        }
        if (box.naturalHost != null) y += box.naturalHost.cellShift;
        float width = layout.size().width, height = layout.size().height;
        float contentWidth = layout.contentSize().width, contentHeight = layout.contentSize().height;
        FloatRect border = layout.border(), padding = layout.padding(), margin = layout.margin();
        Box host = box == root ? null : TurnedLayout.holder(box);
        if (box.writing != null || host != null && host.writing != null) {
            if (box.writing != null) {
                float swapped = width;
                width = height;
                height = swapped;
                swapped = contentWidth;
                contentWidth = contentHeight;
                contentHeight = swapped;
                border = TurnedLayout.physical(border, box.writing);
                padding = TurnedLayout.physical(padding, box.writing);
            }
            if (box.proxy != null) {
                Layout outer = taffy.getLayout(box.proxy);
                FloatPoint at = host.writing == null ? outer.location()
                        : TurnedLayout.place(host, outer.location(), outer.size());
                x = at.x;
                y = at.y;
                margin = TurnedLayout.physical(outer.margin(), host.writing);
            } else if (host != null && host.writing != null) {
                FloatPoint at = TurnedLayout.place(host, layout.location(), layout.size());
                x = at.x;
                y = at.y;
                margin = TurnedLayout.physical(margin, host.writing);
            }
            // A right-to-left stack is measured from the far edge, so what is in it moves as it widens
            if (width != box.width || height != box.height) {
                for (int i = 0; i < box.hosted.size(); i++) box.hosted.get(i).read = false;
            }
        }
        if (x != box.x || y != box.y || width != box.width || height != box.height) {
            box.x = x;
            box.y = y;
            box.width = width;
            box.height = height;
            transformsChanged(box);
        }
        box.contentWidth = contentWidth;
        box.contentHeight = contentHeight;
        box.border = border;
        box.padding = padding;
        box.margin = margin;
        box.cutByCollapse = taffy.cutByCollapse(box.taffyId);
        float shift = taffy.cellShift(box.taffyId);
        // What is in it moves though its own layout does not
        if (shift != box.cellShift) {
            box.cellShift = shift;
            for (int i = 0; i < box.hosted.size(); i++) box.hosted.get(i).read = false;
        }
    }

    /**
     * Composes {@code box} and what it hosts. {@code force} when the host's matrix moved, so this one must too;
     * a subtree with neither mark under an unmoved host keeps every answer it had and is not visited.
     */
    private void compose(Box box, Matrix4f hostWorld, float hostScrollLeft, float hostScrollTop, boolean force, boolean flat) {
        // Its host moved and it did not: a scroll, or a window being dragged
        boolean carried = force && !box.composeDirty;
        force |= box.composeDirty;
        if (!force && !box.descendantComposeDirty) {
            // Its host's composeInk reads this per pass; a skipped subtree changed nothing.
            box.subtreeChanged = false;
            return;
        }
        boolean inside = !box.descendantComposeDirty;
        box.composeDirty = false;
        box.descendantComposeDirty = false;
        composedBoxes++;
        if (force) {
            Matrix4f was = composeWas.set(box.localToWorld);
            boolean moved = carried && flat && carry(box, hostWorld, hostScrollLeft, hostScrollTop);
            if (!moved) composeMatrix(box, hostWorld, hostScrollLeft, hostScrollTop);
            // All of it goes where it goes: only those something looks at are moved. A page's scroll moves thousands
            else if (lazy && inside && box.carriesAll && !box.repaintRequested && onlyMoved(was, box.localToWorld)) {
                float x = was.m30(), y = was.m31();
                damageCheck(box);
                shiftInk(box, box.localToWorld.m30() - x, box.localToWorld.m31() - y);
                box.owes = !box.hosted.isEmpty();
                box.subtreeChanged = true;
                return;
            }
        }
        // Forced, each is composed again below, whatever it was owed
        if (force) box.owes = false;
        else push(box);
        int hosted = box.hosted.size();
        if (hosted > 0) {
            float left = box.deviceScrollLeft(), top = box.deviceScrollTop();
            boolean flatInside = !box.spatial && box.node.computedStyle().get(StylePropertyRegistry.PERSPECTIVE) <= 0f
                    && !box.preserves3d();
            for (int ci = 0; ci < hosted; ci++) compose(box.hosted.get(ci), box.localToWorld, left, top, force, flatInside);
        }
        composeInk(box);
    }

    /** {@link #compose}'s scratch, read before it goes down. */
    private final Matrix4f composeWas = new Matrix4f();

    /** Whether {@code now} is {@code was} moved in the plane, so that all placed through it moved as far. */
    private static boolean onlyMoved(Matrix4f was, Matrix4f now) {
        return now.m03() == 0f && now.m13() == 0f && now.m33() == 1f && was.m03() == 0f && was.m13() == 0f && was.m33() == 1f
                && was.m00() == now.m00() && was.m01() == now.m01() && was.m10() == now.m10() && was.m11() == now.m11()
                && was.m02() == now.m02() && was.m12() == now.m12() && was.m20() == now.m20() && was.m21() == now.m21()
                && was.m22() == now.m22() && was.m32() == now.m32();
    }

    /** One for each walk that may have left some boxes owed a move. */
    private long settling;

    /** Whether a subtree that only follows its host is moved when it is looked at. Off for a test to compare with. */
    boolean lazy = true;

    /**
     * Brings {@code box} to where it is, from the hosts above it that were moved and not what is in them. Everything that
     * reads a box's world or its ink does it first; after a pass it costs one comparison.
     */
    void settle(Box box) {
        if (box.settledIn == settling) return;
        Box host = box.host();
        if (host != null) {
            settle(host);
            push(host);
        }
        box.settledIn = settling;
    }

    /** Moves what {@code box} hosts, which it was owed, and leaves the same owed to each of them. */
    private void push(Box box) {
        if (!box.owes) return;
        box.owes = false;
        float left = box.deviceScrollLeft(), top = box.deviceScrollTop();
        for (int ci = 0; ci < box.hosted.size(); ci++) {
            Box child = box.hosted.get(ci);
            float x = child.localToWorld.m30(), y = child.localToWorld.m31();
            place(child, box.localToWorld, box.zoom, child.node.isScrollExempt() ? 0f : left, child.node.isScrollExempt() ? 0f : top);
            child.wasM30 = child.localToWorld.m30();
            child.wasM31 = child.localToWorld.m31();
            shiftInk(child, child.wasM30 - x, child.wasM31 - y);
            child.owes = !child.hosted.isEmpty();
        }
    }

    private static void shiftInk(Box box, float dx, float dy) {
        box.inkX0 += dx;
        box.inkX1 += dx;
        box.inkY0 += dy;
        box.inkY1 += dy;
        box.sourceX0 += dx;
        box.sourceX1 += dx;
        box.sourceY0 += dy;
        box.sourceY1 += dy;
    }

    /**
     * {@link #composeMatrix} for a box in its host's plane with no transform of its own, none of which is asked of its
     * style again. False, having done nothing, for any other.
     */
    private static boolean carry(Box box, Matrix4f hostWorld, float hostScrollLeft, float hostScrollTop) {
        // What it says of itself is from its last compose: not known before one, or of another style
        if (box.wasStyle != box.node.computedStyle() || box.transformed || box.spatial || box.sticky || box.mirrorRoot || box.fixedIn != null) {
            return false;
        }
        if (box.node.isScrollExempt()) hostScrollLeft = hostScrollTop = 0f;
        Box host = box.host();
        place(box, hostWorld, host == null ? 1f : host.zoom, hostScrollLeft, hostScrollTop);
        return true;
    }

    private static void place(Box box, Matrix4f hostWorld, float hostZoom, float hostScrollLeft, float hostScrollTop) {
        box.composedLocalX = (box.x + box.stickyX - hostScrollLeft) / hostZoom;
        box.composedLocalY = (box.y + box.stickyY - hostScrollTop) / hostZoom;
        box.localToWorld.set(hostWorld).translate(box.composedLocalX, box.composedLocalY, 0f);
        if (box.zoom != hostZoom) box.localToWorld.scale(box.zoom / hostZoom, box.zoom / hostZoom, 1f);
        box.localToWorld.invert(box.worldToLocal);
    }

    /** {@code box}'s world matrix and its inverse, from its host's and its own position, scroll and transform. */
    private void composeMatrix(Box box, Matrix4f hostWorld, float hostScrollLeft, float hostScrollTop) {
        // SCROLL-EXEMPT: this box does not move with what hosts it. A scroller's own bars, an
        // editor's gutter and its find bar are all children of the thing that scrolls, and without
        // this they scroll away with the content they are for. It is applied HERE because this is
        // the only place a host's offset is ever applied -- an element that wanted to opt out any
        // further down would be undoing an offset already baked into its parent's matrix.
        if (box.node.isScrollExempt()) {
            hostScrollLeft = 0f;
            hostScrollTop = 0f;
        }
        // A box held elsewhere is placed in its holder, which no scroll between them moves. A fixed one's holder's own
        // scroll doesn't either
        if (box.fixedIn != null) {
            hostWorld = box.fixedIn.localToWorld;
            hostScrollLeft = box.screenFixed ? 0f : box.fixedIn.deviceScrollLeft();
            hostScrollTop = box.screenFixed ? 0f : box.fixedIn.deviceScrollTop();
            if (box.stand != null) placeStaticAxes(box);
        }
        // Layout and scroll are device pixels; a box's local space is its own CSS pixels. Its place is written in its
        // host's local units, then scaled by its zoom over its host's: world space stays device pixels
        Box host = box.placedIn();
        float hostZoom = host == null ? 1f : host.zoom;
        if (box.sticky) Sticky.place(box);
        box.composedLocalX = (box.x + box.stickyX - hostScrollLeft) / hostZoom;
        box.composedLocalY = (box.y + box.stickyY - hostScrollTop) / hostZoom;
        box.localToWorld.set(hostWorld);
        if (host != null) seenThrough(box.localToWorld, host);
        box.localToWorld.translate(box.composedLocalX, box.composedLocalY, 0f);
        if (box.zoom != hostZoom) box.localToWorld.scale(box.zoom / hostZoom, box.zoom / hostZoom, 1f);
        Transform transform = box.transform();
        // A path places a box even where it has no transform of its own
        boolean pathed = !box.mirrorRoot && !box.node.computedStyle().get(StylePropertyRegistry.OFFSET_PATH).isNone();
        box.transformed = pathed || !transform.isIdentity();
        if (box.transformed) {
            if (box.restToWorld == null) box.restToWorld = new Matrix4f();
            box.restToWorld.set(box.localToWorld);
            if (box.mirrorRoot) {
                // A MIRROR ROOT SCALES ABOUT ITS OWN CORNER, never about its source's
                // `transform-origin`. The transform on a mirror is a PLACEMENT written by whoever owns
                // the copy -- fit it, then centre it in my box -- and it is expressed in the host's
                // space from the corner out. Applied about the source's origin instead, the picture
                // pivots about wherever that node happens to put it: a window's origin is written by
                // the window animations (pinned for an animation's whole life, because it is not
                // interpolable), so a taskbar preview scaled correctly and then hung outside its own
                // panel, over the taskbar.
                //
                // The old engine had no way to get this wrong and that is the tell: it composed the
                // pose by hand -- `translate(left, top); scale(s, s); translate(-src.getX(), -src.getY())`
                // -- and a pose scales about ITS origin, with `transform-origin` nowhere in it.
                transform.applyTo(box.localToWorld, 0f, 0f, box.width(), box.height(), 0f, 0f);
                composed(box);
                return;
            }
            ComputedStyle style = box.node.computedStyle();
            // THE COMPOSITOR'S ORIGIN OUTRANKS THE CASCADE'S, and is pinned for its animation's whole
            // life -- @see Box#setTransformOrigin, which records what a re-resolved one cost.
            Float pinnedX = box.transformOriginX();
            Float pinnedY = box.transformOriginY();
            LengthPercent originX = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_X);
            LengthPercent originY = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_Y);
            float left = 0f, top = 0f, width = box.width(), height = box.height();
            if (style.get(StylePropertyRegistry.TRANSFORM_BOX).isContent()) {
                FloatRect border = box.border(), padding = box.padding();
                left = border.left + padding.left;
                top = border.top + padding.top;
                width -= left + border.right + padding.right;
                height -= top + border.bottom + padding.bottom;
            }
            float aboutX = pinnedX != null ? pinnedX : originX == null ? 0f : originX.resolve(width);
            float aboutY = pinnedY != null ? pinnedY : originY == null ? 0f : originY.resolve(height);
            if (pathed) transform = MotionPath.apply(box, style, transform, left + aboutX, top + aboutY);
            float aboutZ = style.get(StylePropertyRegistry.TRANSFORM_ORIGIN_Z);
            if (aboutZ != 0f) box.localToWorld.translate(0f, 0f, aboutZ);
            transform.applyTo(box.localToWorld, left, top, width, height, aboutX, aboutY);
            if (aboutZ != 0f) box.localToWorld.translate(0f, 0f, -aboutZ);
        }
        composed(box);
    }

    /** What {@code host} does to its children's space: flattens it onto itself, then views it in perspective. */
    private static void seenThrough(Matrix4f children, Box host) {
        ComputedStyle style = host.node.computedStyle();
        if (host.spatial && !host.preserves3d()) {
            // Onto the host's plane: depth no longer moves anything
            children.m02(0f).m12(0f).m32(0f).m20(0f).m21(0f).m23(0f).m22(1f);
        }
        float distance = style.get(StylePropertyRegistry.PERSPECTIVE);
        if (distance <= 0f) return;
        distance = Math.max(1f, distance);
        DrawableAlign origin = style.get(StylePropertyRegistry.PERSPECTIVE_ORIGIN);
        float x = origin.xFactor() * host.width() + origin.xOffset();
        float y = origin.yFactor() * host.height() + origin.yOffset();
        // the old one-axis names replace that axis of `perspective-origin`
        if (style.isSet(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_X)) {
            x = style.get(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_X).resolve(host.width());
        }
        if (style.isSet(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_Y)) {
            y = style.get(WebkitAxisProperties.WEBKIT_PERSPECTIVE_ORIGIN_Y).resolve(host.height());
        }
        children.translate(x, y, 0f);
        Transform.perspective(children, distance);
        children.translate(-x, -y, 0f);
    }

    /**
     * What follows a box's matrix: its inverse, and in 3D whether it faces away and how deep it lies. The inverse of a
     * box out of the screen's plane is its PLANE's, so a point on screen lands where the ray through it meets the box.
     */
    private void composed(Box box) {
        Matrix4f m = box.localToWorld;
        box.spatial = m.m02() != 0f || m.m12() != 0f || m.m20() != 0f || m.m21() != 0f || m.m22() != 1f
                || m.m32() != 0f || m.m03() != 0f || m.m13() != 0f || m.m23() != 0f;
        boolean faced = box.backFace;
        if (!box.spatial) {
            box.backFace = false;
            m.invert(box.worldToLocal);
        } else {
            box.backFace = new Matrix4f(m).invert().m22() < 0f;
            Matrix3f plane = new Matrix3f(m.m00(), m.m01(), m.m03(), m.m10(), m.m11(), m.m13(), m.m30(), m.m31(), m.m33())
                    .invert();
            box.worldToLocal.identity().m00(plane.m00()).m01(plane.m01()).m03(plane.m02()).m10(plane.m10())
                    .m11(plane.m11()).m13(plane.m12()).m30(plane.m20()).m31(plane.m21()).m33(plane.m22());
        }
        Box host = box.host();
        if (host != null && host.preserves3d()) {
            Vector4f middle = m.transform(new Vector4f(box.width() / 2f, box.height() / 2f, 0f, 1f));
            float depth = middle.w > 0f ? middle.z / middle.w : 0f;
            if (depth != box.depth || faced != box.backFace) {
                box.depth = depth;
                stackingChanged();
            }
        }
    }

    private final float[] inkLocal = new float[4];
    private final float[] inkClip = new float[4];

    /**
     * Composes {@link Box#inkX0 ink bounds} for one box, bottom-up â€” what it paints itself, plus what
     * its subtree paints, clipped to the padding box wherever {@code overflow} says so.
     *
     * <p>Runs from {@link #compose} after the children, because a parent's ink is a function of theirs.
     * The union is done in WORLD space rather than in each box's own: a child's ink is already an
     * axis-aligned bound, and re-bounding it through the parent's inverse and back would grow it at
     * every level of a rotated tree.</p>
     */
    /**
     * Ink bounds, damage and retainability for one box — everything the painter needs to know that the
     * box itself cannot say.
     *
     * <p>Runs from {@link #compose} after the children, because all three are functions of theirs.
     * <b>And returns immediately when nothing under this box moved</b>, which is most boxes on most
     * passes: a compose is triggered by one restyle somewhere and the rest of the tree still holds
     * every answer it held before. That early return is what keeps this walk from costing four style
     * lookups per box per frame.</p>
     */
    private void composeInk(Box box) {
        boolean changed = damageCheck(box);
        for (int ci = 0; ci < box.hosted.size(); ci++) {
            Box child = box.hosted.get(ci);
            if (child.subtreeChanged) {
                changed = true;
                break;
            }
        }
        box.subtreeChanged = changed;
        if (changed) foldSubtree(box);
    }

    private static boolean backdrop(Box box) {
        for (int i = 0; i < box.hosted.size(); i++) if (box.hosted.get(i).hasBackdrop) return true;
        return false;
    }

    /** Ink bounds, revision and retainability of {@code box} from its own and its children's. */
    private void foldSubtree(Box box) {
        push(box);
        composeInkBounds(box);

        long inner = Math.max(box.contentRevision, box.hostedRevision);
        boolean retainable = box.selfRetainable, carriesAll = true, dynamic = box.selfDynamic;
        boolean backdrop = box.selfBackdrop;
        boolean filtered = backdrop(box) && !box.node.computedStyle().get(StylePropertyRegistry.FILTER).isNone();
        boolean blends = false;
        for (int ci = 0; ci < box.hosted.size(); ci++) {
            Box child = box.hosted.get(ci);
            blends |= child.blends || child.blendsWithin && !child.isolates;
            inner = Math.max(inner, Math.max(child.placeRevision, child.innerRevision));
            retainable &= child.retainable;
            dynamic |= child.dynamic;
            carriesAll &= child.plain && child.carriesAll;
            // Glass inside a filter sees nothing behind this box
            backdrop |= child.hasBackdrop && !filtered;
        }
        box.innerRevision = inner;
        box.retainable = retainable;
        box.dynamic = dynamic;
        box.carriesAll = carriesAll && !box.spatial && !box.preserves3d()
                && box.node.computedStyle().get(StylePropertyRegistry.PERSPECTIVE) <= 0f;
        box.hasBackdrop = backdrop;
        box.blendsWithin = blends;
    }

    /**
     * The tick a damage belongs to: one per COMPOSE PASS, not one per damage.
     *
     * <p>Everything dirtied together shares a number, so "is this still the picture I drew" is one
     * comparison however many things moved. And a pass is the right unit rather than a frame, because a
     * pass is exactly when a change can be noticed — nothing recomposes unless something dirtied it, and
     * a pass that finds nothing changed hands its tick to no box at all.</p>
     */
    private long paintEpoch;
    /** The epoch {@link #showNearby} last found nothing to do in. */
    private long nearbyAsked = -1;

    /**
     * Whether this box paints differently than it did, refreshing what depends on the answer.
     *
     * <p>The signature is the box's size, its world matrix, its computed style and how many boxes it
     * hosts. Position is in the matrix; a child added or removed moves the count; a child REPLACED
     * leaves the count alone and damages itself, because a fresh box starts at {@code NaN}.</p>
     *
     * <p>The style-derived answers — what this box paints beyond its border box, and whether it may be
     * kept at all — are recomputed here and only here, since {@code ComputedStyle} is immutable and is
     * compared by identity.</p>
     */
    /**
     * Whether its style changed what it paints. A box the compositor animates, or one that keeps its picture, is
     * restyled as it moves in its transform and opacity alone, and those only move its composite: Blink's
     * compositing-only difference, so its kept picture holds. Drawn in place, each segment's key has both.
     */
    private static boolean restyled(Box box, ComputedStyle style) {
        if (box.wasStyle == style) return false;
        return box.wasStyle == null || !(box.keepsPicture() || box.animatesOnCompositor())
                || !ComputedStyle.sameExcept(box.wasStyle, style, CompositorAnimation.COMPOSITABLE);
    }

    private boolean damageCheck(Box box) {
        // Any difference at all, a compositor-only one too: what a recorded frame has in it is then out of date
        boolean differs = differs(box);
        if (differs) pictureChanges++;
        return differs;
    }

    private long pictureChanges;

    /**
     * A number that rises whenever some box paints differently than it did: size, place, matrix, style, a repaint
     * asked for, a box added, removed or moved in paint order. Read after {@link #composeIfDirty}.
     */
    public long pictureVersion() {
        return pictureChanges + stackingEpoch;
    }

    /** Whether some box draws what it cannot say has changed. @see UIElement#paintsDynamically */
    public boolean paintsDynamically() {
        return root != null && root.dynamic;
    }

    private boolean differs(Box box) {
        Matrix4f m = box.localToWorld;
        ComputedStyle style = box.node.computedStyle();
        // WHERE IT SITS IN ITS HOST, apart from where the host is -- a box that stays put on screen while its window
        // moves under it has moved within the window. @see Box#innerRevision
        boolean placed = box.composedLocalX != box.wasLocalX || box.composedLocalY != box.wasLocalY
                || box.transform() != box.wasTransform;
        if (placed) {
            box.placeRevision = paintEpoch;
            box.wasLocalX = box.composedLocalX;
            box.wasLocalY = box.composedLocalY;
            box.wasTransform = box.transform();
        }
        if (box.wasChildCount != box.hosted.size()) box.hostedRevision = paintEpoch;
        if (!placed && !box.repaintRequested
                && box.wasStyle == style
                && box.wasWidth == box.width && box.wasHeight == box.height
                && box.wasChildCount == box.hosted.size()
                && box.wasM00 == m.m00() && box.wasM01 == m.m01()
                && box.wasM10 == m.m10() && box.wasM11 == m.m11()
                && box.wasM30 == m.m30() && box.wasM31 == m.m31()) {
            return false;
        }
        if (box.repaintRequested || restyled(box, style) || box.wasWidth != box.width || box.wasHeight != box.height) {
            box.contentRevision = paintEpoch;
        }
        // What it paints past its edges is in its own space, which being carried along doesn't change
        boolean same = box.wasStyle == style && !box.repaintRequested && box.wasWidth == box.width && box.wasHeight == box.height;
        box.repaintRequested = false;
        box.wasStyle = style;
        box.wasWidth = box.width;
        box.wasHeight = box.height;
        box.wasChildCount = box.hosted.size();
        box.wasM00 = m.m00();
        box.wasM01 = m.m01();
        box.wasM10 = m.m10();
        box.wasM11 = m.m11();
        box.wasM30 = m.m30();
        box.wasM31 = m.m31();

        box.plain = !box.transformed && !box.spatial && !box.sticky && !box.mirrorRoot && box.fixedIn == null;
        // A fixed box is not part of what a scroll above it moves, so nothing replays it as though it were
        box.selfDynamic = box.node.paintsDynamically();
        box.selfRetainable = !box.selfDynamic && box.fixedIn == null;
        if (same) return true;
        BoxPainter.localInk(box, inkLocal);
        box.localInkL = inkLocal[0];
        box.localInkT = inkLocal[1];
        box.localInkR = inkLocal[2];
        box.localInkB = inkLocal[3];
        box.blends = style.get(StylePropertyRegistry.MIX_BLEND_MODE) != PaintBlend.NORMAL;
        box.isolates = style.get(StylePropertyRegistry.ISOLATION) == Isolation.ISOLATE;
        // A subtree is keepable only while nothing in it paints out of state the tree cannot see. Glass kept in a
        // picture filters that picture alone, which is redrawn with what changed. @see UIElement#paintsDynamically
        box.selfBackdrop = BoxPainter.backdrop(box.node, style) != CgBackdropFilter.NONE;
        return true;
    }

    private void composeInkBounds(Box box) {
        composeSourceBounds(box);
        box.sourceX0 = box.inkX0;
        box.sourceY0 = box.inkY0;
        box.sourceX1 = box.inkX1;
        box.sourceY1 = box.inkY1;
        CgFilter filter = box.filter(box.node.computedStyle());
        if (filter.isNone() || !box.hasInk()) return;
        Matrix4f m = box.localToWorld;
        filter.reach(m.m00(), m.m01(), m.m10(), m.m11(), inkLocal);
        box.inkX0 -= inkLocal[0];
        box.inkY0 -= inkLocal[1];
        box.inkX1 += inkLocal[2];
        box.inkY1 += inkLocal[3];
    }

    /** {@link #composeInkBounds} before the box's own {@code filter}, which takes in its {@code overflow} clip. */
    private void composeSourceBounds(Box box) {
        aabb(box.localToWorld, box.localInkL, box.localInkT, box.localInkR, box.localInkB, inkLocal);
        box.inkX0 = inkLocal[0];
        box.inkY0 = inkLocal[1];
        box.inkX1 = inkLocal[2];
        box.inkY1 = inkLocal[3];
        if (box.hosted.isEmpty()) return;

        float x0 = Float.MAX_VALUE, y0 = Float.MAX_VALUE, x1 = -Float.MAX_VALUE, y1 = -Float.MAX_VALUE;
        for (int ci = 0; ci < box.hosted.size(); ci++) {
            Box child = box.hosted.get(ci);
            if (!child.hasInk()) continue;
            x0 = Math.min(x0, child.inkX0);
            y0 = Math.min(y0, child.inkY0);
            x1 = Math.max(x1, child.inkX1);
            y1 = Math.max(y1, child.inkY1);
        }
        if (x1 <= x0 || y1 <= y0) return;

        if (box.clips() && !box.letsFixedOut) {
            // The PADDING box, which is what both clip paths use -- BoxPainter's scissor and the
            // default `overflow: hidden` mask alike -- or further under `overflow-clip-margin`.
            FloatRect b = box.overflowEdges();
            aabb(box.localToWorld, b.left, b.top,
                    Math.max(b.left, box.width() - b.right), Math.max(b.top, box.height() - b.bottom), inkClip);
            x0 = Math.max(x0, inkClip[0]);
            y0 = Math.max(y0, inkClip[1]);
            x1 = Math.min(x1, inkClip[2]);
            y1 = Math.min(y1, inkClip[3]);
            if (x1 <= x0 || y1 <= y0) return;
        }
        box.inkX0 = Math.min(box.inkX0, x0);
        box.inkY0 = Math.min(box.inkY0, y0);
        box.inkX1 = Math.max(box.inkX1, x1);
        box.inkY1 = Math.max(box.inkY1, y1);
    }

    /**
     * What {@code box} and its subtree paint, as {@code left, top, right, bottom} in the box's own space: the same however
     * it is turned, where {@link Box#inkX0() its ink} bounds it as it stands. Found again only once something in it changed.
     */
    void restInk(Box box, float[] out) {
        settle(box);
        if (box.restInkRevision != box.innerRevision) {
            inkIn(box, new Matrix4f(box.localToWorld).invert(), out);
            box.restInkX0 = out[0];
            box.restInkY0 = out[1];
            box.restInkX1 = out[2];
            box.restInkY1 = out[3];
            box.restInkRevision = box.innerRevision;
        }
        out[0] = box.restInkX0;
        out[1] = box.restInkY0;
        out[2] = box.restInkX1;
        out[3] = box.restInkY1;
    }

    private final Matrix4f inkPose = new Matrix4f();

    /** {@link #composeInkBounds}'s answer in the space {@code toSpace} takes the world to, for a whole subtree. */
    private void inkIn(Box box, Matrix4f toSpace, float[] out) {
        push(box);
        Matrix4f m = inkPose.set(toSpace).mul(box.localToWorld);
        aabb(m, box.localInkL, box.localInkT, box.localInkR, box.localInkB, out);
        float x0 = out[0], y0 = out[1], x1 = out[2], y1 = out[3];
        if (!box.hosted.isEmpty()) {
            float clipX0 = -Float.MAX_VALUE, clipY0 = -Float.MAX_VALUE, clipX1 = Float.MAX_VALUE, clipY1 = Float.MAX_VALUE;
            if (box.clips() && !box.letsFixedOut) {
                FloatRect b = box.overflowEdges();
                aabb(m, b.left, b.top, Math.max(b.left, box.width() - b.right), Math.max(b.top, box.height() - b.bottom), out);
                clipX0 = out[0];
                clipY0 = out[1];
                clipX1 = out[2];
                clipY1 = out[3];
            }
            for (int ci = 0; ci < box.hosted.size(); ci++) {
                Box child = box.hosted.get(ci);
                if (!child.hasInk()) continue;
                inkIn(child, toSpace, out);
                float cx0 = Math.max(out[0], clipX0), cy0 = Math.max(out[1], clipY0);
                float cx1 = Math.min(out[2], clipX1), cy1 = Math.min(out[3], clipY1);
                if (cx1 <= cx0 || cy1 <= cy0) continue;
                x0 = Math.min(x0, cx0);
                y0 = Math.min(y0, cy0);
                x1 = Math.max(x1, cx1);
                y1 = Math.max(y1, cy1);
            }
        }
        CgFilter filter = box.filter(box.node.computedStyle());
        if (!filter.isNone() && x1 > x0 && y1 > y0) {
            inkPose.set(toSpace).mul(box.localToWorld);
            filter.reach(inkPose.m00(), inkPose.m01(), inkPose.m10(), inkPose.m11(), out);
            x0 -= out[0];
            y0 -= out[1];
            x1 += out[2];
            y1 += out[3];
        }
        out[0] = x0;
        out[1] = y0;
        out[2] = x1;
        out[3] = y1;
    }

    /** The axis-aligned bound of a rectangle seen through {@code m}. */
    private static void aabb(Matrix4f m, float left, float top, float right, float bottom, float[] out) {
        float m00 = m.m00(), m10 = m.m10(), m30 = m.m30();
        float m01 = m.m01(), m11 = m.m11(), m31 = m.m31();
        float ax = m00 * left + m10 * top + m30, ay = m01 * left + m11 * top + m31;
        float bx = m00 * right + m10 * top + m30, by = m01 * right + m11 * top + m31;
        float cx = m00 * right + m10 * bottom + m30, cy = m01 * right + m11 * bottom + m31;
        float dx = m00 * left + m10 * bottom + m30, dy = m01 * left + m11 * bottom + m31;
        float m03 = m.m03(), m13 = m.m13(), m33 = m.m33();
        if (m03 != 0f || m13 != 0f || m33 != 1f) {
            // In perspective each corner is divided by its distance; one behind the viewer bounds nothing
            float wa = m03 * left + m13 * top + m33, wb = m03 * right + m13 * top + m33;
            float wc = m03 * right + m13 * bottom + m33, wd = m03 * left + m13 * bottom + m33;
            if (wa <= 0f || wb <= 0f || wc <= 0f || wd <= 0f) {
                out[0] = out[1] = -1e6f;
                out[2] = out[3] = 1e6f;
                return;
            }
            ax /= wa;
            ay /= wa;
            bx /= wb;
            by /= wb;
            cx /= wc;
            cy /= wc;
            dx /= wd;
            dy /= wd;
        }
        out[0] = Math.min(Math.min(ax, bx), Math.min(cx, dx));
        out[1] = Math.min(Math.min(ay, by), Math.min(cy, dy));
        out[2] = Math.max(Math.max(ax, bx), Math.max(cx, dx));
        out[3] = Math.max(Math.max(ay, by), Math.max(cy, dy));
    }

    // ── Dirtying ─────────────────────────────────────────────────────────────

    void structureChanged() {
        structureChanged(null);
    }

    /** @see UIDocument.StructureListener */
    private void structureChanged(@Nullable UIElement where) {
        if (where != null && !structureDirty) {
            toggled.add(where);
            return;
        }
        structureDirty = true;
        // Who changed the tree, past the node and box bookkeeping: a whole rebuild follows on the next layout.
        // Guarded: the varargs array would be allocated on every call with the channel off.
        if (CgTrace.isEnabled(UiTrace.BLAME)) UiTrace.blame("structure", "com.crystalgui.ui.box", "com.crystalgui.ui.dom");
    }

    /**
     * Moves whenever anything that decides stacking does: a box becoming or ceasing to be a stacking context or
     * positioned, a {@code z-index}, the hosting. Each context's {@link StackingOrder} is rebuilt on first use after.
     */
    private int stackingEpoch;

    int stackingEpoch() {
        return stackingEpoch;
    }

    void stackingChanged() {
        stackingEpoch++;
    }

    /** Every matrix recomposes on the next pass: a sync, a new root transform. */
    void transformsChanged() {
        Box root = this.root;
        if (root != null) transformsChanged(root);
        else transformsDirty = true;
    }

    /**
     * {@code box} and what it hosts recompose on the next pass, and the walk comes down to it; nothing else
     * is visited. Public because a node's scroll offset and {@code scroll-exempt} change composition
     * without changing layout.
     */
    public void transformsChanged(Box box) {
        if (!transformsDirty && CgTrace.isEnabled(UiTrace.BLAME)) UiTrace.blame("recompose", "com.crystalgui.ui.box", "com.crystalgui.ui.dom.UIElement", "com.crystalgui.widget.text.UIText", "com.crystalgui.core.property", "com.crystalgui.core.signal", "com.crystalgui.ui.text");
        box.composeDirty = true;
        for (Box at = box.host(); at != null && !at.descendantComposeDirty; at = at.host()) {
            at.descendantComposeDirty = true;
        }
        transformsDirty = true;
    }

    void markDirty(Box box) {
        if (box.inlineRun != null) inline.changed(taffy, box.inlineRun);
        // BLAMED: a layout at rest computes only because something asked, and the count cannot say who.
        if (CgTrace.isEnabled(UiTrace.BLAME)) UiTrace.blame("relayout", "com.crystalgui.ui.box", "com.crystalgui.ui.dom.UIElement", "com.crystalgui.style");
        if (taffy.containsNode(box.taffyId)) taffy.markDirty(box.taffyId);
    }

    int nextHostedSequence() {
        return ++hostedSequence;
    }
    /** Whether {@code box} already hosts {@code host}, at any depth — the cycle a promotion must refuse. */
    private static boolean hosts(Box box, Box host) {
        for (Box walk = host; walk != null; walk = walk.hostOverride != null ? walk.hostOverride : walk.naturalHost) {
            if (walk == box) return true;
        }
        return false;
    }

}
