package com.crystalgui.widget.svg;

import com.crystalgui.ui.service.SelectableText;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgraphics.svg.anim.SvgAnimation;
import com.crystalgraphics.svg.element.SvgUse;
import java.util.Map;
import java.util.IdentityHashMap;
import org.joml.Matrix4f;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.ClipboardCommands;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgraphics.platform.input.CgMouseCodes;
import org.joml.Vector2f;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgraphics.api.paint.CgPaint;
import com.crystalgraphics.api.vector.CgStroke;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgraphics.svg.element.SvgStyleNode;
import org.joml.Vector3f;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.FrameScheduler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.mc.CgReloadable;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.element.SvgForeignObject;
import com.crystalgraphics.svg.SvgGeometry;
import com.crystalgraphics.svg.SvgInfo;
import com.crystalgraphics.svg.element.SvgGroup;
import com.crystalgraphics.svg.render.SvgHit;
import com.crystalgraphics.svg.SvgListener;
import com.crystalgraphics.svg.SvgLog;
import com.crystalgraphics.svg.SvgNode;
import com.crystalgraphics.svg.paint.SvgMarker;
import com.crystalgraphics.svg.paint.SvgPattern;
import com.crystalgraphics.svg.render.SvgPainter;
import com.crystalgraphics.svg.element.SvgSymbol;
import com.crystalgraphics.svg.element.SvgViewport;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.overlay.Tooltip;
import dev.vfyjxf.taffy.geometry.FloatRect;

/**
 * {@code <svg>}: a picture of shapes, drawn in a coordinate system of its own and scaled into its box. It is an element
 * like any other (give it a size, a margin, a class), and what is inside it is the engine's {@link SvgNode}s ({@code com.crystalgraphics.svg}), each standing in the document as an
 * element ({@link #element}) the cascade styles.
 *
 * <pre>{@code
 * SvgElement spinner = new SvgElement().viewBox(0, 0, 100, 100).addClass("spinner");
 * spinner.append(SvgShape.circle(50, 50, 40).addClass("track"));   // the engine's nodes, styled by the cascade
 * parent.append(spinner);
 *
 * parent.append(new SvgElement("mymod:textures/gui/potion.svg"));   // or a file
 *
 * .spinner { width: 48px; height: 48px; }
 * .track   { fill-color: transparent; stroke-color: #8cf; stroke-width: 8px; stroke-dasharray: 60 190; }
 * }</pre>
 *
 * <ul>
 *   <li>Without a {@code width} and {@code height} it is as big as its {@code viewBox}, or 300 by 150.</li>
 *   <li>With one side set, the other follows the {@code viewBox}'s shape.</li>
 *   <li>{@code preserveAspectRatio} says where a {@code viewBox} of another shape sits ({@code xMidYMid meet}, the web's
 *       initial) and whether it is fitted inside or covers the box ({@code slice}).</li>
 *   <li>A {@code <title>} is the tooltip of what it is in.</li>
 *   <li>What spills past the box is cut, as the web does for an {@code svg} that is not the root of a page.</li>
 *   <li>With no {@code viewBox}, one unit is one pixel, from the box's top-left.</li>
 * </ul>
 */
public final class SvgElement extends UIElement implements Measurable, DataProvider, SelectableText {

    public static final Name NAME = Name.of("svg");

    private static final float DEFAULT_WIDTH = 300f, DEFAULT_HEIGHT = 150f;
    /** The tags that are in the {@code svg} namespace, since the UI has a type of the same name. */
    private static final Set<String> SVG_NAMESPACED = Set.of("image", "text", "tspan");

    private final SvgDocument document;
    private final Hear hear = new Hear();
    private final FrameScheduler.StoppingHook clock = this::tickClock;
    private final FrameScheduler.StoppingHook fit = this::fitForeignObjects;

    public SvgElement() {
        this(new SvgDocument());
    }

