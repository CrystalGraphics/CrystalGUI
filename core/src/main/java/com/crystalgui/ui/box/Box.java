package com.crystalgui.ui.box;

import com.crystalgraphics.render.CgFrameClock;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import dev.vfyjxf.taffy.style.TaffyFloat;
import dev.vfyjxf.taffy.style.TaffyDirection;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.WritingMode;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import com.crystalgraphics.svg.render.SvgPaths;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.property.visual.AcceptedProperties;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.transform.TransformStyle;
import com.crystalgui.style.property.visual.transform.BackfaceVisibility;
import com.crystalgui.style.property.visual.scroll.PositionScheme;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import com.crystalgui.style.property.visual.border.CornerShape;
import com.crystalgui.style.property.visual.BorderShape;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.OverflowClipMargin;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.PointerEvents;
import com.crystalgui.style.property.visual.Visibility;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgui.render.Surface;
import com.crystalgui.render.image.MaterialArguments;
import com.crystalgraphics.api.material.CgMaterialInstance;
import java.util.Arrays;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgraphics.api.material.CgMaterialInterface;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.paint.effect.CgShadow;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.TaffyBridge;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.shadow.Shadow;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgui.style.property.visual.stacking.WillChange;
import com.crystalgui.style.property.visual.stacking.ZIndex;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.geometry.FloatRect;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.NodeId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import java.util.Objects;
import org.joml.Vector3f;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector4f;

/**
 * One node's place in the layout: its geometry, its world transform, its scroll offset, and the
 * box it is HOSTED under — which is its composed parent's box unless something said otherwise.
 *
 * <p>Everything that made the old engine's "promoted element diverges from its DOM parent in FOUR
 * places" row true is one field here: {@link #setHost}. A popup, a window's owned dialog and a
 * torn-out thumbnail all say where they are laid out, painted and hit-tested by naming a host, and
 * the containing block, the paint order and the hit-test entry follow from that one fact because
 * they are all read off the hosting tree. The node tree is not told; a host is not a parent.</p>
 *
 * <p>Geometry is relative to the host's border-box origin, before the host's scroll offset is
 * applied — what the layout engine reports. {@link #localToWorld()} is the composed answer: the
 * host's world matrix, this box's offset, the host's scroll, and this box's {@code transform}
 * about its {@code transform-origin}. Hit-testing inverts exactly that matrix, so a click lands on
 * what was drawn: there is one definition of where a box is.</p>
 *
 * <p>A box is created and destroyed by its {@link BoxTree}; nothing else constructs one.</p>
 */
public final class Box {

    final BoxTree tree;
    final UIElement node;
    final boolean mirror;
    final TaffyBridge bridge;
    NodeId taffyId;
    /** Whether a layout has been read into this box; until then it is read whatever the engine reports. */
    boolean read;

    /** The composed parent's box, as of the last sync. Null for the root. */
    @Nullable Box naturalHost;
    /** A host something chose instead of the natural one. */
    @Nullable Box hostOverride;
    /** What {@link BoxStyle} was last told about this box's hosting. @see BoxTree#refreshStyles */
    boolean appliedHosted;
    /** Order in which overrides were declared, so two popups hosted on the root stack in the order they opened. */
    int hostedSequence;
    /**
     * Whether {@link BoxTree}'s promotion pass is what set {@link #hostOverride}.
     *
     * <p>That pass is the only writer of a promotion host and so must be the only eraser, and it cannot
     * recognise its own work by comparing against one layer any more — a promotion may name the
     * compositor's work area as readily as the top layer. Asking whether it was promoted is the question
     * it actually needs, so it is the one recorded.</p>
     */
    boolean hostedByPromotion;
    /** The boxes hosted here, in insertion order: natural children first, then overrides by sequence. */
    final List<Box> hosted = new ArrayList<>();

    @Nullable ComputedStyle appliedStyle;

    /** The inline run this box flows in, laid out and placed by it and not by the layout engine; null for any other. */
    @Nullable InlineLayout.Run inlineRun;
    /** A {@code display: ruby} element's columns, each a node of the layout engine's between it and what it holds. */
    @Nullable List<RubyLayout.Column> rubyColumns;
    /** The tables round what it has of a table with none, on the web's layout; null for no such. */
    @Nullable List<AnonymousTables.Held> anonymousTables;
    /**
     * Where an inline element lies on each line, when on more than one: x, y, width, height for each, in device pixels
     * from this box's origin. Its rectangle is their union, and only these are painted and hit.
     */
    @Nullable float[] fragments;
    /** The pass that owns {@link #inlineRuns}. */
    @Nullable InlineLayout inline;
    /** The inline runs among this box's children, or null. */
    @Nullable List<InlineLayout.Run> inlineRuns;

    /**
     * Whether {@code text-box-trim} cuts above this box's first line ({@code start}) or below its last: its own, or
     * that of a {@code display: block} container it is the first or last child in the flow of.
     */
    public boolean trimsText(boolean start) {
        return InlineLayout.trimmed(this, start);
    }

    /** Whether this box is part of a line among its siblings: its text is drawn by their paragraph, not by itself. */
    public boolean isInline() {
        return inlineRun != null;
    }

    /** Whether this box is on a line as one piece, as a button or a picture in a sentence is. */
    public boolean isAtomicInLine() {
        return inlineRun != null && InlineLayout.atomicInLine(this);
    }

    // Geometry, as the layout engine reported it.
    /** Device pixels, as Taffy laid them out; the public accessors answer CSS pixels, divided by {@link #zoom}. */
    float x, y, width, height, contentWidth, contentHeight;
    /** Its style's effective zoom: device pixels per CSS pixel of this box. Set with its layout style. */
    float zoom = 1f;
    /** The floors its layout was given. @see UIElement#layoutFloor */
    float floorWidth, floorHeight;
    /** {@code position: sticky}, and how far it has moved this box, in device pixels. @see Sticky */
    boolean sticky;
    float stickyX, stickyY;
    /**
     * The box this one is laid out and placed against where that isn't its host: a {@code position: fixed} box's, or an
     * absolute box's whose host is {@code static}. An ancestor of its host. It is hosted, painted and stacked where it
     * sits all the same. Null for every other box.
     */
    @Nullable
    Box fixedIn;
    /** It is held as {@code position: fixed}, so its holder's own scroll doesn't move it either. */
    boolean screenFixed;
    /** {@code position-area} has put it on its anchor. */
    boolean onAnchor;
    /** A held box's stand-in in its own parent's layout, what it was last sized from, and where the layout put it. */
    @Nullable
    NodeId stand;
    /** Its writing mode where that is vertical; null is horizontal. */
    @Nullable WritingMode writing;
    /** Its stand-in in its host's Taffy tree, where its lines run the other way: see {@link TurnedLayout}. */
    @Nullable NodeId proxy;
    /** As a root of its own: the content size it measured, and the size it was last given. */
    float turnedWidth, turnedHeight, givenWidth, givenHeight, givenX, givenY;
    /** A table cell that a collapsed row or column takes part of. */
    boolean cutByCollapse;
    /** How far down a table cell's content goes to share its row's baseline, in device pixels. */
    float cellShift;
    /**
     * As a root of its own in a grid: its length on screen at its narrowest and as it was measured, and the length of
     * the row or column it was fitted to, or 0.
     */
    float turnedLeast, turnedAlong, turnRoom;
    boolean pinnedTurn;
    @Nullable
    ComputedStyle standFor;
    /** The style of the stand-in's parent when it was last fitted, whose padding places it in a grid. */
    @Nullable
    ComputedStyle standHostFor;
    float standWidth, standHeight, standX, standY;
    /** How each axis of the static position is aligned where it is {@code safe}: see BoxTree.safely. */
    byte standSafeX, standSafeY;
    /** The fixed boxes laid out against this one, or null. */
    @Nullable
    List<Box> holdsFixed;
    /** A fixed box inside is not cut by this one, so its ink is not either. */
    boolean letsFixedOut;
    /** What {@link #containsFixed} said at the last sync, to notice a change of style. */
    boolean containedFixed;
    /** Whether its node measures as the contents {@code content-visibility} skips. */
    boolean standsForContents;

    /** {@link #isStatic()} as the last sync saw it: a box that stops or starts being static moves what it holds. */
    boolean wasStatic;

    /** Whether a {@code position: fixed} box inside is placed against this one rather than the screen. */
    boolean containsFixed() {
        ComputedStyle style = node.computedStyle();
        return !transform().isIdentity() || style.get(StylePropertyRegistry.PERSPECTIVE) > 0f
                || !style.get(StylePropertyRegistry.FILTER).isNone()
                || style.get(StylePropertyRegistry.BACKDROP_FILTER) != CgBackdropFilter.NONE
                || preserves3d() || willChange(style, WillChange.TRANSFORM) || willChange(style, WillChange.FILTER)
                || WebCompat.containsLayoutOrPaint(style);
    }

    /** An element round this text draws other lines on it, which the text's own style doesn't say: its paragraph is shaped with them. */
    public void redecorated() {
        if (inlineRun != null) inlineRun.restyled();
    }

    /** Whether it is {@code position: static}. What is put somewhere by the engine is not. */
    boolean isStatic() {
        return hostOverride == null && naturalHost != null && BoxStyle.isStatic(node.computedStyle());
    }

    private boolean isFlexOrGridItem() {
        TaffyDisplay display = naturalHost.bridge.style.display;
        return display == TaffyDisplay.FLEX || display == TaffyDisplay.GRID;
    }

    /**
     * The box this one's {@link #x()} and {@link #y()} are measured from, and whose scroll moves it: its
     * {@link #host()}, except for a {@code fixed} box and an absolute box held past a {@code static} parent.
     *
     * <pre>{@code
     * // Where a box is in the page's layout, transforms aside
     * for (Box at = box; at != null && at != page; at = at.placedIn()) x += at.x();
     * }</pre>
     */
    @Nullable
    public Box placedIn() {
        return fixedIn != null ? fixedIn : host();
    }
    FloatRect border = new FloatRect(0f, 0f, 0f, 0f);
    FloatRect padding = new FloatRect(0f, 0f, 0f, 0f);

    FloatRect margin = new FloatRect(0f, 0f, 0f, 0f);

    // Per-box state that is not style: what the compositor is animating. The SCROLL is the node's,
    // so it survives a freeze with nothing captured and a mirror shows the same offset.
    private @Nullable ZIndex zIndexOverride;
    private @Nullable Float opacityOverride;
    private @Nullable Transform transformOverride;

    final Matrix4f localToWorld = new Matrix4f();
    final Matrix4f worldToLocal = new Matrix4f();
    /** Out of the screen's plane, or in perspective; whether it then faces away; and how near it lies. */
    boolean spatial, backFace;
    float depth;

    /** Whether this box's children share its 3D space: {@code transform-style}, unless something flattens them. */
    boolean preserves3d() {
        ComputedStyle style = node.computedStyle();
        return style.get(StylePropertyRegistry.TRANSFORM_STYLE) == TransformStyle.PRESERVE_3D && opacity() >= 1f
                && !clips() && style.get(StylePropertyRegistry.FILTER).isNone()
                && style.get(StylePropertyRegistry.MASK_IMAGE) == CgUiImage.NONE;
    }

