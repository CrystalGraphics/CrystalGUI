package com.crystalgui.desktop.app;

import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.window.LastLook;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import org.joml.Vector2f;

import com.crystalgraphics.api.canvas.CgPaintChunk;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.service.FullscreenHost;
import com.crystalgui.desktop.DesktopKinds;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.Surface;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.layout.LayoutMinimum;

/**
 * A window's client area in its application's document: the root of what the application shows in that window, drawn
 * into a surface of its own that the window's frame, in the shell's document, shows.
 *
 * <pre>{@code
 * ClientRoot client = new ClientRoot();           // on the application's thread
 * client.setContent(new PlannerView());          // the application's own tree
 * appDocument.document().append(client);
 * }</pre>
 *
 * <p>It sits at the corner of the document, absolute, at the size its frame gives it, so what a surface holds is the
 * client's own picture and two windows of one application share no pixels. Applications never build one:
 * {@link AppWindows#open} does.</p>
 */
public final class ClientRoot extends UIElement implements Surface.Owner, DataProvider {

    /**
     * What puts it in a surface and at the document's corner, clipping what overflows it as a browser's viewport does:
     * nothing past the window shows, so its surface is never larger than the window. Installed with the document.
     */
    public static final String SHEET = """
            clientroot {
                position: absolute;
                left: 0;
                top: 0;
                overflow: clip;
                will-change: transform;
            }

            clientroot:state(front) {
                z-index: 1;
            }

            clientroot:state(caption) {
                flex-direction: row;
                align-items: center;
            }

            .client-viewport {
                width: 100%;
                height: 100%;
            }

            .client-centred {
                width: 100%;
                height: 100%;
                justify-content: center;
                align-items: center;
            }
            """;

    /** On an element filling a client that centres its content at its own size: a screen's, unless it fills. */
    public static final String CENTRED = "client-centred";

    /** What the sheets address it by. */
    public static final Name NAME = DesktopKinds.CLIENT_ROOT;

    /** Set on the client that's in front of its application's others. */
    public static final String FRONT_STATE = "front";
    private static final String CAPTION_STATE = "caption";
    private static final String VIEWPORT = "client-viewport";

    @Nullable
    private volatile Surface surface;
    @Nullable
    private UIElement content;
    /**
     * What the content scrolls in, as a browser's root scroller: content that fits fills it exactly as before, content
     * larger than the window (a page at a high zoom) scrolls. Made with the first content; never for a caption.
     */
    @Nullable
    private ScrollerView viewport;
    /** The revision of what is inside it at the last commit checked; the application's thread. */
    private long seenRevision = -1L;
    @Nullable
    private volatile Runnable changed;
    @Nullable
    private volatile Measure measure;
    private float seenWidth = -1f, seenHeight = -1f, seenGap, seenZoom = -1f;

    /** Its slot's size in device pixels, and what that came to in the document's units when last laid out. */
    private float deviceWidth, deviceHeight, laidWidth = -1f, laidHeight = -1f;
    /** What keeps a caption at 100 % under a page zoomed out; 1 otherwise. */
    private float ownZoom = 1f;