    /**
     * The drawing in an {@code .svg} file, its shapes in it for selectors and Java to reach. A file that is missing or is
     * not SVG gives an empty {@code svg}, with a warning naming it.
     *
     * <pre>{@code
     * SvgElement potion = new SvgElement("mymod:textures/gui/potion.svg");
     * panel.append(potion.addClass("reward"));
     *
     * .reward       { width: 96px; height: 96px; }
     * .reward .glow { opacity: 0.35; }              // the file's <circle class="glow">
     * }</pre>
     *
     * <ul>
     *   <li>Saved while the game runs from the mod's sources, the file is read again ({@link SvgDocument#reload}): its new
     *       shapes take the old ones' place, and what Java appended stays. {@link #onClick} by id still hears; a shape kept
     *       from {@link #find} is no longer in the drawing.</li>
     *   <li>A drawing nothing has to reach into is cheaper as a picture: {@code url()}, or {@code UIImage}.</li>
     * </ul>
     *
     * @param path as {@code url()} takes: {@code mymod:textures/gui/potion.svg}
     */
    public SvgElement(String path) {
        this(SvgDocument.loadOrEmpty(Objects.requireNonNull(path, "path"), CascadeSvgSource.INSTANCE));
        CgAssetReloader.track(saved, document.files());
        FROM_FILES.add(this);
    }

    /** Those made from a file, for a resource reload. */
    private static final Set<SvgElement> FROM_FILES = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Reads again each one whose file now says something else: what a resource reload calls. Render thread. */
    public static void reloadFiles() {
        List<SvgElement> all;
        synchronized (FROM_FILES) {
            all = new ArrayList<>(FROM_FILES);
        }
        for (SvgElement each : all) each.saved();
    }

    /** What the reloader holds, weakly, so this field keeps it. */
    private final CgReloadable saved = this::saved;
    /** The file was saved and is not read again yet. */
    private volatile boolean stale;
    /** While the file's new nodes take the old ones' place. */
    private boolean rereading;

    /** On the render thread: the document this is in reads the file on its own, now or when this joins one. */
    private void saved() {
        stale = true;
        UIDocument ui = document();
        if (ui != null) ui.post(this::readAgain);
    }

    private void readAgain() {
        if (!stale) return;
        stale = false;
        built = false;
        rereading = true;
        boolean changed = document.reload();
        rereading = false;
        built = true;
        CgAssetReloader.track(saved, document.files());
        if (!changed) return;
        copyUses();
        Box box = box();
        if (box != null) box.markLayoutDirty();
        repaint();
    }

    /** Over a document already read, which it takes as its own. */
    SvgElement(SvgDocument document) {
        super(NAME);
        this.document = document;
        document.source(CascadeSvgSource.INSTANCE);
        document.listener(hear);
        selection = new SvgSelection(document);
        events.getGroup(MouseEvent.Down.class).attachListener((el, event) -> pressText(event), false, true);
        built = true;
        copyUses();
    }

    /** Set once the tree read has been taken, after which a change to it copies again. */
    private boolean built;

    /** The node's own twin and every {@code use}'s copy of it. */
    private List<UIElement> styled(SvgNode node) {
        UIElement own = element(node);
        if (own == null) return List.of();
        if (!(own instanceof SvgTwin twin) || twin.copies == null) return List.of(own);
        List<UIElement> all = new ArrayList<>(twin.copies);
        all.add(own);
        return all;
    }

    /**
     * Gives each {@code use} its own copy of what it names, in a shadow tree: there a selector's ancestors end at the
     * copied element, as in a browser. The painter styles the instance from the copy.
     */
    private void copyUses() {
        List<SvgUse> uses = new ArrayList<>();
        forget(document, uses);
        for (SvgUse use : uses) {
            if (element(use) instanceof SvgTwin twin) copy(twin, use, new ArrayList<>());
        }
    }

    private void forget(SvgNode node, List<SvgUse> uses) {
        if (node.host() instanceof SvgTwin twin) twin.copies = null;
        if (node instanceof SvgUse use) uses.add(use);
        for (SvgNode child : node.children()) forget(child, uses);
    }

    /** {@code use}'s copy in {@code twin}'s shadow tree; {@code inside} is what is being copied, to stop a cycle. */
    private void copy(SvgTwin twin, SvgUse use, List<SvgNode> inside) {
        ShadowRoot shadow = twin.shadowRoot();
        if (shadow != null) {
            for (UIElement child : new ArrayList<>(shadow.children())) shadow.remove(child);
        }
        twin.drawn = null;
        SvgNode target = document.find(use.href());
        if (target == null || target == document || target.document() != document || inside.contains(target)) return;
        for (SvgNode n = use; n != null; n = n.parent()) if (n == target) return;
        if (shadow == null) shadow = twin.attachShadow();
        twin.drawn = new IdentityHashMap<>();
        inside.add(target);
        copyNode(target, shadow, twin.drawn, inside);
        inside.remove(inside.size() - 1);
    }