    /** Turned away, with {@code backface-visibility: hidden}: neither drawn nor hit. */
    boolean turnedAway() {
        return backFace
                && node.computedStyle().get(StylePropertyRegistry.BACKFACE_VISIBILITY) == BackfaceVisibility.HIDDEN;
    }

    /**
     * The WORLD-space rectangle this box's whole subtree can paint into â€” Blink calls it visual, or
     * ink, overflow.
     *
     * <p>A box's border box is not what it paints: an outline sits outside it, a widget's decoration
     * may reach past it, and a non-clipping box carries every descendant's ink as well. Composed
     * bottom-up in {@link BoxTree}, so it is available before any painting happens â€” which is what lets
     * a layer be allocated at the size of what goes in it rather than at the size of the display.</p>
     *
     * <p>Axis-aligned, so under a rotation it is the bound rather than the shape. That is the right
     * answer for an allocation and the wrong one for a hit test, which goes through
     * {@link #worldToLocal} instead.</p>
     */
    float inkX0, inkY0, inkX1, inkY1;

    /** {@link #inkX0 Its ink} before its {@code filter} reached past it: what is drawn for the filter to work on. */
    float sourceX0, sourceY0, sourceX1, sourceY1;

    /** Its ink in its own space, found at {@link #restInkRevision}. @see BoxTree#restInk */
    float restInkX0, restInkY0, restInkX1, restInkY1;
    long restInkRevision = -1L;

    /**
     * When this box's own content last changed -- its style, its size or a {@link UIElement#repaint} -- ignoring where
     * it is: what a replayed segment is keyed on, so a scroll or a move is not a change. @see BoxReplay
     */
    long contentRevision;

    /** What its own-paint segments were last recorded under; null until it first paints. */
    BoxReplay replay;
    /** Draws by where it is on the page, as a {@code fixed} background does: painted each time, never replayed. */
    boolean paintsByPlace;
    /** The frame {@code image-animation: paused} or {@code stopped} holds its animated pictures on, kept while it applies. */
    com.crystalgraphics.api.canvas.CgFrameHold animationHold;
    AcceptedProperties.ImageAnimation animationHoldMode = AcceptedProperties.ImageAnimation.NORMAL;
    /** Its overlay picture's effects ({@code stroke-*}, {@code picture-shadow}), made at the first that has any. */
    CssEffects pictureEffects;

    /** When this box last moved within its host -- its offset, the host's scroll, its transform. @see #innerRevision */
    long placeRevision;

    /** When this box last gained or lost a hosted box. @see #innerRevision */
    long hostedRevision;

    /**
     * When anything under this box last painted differently relative to the box itself: its own content, what it
     * hosts, and where each of those sits inside it -- but not where the box is. What a surface keeps its picture
     * against: a window that moves leaves it where it was. Composed bottom-up in {@link BoxTree}.
     */
    long innerRevision;

    /** Where {@link BoxTree#composeMatrix} last placed it in its host, and with which transform. */
    float composedLocalX, composedLocalY;
    float wasLocalX = Float.NaN, wasLocalY = Float.NaN;
    @Nullable
    Transform wasTransform;

    /**
     * Whether this box's subtree can be kept as a texture at all.
     *
     * <p>False as soon as anything under it paints by hand, which is no change the box tree can see. Glass is not:
     * what it filters in a texture is drawn there too. @see UIElement#paintsDynamically</p>
     */
    boolean retainable;

    /** Set by {@link UIElement#repaint}, cleared by the compose that turns it into a revision. */
    boolean repaintRequested;

    // What the last damage check saw of this box. Six matrix components rather than a whole Matrix4f:
    // every one of these is affine and 2D, so the other ten never move.
    float wasWidth = Float.NaN, wasHeight = Float.NaN;
    int wasChildCount = -1;

    /** Whether anything in this subtree moved on the current compose pass. @see BoxTree#composeInk */
    boolean subtreeChanged;

    /** This box's matrix inputs changed: the next compose recomputes it and everything it hosts. */
    boolean composeDirty;
    /** What it hosts has still to be moved as it was: its own place and ink are right, theirs is not. @see BoxTree#settle */
    boolean owes;
    /** The pass {@link BoxTree#settle} last found nothing owed above it in. */
    long settledIn = -1;
    /** Whether all it hosts, at any depth, moves exactly as it does. Folded up as {@link #retainable} is. */
    boolean carriesAll;
    /** {@link #carriesAll} for this box alone: nothing of its own decides its place but its host. */
    boolean plain;

    /** From its style: what {@link BoxTree} asks of every child as it folds a parent. */
    boolean blends, isolates;

    /** Something this box hosts, at any depth, is {@link #composeDirty}: the walk must come down here. */
    boolean descendantComposeDirty;

    /** What this box paints in its OWN space, refreshed only when its signature moves. */
    float localInkL, localInkT, localInkR, localInkB;

    /** {@link #retainable} for this box alone, ignoring what it hosts. Style-derived, so cached. */
    boolean selfRetainable;
    /** Whether this box, or anything it hosts, must be painted to know what it shows. Folded as {@link #retainable} is. */
    boolean selfDynamic, dynamic;

    /** Whether this box or anything it hosts filters what is behind it. @see #hasBackdrop */
    boolean hasBackdrop, selfBackdrop;
    /** Whether a box inside blends with what is under it, past nothing isolated between. */
    boolean blendsWithin;
    float wasM00, wasM01, wasM10, wasM11, wasM30 = Float.NaN, wasM31;
    @Nullable ComputedStyle wasStyle;

    Box(BoxTree tree, UIElement node, boolean mirror) {
        this.tree = tree;
        this.node = node;
        this.mirror = mirror;
        this.bridge = new TaffyBridge(node.getStyle());
    }

    // ── Identity ─────────────────────────────────────────────────────────────

    public UIElement node() {
        return node;
    }

    public BoxTree tree() {
        return tree;
    }

    /** A second box for a node that already has one — a thumbnail's copy. Never the node's own. */
    /**
     * Whether this is the ROOT of a mirror, as opposed to a box inside one.
     *
     * <p>The distinction is only about INSETS: a mirror root is placed by its owner's transform and
     * must not take the {@code left}/{@code top} its source node carries, while everything under it
     * lays out exactly as the original does. @see BoxStyle#apply(TaffyBridge, ComputedStyle, boolean, boolean)
     */
    boolean mirrorRoot;
    /** Keeps this box and everything in it off screen: {@code position-visibility}, or an empty table cell. */
    boolean layoutHidden;
    /** What {@code ColumnLayout} gave a columned box, null for any other. */
    @Nullable
    ColumnLayout.State columns;

    /** A grid's tracks at its last layout, while it draws gap rules ({@link GapRules}); else null. */
    dev.vfyjxf.taffy.tree.TaffyTree.GridTracks tracks;

    /**
     * This grid's columns as laid out, as a browser's {@code getComputedStyle} answers {@code grid-template-columns}:
     * every track in CSS pixels, implicit ones too and a collapsed one 0, under the template's line names.
     *
     * <pre>{@code
     * // grid-template-columns: [side] 80px repeat(auto-fill, 1fr);  in a box 280px wide
     * GridTemplate columns = element.box().gridColumns();           // [side] 80px 200px
     * }</pre>
     *
     * <p>Null where this is no grid, or has not been laid out. {@code none} is an empty template; a subgrid answers its
     * own template.</p>
     */
    @Nullable
    public GridTemplate gridColumns() {
        return ResolvedTracks.of(this, true);
    }

    /** {@link #gridColumns()}, for the rows. */
    @Nullable
    public GridTemplate gridRows() {
        return ResolvedTracks.of(this, false);
    }

    /** {@code column-gap} in device pixels over a box {@code width} wide. */
    float columnGapPx(ComputedStyle style, float width) {
        LengthPercentageAuto gap = style.get(LayoutProperties.COLUMN_GAP);
        return gap.isPercent() ? gap.getValue() * width : gap.getValue() * zoom();
    }

    /**
     * Whether this box exists only to STACK what it hosts, and is never itself hit.
     *
     * <p>The top layer, and nothing else so far. @see #hitTest(float, float, Predicate)</p>
     */
    boolean stackingOnly;

    /** The source size a mirror root was last pinned to. @see BoxTree#pinMirrorSize */
    float pinnedWidth = Float.NaN, pinnedHeight = Float.NaN;

    public boolean isMirror() {
        return mirror;
    }

    // ── Hosting ──────────────────────────────────────────────────────────────

    /** The box this one is laid out under: the override if one was set, else the composed parent's. */
    public @Nullable Box host() {
        return hostOverride != null ? hostOverride : naturalHost;
    }

    /**
     * Lays this box out under {@code host} instead of under its composed parent's box: the
     * containing block, the paint order and the hit-test entry all move with it, and the node tree
     * is untouched. {@code null} returns it to its natural host.
     *
     * <p>Hosting is a fact about the BOX tree; a host must belong to the same tree.</p>
     */
    public void setHost(@Nullable Box host) {
        if (host != null && host.tree != tree) throw new IllegalArgumentException("host belongs to another box tree");
        if (host == this) throw new IllegalArgumentException("a box cannot host itself");
        if (hostOverride == host) return;
        hostOverride = host;
        hostedSequence = host == null ? 0 : tree.nextHostedSequence();
        tree.structureChanged();
    }

    /**
     * The boxes hosted here, in hosting order: natural children in document order, then boxes hosted here by
     * override. Not paint order, which is the stacking context's. @see #isStackingContext
     */
    public List<Box> children() {
        return hostedView;
    }

    /** Built once: the painter asks per box per frame. */
    private final List<Box> hostedView = Collections.unmodifiableList(hosted);

    private boolean stacksByInsertion;

    /**
     * Whether what this box hosts stacks purely by INSERTION, ignoring {@code z-index}.
     *
     * <p>The top layer's rule, and it is the spec's: CSS Position 4 says "the last element in the top
     * layer is rendered on top of everything else", and {@code z-index} is <em>irrelevant</em>
     * between two promoted elements. So a tooltip shown after a menu is above it whatever either
     * declares — which is what makes "raise this popup" one idempotent re-host rather than a number
     * every caller has to pick without knowing what else is open.</p>
     */
    public void setStacksByInsertion(boolean stacksByInsertion) {
        if (this.stacksByInsertion == stacksByInsertion) return;
        this.stacksByInsertion = stacksByInsertion;
        reclassify();
        tree.stackingChanged();
        requestRepaint();
    }

    public boolean stacksByInsertion() {
        return stacksByInsertion;
    }

    // ── Stacking ─────────────────────────────────────────────────────────────

    /** @see #reclassify */
    private boolean stackingContext;
    private boolean positioned;
    private ZIndex classifiedZ = ZIndex.AUTO;
    private @Nullable StackingOrder stackingOrder;

    /**
     * Whether this box is a stacking context: what it hosts paints and hit-tests inside it, never interleaved with
     * anything outside it. CSS's rule, and Blink's.
     *
     * <p>The root, a box hosted by override (a popup, a mirror, the top layer) and one whose {@code z-index} is not
     * {@code auto}, whose {@code opacity} is below 1, whose {@code transform} is not the identity, or that has a
     * {@code filter}, a {@code backdrop-filter}, a {@code mask} or {@code isolation: isolate}. The compositor's overrides count as the
     * cascade's values do. Rounded {@code overflow: hidden} is <b>not</b> one, as in CSS: a descendant lifted past it
     * is still clipped to it.</p>
     */
    public boolean isStackingContext() {
        return stackingContext;
    }