    public ClientRoot() {
        super(NAME);
        // Each frame, after a zoom is applied and before layout: the slot in the units of the scale it lays out at
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, delta -> {
                fit();
            });
        });
    }

    /**
     * Hears the size of what a caption client shows, and its right margin, in CSS pixels at {@code zoom} times the
     * desktop's.
     */
    interface Measure {
        void size(float width, float height, float gap, float zoom);
    }

    /**
     * Makes this the client of a window's caption: {@code measure} hears the size of its content, at its natural size,
     * after each commit it changes in, so the frame can give the caption exactly that much room.
     *
     * <pre>{@code
     * ClientRoot bar = new ClientRoot();
     * bar.setContent(menuBar);
     * bar.captionOf((w, h, gap, zoom) -> portal.setSize(w * zoom, h * zoom));
     * }</pre>
     *
     * <p>It zooms with its page, but never below 100 %, as VS Code's title bar ({@code titlebarPart.ts},
     * {@code preventZoom}): what's in it stays easy to read and press.</p>
     */
    void captionOf(Measure measure) {
        this.measure = measure;
        // A new portal has not heard the size, which is said only as it changes
        seenWidth = -1f;
        seenRevision = -1L;
    }

    /* The portal last made for it: the one that sizes and places it. The shell's thread */
    @Nullable
    private volatile Object shownBy;

    void shownBy(Object portal) {
        shownBy = portal;
    }

    boolean isShownBy(Object portal) {
        return shownBy == portal;
    }

    /* The latest portal stands on a wall, so its drawing is recorded; and one refused is shown as its picture */
    private volatile boolean onWall, unrecordable;
    @Nullable
    private volatile Drawing drawing;

    /* What it painted, never painted into again once published; its corner in the chunk's units */
    record Drawing(CgPaintChunk chunk, float x, float y) {
    }

    /* The shell's or the render thread: answers whether it changed, which wants a repaint */
    boolean onWall(boolean on) {
        if (onWall == on) return false;
        unrecordable = false;
        drawing = null;
        onWall = on;
        return true;
    }

    /* The last drawing recorded for a wall, or null before one lands */
    @Nullable
    Drawing drawing() {
        return drawing;
    }

    /* A drawing that could not be replayed: dropped, and painted again */
    void stale(Drawing old) {
        if (drawing == old) drawing = null;
    }

    @Override
    public boolean wantsRecording() {
        return onWall && !unrecordable;
    }

    @Override
    public void recorded(CgPaintChunk drawn, float x, float y) {
        if (drawn.kept()) {
            drawing = new Drawing(drawn, x, y);
            // Posted: asked from inside the paint, a repaint is cleared by the pass asking
            UIDocument document = document();
            if (drawn.stillChanging() && document != null) document.execute(this::repaint);
            return;
        }
        CrystalGuiCore.LOGGER.warn("[cgui] an application is shown as a picture on a wall: its drawing cannot be kept ({})",
                drawn.refusal());
        unrecordable = true;
        drawing = null;
        repaint();
    }

    /* Its content's box while a screen shows it at its own size */
    @Nullable
    private UIElement centre;

    /**
     * Holds its content in the middle at the content's own size, or fills it again. The application's thread.
     *
     * <pre>{@code
     * client.centred(true);    // a screen's page
     * }</pre>
     */
    public void centred(boolean on) {
        if (on == (centre != null)) return;
        if (on) {
            UIElement box = new UIElement();
            box.addClass(CENTRED);
            holder().append(box);
            centre = box;
            if (content != null) box.append(content);
            return;
        }
        UIElement box = centre;
        centre = null;
        if (content != null) holder().append(content);
        box.removeSelf();
    }

    /** The window's client this one's content is in the caption of; null for a client that is no caption. */
    @Nullable
    private ClientRoot window;

    /** The window that shows this, for content asking to fill the screen. */
    @Nullable
    private FullscreenHost fullscreen;

    void fullscreen(FullscreenHost host) {
        this.fullscreen = host;
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == FullscreenHost.KEY ? fullscreen : null;
    }

    /** Lays its content out as a caption's bar: a row at its natural width. The application's thread. */
    void asCaption() {
        setState(CAPTION_STATE, true);
    }

    /** As {@link #asCaption()}, in {@code window}'s caption: in that window's theme, as it is and as it changes. */
    void asCaption(ClientRoot window) {
        asCaption();
        this.window = window;
        setTheme(window.themeId());
    }

    /** Whether this is {@code window}'s client, or in its caption. */
    boolean isOf(ClientRoot window) {
        return this == window || this.window == window;
    }

    /** Shows {@code root} here, in place of what was. The application's thread. */
    public void setContent(@Nullable UIElement root) {
        if (content == root) return;
        UIElement holder = centre != null ? centre : holder();
        // ONLY WHAT IT SHOWED: the floats a workbench put over it are not its content.
        if (content != null) holder.remove(content);
        content = root;
        if (root != null) holder.append(root);
    }

    // The viewport, first so the floats a workbench puts over it stay above; a caption's content sits here directly,
    // measured at its natural size
    private UIElement holder() {
        if (hasState(CAPTION_STATE)) return this;
        if (viewport == null) {
            // The content is the viewport's size, as the initial containing block: its percentages are the window's,
            // and only what overflows it scrolls
            viewport = new Viewport();
            viewport.setFitsMainAxis(true).setFitsCrossAxis(true);
            viewport.addClass(VIEWPORT);
            insertAt(0, viewport);
        }
        return viewport;
    }

    /** The root scroller, and the canvas: it paints its content's background over the whole window. */
    private final class Viewport extends ScrollerView {

        @Nullable
        private Object seenStyle;

        Viewport() {
            // AFTER STYLE, BEFORE PAINT: a change to the content's background is this box's to draw
            onConnected(() -> {
                UIDocument document = document();
                if (document != null) document.scheduler().afterLayout(this, delta -> {
                    Object style = content == null ? null : content.computedStyle();
                    if (style != seenStyle) {
                        seenStyle = style;
                        repaint();
                    }
                    findSpill();
                    findGlass();
                    findPanes();
                });
            });
        }

        @Override
        @Nullable
        public UIElement backgroundFrom() {
            return content;
        }

        // After layout, so the page's size is this frame's; before paint, so its picture leaves the filter out at once
        private void findGlass() {
            UIElement page = content instanceof Navigator nav ? nav.page() : content;
            Box view = box(), filled = page == null ? null : page.box();
            CgBackdropFilter found = CgBackdropFilter.NONE;
            if (view != null && filled != null && filled.width() >= view.clientWidth() - SLACK
                    && filled.height() >= view.clientHeight() - SLACK) {
                found = page.computedStyle().get(StylePropertyRegistry.BACKDROP_FILTER);
            }
            UIElement from = found == CgBackdropFilter.NONE ? null : page;
            if (from != glassFrom) {
                if (glassFrom != null) glassFrom.setBackdropBehind(false);
                glassFrom = from;
                if (from != null) from.setBackdropBehind(true);
            }
            glass = found;
            gutter = from == null ? 0 : from.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
        }

        private void findPanes() {
            if (lifted.isEmpty()) return;
            List<Pane> found = new ArrayList<>(lifted.size());
            for (UIElement each : lifted) {
                Box box = each.box();
                CgBackdropFilter filter = box == null ? CgBackdropFilter.NONE
                        : each.computedStyle().get(StylePropertyRegistry.BACKDROP_FILTER);
                each.setBackdropBehind(filter != CgBackdropFilter.NONE);
                if (box == null || filter == CgBackdropFilter.NONE) continue;
                Vector2f at = Box.originIn(box, ClientRoot.this.box());
                float radius = each.computedStyle().get(BorderRadiusProperties.TOP_LEFT_X).resolve(box.width());
                found.add(new Pane(at.x, at.y, box.width(), box.height(), filter, radius));
            }
            if (found.equals(panes)) return;
            panes = found;
            ClientRoot.this.repaint();
        }

        /**
         * A window scrolls for one of three reasons: its content is larger than it (a page at a high zoom), the window is
         * smaller than its content's stated minimum ({@link LayoutMinimum}, which a screen too small at a high zoom
         * cannot give), or its content fits and something inside spills out of it, a region that should have scrolled on
         * its own. The third is a layout bug in the application, reported here once per element and size.
         */
        private void findSpill() {
            Box view = box();
            UIElement root = content;
            Box page = root == null ? null : root.box();
            UIElement found = null;
            // a window with no area yet (its opening flight's first frames) has nothing to fit
            if (view != null && page != null && view.clientWidth() > SLACK && view.clientHeight() > SLACK
                    && page.width() <= view.clientWidth() + SLACK && page.height() <= view.clientHeight() + SLACK) {
                // Only along an axis the window gives the content all it asks for
                boolean down = view.maxScrollTop() > SLACK && view.clientHeight() >= minimumHeight - SLACK;
                boolean across = view.maxScrollLeft() > SLACK && view.clientWidth() >= minimumWidth - SLACK;
                if (down || across) found = outermostSpill(page, 0f, 0f,
                        across ? page.width() : Float.POSITIVE_INFINITY, down ? page.height() : Float.POSITIVE_INFINITY);
            }
            if (found == overflowing) return;
            overflowing = found;
            if (found == null) return;
            String report = found + " in " + found.parentElement() + " at " + Math.round(view.clientWidth()) + "x"
                    + Math.round(view.clientHeight());
            synchronized (REPORTED) {
                if (REPORTED.size() >= MAX_REPORTS || !REPORTED.add(report)) return;
            }
            CrystalGuiCore.LOGGER.warn("[cgui] {} reaches past its window's content, so the whole window scrolls: let its"
                    + " container scroll on its own (a ScrollerView, or a TabView rail)", report);
        }
    }

    /** The outermost box under {@code box} reaching past {@code w} by {@code h} from its origin; boxes that clip hold theirs. */
    @Nullable
    private static UIElement outermostSpill(Box box, float x, float y, float w, float h) {
        for (Box child : box.children()) {
            float cx = x + child.x(), cy = y + child.y();
            if (cx + child.width() > w + SLACK || cy + child.height() > h + SLACK) return child.node();
            if (child.clips()) continue;
            UIElement inner = outermostSpill(child, cx, cy, w, h);
            if (inner != null) return inner;
        }
        return null;
    }

    private static final float SLACK = 0.5f;
    private static final int MAX_REPORTS = 64;
    // Threads: guarded by itself
    private static final Set<String> REPORTED = new HashSet<>();

    /** What spills out of its content and so scrolls the window, though the content fits it; null when nothing does. */
    @Nullable
    private UIElement overflowing;

    /** @see AppWindow#overflowing */
    @Nullable
    public UIElement overflowing() {
        return overflowing;
    }

    /** What its content scrolls in; null for a caption's and before any content. */
    @Nullable
    ScrollerView viewport() {
        return viewport;
    }

    /** What it shows now. */
    @Nullable
    public UIElement content() {
        return content;
    }

    /** Gives it the size its frame's client slot has, in logical pixels. The application's thread. */
    public void setClientSize(float deviceWidth, float deviceHeight) {
        setClientSize(deviceWidth, deviceHeight, 0f, 0f);
    }

    /**
     * As {@link #setClientSize(float, float)}, under a title bar that zooms with the page: {@code barAt1} high at 100 %,
     * and at {@code barZoom} when the slot was measured. A zoom changes the slot too, so the page is laid out in what it
     * will be, once, and the frame takes the bar's new height with that picture.
     */
    void setClientSize(float deviceWidth, float deviceHeight, float barAt1, float barZoom) {
        this.deviceWidth = deviceWidth;
        this.deviceHeight = deviceHeight;
        this.barAt1 = barAt1;
        this.barZoom = barZoom;
        fit();
    }

    /**
     * Puts a title bar's client where it is from its page's corner, in device pixels: above it. What is placed by its
     * boxes (a tooltip, a menu) is then where the page would have it. The application's thread.
     */
    /** Whether its window is behind another: {@code :state(window-behind)} on its document. */
    void setWindowBehind(boolean behind) {
        document().setState("window-behind", behind);
        document().selection().coloursChanged();
    }

    void setClientPlace(float deviceX, float deviceY) {
        this.deviceX = deviceX;
        this.deviceY = deviceY;
        fit();
    }

    private float deviceX, deviceY, laidX, laidY;
    private float barAt1, barZoom;
    private volatile float laidBarZoom;

    /** The title bar's zoom the page was last laid out for, which the window may not have yet. Any thread. */
    float barZoom() {
        return laidBarZoom;
    }

    // The zoom of a title bar the page has something in
    private static float barZoom(UIDocument document) {
        return Math.max(1f, document.styles().pageZoom());
    }

    private void fit() {
        UIDocument document = document();
        if (document == null) return;
        float held = hasState(CAPTION_STATE) ? Math.max(1f, 1f / document.styles().pageZoom()) : 1f;
        if (held != ownZoom) {
            ownZoom = held;
            getStyle().replaceOrPutCandidate(StylePropertyRegistry.ZOOM,
                    StyleSlot.of(StylePropertyRegistry.ZOOM, StyleOrigin.INLINE, 0, -1L, held));
        }
        float scale = document.styles().layoutZoom() * held, now = barZoom(document);
        float x = deviceX / scale, y = deviceY / scale;
        if (x != laidX || y != laidY) {
            laidX = x;
            laidY = y;
            layout(l -> l.left(x).top(y));
        }
        if (deviceWidth <= 0f) return;
        laidBarZoom = now;
        // A caption's slot grows with what is in it; the page's gives the bar what it grows by
        float by = hasState(CAPTION_STATE) && barZoom > 0f ? now / barZoom : 1f;
        float grows = barAt1 == 0f ? 0f : barAt1 * (now - barZoom);
        float width = deviceWidth * by / scale, height = Math.max(1f, deviceHeight * by - grows) / scale;
        if (width == laidWidth && height == laidHeight) return;
        laidWidth = width;
        laidHeight = height;
        layout(l -> l.width(width).height(height));
    }

    /**
     * Puts it above the application's other clients, which share its corner: the pointer's events hit the one on top.
     * The application's thread.
     */
    void front(boolean on) {
        setState(FRONT_STATE, on);
    }

    /** Glass of the page's that the window draws: where it is in the client's pixels. */
    record Pane(float x, float y, float width, float height, CgBackdropFilter filter, float radius) {
    }

    private final List<UIElement> lifted = new ArrayList<>(1);
    private volatile List<Pane> panes = List.of();

    /** The client {@code element} is in, or null where nothing shows it through a surface. */
    @Nullable
    public static ClientRoot of(UIElement element) {
        for (UIElement node = element; node != null; node = node.composedParent()) {
            if (node instanceof ClientRoot client) return client;
        }
        return null;
    }

    /**
     * Has the window draw {@code element}'s {@code backdrop-filter}, behind the page: for glass that reads what is past
     * the window's own, with {@code through()}. The page is a picture of its own, with nothing of the window in it.
     *
     * <pre>{@code
     * onConnected(() -> {
     *     ClientRoot client = ClientRoot.of(search);
     *     if (client != null) client.drawBehind(search);
     * });
     * }</pre>
     *
     * <p>Only for an element with nothing of the page's under it but its own background, and one that doesn't scroll
     * out of sight: what the window draws is not clipped by the page.</p>
     */
    public void drawBehind(UIElement element) {
        if (!lifted.contains(element)) lifted.add(element);
    }

    /** What {@link #drawBehind} named, as last laid out. Any thread. */
    List<Pane> panes() {
        return panes;
    }

    /** The page whose {@link #glass} this is; null for none. The application's thread. */
    @Nullable
    private UIElement glassFrom;
    private volatile CgBackdropFilter glass = CgBackdropFilter.NONE;

    /**
     * The {@code backdrop-filter} of the page that fills it (a {@link Navigator}'s page on top, else its content), which
     * what shows this draws behind the picture: nothing in the picture is behind the page. None for a page that has
     * none, or does not fill it. Any thread.
     */
    CgBackdropFilter glass() {
        return glass;
    }

    private volatile int gutter;

    /**
     * The {@code background-color} of the page {@link #glass} is from, ARGB: what fills the window where the picture does
     * not reach yet, as Chromium's gutter. 0 with no glass, where the window's own background is there. Any thread.
     */
    int gutter() {
        return gutter;
    }

    /** Its picture as it last painted, or null before the first paint. Any thread: a frame draws it. */
    @Nullable
    public Surface picture() {
        Surface held = surface;
        return held != null && held.hasPicture() ? held : null;
    }

    /** What runs, on the application's thread, after a commit in which something inside it changed: the frame showing it draws again. */
    public void onChanged(@Nullable Runnable then) {
        this.changed = then;
    }

    private volatile float minimumWidth, minimumHeight;

    /**
     * The smallest its window's client may be, as the content asks for it ({@link LayoutMinimum}): a toolbar and a status
     * bar keep their height, and a band that may give way says how little it needs. Worked out on the application's
     * thread after each commit it changed in, so the shell's thread may read it. Zero before the first commit and for a
     * caption.
     */
    float minimum(boolean vertical) {
        return vertical ? minimumHeight : minimumWidth;
    }

    /** The application's thread, after each commit of its document. */
    void committed() {
        Measure sized = measure;
        if (sized != null && content != null) {
            Box bar = content.box();
            float w = bar == null ? 0f : bar.width(), h = bar == null ? 0f : bar.height();
            float gap = bar == null ? 0f : bar.margin().right;
            float zoom = barZoom(document());
            if (w != seenWidth || h != seenHeight || gap != seenGap || zoom != seenZoom) {
                seenWidth = w;
                seenHeight = h;
                seenGap = gap;
                seenZoom = zoom;
                sized.size(w, h, gap, zoom);
            }
        }
        Box box = box();
        long revision = box == null ? -1L : box.innerRevision();
        if (revision == seenRevision) return;
        seenRevision = revision;
        if (sized != null) ownPart = ownPartIn(box);
        if (content != null && sized == null) {
            minimumWidth = LayoutMinimum.of(content, false);
            minimumHeight = LayoutMinimum.of(content, true);
        }
        Runnable then = changed;
        if (then != null) then.run();
    }

    @Nullable
    private volatile LastLook.Span ownPart;

    /** Where its {@link WindowChrome#OWN_PART_CLASS} lies across its picture, or null for none. Any thread. */
    @Nullable
    LastLook.Span ownPart() {
        return ownPart;
    }

    @Nullable
    private LastLook.Span ownPartIn(@Nullable Box root) {
        if (content == null || root == null || root.width() <= 0f) return null;
        UIElement own = content.querySelector("." + WindowChrome.OWN_PART_CLASS);
        Box box = own == null ? null : own.box();
        if (box == null || box.width() <= 0f) return null;
        float x = Box.originIn(box, root).x;
        return new LastLook.Span(x / root.width(), (x + box.width()) / root.width());
    }

    @Override
    public void surface(Surface surface) {
        this.surface = surface;
    }

    @Override
    public boolean keepsSurface() {
        return true;
    }

    private volatile int reserveWidth, reserveHeight;

    /** The shell's thread: the desktop's size in device pixels, which no window outgrows. */
    void reserve(int width, int height) {
        reserveWidth = width;
        reserveHeight = height;
    }

    @Override
    public int reserveWidth() {
        return reserveWidth;
    }

    @Override
    public int reserveHeight() {
        return reserveHeight;
    }

    /** The shell shows nothing but this picture. */
    @Override
    public boolean shownAsPicture() {
        return true;
    }

    /** Over its window's background, or its page's own glass ({@link #glass}). */
    @Override
    public boolean seeThrough() {
        return true;
    }
}