    /** Whether what overflows {@code node} is cut unless the author says otherwise: a viewport, or a tile. */
    private static boolean clipsOverflow(SvgNode node) {
        return node instanceof SvgViewport || node instanceof SvgSymbol || node instanceof SvgMarker || node instanceof SvgPattern;
    }

    private void copyNode(SvgNode node, UINode parent, Map<SvgNode, SvgTwin> drawn, List<SvgNode> inside) {
        // Only what is styled: an animation reaches copies through its property, and a sheet installs once
        if (!(node.host() instanceof SvgTwin own) || node instanceof SvgAnimation || node instanceof SvgInfo) return;
        SvgTwin copy = new SvgTwin(nameOf(node.tag()));
        copy.copy = true;
        copy.bind(node, this);
        copy.setId(node.id());
        if (!node.lang().isEmpty()) copy.set(Attribute.LANG, node.lang());
        for (String each : node.classes()) copy.addClass(each);
        if (clipsOverflow(node)) {
            CascadeDeclarations.presentation(copy, "overflow", "hidden");
        }
        CascadeDeclarations.apply(copy, node);
        parent.append(copy);
        drawn.put(node, copy);
        if (own.copies == null) own.copies = new ArrayList<>(2);
        own.copies.add(copy);
        if (node instanceof SvgUse nested) copy(copy, nested, inside);
        for (SvgNode child : node.children()) copyNode(child, copy, drawn, inside);
    }

    private final SvgSelection selection;

    /** The text a player has selected in this {@code svg}, a line for each {@code text}; empty for none. */
    public String selectedText() {
        return selection.text();
    }

    /**
     * Selects {@code count} characters of {@code text}, a {@code text} of this {@code svg}, from its {@code from}th: what
     * {@code selectSubString} does on the web.
     *
     * <pre>{@code
     * svg.selectSubString(title, 0, 5);
     * }</pre>
     */
    public SvgElement selectSubString(SvgText text, int from, int count) {
        int at = selection.offsetOf(text, from);
        if (at < 0) return this;
        int to = at + Math.max(0, count);
        UIDocument ui = document();
        if (ui != null) ui.selection().set(this, at, this, to);
        else showSelection(at, to);
        return this;
    }

    /** Selects nothing. */
    public SvgElement deselectAll() {
        UIDocument ui = document();
        if (ui != null && ui.selection().startsIn(this)) ui.selection().clear();
        else showSelection(0, 0);
        return this;
    }

    /** A press on a character begins a selection, unless {@code user-select} says otherwise. */
    private void pressText(MouseEvent.Down event) {
        if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
        Box box = box();
        Vector2f local = toLocal(event.getPosition().x(), event.getPosition().y());
        SvgNode hit = box == null ? null : hitAt(box, local.x, local.y);
        if (!(hit instanceof SvgText) || !(hit.host() instanceof UIElement element)) return;
        UIDocument ui = document();
        UserSelect select = element.computedStyle().get(StylePropertyRegistry.USER_SELECT);
        if (ui != null && select != UserSelect.NONE) ui.selection().press(this, event);
    }

    @Override
    public boolean selectsText() {
        // An svg's text is selectable unless it says not, as on the web
        return computedStyle().get(StylePropertyRegistry.USER_SELECT) != UserSelect.NONE && selection.length() > 0;
    }

    @Override
    public int textLength() {
        return selection.length();
    }

    @Override
    public int caretAt(float surfaceX, float surfaceY) {
        Box box = box();
        if (box == null) return 0;
        Vector2f local = toLocal(surfaceX, surfaceY);
        float[] at = inViewBox(box, local.x, local.y);
        return selection.caretAt(at[0], at[1]);
    }

    @Override
    public String textBetween(int from, int to) {
        return selection.between(from, to);
    }

    @Override
    public void showSelection(int from, int to) {
        selection.show(from, to);
        repaint();
    }

    @Override
    public int[] wordAt(int offset) {
        return selection.wordAt(offset);
    }