    /** {@code position: absolute}: painted with its stacking context's z-ordered boxes, after its normal flow. */
    public boolean isPositioned() {
        return positioned;
    }

    /** Painted and hit-tested from a stacking context's lists rather than where it sits. @see StackingOrder */
    /**
     * {@link #hosted} in the order they're painted, which hit testing walks backwards. CSS paints a float over the
     * backgrounds of the blocks around it and under their words: in a block with floats, the children that paint
     * something behind come first, then the floats, then the rest.
     */
    List<Box> paintOrder() {
        boolean floats = false;
        for (int i = 0; i < hosted.size() && !floats; i++) floats = hosted.get(i).floating();
        if (!floats || node.computedStyle().get(LayoutProperties.DISPLAY) != TaffyDisplay.BLOCK) return hosted;
        if (floatOrder == null) floatOrder = new ArrayList<>(hosted.size());
        floatOrder.clear();
        for (Box child : hosted) if (!child.floating() && child.paintsBehind()) floatOrder.add(child);
        for (Box child : hosted) if (child.floating()) floatOrder.add(child);
        for (Box child : hosted) if (!child.floating() && !child.paintsBehind()) floatOrder.add(child);
        return floatOrder;
    }

    private @Nullable List<Box> floatOrder;

    private boolean floating() {
        return !positioned && node.computedStyle().get(LayoutProperties.FLOAT) != TaffyFloat.NONE;
    }

    /** Whether this box, or a block in it, draws a background or a border. */
    private boolean paintsBehind() {
        if (inlineRun != null) return false;
        ComputedStyle style = node.computedStyle();
        FloatRect edge = border();
        if (style.get(StylePropertyRegistry.BACKGROUND_COLOR) >>> 24 != 0
                || style.get(StylePropertyRegistry.BACKGROUND_IMAGE) != CgUiImage.NONE
                || edge.left + edge.top + edge.right + edge.bottom > 0f) return true;
        for (Box child : hosted) if (!child.floating() && child.paintsBehind()) return true;
        return false;
    }

    boolean isZOrdered() {
        return stackingContext || positioned;
    }

    /** The z-ordered boxes this box paints, as though it were a stacking context; rebuilt when stacking changed. */
    StackingOrder stackingOrder() {
        StackingOrder order = stackingOrder;
        int epoch = tree.stackingEpoch();
        if (order == null || order.epoch != epoch) stackingOrder = order = StackingOrder.of(this, epoch);
        return order;
    }

    /**
     * Reads what decides this box's stacking from its style, its hosting and the compositor's overrides, and tells
     * the tree when the answer moved. Idempotent and cheap: a fade from 0.3 to 0.4 moves nothing.
     */
    public void reclassify() {
        ComputedStyle style = node.computedStyle();
        ZIndex z = zIndex();
        boolean context = host() == null || hostOverride != null || mirrorRoot || stacksByInsertion
                || fixedIn != null && style.get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.FIXED
                || !z.auto()
                || opacity() < 1f
                || !transform().isIdentity()
                || !style.get(StylePropertyRegistry.OFFSET_PATH).isNone()
                || style.get(StylePropertyRegistry.PERSPECTIVE) > 0f
                || style.get(StylePropertyRegistry.TRANSFORM_STYLE) == TransformStyle.PRESERVE_3D
                || !style.get(StylePropertyRegistry.FILTER).isNone()
                || style.get(StylePropertyRegistry.BACKDROP_FILTER) != CgBackdropFilter.NONE
                || style.get(StylePropertyRegistry.MASK_IMAGE) != CgUiImage.NONE
                || style.get(StylePropertyRegistry.ISOLATION) == Isolation.ISOLATE
                || style.get(StylePropertyRegistry.MIX_BLEND_MODE) != PaintBlend.NORMAL
                // Its picture is the element alone, with what is in it
                || !"none".equals(style.get(StylePropertyRegistry.VIEW_TRANSITION_NAME))
                || willChange(style, WillChange.TRANSFORM) || willChange(style, WillChange.OPACITY)
                || willChange(style, WillChange.FILTER)
                || followsPointer() || animatesOnCompositor();
        boolean stuck = hostOverride == null && style.get(StylePropertyRegistry.POSITION_SCHEME) == PositionScheme.STICKY;
        if (sticky != stuck) {
            sticky = stuck;
            stickyX = stickyY = 0f;
        }
        // A sticky box is positioned, so what scrolls under it paints under it
        boolean absolute = stuck || style.get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE
                // A relative box paints over the static ones
                || hostOverride == null && !BoxStyle.isStatic(style);
        if (context == stackingContext && absolute == positioned && z.equals(classifiedZ)) return;
        stackingContext = context;
        positioned = absolute;
        classifiedZ = z;
        tree.stackingChanged();
    }

    /** The nodes the last paint recorded this box under for a compositor, each with that paint's frame. */
    private int movedNode, scrolledNode, fadedNode;
    private long movedFrame = -1, scrolledFrame = -1, fadedFrame = -1;

    /**
     * The spatial node frame {@code frame}'s recording drew this box under, for a compositor to move: 0 when that
     * paint made none. Node ids belong to one recording.
     *
     * <pre>{@code
     * CgCanvasFrame frame = ctx.seal();
     * int window = box.movedNode(frame.frameId());
     * if (window != 0) frame.values().translate(window, dx, dy);
     * }</pre>
     */
    public int movedNode(long frame) {
        return movedFrame == frame ? movedNode : 0;
    }

    /** The spatial node frame {@code frame} drew this box's scrolled content under: its scroll. @see #movedNode */
    public int scrolledNode(long frame) {
        return scrolledFrame == frame ? scrolledNode : 0;
    }

    /** The effect node frame {@code frame} composited this box's layer under: its opacity. @see #movedNode */
    public int fadedNode(long frame) {
        return fadedFrame == frame ? fadedNode : 0;
    }

    void noteMovedNode(int node, long frame, Matrix4f world, float cornerX, float cornerY, @Nullable Matrix4f baked) {
        movedNode = node;
        movedFrame = frame;
        movedWorld.set(world);
        movedCornerX = cornerX;
        movedCornerY = cornerY;
        if (baked == null) movedBaked.identity(); else movedBaked.set(baked);
    }

    /**
     * The scale or turn drawn into what the moved node holds, about its corner, and the part of a pixel its move left
     * over: none at rest or within half a pixel of it, where the node carries the whole move. Read with {@link #movedNode}.
     */
    public Matrix4f movedBaked() {
        return movedBaked;
    }

    private final Matrix4f movedBaked = new Matrix4f();

    /**
     * The box's corner at rest, rounded to whole pixels, in its moved node's parent space: what the node holds is drawn
     * from there. Read with {@link #movedNode}.
     */
    public float movedCornerX() {
        return movedCornerX;
    }

    /** @see #movedCornerX */
    public float movedCornerY() {
        return movedCornerY;
    }

    private float movedCornerX, movedCornerY;

    /**
     * Where the last paint put this box, in its moved node's parent space: what the node's recorded corner was
     * rounded from. Read with {@link #movedNode} for the same frame.
     */
    public Matrix4f movedWorld() {
        return movedWorld;
    }

    private final Matrix4f movedWorld = new Matrix4f();

    void noteScrolledNode(int node, long frame) {
        scrolledNode = node;
        scrolledFrame = frame;
    }

    /**
     * {@code style}'s {@code filter} as it is drawn, {@link CgFilter#NONE} for none: kept while its functions and the
     * colour {@code currentcolor} means hold.
     */
    CgFilter filter(ComputedStyle style) {
        FilterList list = style.get(StylePropertyRegistry.FILTER);
        if (list.isNone()) return CgFilter.NONE;
        int color = style.get(StylePropertyRegistry.COLOR);
        boolean referred = list.hasReference();
        // What a url() names can change with nothing here changing, so it is never kept
        if (referred || list != filterList || color != filterColor) {
            filter = referred ? list.toCg(color, this::referredFilter) : list.toCg(color);
            boolean loading = list.isLoading();
            // A material that has now arrived changes what is drawn and how far it reaches
            if (filterLoading && !loading) requestRepaint();
            filterLoading = loading;
            filterList = loading ? null : list;
            filterColor = color;
        }
        return filter;
    }

    private CgFilter referredFilter(String id) {
        BoxReference reference = BoxReference.named(node, id);
        return reference == null ? CgFilter.NONE : reference.filter(width(), height());
    }

    /** Whether {@link #filter} left out a material that has not loaded yet: the painter asks to be run again. */
    boolean filterLoading;

    private CgFilter filter = CgFilter.NONE;
    @Nullable
    private FilterList filterList;
    private int filterColor;

    /**
     * {@code style}'s {@code box-shadow} of one side as the canvas draws it, first on top, or null for none: kept while
     * its list, the colour {@code currentcolor} means and its materials hold. In CSS pixels, as the box is painted.
     * A shadow whose material is not there is left out, and {@link #shadowLoading} says whether one is still to come.
     */
    @Nullable
    CgShadow[] boxShadows(ComputedStyle style, boolean inset) {
        ShadowList list = style.get(StylePropertyRegistry.BOX_SHADOW);
        if (list.isEmpty()) return null;
        int color = style.get(StylePropertyRegistry.COLOR);
        // Asked every time, so a material is never kept past its eviction
        if (materialsChanged(list) | list != shadowList | color != shadowColor) {
            outerShadows = shadowsOf(list, color, false);
            insetShadows = shadowsOf(list, color, true);
            shadowList = list;
            shadowColor = color;
        }
        return inset ? insetShadows : outerShadows;
    }

    /**
     * Takes each shadow's material for this frame into {@link #shadowMaterials}; whether any is another one. A
     * transition between two different materials takes both, the one going out in the shadow's first slot and the one
     * coming in in its second, with {@link #shadowFades} saying how far.
     */
    private boolean materialsChanged(ShadowList list) {
        shadowLoading = false;
        boolean changed = false;
        int n = list.size();
        if (shadowMaterials.length < 2 * n) {
            shadowMaterials = Arrays.copyOf(shadowMaterials, 2 * n);
            shadowMovers = Arrays.copyOf(shadowMovers, 2 * n);
            shadowFades = Arrays.copyOf(shadowFades, n);
        }
        for (int i = 0; i < n; i++) {
            CgUiImage image = list.get(i).material();
            shadowFades[i] = Float.NaN;
            if (image == null) continue;
            if (image instanceof CgUiImage.CrossFade f && MaterialArguments.id(f) == null) {
                changed |= take(f.from(), 2 * i);
                changed |= take(f.to(), 2 * i + 1);
                shadowFades[i] = f.t();
            } else {
                changed |= take(image, 2 * i);
                // A fade that has ended leaves its second slot to nobody
                if (shadowMovers[2 * i + 1] != null) shadowMovers[2 * i + 1].delete();
                shadowMovers[2 * i + 1] = null;
                shadowMaterials[2 * i + 1] = null;
            }
        }
        return changed;
    }