    /**
     * The matrix taking {@code node}'s own units to the screen's: {@code getScreenCTM}. Null before this is laid out.
     *
     * <pre>{@code
     * Vector3f at = svg.screenCTM(marker).transformPosition(new Vector3f(x, y, 0f));
     * }</pre>
     */
    @Nullable
    public Matrix4f screenCTM(SvgNode node) {
        Box box = box();
        if (box == null) return null;
        FloatRect border = box.border(), padding = box.padding();
        float[] fit = fitted(box.contentBoxWidth(), box.contentBoxHeight(), border.left + padding.left, border.top + padding.top);
        return new Matrix4f(box.localToWorld()).translate(fit[0], fit[1], 0f).scale(fit[2], fit[3], 1f).mul(SvgGeometry.ctm(node));
    }

    /** A point in this element's space as one in the viewBox's units. */
    private float[] inViewBox(Box box, float x, float y) {
        FloatRect border = box.border(), padding = box.padding();
        float[] fit = fitted(box.contentBoxWidth(), box.contentBoxHeight(), 0f, 0f);
        return new float[] {(x - border.left - padding.left - fit[0]) / fit[2], (y - border.top - padding.top - fit[1]) / fit[3]};
    }

    /** The {@code viewBox} fitted into a content box at {@code left, top}: translation, then scale. */
    private float[] fitted(float width, float height, float left, float top) {
        float[] vb = document.viewBox();
        return document.panned(vb == null ? new float[] {left, top, 1f, 1f}
                : SvgPainter.fit(vb[0], vb[1], vb[2], vb[3], document.aspect(), left, top, width, height), left, top);
    }

    @Nullable
    private SvgNode hitAt(Box box, float x, float y) {
        FloatRect border = box.border(), padding = box.padding();
        return SvgHit.shapeAt(document, x - border.left - padding.left, y - border.top - padding.top,
                box.contentBoxWidth(), box.contentBoxHeight());
    }

    @Override
    public Object getData(DataKey<?> key) {
        UIDocument ui = document();
        return key == UiDataKeys.CLIPBOARD && ui != null && ui.selection().startsIn(this) ? ui.selection().clipboard() : null;
    }

    @Override
    protected void registerCommands(Commands registry) {
        ClipboardCommands.register();
    }

    /**
     * The {@code svg} that {@code text} holds, its shapes in it, or null (with a warning) where it is not SVG. For a file,
     * {@link #SvgElement(String)} takes its path.
     *
     * <pre>{@code
     * SvgElement icon = SvgElement.parse("<svg viewBox='0 0 24 24'><path d='M3 12 L10 19 L21 5' stroke='gold'/></svg>");
     * }</pre>
     *
     * Attributes that are style become presentation attributes, so a sheet's rule beats them; elements this engine
     * has not got yet are skipped, each named once in a warning.
     */
    @Nullable
    public static SvgElement parse(String text) {
        SvgDocument parsed = SvgDocument.parse(text, CascadeSvgSource.INSTANCE);
        return parsed == null ? null : new SvgElement(parsed);
    }

    /** The engine's document this element shows: the root of the nodes. */
    public SvgDocument svgDocument() {
        return document;
    }

    /** Appends {@code node} to the document, after the last one. */
    public SvgElement append(SvgNode node) {
        document.append(node);
        return this;
    }

    /** Takes {@code node} out of the drawing, from the {@code svg} itself or whichever group it is in. */
    public SvgElement remove(SvgNode node) {
        SvgNode parent = node.document() == document ? node.parent() : null;
        if (parent != null) parent.remove(node);
        return this;
    }

    /** The element that stands for {@code node} in this document: what selectors match and the cascade styles. */
    @Nullable
    public UIElement element(SvgNode node) {
        return node.host() instanceof UIElement element ? element : null;
    }

    /** {@code viewBox="x y w h"}: the part of the picture's coordinates shown in the box. Nothing for a zero size. */
    public SvgElement viewBox(float x, float y, float width, float height) {
        document.viewBox(x, y, width, height);
        return this;
    }

    /** {@code preserveAspectRatio}: {@code none}, or an alignment and {@code meet} or {@code slice}. */
    public SvgElement preserveAspectRatio(String value) {
        document.preserveAspectRatio(value);
        return this;
    }

    /** Seconds of the {@code svg}'s own animation clock: what animations' times are measured on. */
    public float currentTime() {
        return document.currentTime();
    }

    /** Moves the animation clock to {@code seconds}; every animation shows what it gives then. */
    public SvgElement setCurrentTime(float seconds) {
        document.setCurrentTime(seconds);
        return this;
    }

    /** Stops the animation clock until {@link #unpauseAnimations}. */
    public SvgElement pauseAnimations() {
        document.pauseAnimations();
        return this;
    }

    public SvgElement unpauseAnimations() {
        document.unpauseAnimations();
        wakeClock();
        return this;
    }

    /** The node of this {@code svg} whose id is {@code id}, or null. */
    @Nullable
    public SvgNode find(String id) {
        return document.find(id);
    }

    /** Starts the clock where an animation was added; it stops by itself when the {@code svg} has none. */
    private void wakeClock() {
        UIDocument ui = document();
        if (ui != null) ui.scheduler().everyIfAbsent(this, clock);
    }

    private void tickClock(float delta, Connection self) {
        { if (!(document.advance(delta) > 0)) self.disconnect(); return; }
    }

    @Override
    protected void connected() {
        super.connected();
        wakeClock();
        UIDocument ui = document();
        if (stale && ui != null) ui.post(this::readAgain);
        if (ui != null && foreign > 0) ui.scheduler().afterLayoutIfAbsent(this, fit);
    }

    /** After each layout: the foreign objects scaled and moved as the viewBox is fitted. */
    private void fitForeignObjects(float delta, Connection self) {
        Box box = box();
        if (box != null) fitForeignObjects(document, box.contentBoxWidth(), box.contentBoxHeight());
        { if (!(foreign > 0)) self.disconnect(); return; }
    }

    private void fitForeignObjects(SvgNode from, float width, float height) {
        for (SvgNode child : from.children()) {
            if (child instanceof SvgForeignObject && child.host() instanceof SvgForeignObjectElement element) {
                float[] f = fitted(width, height, 0f, 0f);
                element.fitTo(f[0], f[1], f[2], f[3]);
            } else if (child instanceof SvgGroup) {
                fitForeignObjects(child, width, height);
            }
        }
    }

    /** Its size is its own, from its {@code viewBox}, whatever a {@code foreignObject} in it holds. */
    @Override
    public boolean replaced() {
        return true;
    }

    @Override
    public Size measure(Constraints constraints) {
        float[] vb = document.viewBox();
        float w = vb == null ? DEFAULT_WIDTH : vb[2], h = vb == null ? DEFAULT_HEIGHT : vb[3];
        if (constraints.hasKnownWidth() && !constraints.hasKnownHeight() && vb != null) {
            return new Size(constraints.knownWidth(), constraints.knownWidth() * h / w);
        }
        if (constraints.hasKnownHeight() && !constraints.hasKnownWidth() && vb != null) {
            return new Size(constraints.knownHeight() * w / h, constraints.knownHeight());
        }
        return new Size(w, h);
    }

    /** The shape under the point, or this {@code svg} where none is: what hover, press and click are aimed at. */
    @Override
    public UIElement refineHit(float worldX, float worldY) {
        Box box = box();
        if (box == null) return this;
        Vector3f local = box.worldToLocal().transformPosition(new Vector3f(worldX, worldY, 0f));
        SvgNode shape = hitAt(box, local.x, local.y);
        return shape != null && shape.host() instanceof UIElement element ? element : this;
    }