    /** {@code image}'s material for this frame into slot {@code slot}; whether it is another one than last frame's. */
    private boolean take(CgUiImage image, int slot) {
        CgMaterialInterface now = moved(image, slot);
        if (now == null) {
            CgUiImage.Material m = MaterialArguments.nearer(image, 0f);
            CgMaterialDefinition definition = CgUiImagePainter.materialDefinition(m);
            now = definition == null ? null : CgMaterial.of(definition);
            if (definition == null && !CgUiImagePainter.materialFailed(m)) shadowLoading = true;
        }
        boolean changed = shadowMaterials[slot] != now;
        shadowMaterials[slot] = now;
        return changed;
    }

    /**
     * Slot {@code i}'s own instance holding {@code image}'s values, where they move (mid-transition, or set again and
     * again); null where it is drawn as its child. This box's alone, so nothing else writes between here and its draw.
     */
    @Nullable
    private CgMaterialInterface moved(CgUiImage image, int i) {
        if (image instanceof CgUiImage.Material m && !MaterialArguments.changesOften(m)) {
            if (shadowMovers[i] != null) shadowMovers[i].delete();
            shadowMovers[i] = null;
            return null;
        }
        String id = MaterialArguments.id(image);
        if (id == null) return null;   // two materials mid-transition: a box's shadow draws the nearer one
        CgMaterialDefinition loaded = CgUiImagePainter.materialDefinition(new CgUiImage.Material(id));
        MaterialArguments.Moving moving = loaded == null ? null : MaterialArguments.moving(loaded, image);
        if (moving == null) return null;
        CgMaterial child = CgMaterial.of(moving.child());
        CgMaterialInstance instance = shadowMovers[i];
        if (instance == null || instance.material() != child) shadowMovers[i] = instance = child.instance();
        moving.write(instance);
        return instance;
    }

    @Nullable
    private CgShadow[] shadowsOf(ShadowList list, int currentColor, boolean inset) {
        List<CgShadow> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) {
            Shadow s = list.get(i);
            if (s.inset() != inset) continue;
            if (s.material() != null) {
                float fade = shadowFades[i];
                if (Float.isNaN(fade)) {
                    addMaterial(out, s, shadowMaterials[2 * i], 1f, inset);
                } else {
                    // Two materials mid-transition: the first of the list is on top, so the one coming in is, and
                    // the shader multiplies each one's alpha after its surface, which dissolves them
                    addMaterial(out, s, shadowMaterials[2 * i + 1], fade, inset);
                    addMaterial(out, s, shadowMaterials[2 * i], 1f - fade, inset);
                }
                continue;
            }
            int argb = s.color().resolve(currentColor);
            if (argb >>> 24 != 0) out.add(new CgShadow(s.x(), s.y(), s.blur(), s.spread(), argb, inset));
        }
        return out.isEmpty() ? null : out.toArray(new CgShadow[0]);
    }

    /** {@code s}'s shape painted by {@code material} at {@code opacity}; nothing where it is not there or not shown. */
    private static void addMaterial(List<CgShadow> out, Shadow s, @Nullable CgMaterialInterface material, float opacity,
                                    boolean inset) {
        if (material == null || opacity <= 0f) return;
        int alpha = Math.min(255, Math.round(opacity * 255f));
        out.add(new CgShadow(s.x(), s.y(), s.blur(), s.spread(), alpha << 24 | 0xFFFFFF, inset, material));
    }

    @Nullable
    private ShadowList shadowList;
    private int shadowColor;
    @Nullable
    private CgShadow[] outerShadows, insetShadows;
    /** Each shadow's material, two slots to its place in the list: the second only while another is fading in. */
    private CgMaterialInterface[] shadowMaterials = {};
    private CgMaterialInstance[] shadowMovers = {};
    /** How far a shadow's second material has faded in, or NaN where it has one. */
    private float[] shadowFades = {};
    boolean shadowLoading;

    /** Where its opacity, filter or mask layer was composited into a surface. @see BoxPainter */
    CgKeptLayer.Placement layerPlacement() {
        if (layerPlacement == null) layerPlacement = new CgKeptLayer.Placement();
        return layerPlacement;
    }

    @Nullable
    private CgKeptLayer.Placement layerPlacement;

    /**
     * The corners its background is drawn with, its {@code overflow} and its {@code clip-path} clip with, as last
     * painted: kept while they hold.
     */
    @Nullable
    CgCornerRadii paintRadii, clipRadii, clipPathRadii;

    void noteFadedNode(int node, long frame) {
        if (node == 0) return;
        fadedNode = node;
        fadedFrame = frame;
    }

    /**
     * Whether a compositor moves this box: {@code will-change} names {@code transform}, or its node is following the
     * pointer in a drag ({@code Input.followPointer}), which is the same promise made for the drag's length.
     */
    public boolean willChangeTransform() {
        return willChange(node.computedStyle(), WillChange.TRANSFORM) || followsPointer() || animatesOnCompositor();
    }

    /**
     * Whether its picture is kept in a surface of its own while the compositor moves it: asked for with
     * {@code will-change: transform}, or following the pointer. A box an animation alone moves is drawn in place.
     */
    public boolean keepsPicture() {
        return willChange(node.computedStyle(), WillChange.TRANSFORM) || followsPointer();
    }

    /** Whether the compositor plays an opacity animation on this box, any of those it plays here. */
    public boolean fadesOnCompositor() {
        UIDocument document = node.document();
        return document != null && document.styles().animations().promotedFades(node);
    }

    /** {@code BoxPainter}'s, kept per box so painting a moving one allocates nothing; made at its first travel. */
    Matrix4f travelled, travelBefore;
    private Matrix4f paintedTransform, transformScratch;
    private boolean painted;
    private double changedAt = Double.NEGATIVE_INFINITY;

    /** Longer than the gap between a tween's writes (a game tick is 50 ms), or text flips between the two ways. */
    private static final double SETTLE_SECONDS = 0.15;

    /**
     * Whether its own transform is on the move, whatever moves it: an animation, a tween written from Java, a drag.
     * True from a paint that finds it changed until it has held for {@link #SETTLE_SECONDS}. Asked once as it is painted.
     */
    boolean transformMoving() {
        if (transformChanged()) changedAt = CgFrameClock.seconds();
        return CgFrameClock.seconds() - changedAt < SETTLE_SECONDS;
    }

    private boolean transformChanged() {
        boolean before = painted;
        painted = true;
        if (!transformed && paintedTransform == null) return false;
        if (transformScratch == null) transformScratch = new Matrix4f();
        if (transformed && restToWorld != null) restToWorld.invertAffine(transformScratch).mul(localToWorld);
        else transformScratch.identity();
        if (paintedTransform == null) {
            paintedTransform = new Matrix4f(transformScratch);
            return before;
        }
        // Looser than the float noise of a box moved by layout under a transform it holds
        boolean changed = !paintedTransform.equals(transformScratch, 1e-3f);
        paintedTransform.set(transformScratch);
        return changed;
    }

    /**
     * What its own transform does in world space, written into {@code out}: from where it would be drawn without one
     * to where it is. False, and {@code out} left alone, with no transform.
     */
    public boolean movedFromRest(Matrix4f out) {
        if (!transformed || restToWorld == null) return false;
        restToWorld.invertAffine(out);
        localToWorld.mul(out, out);
        return true;
    }

    /**
     * How far its own transform has its origin from where layout put it, in world pixels, written into {@code out}
     * and returned. Zero with no transform.
     */
    public Vector2f movedByTransform(Vector2f out) {
        Vector3f rest = new Vector3f(composedLocalX, composedLocalY, 0f);
        Box host = host();
        if (host != null) host.localToWorld.transformPosition(rest);
        return out.set(localToWorld.m30() - rest.x, localToWorld.m31() - rest.y);
    }

    /**
     * Whether its picture is kept in a surface of its own as it moves: a moving surface owner (a window), or a box that
     * asked for one ({@link #keepsPicture}). What is drawn inside it lands in that picture.
     */
    public boolean keepsSurface() {
        return willChangeTransform() && (node instanceof Surface.Owner || keepsPicture());
    }

    /**
     * Whether a box above it keeps its picture, a surface's or that of a plane seen in perspective: then what this box draws lands in that picture, which a compositor
     * cannot move a part of, so its animations stay on the document and repaint the picture.
     */
    public boolean insideKeptSurface() {
        for (Box above = host(); above != null; above = above.host()) {
            if (above.keepsSurface() || above.spatial && !above.preserves3d()) return true;
            // Shown only as a picture, though not in one yet: a popup layer is, a frame after what opens in it
            if (above.node() instanceof Surface.Owner owner && owner.shownAsPicture()) return true;
        }
        return false;
    }

    /** What the pictures of its own plane are kept under: what it draws under its children, and over them. */
    Object planeKey(boolean over) {
        if (planeKeys == null) planeKeys = new Object[] {new Object(), new Object()};
        return planeKeys[over ? 1 : 0];
    }

    @Nullable
    private Object[] planeKeys;

    /** Whether the compositor plays an animation the engine promoted on this box: moved and faded. */
    public boolean animatesOnCompositor() {
        UIDocument document = node.document();
        return document != null && document.styles().animations().promoted(node) != null;
    }

    private boolean followsPointer() {
        UIDocument document = node.document();
        return document != null && document.input().pointerFollower() == node;
    }

    private static boolean willChange(ComputedStyle style, WillChange change) {
        Set<WillChange> changes = style.get(StylePropertyRegistry.WILL_CHANGE);
        return changes != null && changes.contains(change);
    }

    // ── Geometry ─────────────────────────────────────────────────────────────

    /**
     * The centre of {@code box}, expressed in {@code space}'s own local coordinates.
     *
     * <p><b>{@link #x()} is parent-relative</b> — the offset from the HOST's border-box origin — where
     * the old engine's {@code getRuntimeCache().getX()} accumulated through every ancestor and was
     * absolute. So anything that used to read two boxes' raw offsets and subtract them is now
     * comparing coordinates in two different spaces, which is silent and looks like a small constant
     * error until the two boxes are far apart in the tree. Going through the world matrix is the only
     * conversion that holds, and it carries every intervening transform and scroll with it.</p>
     *
     * <p>The half-extents are added AFTER the conversion, in {@code space}'s units: {@code worldToLocal}
     * has already undone every scale above {@code space}, and a box's own width is unscaled, so the
     * two agree. Adding them first would scale them twice.</p>
     *
     * @return the centre, or {@code (0, 0)} when either box has not been laid out
     */
    /**
     * The top-left of {@code box}, in {@code space}'s own local coordinates.
     *
     * <p>{@link #centreIn}'s twin, for a caller that wants an edge rather than a middle — and the same
     * warning applies: subtracting two boxes' raw {@link #x()} values only works when they share a
     * parent, because {@code x()} is parent-relative here and was absolute on the old engine.</p>
     */
    public static Vector2f originIn(@Nullable Box box, @Nullable Box space) {
        if (box == null || space == null) return new Vector2f();
        return Transform2D.apply(space.worldToLocal(), box.worldX(), box.worldY());
    }

    public static Vector2f centreIn(@Nullable Box box, @Nullable Box space) {
        return centreIn(box, space, new Vector2f());
    }

    /** As {@link #centreIn(Box, Box)}, into {@code out}: for a caller asking per frame, which keeps one. */
    public static Vector2f centreIn(@Nullable Box box, @Nullable Box space, Vector2f out) {
        if (box == null || space == null) return out.zero();
        Transform2D.apply(space.worldToLocal(), box.worldX(), box.worldY(), out);
        return out.add(box.width() * 0.5f, box.height() * 0.5f);
    }

    /**
     * Offset from the host's border-box origin, before the host's scroll. Like every length a box answers, in its own
     * CSS pixels: laid out at {@link #zoom()} device pixels each, as an element's {@code offsetLeft} in Blink.
     */
    public float x() {
        return x / zoom;
    }

    public float y() {
        return y / zoom;
    }

    public float width() {
        return width / zoom;
    }

    public float height() {
        return height / zoom;
    }

    /**
     * Device pixels per CSS pixel of this box: its style's effective zoom (the document's screen, desktop and page zoom,
     * and every {@code zoom} above it). {@code float device = box.width() * box.zoom();}
     */
    public float zoom() {
        return zoom;
    }

    /** The writing mode its lines run in where that is vertical; null is horizontal. */
    public @Nullable WritingMode writing() {
        return writing;
    }

    /**
     * {@code edges}, a border or a padding, named as its lines see them: left is where a line starts and top where the
     * first one is. As they are in a horizontal box.
     */
    public FloatRect alongLines(FloatRect edges) {
        if (writing == null) return edges;
        boolean up = writing == WritingMode.SIDEWAYS_LR;
        boolean leftwards = writing == WritingMode.VERTICAL_RL || writing == WritingMode.SIDEWAYS_RL;
        return new FloatRect(up ? edges.bottom : edges.top, up ? edges.top : edges.bottom,
                leftwards ? edges.right : edges.left, leftwards ? edges.left : edges.right);
    }

    /**
     * A point of the box as its lines see it: x along a line from where one starts, y across the lines from the first.
     * What {@link #drawTurned} drew, read back.
     */
    public Vector2f inLines(float x, float y) {
        if (writing == null) return new Vector2f(x, y);
        boolean leftwards = writing == WritingMode.VERTICAL_RL || writing == WritingMode.SIDEWAYS_RL;
        return new Vector2f(writing == WritingMode.SIDEWAYS_LR ? height() - y : y, leftwards ? width() - x : x);
    }

    /** Where a point of line space is in a vertical box: {@link #inLines} undone. */
    public Vector2f fromLines(float x, float y) {
        if (writing == null) return new Vector2f(x, y);
        if (writing == WritingMode.SIDEWAYS_LR) return new Vector2f(y, height() - x);
        boolean leftwards = writing == WritingMode.VERTICAL_RL || writing == WritingMode.SIDEWAYS_RL;
        return new Vector2f(leftwards ? width() - y : y, x);
    }

    /** Turns {@code canvas} to line space, for content of one line; the caller saves and restores it. */
    public void turn(CgCanvas canvas) {
        if (writing == WritingMode.SIDEWAYS_LR) canvas.translate(0f, height()).rotate(-90f);
        else if (writing != null) canvas.translate(width(), 0f).rotate(90f);
    }

    /**
     * Draws a vertical box's lines, which are laid out horizontal: turned a quarter, so {@code draw} works in line
     * space, x along a line and y across the lines, {@code height()} by {@code width()}.
     *
     * <pre>{@code
     * if (box.writing() == null) draw.run();
     * else box.drawTurned(canvas, top, layout, draw);   // draw paints layout with its first line at y = top
     * }</pre>
     *
     * <p>{@code draw} runs once per line in {@code vertical-lr}, whose lines stack the other way.</p>
     */
    public void drawTurned(CgCanvas canvas, float top, CgTextLayout layout, Runnable draw) {
        canvas.save();
        turn(canvas);
        float[] lines = layout.baked().lineHeight();
        if (writing != WritingMode.VERTICAL_LR) {
            draw.run();
        } else {
            float before = 0f;
            for (float line : lines) {
                // Where this line goes with the block's first line at the left
                float at = width() - top - before - line;
                canvas.save();
                if (lines.length > 1) canvas.clip(0f, at, height(), line);
                canvas.translate(0f, at - top - before);
                draw.run();
                canvas.restore();
                before += line;
            }
        }
        canvas.restore();
    }

    public FloatRect border() {
        return css(border);
    }

    public FloatRect padding() {
        return css(padding);
    }

    // A rect of the layout's in CSS pixels: the layout's own at zoom 1
    private FloatRect css(FloatRect device) {
        if (zoom == 1f) return device;
        return new FloatRect(device.left / zoom, device.right / zoom, device.top / zoom, device.bottom / zoom);
    }

    /**
     * The margin, OUTSIDE the border box — the one box-model edge the other two do not describe.
     *
     * <p>Read from the layout like {@link #border()} and {@link #padding()}, so it is the margin Taffy
     * actually resolved rather than what the cascade asked for: a percentage is a number here, and a
     * collapsed or clamped margin reports what happened.</p>
     *
     * <p>What a box-model overlay draws its fourth rect from. Without it such an overlay has three.</p>
     */
    public FloatRect margin() {
        return css(margin);
    }

    /** The extent of what is laid out inside — what a scroll offset can reach. */
    public float contentWidth() {
        return contentWidth / zoom;
    }

    public float contentHeight() {
        return contentHeight / zoom;
    }

    /** Where this box's origin lands in world space, transforms and scrolls applied. */
    public float worldX() {
        tree.settle(this);
        return localToWorld.m30();
    }

    public float worldY() {
        tree.settle(this);
        return localToWorld.m31();
    }

    /** The one matrix both painting and hit-testing use. Read-only. */
    public Matrix4f localToWorld() {
        tree.settle(this);
        return localToWorld;
    }

    /** {@link #localToWorld} before its own {@code transform}, while it has one; null otherwise. */
    @Nullable
    Matrix4f restToWorld;
    boolean transformed;

    /**
     * Where the box is at rest: {@link #localToWorld} without its own {@code transform} -- what a surface draws it at,
     * the transform going into the composite. The same matrix as {@code localToWorld} while it has none.
     */
    public Matrix4f restToWorld() {
        tree.settle(this);
        return transformed ? restToWorld : localToWorld;
    }

    /** Whether it carries a {@code transform} of its own. @see #restToWorld */
    public boolean isTransformed() {
        return transformed;
    }

    /** @see #inkX0 */
    public float inkX0() {
        tree.settle(this);
        return inkX0;
    }

    /** @see #inkX0 */
    public float inkY0() {
        tree.settle(this);
        return inkY0;
    }

    /** @see #inkX0 */
    public float inkX1() {
        tree.settle(this);
        return inkX1;
    }

    /** @see #inkX0 */
    public float inkY1() {
        tree.settle(this);
        return inkY1;
    }

    /** Whether the world point falls inside what this box's subtree paints. @see #inkX0 */
    boolean inkContains(float worldX, float worldY) {
        tree.settle(this);
        return worldX >= inkX0 && worldX < inkX1 && worldY >= inkY0 && worldY < inkY1;
    }

    /** Whether this box's subtree paints anything at all â€” false for a zero-area or fully clipped one. */
    public boolean hasInk() {
        return inkX1 > inkX0 && inkY1 > inkY0;
    }

    /** @see #innerRevision */
    public long innerRevision() {
        return innerRevision;
    }

    /**
     * Whether this box or anything under it filters what is behind this box: a {@code backdrop-filter} not inside a
     * {@code filter}, which sees only what that filter holds. Such a box is drawn into the frame, not a surface of its
     * own, where it would have only the box behind it, unless its surface is all that is shown of it
     * ({@code Surface.Owner.shownAsPicture}).
     */
    public boolean hasBackdrop() {
        return hasBackdrop;
    }

    /** @see #retainable */
    public boolean retainable() {
        return retainable;
    }

    /**
     * Says this box will paint differently next frame, for a reason nothing else can see.
     *
     * <p>Geometry, style and transforms are all noticed by the tree itself. This is for the rest: a
     * caret that blinked, a canvas whose contents were rewritten, a chart handed new numbers — anything
     * a {@link UIElement#paintContent} draws out of state the cascade never hears about.</p>
     *
     * @see UIElement#repaint
     */
    public void requestRepaint() {
        // NO EARLY RETURN ON AN ALREADY-SET FLAG: the flag is cleared only when a pass reaches this box,
        // so one it did not reach keeps it set, and a guard here would leave the node unable to ask again.
        repaintRequested = true;
        // Queued rather than a whole compose: a repaint moves no matrix, so a pass with nothing else dirty
        // refreshes only this box and folds the change up its hosts.
        tree.repaintRequested(this);
        // An inline box's words are drawn by the block that holds its line
        Box host = isInline() ? host() : null;
        if (host != null) host.requestRepaint();
    }

    public Matrix4f worldToLocal() {
        tree.settle(this);
        return worldToLocal;
    }

    // ── Per-box state ────────────────────────────────────────────────────────

    public float scrollLeft() {
        return node.scrollLeft();
    }

    public float scrollTop() {
        return node.scrollTop();
    }

    /**
     * The scroll offset in device pixels, as composing moves what this box hosts: whole ones, as Chromium snaps it, so a
     * smooth scroll moves what is drawn and never has it drawn again a fraction of a pixel over.
     */
    float deviceScrollLeft() {
        return Math.round(node.scrollLeft() * zoom);
    }

    /** @see #deviceScrollLeft */
    float deviceScrollTop() {
        return Math.round(node.scrollTop() * zoom);
    }

    /** Scrolls what this box hosts. Clamped to the content on the next layout read. */
    public void setScroll(float left, float top) {
        // ONLY A SCROLL CONTAINER HAS A SCROLL POSITION. `visible` and `clip` do not establish one,
        // so a write to either is a no-op rather than a clamped move -- and the clamp alone does not
        // say so, because a `visible` box whose content overflows has a positive maxScroll and would
        // scroll perfectly happily. Here rather than in `UIElement.scrollTo`, because a thumb drag calls
        // the box directly and would otherwise slip past the check.
        if (!isScrollContainer()) return;
        left = clamp(left, minScrollLeft(), maxScrollLeft());
        top = clamp(top, 0f, maxScrollTop());
        node.setScrollOffsets(left, top);
    }

    // ── Scroll extents ───────────────────────────────────────────────────────

    /**
     * How wide the content is — laid out, or whatever the node says instead.
     *
     * <p>{@link UIElement#scrollExtent} is what makes a VIRTUALISED view work: a list realises a dozen
     * rows of ten thousand, so its laid-out content is the dozen and its scroll extent is the model.
     * Asking the node rather than reading the box is the difference between a scrollbar thumb sized
     * for what is on screen and one sized for the document.</p>
     */
    public float scrollWidth() {
        float declared = node.scrollExtent(true);
        return declared >= 0f ? declared : withoutLeadingBorder(contentWidth, border.left) / zoom;
    }

    public float scrollHeight() {
        float declared = node.scrollExtent(false);
        return declared >= 0f ? declared : withoutLeadingBorder(contentHeight, border.top) / zoom;
    }

    /**
     * A MEASURED extent is Taffy's, from the BORDER box origin, so it carries the leading border.
     *
     * <p>The DOM's {@code scrollWidth} is content plus padding and excludes the border, and everything
     * that compares against it here — {@link #maxScrollLeft}, a scrollbar's thumb — uses
     * {@link #clientWidth}, which takes BOTH borders off. Left in, the leading border counted as content
     * and every bordered scroll container reported exactly {@code border.left} pixels of overflow it did
     * not have. Real overflow was over-reported by the same amount.</p>
     *
     * <p>Found from a one-pixel sideways jump of the whole UI-builder view on right-click: focus moving
     * to a context menu ran {@code scrollIntoView}, which scrolled that phantom pixel, and moving focus
     * back scrolled it home.</p>
     *
     * <p>A DECLARED extent is not adjusted — a virtualised list states its content in content
     * coordinates and never knew about the border.</p>
     */
    private static float withoutLeadingBorder(float measured, float leadingBorder) {
        return Math.max(0f, measured - leadingBorder);
    }

    /**
     * The <b>content box</b>'s width — this box minus its border AND its padding.
     *
     * <p>Not to be confused with {@link #contentWidth()}, which is the extent of what is INSIDE this
     * box: one is a property of the box, the other of its contents, and they are equal only by
     * coincidence. The M6 codemod mapped the old engine's {@code contentBoxWidth()} onto
     * {@code contentWidth()} on the strength of the name, and {@code TextField} — which has no child
     * nodes at all, so its content extent is <b>zero</b> — pushed a zero-width scissor and clipped its
     * own text away entirely. The field drew its border, took focus, accepted typing and showed
     * nothing, which reads as the text not being stored.</p>
     *
     * <p>The three widths, in order: {@link #width()} is the border box, {@link #clientWidth()} the
     * padding box (what scrolls), and this the content box (where text and inline content go).</p>
     */
    public float contentBoxWidth() {
        return Math.max(0f, width - border.left - border.right - padding.left - padding.right) / zoom;
    }

    /** The content box's height. @see #contentBoxWidth() */
    public float contentBoxHeight() {
        return Math.max(0f, height - border.top - border.bottom - padding.top - padding.bottom) / zoom;
    }

    /** The room {@link Scrollbars} keep for the vertical bar and the horizontal one, in device pixels. */
    float barWidth, barHeight;
    /** Which bars an {@code auto} box's content asked for at the last layout. */
    boolean autoBarX, autoBarY;

    /** Whether it has a scrollbar of the engine's, which moves with its scroll. @see Scrollbars */
    public boolean hasScrollbars() {
        return barWidth > 0f || barHeight > 0f;
    }

    /** The visible width — the padding box less any scrollbar, which is what content scrolls within. */
    public float clientWidth() {
        return Math.max(0f, width - border.left - border.right - barWidth) / zoom;
    }

    public float clientHeight() {
        return Math.max(0f, height - border.top - border.bottom - barHeight) / zoom;
    }

    /**
     * The furthest this can scroll, never negative and never {@code NaN}.
     *
     * <p>{@code Math.max(0, x)} PROPAGATES NaN, so the obvious spelling of "never negative" does not
     * make the guarantee it looks like: an extent computed from an unmeasured box or a font that has
     * not resolved comes straight back out of the clamp, is stored as the offset, and then poisons
     * every position that subtracts it — a whole document stacking its rows at one y, with nothing
     * thrown. A scroll extent is never legitimately NaN, so answering zero is the same answer as
     * "there is nothing to scroll".</p>
     */
    public float maxScrollLeft() {
        return startsAtRight() ? 0f : scrollRange(scrollWidth() - clientWidth());
    }

    /**
     * The least {@code scrollLeft} can be: 0, or for a box whose lines stack leftwards ({@code vertical-rl}) minus what
     * overflows, as the web counts it from the right edge.
     *
     * <pre>{@code
     * boolean scrollsAcross = box.maxScrollLeft() > box.minScrollLeft();
     * }</pre>
     */
    public float minScrollLeft() {
        return startsAtRight() ? -scrollRange(scrollWidth() - clientWidth()) : 0f;
    }

    private boolean startsAtRight() {
        return writing == WritingMode.VERTICAL_RL || writing == WritingMode.SIDEWAYS_RL;
    }

    /** How far a {@code position: sticky} box is held off its place, across and down, in device pixels. */
    public float stickyX() {
        return stickyX;
    }

    public float stickyY() {
        return stickyY;
    }

    public float maxScrollTop() {
        return scrollRange(scrollHeight() - clientHeight());
    }

    /**
     * Overflow under half a pixel is none, as the web's, whose {@code scrollWidth} and {@code clientWidth} are whole
     * pixels: a layout's rounding put a box a fraction of a pixel past its scroller, and a full-width scrollbar showed
     * for nothing to scroll.
     */
    private static float scrollRange(float value) {
        return value >= 0.5f ? value : 0f;
    }

    /**
     * Re-applies the clamp against the current content, so a shrinking child cannot leave the view
     * scrolled past the end.
     *
     * <p><b>Clamped, never sent home.</b> Collapsing a folder that made a tree scrollable leaves the
     * offset past the new end: a strip of the last rows against a screenful of nothing. Scrolling to
     * the top would fix the picture and lose the reader's place, which is why every tree and every
     * browser clamps — the content comes to rest against the bottom and the rows you were looking at
     * stay on screen. Free when nothing is out of range, which is what lets layout call it
     * unconditionally.</p>
     */
    public void clampScroll() {
        float left = node.scrollLeft();
        float top = node.scrollTop();
        if (left >= minScrollLeft() && top >= 0f && left <= maxScrollLeft() && top <= maxScrollTop()) return;
        setScroll(left, top);
    }

    public ZIndex zIndex() {
        if (zIndexOverride != null) return zIndexOverride;
        ZIndex asked = node.computedStyle().get(StylePropertyRegistry.Z_INDEX);
        if (!asked.auto() && isStatic() && !isFlexOrGridItem()) return ZIndex.AUTO;
        return asked;
    }

    /** A compositor's z, above the cascade's; {@code null} withdraws it. A number makes this a stacking context. */
    public void setZIndex(@Nullable Integer zIndex) {
        ZIndex wanted = zIndex == null ? null : ZIndex.of(zIndex);
        if (Objects.equals(zIndexOverride, wanted)) return;
        zIndexOverride = wanted;
        reclassify();
        Box host = host();
        // The ORDER is what changed, and nothing about either box's own geometry did.
        if (host != null) host.requestRepaint();
    }

    public float opacity() {
        if (opacityOverride != null) return opacityOverride;
        return node.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    /**
     * A compositor's opacity, above the cascade's; {@code null} withdraws it.
     *
     * <p><b>It damages the HOST, not this box</b>, and the distinction is what makes a fade cheap. An
     * opacity is applied when this box is composited into whatever contains it — so what changed is the
     * host's picture, and this box's own is the same one it was. A window fading in over a still desktop
     * therefore paints its contents once and is re-composited at a new opacity every frame after, where
     * damaging itself would have repainted the whole window on every frame of the fade.</p>
     *
     * <p>It reaches a surface either way: damage folds up through {@link #innerRevision}, so if the host
     * is not itself a surface the nearest ancestor that is still hears about it — which is the case that
     * matters, since a descendant's opacity IS baked into the picture above it.</p>
     */
    public void setOpacity(@Nullable Float opacity) {
        if (Objects.equals(opacityOverride, opacity)) return;
        opacityOverride = opacity;
        reclassify();
        Box host = host();
        // No host is the root, which composites into the screen: there is nothing above to tell.
        (host != null ? host : this).requestRepaint();
    }

    public Transform transform() {
        if (transformOverride != null) return transformOverride;
        ComputedStyle style = node.computedStyle();
        if (untransformable(style)) return Transform.IDENTITY;
        if (style != transformStyle) {
            transformStyle = style;
            composed = Transform.composed(style);
        }
        return composed;
    }

    /** Whether CSS gives this box no transform: an inline box with content of its own that isn't a replaced element. */
    private boolean untransformable(ComputedStyle style) {
        InlineDisplay level = style.get(StylePropertyRegistry.INLINE_DISPLAY);
        if (level != InlineDisplay.INLINE && level != InlineDisplay.RUBY && level != InlineDisplay.RUBY_TEXT) return false;
        return (isInline() || inRuby()) && !hosted.isEmpty() && !(node instanceof Measurable measured && measured.replaced());
    }

    /** Whether it is in a ruby's columns, where no box is in a line of its own: {@code rb}, {@code rt}, their containers. */
    private boolean inRuby() {
        for (Box above = naturalHost; above != null; above = above.naturalHost) {
            InlineDisplay level = above.node.computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY);
            if (level == InlineDisplay.RUBY) return true;
            if (level != InlineDisplay.INLINE && level != InlineDisplay.RUBY_TEXT) return false;
        }
        return false;
    }

    private @Nullable ComputedStyle transformStyle;
    private Transform composed = Transform.IDENTITY;

    /** A compositor's transform, above the cascade's; {@code null} withdraws it. Layout-free. */
    public void setTransform(@Nullable Transform transform) {
        // An editor re-states its layers' scroll translate every frame; the same value is not a move.
        if (Objects.equals(transformOverride, transform)) return;
        transformOverride = transform;
        reclassify();
        tree.transformsChanged(this);
    }

    /**
     * The point a compositor's transform is applied about, or {@code null} for the cascade's.
     *
     * <p><b>It must be PINNED for a transform animation's whole life, and that is the whole reason
     * this exists rather than being read from the style.</b> {@code transform-origin} is not
     * interpolable, so a value re-resolved partway through a gesture changes what the SAME transform
     * means: the cascade-driven version of the window animations eased a maximise about the CENTRE
     * having computed it about the CORNER, which was reported as "chopped and flickering". Pinning it
     * beside the transform means the pair are withdrawn together and an origin cannot outlive the
     * animation that needed it.</p>
     *
     * <p>Resolved lengths, not a {@link LengthPercent}: a compositor knows the box it is animating.</p>
     */
    public void setTransformOrigin(@Nullable Float x, @Nullable Float y) {
        if (Objects.equals(transformOriginX, x) && Objects.equals(transformOriginY, y)) return;
        transformOriginX = x;
        transformOriginY = y;
        tree.transformsChanged(this);
    }

    /** @see #setTransformOrigin */
    @Nullable
    public Float transformOriginX() {
        return transformOriginX;
    }

    /** @see #setTransformOrigin */
    @Nullable
    public Float transformOriginY() {
        return transformOriginY;
    }

    private @Nullable Float transformOriginX;
    private @Nullable Float transformOriginY;

    /** Whether {@code visibility} or {@code pointer-events} lets the pointer through this box, not its children. */
    private boolean passesPointer() {
        ComputedStyle style = node.computedStyle();
        return style.get(StylePropertyRegistry.VISIBILITY) != Visibility.VISIBLE
                || style.get(StylePropertyRegistry.POINTER_EVENTS) == PointerEvents.NONE;
    }

    /** The node's {@code hit-test} attribute — off means this box AND everything it hosts is passed over. */
    public boolean hitTestable() {
        return node.get(Attribute.HIT_TEST);
    }

    /**
     * Whether this box is a SCROLL CONTAINER -- CSS's own predicate, which {@code hidden} satisfies
     * and {@code clip} does not.
     *
     * <p>That pair is the whole reason both values exist: {@code overflow: hidden} establishes a
     * container and {@code scrollTop} works on it, it simply shows no bars, while {@code clip} is the
     * value that genuinely refuses to scroll. {@link #clips()} answers a different question -- every
     * one of them but {@code visible} clips -- so a caller that wants "can this be scrolled" and asks
     * {@code clips()} gets a yes for {@code clip}.</p>
     */
    public boolean isScrollContainer() {
        return node.isScrollContainer();
    }

    /** Whether the USER may scroll it. {@code hidden} is a scroll container that only code moves. */
    public boolean allowsUserScrolling() {
        return node.allowsUserScrolling();
    }

    /** Whether the box clips what it hosts to its own border box. */
    public boolean clips() {
        // Either axis clips both: CSS computes the other `visible` to `auto`.
        ComputedStyle style = node.computedStyle();
        return style.get(StylePropertyRegistry.OVERFLOW_X) != Overflow.VISIBLE
                || style.get(StylePropertyRegistry.OVERFLOW_Y) != Overflow.VISIBLE
                || cutByCollapse || WebCompat.containsPaint(style);
    }

    /**
     * Where {@code overflow} cuts, as how far in from each edge of the border box: the border, so the padding box, or
     * under {@code overflow: clip} what {@code overflow-clip-margin} says, negative where it reaches outside.
     */
    FloatRect overflowEdges() {
        ComputedStyle style = node.computedStyle();
        OverflowClipMargin margin = style.get(StylePropertyRegistry.OVERFLOW_CLIP_MARGIN);
        Overflow x = style.get(StylePropertyRegistry.OVERFLOW_X), y = style.get(StylePropertyRegistry.OVERFLOW_Y);
        if (margin.equals(OverflowClipMargin.NONE) || x != Overflow.CLIP && x != Overflow.VISIBLE
                || y != Overflow.CLIP && y != Overflow.VISIBLE) {
            if (!hasScrollbars()) return border();
            FloatRect b = border();
            float wide = barWidth / zoom;
            boolean left = style.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL;
            return new FloatRect(b.left + (left ? wide : 0f), b.right + (left ? 0f : wide), b.top, b.bottom + barHeight / zoom);
        }
        float left = 0f, right = 0f, top = 0f, bottom = 0f;
        if (margin.box() != BoxOrigin.BORDER_BOX) {
            FloatRect b = border();
            left = b.left;
            right = b.right;
            top = b.top;
            bottom = b.bottom;
        }
        if (margin.box() == BoxOrigin.CONTENT_BOX) {
            FloatRect p = padding();
            left += p.left;
            right += p.right;
            top += p.top;
            bottom += p.bottom;
        }
        float out = margin.margin();
        return new FloatRect(left - out, right - out, top - out, bottom - out);
    }

    /** Whether a world point is where this clipping box still lets its contents be: its corners, or its clip margin. */
    private boolean insideOverflow(float worldX, float worldY) {
        FloatRect edges = overflowEdges();
        if (edges == border() || edges.equals(border())) return contains(worldX, worldY);
        Vector4f p = new Vector4f(worldX, worldY, 0f, 1f);
        if (!Transform2D.flat(worldToLocal.transform(p))) return false;
        return p.x >= edges.left && p.y >= edges.top && p.x < width() - edges.right && p.y < height() - edges.bottom;
    }

    /** How far up the tree a reveal may scroll — the web's {@code scrollIntoView({container})}. */
    public enum Reach {
        /** Every clipping ancestor, so the box ends up on screen. */
        ALL,
        /**
         * Only the nearest clipping ancestor: a list keeping its picked row in view, where scrolling the panel around
         * the list too would move what the pointer is over.
         */
        NEAREST
    }

    /**
     * Scrolls so that this box is at the top of its scroller, as far as there is something to scroll: a browser's
     * {@code scrollIntoView({block: "start"})}, and what a link to a part of a page does. At once, not eased.
     */
    public void scrollToStart() {
        scrollIntoView();
        Box scroller = placedIn();
        while (scroller != null && !scroller.isScrollContainer()) scroller = scroller.placedIn();
        if (scroller == null) return;
        tree.composeIfDirty();
        float top = originIn(this, scroller).y - ScrollSnap.margin(this, false, false) - scroller.border().top
                - ScrollSnap.padding(scroller, false, false);
        scroller.setScroll(scroller.scrollLeft(), scroller.scrollTop() + top);
    }

    /** {@link #scrollIntoView(Reach)} over every clipping ancestor. */
    public void scrollIntoView() {
        scrollIntoView(Reach.ALL);
    }

    /**
     * Scrolls clipping ancestors just far enough to reveal this box: all of them, or with {@link Reach#NEAREST} only
     * the first.
     *
     * <p>Instant, never eased: this is what a Tab press and a programmatic focus do, and easing it
     * would leave focus somewhere the user cannot see for the length of the animation.</p>
     *
     * <p>Walks innermost-outward tracking what it has already moved: scrolling an ancestor moves
     * this box relative to EVERY ancestor above it by the same amount, and none of them move, so one
     * running offset is exact and no re-composition is needed part way.</p>
     */
    public void scrollIntoView(Reach reach) {
        // COMPOSE FIRST, for the same reason `BoxTree.hitTest` does: the walk below reads
        // `worldX()/worldY()`, and a scroll is layout-free -- it marks the transforms dirty and
        // returns. So a reveal issued between a scroll and the next frame measured against the
        // positions the boxes had BEFORE that scroll and concluded there was nothing to reveal.
        // Free when nothing moved.
        tree.composeIfDirty();
        float shiftX = 0f, shiftY = 0f;
        // SCROLL CONTAINERS, as CSS's scrollIntoView: an `overflow: clip` box clips but never scrolls
        for (Box ancestor = placedIn(); ancestor != null; ancestor = ancestor.placedIn()) {
            if (!ancestor.isScrollContainer()) continue;
            if (reach == Reach.NEAREST && ancestor != nearestScroller()) break;
            // IN THE ANCESTOR'S OWN SPACE, its CSS pixels, where this box's size is converted from device pixels at the
            // ancestor's zoom. Comparing world positions, which are device pixels, against sizes revealed a box already
            // in view -- by exactly how far it sat from the ancestor, times the scale less one.
            // The view is inset by its scroll-padding, and this box outset by its scroll-margin
            FloatRect b = ancestor.border();
            float viewLeft = b.left + ScrollSnap.padding(ancestor, true, false);
            float viewTop = b.top + ScrollSnap.padding(ancestor, false, false);
            float viewRight = viewLeft + ScrollSnap.viewWidth(ancestor);
            float viewBottom = viewTop + ScrollSnap.viewHeight(ancestor);

            Vector2f origin = originIn(this, ancestor);
            float left = origin.x + shiftX - ScrollSnap.margin(this, true, false);
            float top = origin.y + shiftY - ScrollSnap.margin(this, false, false);
            float right = origin.x + shiftX + width / ancestor.zoom + ScrollSnap.margin(this, true, true);
            float bottom = origin.y + shiftY + height / ancestor.zoom + ScrollSnap.margin(this, false, true);

            float dx = 0f, dy = 0f;
            if (right > viewRight) dx = right - viewRight;
            if (left - dx < viewLeft) dx = left - viewLeft;    // a box taller than the view aligns to its start
            if (bottom > viewBottom) dy = bottom - viewBottom;
            if (top - dy < viewTop) dy = top - viewTop;
            if (dx == 0f && dy == 0f) continue;

            float beforeX = ancestor.scrollLeft(), beforeY = ancestor.scrollTop();
            ancestor.setScroll(beforeX + dx, beforeY + dy);
            shiftX -= ancestor.scrollLeft() - beforeX;
            shiftY -= ancestor.scrollTop() - beforeY;
        }
    }

    private @Nullable Box nearestScroller() {
        for (Box ancestor = placedIn(); ancestor != null; ancestor = ancestor.placedIn()) {
            if (ancestor.isScrollContainer()) return ancestor;
        }
        return null;
    }

    /** Says the layout under this box must be recomputed. The node's style calls it; so may a skin. */
    public void markLayoutDirty() {
        tree.markDirty(this);
    }

    // ── Hit-testing ──────────────────────────────────────────────────────────

    /**
     * The topmost hit-testable box at a world point, searching what this box hosts in reverse
     * paint order — so the last-painted box is found first, which is the engine's own rule that
     * paint order and hit order must agree. Walks the same matrices painting uses; needs no paint
     * to have happened.
     */
    public @Nullable Box hitTest(float worldX, float worldY) {
        return hitTest(worldX, worldY, box -> false);
    }

    /**
     * As {@link #hitTest(float, float)}, passing over every box {@code skip} admits — how INERTNESS
     * reaches hit-testing without the box tree having to know what inert means. An inert subtree
     * falls THROUGH to what is behind it: {@code pointer-events: none} passes the pointer over a
     * node, it does not punch a hole in the document.
     */
    public @Nullable Box hitTest(float worldX, float worldY, Predicate<Box> skip) {
        return search(worldX, worldY, skip, true);
    }

    /**
     * As {@link #hitTest(float, float, Predicate)}, but reaching <b>into</b> subtrees marked
     * {@code hit-test: false}.
     *
     * <p>What an editor asks. A UI builder turns hit-testing off on the artboard so the thing being
     * designed does not react to being designed — and then still has to know which element is under the
     * pointer. "What is there" and "what would take this click" are different questions, and only one of
     * them is what an editor means.</p>
     */
    public @Nullable Box pick(float worldX, float worldY, Predicate<Box> skip) {
        return search(worldX, worldY, skip, false);
    }

    /**
     * The topmost box at a world point in what this box paints, searched in exactly the reverse of the order it is
     * painted in, taking this box as the stacking context whether or not it is one. @see StackingOrder
     */
    private @Nullable Box search(float worldX, float worldY, Predicate<Box> skip, boolean respectHitTest) {
        if (layoutHidden) return null;
        return search(this, worldX, worldY, skip, respectHitTest, true);
    }

    /**
     * {@code box} and what it paints: as a stacking context, its lists and its normal flow in reverse paint order;
     * otherwise its normal flow alone, since its z-ordered descendants are searched from the context's lists.
     */
    private static @Nullable Box search(Box box, float worldX, float worldY, Predicate<Box> skip,
                                        boolean respectHitTest, boolean asContext) {
        if (respectHitTest && !box.hitTestable()) return null;
        // Turned away: nothing of a flat one is there, and of a 3D one only what faces the viewer
        boolean turned = box.turnedAway();
        if (turned && !box.preserves3d()) return null;
        boolean inside = box.contains(worldX, worldY);
        // WHEN THE BOX CLIPS, nothing it paints lies outside it -- the rectangle and, as the painter masks, the corners.
        if (!inside && box.clips() && !box.insideOverflow(worldX, worldY)) return null;
        // ...AND ITS clip-path, as the web's: what is cut away is neither drawn nor hit, the box or anything in it.
        if (!box.insideClipPath(worldX, worldY)) return null;
        Box hit = null;
        if (asContext) {
            StackingOrder order = box.stackingOrder();
            hit = searchLifted(order.top, box, worldX, worldY, skip, respectHitTest);
            if (hit == null) hit = searchLifted(order.positive, box, worldX, worldY, skip, respectHitTest);
            if (hit == null) hit = searchLifted(order.zero, box, worldX, worldY, skip, respectHitTest);
        }
        if (hit == null) {
            List<Box> flow = box.paintOrder();
            for (int i = flow.size() - 1; i >= 0 && hit == null; i--) {
                Box child = flow.get(i);
                if (child.isZOrdered()) continue;
                // As for the lists below: a long page is a thousand blocks, and one of them is under the pointer
                if (!child.inkContains(worldX, worldY) && !answersOutside(child, worldX, worldY)) continue;
                hit = search(child, worldX, worldY, skip, respectHitTest, false);
            }
        }
        if (hit == null && asContext) {
            hit = searchLifted(box.stackingOrder().negative, box, worldX, worldY, skip, respectHitTest);
        }
        if (hit != null) return hit;
        // SKIPPED means "not the answer", never "nor anything inside me". An inert node's children
        // are inert too when the reason is the ATTRIBUTE, so a subtree still falls through whole --
        // but when the reason is a MODAL, the one box the pointer may still reach is inside the box
        // that is blocked, and skipping wholesale would put the modal out of reach as well.
        // `hit-test` is the property that IS subtree-wide, and it is checked above.
        // A STACKING CONTAINER IS NOT A SURFACE. The top layer spans the viewport so that a promoted
        // element's percentages mean the screen, which makes it the largest box in the tree -- and a
        // full-size box that can be the answer to a hit test is this codebase's most-repeated failure:
        // it eats every click that lands on background, with nothing on screen to explain why.
        //
        // `hit-test: false` is not the alternative. It is subtree-wide by design and returns above
        // WITHOUT recursing, so it would make every popup, menu and dialog in the top layer unhittable.
        // The distinction wanted here is the one `skip` already draws a line under: not the answer,
        // and no statement at all about what is inside.
        if (box.stackingOnly) return null;
        // An area whose shape is not its box (an image map's) answers where the box missed
        if (respectHitTest && box.passesPointer()) return null;
        return !turned && (inside || box.node().hitsOutsideBox(worldX, worldY)) && !skip.test(box) ? box : null;
    }

    /**
     * Every box in what this box paints, in the order {@link #hitTest} tries them: what is painted last first, and a
     * box after everything it hosts. {@code descend} decides per box whether to visit what it hosts; the box itself is
     * passed to {@code visit} either way. Points are not consulted, nor hit-testing, clipping or {@code skip}: a caller
     * flattening the hit test applies those itself.
     *
     * <pre>{@code
     * List<Box> order = new ArrayList<>();
     * root.visitInHitOrder(box -> true, order::add);
     * }</pre>
     */
    public void visitInHitOrder(Predicate<Box> descend, Consumer<Box> visit) {
        visitInHitOrder(this, descend, visit, true);
    }

    private static void visitInHitOrder(Box box, Predicate<Box> descend, Consumer<Box> visit,
                                        boolean asContext) {
        if (descend.test(box)) {
            StackingOrder order = asContext ? box.stackingOrder() : null;
            if (order != null) {
                visitLifted(order.top, descend, visit);
                visitLifted(order.positive, descend, visit);
                visitLifted(order.zero, descend, visit);
            }
            List<Box> flow = box.paintOrder();
            for (int i = flow.size() - 1; i >= 0; i--) {
                Box child = flow.get(i);
                if (!child.isZOrdered()) visitInHitOrder(child, descend, visit, false);
            }
            if (order != null) visitLifted(order.negative, descend, visit);
        }
        visit.accept(box);
    }

    private static void visitLifted(List<Box> lifted, Predicate<Box> descend, Consumer<Box> visit) {
        for (int i = lifted.size() - 1; i >= 0; i--) {
            Box box = lifted.get(i);
            visitInHitOrder(box, descend, visit, box.isStackingContext());
        }
    }

    /** Whether this box is only a stacking container and never the answer to a hit test: the top layer. */
    public boolean isStackingOnly() {
        return stackingOnly;
    }

    /** Whether {@code box}, or anything in it, answers for a point that is in nobody's box. */
    private static boolean answersOutside(Box box, float worldX, float worldY) {
        if (box.node().hitsOutsideBox(worldX, worldY)) return true;
        for (int i = 0; i < box.hosted.size(); i++) if (answersOutside(box.hosted.get(i), worldX, worldY)) return true;
        return false;
    }

    /** One of a context's lists, last painted first. */
    private static @Nullable Box searchLifted(List<Box> lifted, Box context, float worldX, float worldY,
                                              Predicate<Box> skip, boolean respectHitTest) {
        for (int i = lifted.size() - 1; i >= 0; i--) {
            Box box = lifted.get(i);
            // NOTHING IT PAINTS IS THERE: its ink holds every box it could answer with, and a context lists every
            // realised row of every virtualised list, so this is what keeps a pointer move from walking them all.
            // An area outside its box (an image map's) answers for itself: its ink is only its box's
            if (!box.inkContains(worldX, worldY) && !box.node().hitsOutsideBox(worldX, worldY)) continue;
            if (!reachable(box, context, worldX, worldY, respectHitTest)) continue;
            Box hit = search(box, worldX, worldY, skip, respectHitTest, box.isStackingContext());
            if (hit != null) return hit;
        }
        return null;
    }

    /**
     * Whether a box lifted into {@code context}'s lists can be hit at the point through the boxes between them: none
     * has hit-testing off, and every one that clips holds the point. They are not walked on the way to it, so what
     * they would have refused is refused here.
     */
    private static boolean reachable(Box lifted, Box context, float worldX, float worldY, boolean respectHitTest) {
        Box escaping = lifted.fixedIn;
        for (Box between = lifted.host(); between != null && between != context; between = between.host()) {
            if (respectHitTest && !between.hitTestable()) return false;
            if (between == escaping) escaping = null;
            if (escaping == null) {
                if (between.clips() && !between.insideOverflow(worldX, worldY)) return false;
                if (!between.insideClipPath(worldX, worldY)) return false;
            }
            if (between.fixedIn != null) escaping = between.fixedIn;
        }
        return true;
    }

    /**
     * Whether the world point falls on this box: inside its border box and, as Blink's
     * {@code LayoutBox::HitTestClippedOutByBorder} has it, inside its rounded corners.
     */
    private boolean contains(float worldX, float worldY) {
        Vector4f p = new Vector4f(worldX, worldY, 0f, 1f);
        if (!Transform2D.flat(worldToLocal.transform(p))) return false;
        if (p.x < 0f || p.y < 0f || p.x >= width() || p.y >= height()) return false;
        if (fragments != null) return onALine(p.x * zoom, p.y * zoom);
        return insideCorners(p.x, p.y);
    }

    private boolean onALine(float x, float y) {
        for (int i = 0; i < fragments.length; i += 4) {
            if (x >= fragments[i] && y >= fragments[i + 1] && x < fragments[i] + fragments[i + 2]
                    && y < fragments[i + 1] + fragments[i + 3]) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether a world point is inside this box's {@code clip-path}, its rounded corners included; true with none. The
     * rect is the painter's, resolved by the same call that clips the drawing.
     */
    private boolean insideClipPath(float worldX, float worldY) {
        ClipPath clip = node.computedStyle().get(StylePropertyRegistry.CLIP_PATH);
        if (clip == null || clip.isNone() && clip.reference() == null) return true;
        Vector4f p = new Vector4f(worldX, worldY, 0f, 1f);
        if (!Transform2D.flat(worldToLocal.transform(p))) return false;
        return insideShape(clip, p.x, p.y);
    }

    private boolean insideShape(ClipPath clip, float x, float y) {
        if (clip.reference() != null) {
            BoxReference reference = BoxReference.named(node, clip.reference());
            CgVectorPath outline = reference == null ? null : reference.clip(width(), height());
            return outline == null || SvgPaths.contains(SvgPaths.flatten(outline), x, y, outline.fillRule());
        }
        ClipPath.Outlines outlines = ClipGeometry.outlines(clip, this);
        if (outlines != null) return outlines.contains(x, y);
        ClipGeometry.rect(clip, this, tree.hitClipPath);
        return ClipGeometry.inside(tree.hitClipPath, x, y);
    }

    /**
     * Whether {@code (x, y)} — in this box's own space, already inside its rectangle — is inside its rounded corners.
     *
     * <p>The radii are the PAINTER's, resolved by the same call that draws them, so what a pointer lands on and what
     * a person sees cannot differ: percentages against this box's own size, and CSS's one scale factor where two
     * radii on a side add up past it.</p>
     */
    private boolean insideCorners(float x, float y) {
        float width = width(), height = height();
        BorderShape shape = node.computedStyle().get(StylePropertyRegistry.BORDER_SHAPE);
        if (!shape.isNone()) return insideShape(shape.outer(), x, y);
        BoxPainter.Radii r = BoxPainter.radiiOf(node.computedStyle(), width, height, tree.hitRadii);
        if (r.isZero()) return true;
        return !outsideCorner(x, y, r.rxTL, r.ryTL, r.shapeTL)
                && !outsideCorner(width - x, y, r.rxTR, r.ryTR, r.shapeTR)
                && !outsideCorner(width - x, height - y, r.rxBR, r.ryBR, r.shapeBR)
                && !outsideCorner(x, height - y, r.rxBL, r.ryBL, r.shapeBL);
    }

    /** {@link #insideCorners(float, float)} over radii already resolved, {@code rx, ry} from the top left clockwise. */
    static boolean insideCorners(float x, float y, float width, float height, float[] r, CornerShape[] shapes) {
        return !outsideCorner(x, y, r[0], r[1], shapes[0])
                && !outsideCorner(width - x, y, r[2], r[3], shapes[1])
                && !outsideCorner(width - x, height - y, r[4], r[5], shapes[2])
                && !outsideCorner(x, height - y, r[6], r[7], shapes[3]);
    }

    /** Where this box takes the pointer, frozen for a reader that may not touch the tree. */
    public HitShape hitShape() {
        float width = width(), height = height();
        BoxPainter.Radii r = BoxPainter.radiiOf(node.computedStyle(), width, height, tree.hitRadii);
        float[] radii = {r.rxTL, r.ryTL, r.rxTR, r.ryTR, r.rxBR, r.ryBR, r.rxBL, r.ryBL};
        CornerShape[] shapes = {r.shapeTL, r.shapeTR, r.shapeBR, r.shapeBL};
        BorderShape shape = node.computedStyle().get(StylePropertyRegistry.BORDER_SHAPE);
        ClipPath.Outlines outlines = null;
        float[] rect = null;
        if (!shape.isNone()) {
            outlines = ClipGeometry.outlines(shape.outer(), this);
            if (outlines == null) {
                rect = new float[ClipGeometry.RECT];
                ClipGeometry.rect(shape.outer(), this, rect);
            }
        }
        return new HitShape(worldToLocal, width, height, radii, shapes, outlines, rect);
    }

    /**
     * Whether a point {@code (dx, dy)} in from one corner falls outside that corner's curve.
     *
     * <p>Only the {@code rx} by {@code ry} square at the corner is curved at all; inside it the point is measured
     * against the quarter ellipse centred where the curve meets both edges.</p>
     */
    private static boolean outsideCorner(float dx, float dy, float rx, float ry, CornerShape shape) {
        if (rx <= 0f || ry <= 0f || dx >= rx || dy >= ry) return false;
        if (!shape.equals(CornerShape.ROUND)) return !shape.contains(dx / rx, dy / ry);
        float nx = (rx - dx) / rx;
        float ny = (ry - dy) / ry;
        return nx * nx + ny * ny > 1f;
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    @Override
    public String toString() {
        return (mirror ? "Box(mirror " : "Box(") + node + " " + x + "," + y + " " + width + "x" + height + ")";
    }
}