    /** Under {@code overflow: visible} a shape, its stroke or its shadow reaches wherever it was drawn. */
    @Override
    public InkOverflow inkOverflow() {
        Box box = box();
        return box == null || box.clips() ? InkOverflow.NONE : InkOverflow.UNBOUNDED;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.contentBoxWidth(), height = box.contentBoxHeight();
        if (width <= 0f || height <= 0f) return;
        FloatRect border = box.border(), padding = box.padding();
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            if (box.clips()) canvas.clip(border.left + padding.left, border.top + padding.top, width, height);
            SvgPainter painter = new SvgPainter(canvas, document);
            if (!selection.isEmpty()) {
                int color = computedStyle().get(StylePropertyRegistry.SELECTION_COLOR);
                painter.underText(text -> selection.paint(canvas, text, color));
            }
            painter.paint(border.left + padding.left, border.top + padding.top, width, height);
            if (!focusable.isEmpty()) paintFocus(canvas, border.left + padding.left, border.top + padding.top, width, height);
        } finally {
            canvas.restore();
        }
    }

    /** What the shapes of an {@code svg} that changes while its box does not tell it: the picture is kept per change. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    /** The element for {@code node}: a foreign object and a style sheet have kinds of their own. */
    private UIElement twinFor(SvgNode node) {
        if (node instanceof SvgForeignObject object) {
            return new SvgForeignObjectElement().at(object.x(), object.y(), object.width(), object.height());
        }
        if (node instanceof SvgStyleNode style) return new SvgStyleElement(style.applied());
        return new SvgTwin(nameOf(node.tag()));
    }

    /** A tag's name as selectors know it. */
    static Name nameOf(String tag) {
        return SVG_NAMESPACED.contains(tag) ? Name.of("svg", tag) : Name.of(tag.toLowerCase(Locale.ROOT));
    }

    /** Shows the {@code <title>} of what the pointer is on; made with the first title. */
    @Nullable
    private Tooltip titles;

    /** The {@code <title>} of {@code node}, or of the nearest one above it that has one; empty for none. */
    private static String titleOf(@Nullable SvgNode node) {
        for (SvgNode n = node; n != null; n = n.parent()) {
            for (SvgNode child : n.children()) {
                if (child instanceof SvgInfo info && "title".equals(info.tag())) return info.text().strip();
            }
        }
        return "";
    }

    @Nullable
    private Consumer<String> linkHandler;
    private final List<SvgNode> focusable = new ArrayList<>();
    /** How many foreign objects the document holds. */
    private int foreign;

    /** What {@link #onClick} was given, by id or by node. */
    private final Map<Object, List<Runnable>> clicks = new HashMap<>();

    /**
     * Runs {@code action} when a player clicks the shape or group whose id is {@code id}, or anything in it: the left
     * button pressed and let go on the same shape, or Enter or Space while it has focus.
     *
     * <pre>{@code
     * SvgElement map = new SvgElement("mymod:textures/gui/map.svg");
     * map.onClick("wood", () -> title.setText("The Whispering Wood"))
     *    .onClick("hills", () -> title.setText("The Copper Hills"));
     * }</pre>
     *
     * A shape is clicked where it is painted: one with {@code fill: none} has no middle, unless {@code pointer-events}
     * says so. An id nothing has yet is warned about, and answers once a shape has it.
     */
    public SvgElement onClick(String id, Runnable action) {
        if (find(id) == null) SvgLog.warn("svg: onClick(\"{}\"): nothing in the drawing has that id", id);
        return listen(id, action);
    }

    /**
     * As {@link #onClick(String, Runnable)}, for a shape made in Java.
     *
     * <pre>{@code
     * SvgShape dot = SvgShape.circle(60, 60, 20);
     * picture.append(dot).onClick(dot, () -> count.setText("Clicked"));
     * }</pre>
     */
    public SvgElement onClick(SvgNode shape, Runnable action) {
        return listen(shape, action);
    }

    private SvgElement listen(Object to, Runnable action) {
        clicks.computeIfAbsent(Objects.requireNonNull(to), key -> new ArrayList<>(1)).add(Objects.requireNonNull(action, "action"));
        return this;
    }

    private void clicked(@Nullable Object what) {
        List<Runnable> actions = clicks.get(what);
        if (actions != null) for (Runnable action : new ArrayList<>(actions)) action.run();
    }

    /** As a {@code Button}'s press, and a browser's {@code click}: the left button, let go where it went down. */
    private static boolean isClick(MouseEvent.Up event) {
        return event.getButtonId() == CgMouseCodes.LEFT_BUTTON && event.isWasPressTarget();
    }

    /**
     * Sets what happens when an {@code <a>} (or anything inside one) is clicked: {@code handler} gets its {@code href}.
     * Nothing happens by default.
     *
     * <pre>{@code
     * svg.onLink(href -> openPage(href));
     * }</pre>
     */
    public SvgElement onLink(@Nullable Consumer<String> handler) {
        linkHandler = handler;
        return this;
    }

    /**
     * As {@link #onLink}, with the {@code <a>} itself: its {@code target}, {@code rel} and {@code download}.
     *
     * <pre>{@code
     * svg.onLinkNode(a -> open(a.href(), a.target()));
     * }</pre>
     */
    public SvgElement onLinkNode(@Nullable Consumer<SvgGroup> handler) {
        linkNodeHandler = handler;
        return this;
    }

    @Nullable
    private Consumer<SvgGroup> linkNodeHandler;

    /**
     * Pointer events on a node reach the picture's SMIL as the events of its id ({@code begin="button.click"}), and a click
     * on an {@code <a>} reaches {@link #onLink}; a node with {@code tabindex} can take focus.
     */
    private void wire(SvgNode node, UIElement element) {
        if (element != this) {
            element.events.getGroup(MouseEvent.Enter.class).attachListener((el, event) -> {
                if (titles != null) titles.setText(titleOf(node));
            }, false, true);
            element.events.getGroup(MouseEvent.Leave.class).attachListener((el, event) -> {
                if (titles != null) titles.setText(titleOf(node.parent()));
            }, false, true);
        }
        // The id is read at the event: one given after the node joined answers too
        if (element != this) {
            element.events.getGroup(MouseEvent.Down.class).attachListener((el, event) -> smilEvent(node, "mousedown"), false, true);
            element.events.getGroup(MouseEvent.Up.class).attachListener((el, event) -> {
                smilEvent(node, "mouseup");
                if (isClick(event)) smilEvent(node, "click");
            }, false, true);
            element.events.getGroup(MouseEvent.Enter.class).attachListener((el, event) -> smilEvent(node, "mouseover"), false, true);
            element.events.getGroup(MouseEvent.Leave.class).attachListener((el, event) -> smilEvent(node, "mouseout"), false, true);
        }
        element.events.getGroup(MouseEvent.Up.class).attachListener((el, event) -> {
            if (!isClick(event)) return;
            clicked(node);
            if (!node.id().isEmpty()) clicked(node.id());
        }, false, true);
        if (node instanceof SvgGroup link && !link.href().isEmpty()) {
            element.events.getGroup(MouseEvent.Up.class).attachListener((el, event) -> {
                if (!isClick(event)) return;
                if (linkHandler != null) linkHandler.accept(link.href());
                if (linkNodeHandler != null) linkNodeHandler.accept(link);
            }, false, true);
        }
        Integer tab = node.tabIndex();
        if (tab != null) {
            element.setFocusPolicy(tab < 0 ? FocusPolicy.CLICK : FocusPolicy.FOCUSABLE);
            focusable.add(node);
        }
    }

    private void smilEvent(SvgNode node, String name) {
        if (!node.id().isEmpty()) document.dispatchEvent(node.id(), name);
    }

    /** The focus ring: a line round the bounds of the focused node, in its {@code outline-color}. */
    private void paintFocus(CgCanvas canvas, float left, float top, float width, float height) {
        for (SvgNode node : focusable) {
            if (!(node.host() instanceof UIElement twin) || !twin.isFocusVisible()) continue;
            float[] box = SvgGeometry.bounds(node);
            float[] at = SvgGeometry.toDocument(node, box[0], box[1]);
            float[] fit = fitted(width, height, left, top);
            float x = fit[0] + at[0] * fit[2], y = fit[1] + at[1] * fit[3];
            float ring = 2f;
            canvas.stroke(CgVectorPath.builder()
                    .addRect(x - ring, y - ring, box[2] * fit[2] + 2 * ring, box[3] * fit[3] + 2 * ring).build(),
                    CgStroke.of(ring),
                    CgPaint.color(twin.computedStyle().argb(StylePropertyRegistry.OUTLINE_COLOR)));
        }
    }

    /** The classes this element has from the drawing's root. */
    private Set<String> rootClasses = new HashSet<>();

    /** The element of the nearest node after {@code node} that has one: what a reloaded file's nodes go before. */
    @Nullable
    private UIElement following(SvgNode node) {
        if (!rereading || node.parent() == null) return null;
        List<SvgNode> all = node.parent().children();
        for (int i = all.indexOf(node) + 1; i < all.size(); i++) if (element(all.get(i)) != null) return element(all.get(i));
        return null;
    }

    /** What the document tells the UI: an element for each node, their style, and the picture. */
    private final class Hear implements SvgListener {

        @Override
        public void attached(SvgNode node) {
            UIElement element;
            if (node == document) {
                element = SvgElement.this;
            } else {
                element = twinFor(node);
                if (element instanceof SvgTwin twin) twin.bind(node, SvgElement.this);
                UIElement parent = node.parent() == null ? null : element(node.parent());
                if (parent == null) parent = SvgElement.this;
                UIElement next = following(node);
                if (next == null) parent.append(element);
                else parent.insertAt(parent.children().indexOf(next), element);
            }
            node.host(element);
            wire(node, element);
            if (node instanceof SvgForeignObject) {
                foreign++;
                UIDocument ui = document();
                if (ui != null) ui.scheduler().afterLayoutIfAbsent(SvgElement.this, fit);
            }
            if (node instanceof SvgInfo info && "title".equals(info.tag())) {
                if (titles == null) titles = Tooltip.attach(SvgElement.this, "");
                titles.setText(titleOf(document));
            }
            element.setId(node.id());
            if (!node.lang().isEmpty()) element.set(Attribute.LANG, node.lang());
            if (node == document.target()) element.set(Attribute.TARGET, true);
            for (String each : node.classes()) element.addClass(each);
            if (node == document) rootClasses = new HashSet<>(node.classes());
            if (clipsOverflow(node)) {
                CascadeDeclarations.presentation(element, "overflow", "hidden");
            }
            CascadeDeclarations.apply(element, node);
            if (built) copyUses();
        }

        @Override
        public void detached(SvgNode node) {
            if (node == document) return;
            UIElement element = element(node);
            if (element != null && element.parent() instanceof UIElement up) up.remove(element);
            focusable.remove(node);
            if (titles != null && node instanceof SvgInfo) titles.setText(titleOf(document));
            if (node instanceof SvgText) selection.clear();
            if (element != null && node instanceof SvgForeignObject) foreign--;
            node.host(null);
            if (built) copyUses();
        }

        @Override
        public void declared(SvgNode node, String property, String css) {
            for (UIElement element : styled(node)) CascadeDeclarations.presentation(element, property, css);
            if (node instanceof SvgForeignObject object && element(node) instanceof SvgForeignObjectElement foreign) {
                foreign.at(object.x(), object.y(), object.width(), object.height());
            }
        }

        @Override
        public void undeclared(SvgNode node, String declarations, boolean inline) {
            for (UIElement element : styled(node)) CascadeDeclarations.undeclare(element, declarations, inline);
        }

        @Override
        public void inlineDeclared(SvgNode node, String declarations) {
            for (UIElement element : styled(node)) CascadeDeclarations.inline(element, declarations);
        }

        @Override
        public void idChanged(SvgNode node) {
            for (UIElement element : styled(node)) element.setId(node.id());
        }

        @Override
        public void classesChanged(SvgNode node) {
            Set<String> now = new HashSet<>(node.classes());
            if (node == document) {
                // This element's own classes are the page's as well as the drawing's
                for (String had : rootClasses) if (!now.contains(had)) removeClass(had);
                for (String each : now) addClass(each);
                rootClasses = now;
                return;
            }
            for (UIElement element : styled(node)) {
                for (String had : new HashSet<>(element.getClasses())) if (!now.contains(had)) element.removeClass(had);
                for (String each : now) element.addClass(each);
            }
        }

        @Override
        public void referenceChanged(SvgNode node) {
            if (built) copyUses();
        }

        @Override
        public void sheetChanged(SvgNode node) {
            if (node instanceof SvgStyleNode style && element(node) instanceof SvgStyleElement sheet) sheet.css(style.applied());
        }

        @Override
        public void langChanged(SvgNode node) {
            for (UIElement element : styled(node)) element.set(Attribute.LANG, node.lang());
        }

        @Override
        public void targetChanged(@Nullable SvgNode from, @Nullable SvgNode to) {
            if (from != null && element(from) != null) element(from).set(Attribute.TARGET, false);
            if (to != null && element(to) != null) element(to).set(Attribute.TARGET, true);
        }

        @Override
        public void animationAdded() {
            wakeClock();
        }

        @Override
        public void repaint() {
            SvgElement.this.repaint();
        }
    }
}
