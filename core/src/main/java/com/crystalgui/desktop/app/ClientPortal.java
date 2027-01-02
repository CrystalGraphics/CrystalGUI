package com.crystalgui.desktop.app;

import java.util.ArrayDeque;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.desktop.DesktopKinds;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.window.LastLook;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.Surface;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxTree;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.ExternalDrag;
import com.crystalgui.ui.service.ForeignDrag;
import com.crystalgui.ui.event.CompositionEvent;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.CursorSource;
import com.crystalgui.widget.layout.MinimumSize;
import org.joml.Vector2f;

/**
 * Where a window's frame, in the shell's document, shows its client, in the application's: it draws the client's
 * picture, tells the client how much room it has, and hands the client the input that lands on it.
 *
 * <pre>{@code
 * ClientPortal portal = new ClientPortal(appDocument, client);   // by AppWindows
 * frame.setContent(portal);                                      // the frame never sees the client's nodes
 * }</pre>
 *
 * <ul>
 *   <li>The shell's thread owns it; the client's thread owns the client. They meet in posts: a size one way, a
 *       "drawn again" the other.</li>
 *   <li>Pointer and keys are forwarded as the platform's events in the client's pixels, until the screen routes by
 *       surface.</li>
 * </ul>
 */
public final class ClientPortal extends UIElement implements CursorSource, MinimumSize {

    /** What the sheets address it by: it never rings, as a pane does not. */
    public static final Name NAME = DesktopKinds.CLIENT_PORTAL;

    private final AppDocument appDocument;
    private final ClientRoot client;
    private final boolean caption;
    private float sentWidth = -1f, sentHeight = -1f;
    private boolean sentBehind;
    /** The title bar's zoom when that was sent. */
    private float sentCaptionZoom;
    /** And its height at 100 %, in device pixels; 0 for one that doesn't zoom. */
    private float sentBar;
    private boolean drawnToSize;
    /* Set once a picture of its own size has been shown */
    private boolean arrived;
    /** Its window is closing, and how it looked is kept. */
    private boolean lookTaken;

    ClientPortal(AppDocument appDocument, ClientRoot client) {
        this(appDocument, client, false);
    }

    /**
     * A portal for a window's caption when {@code caption}: as big as the client's content, which the client reports, so the caption's free space stays the window's drag region.
     */
    ClientPortal(AppDocument appDocument, ClientRoot client, boolean caption) {
        super(NAME);
        this.appDocument = appDocument;
        this.client = client;
        this.caption = caption;
        if (caption) {
            layout(l -> l.width(0f).height(0f));
            client.captionOf((width, height, gap, zoom) -> {
                Room room = new Room(width, height, gap, zoom);
                measured = room;
                UIDocument shell = document();
                if (shell != null) shell.execute(() -> hear(room));
            });
            onConnected(() -> {
                takeRoom(measured);   // it is said once, and often before the window is on the desktop
                document().scheduler().every(this, this::follow);
            });
        } else {
            layout(l -> l.widthPercent(100f).height(0f).flexGrow(1f));
        }
        client.shownBy(this);
        setFocusPolicy(FocusPolicy.CLICK_NOT_TABBABLE);
        // The first window of an application is the one its popups belong to, until another takes a press.
        if (appDocument.active() == null) appDocument.activate(this);
        client.onChanged(() -> {
            UIDocument shell = document();
            if (shell != null) shell.execute(() -> {
                showGlass();
                repaint();
            });
        });
        if (!caption) onConnected(this::showGlass);
        // ON THE PREVIEW STAGE, the application frames again for as long as it is there
        whileConnected(() -> {
            WindowFrame window = frame();
            if (window == null || window.state() != WindowState.HIDDEN) return Connection.DISCONNECTED;
            appDocument.preview(this, true);
            return () -> appDocument.preview(this, false);
        });
        onConnected(() -> document().scheduler().every(this, seconds -> placeClient()));
        onMouseMove.connect(event -> pointer(event.getPosition(), -1, false, 0f));
        // A PRESS CAPTURES THE POINTER, so a drag that leaves the window keeps its moves and its release, as in any window.
        onMouseDown.connect(event -> {
            pointer(event.getPosition(), event.getButtonId(), true, 0f);
            UIDocument shell = document();
            if (shell != null) shell.input().setPointerCapture(this);
        });
        onMouseUp.connect(event -> {
            pointer(event.getPosition(), event.getButtonId(), false, 0f);
            UIDocument shell = document();
            if (shell != null && shell.input().pointerCaptureTarget() == this) shell.input().releasePointerCapture();
        });
        // THE APPLICATION'S WHEEL: what it leaves goes back to the game from its own document, so the shell's is taken
        onMouseScroll.connect(event -> {
            event.preventDefault();
            pointer(event.getPosition(), -1, false, event.getScroll());
        });
        onMouseLeave.connect(event -> pointerLeft(event.getPosition()));
        // The run an input method is composing belongs to the application's field, not to the shell's focus owner.
        forwardOutsideDrags();
        events.getGroup(CompositionEvent.class).connect(event -> {
            event.stopPropagation();
            appDocument.composition(event.getText(), event.getCaret());
        });
        onKeyDown.connect(event -> key(event, true));
        onKeyUp.connect(event -> key(event, false));
    }

    /** The page this is beside, for one that shows part of a title bar. */
    @Nullable
    private ClientPortal page;
    /** Where its client was put from that page's corner, in device pixels. */
    private float clientX, clientY;
    private final Vector2f place = new Vector2f();

    /**
     * Says which page this is in the bar of, where no window's caption says so.
     *
     * <pre>{@code
     * bar.append(document.portalTo(actions).beside(page));
     * }</pre>
     */
    public ClientPortal beside(ClientPortal page) {
        this.page = page;
        return this;
    }

    // Every client has the document's corner, but a bar isn't at its page's: put where it is seen, what the application
    // places by its boxes is in the page's pixels too
    private void placeClient() {
        // A picture can change with no commit to report: a playing GIF, text that lands late
        if (shown.changed(client.picture())) repaint();
        // The page is a document of its own, which no rule on the window reaches
        WindowFrame frame = frame();
        // Unheard from, the application stops painting: covered, minimised, or a desktop no longer framed
        if (box() != null && (frame == null || frame.isSeen())) appDocument.seen();
        if (!client.isShownBy(this)) return;
        boolean behind = !CgInput.windowFocused() || frame != null && !frame.isActive();
        if (behind != sentBehind) {
            sentBehind = behind;
            appDocument.execute(() -> client.setWindowBehind(behind));
        }
        if (page != null && page.document() != document()) page = null;
        if (page == null) page = windowContent();
        if (page == null || page == this) return;
        Box mine = box(), its = page.box();
        if (mine == null || its == null) return;
        Transform2D.apply(its.worldToLocal(), mine.worldX(), mine.worldY(), place);
        // Whole pixels, as its picture is drawn at
        float x = Math.round(place.x * its.zoom()), y = Math.round(place.y * its.zoom());
        if (x == clientX && y == clientY) return;
        clientX = x;
        clientY = y;
        appDocument.execute(() -> client.setClientPlace(x, y));
    }

    /** Hands a drag from another program on to the application, whose document this one's cannot see into. */
    private void forwardOutsideDrags() {
        events.getGroup(DragEvent.Over.class).connect(event -> {
            if (!outside(event)) return;
            Vector2f there = toApplication(event.getPosition().x(), event.getPosition().y());
            if (appDocument.dragOver(event.getPayload(), there.x, there.y)) event.preventDefault();
        });
        events.getGroup(DragEvent.Drop.class).connect(event -> {
            if (!outside(event)) return;
            Vector2f there = toApplication(event.getPosition().x(), event.getPosition().y());
            appDocument.dragDrop(there.x, there.y);
        });
        events.getGroup(DragEvent.Leave.class).connect(event -> {
            if (event.getTarget() == this && event.getSource() == ForeignDrag.SOURCE) appDocument.dragLeave();
        });
    }

    /** Whether {@code event} is of a drag from another program, which the application has to be handed. */
    static boolean outside(DragEvent event) {
        return event.getSource() == ForeignDrag.SOURCE && event.getPayload() instanceof ExternalDrag;
    }

    /** A point of the shell's document, in the device pixels of the application's, where the client is. */
    Vector2f toApplication(float x, float y) {
        float scale = AppDocument.zoomOf(this);
        return toLocal(x, y).mul(scale).add(clientX, clientY);
    }

    /** The room a caption's content needs, at {@code zoom}. Its margin is this one's, so the window is dragged by it. */
    private record Room(float width, float height, float gap, float zoom) {
    }

    /** What the client said last, for a caption that wasn't on the desktop to hear it. */
    @Nullable
    private volatile Room measured;
    /** Zooms the page has laid out and not shown yet, oldest first. */
    private final ArrayDeque<Room> coming = new ArrayDeque<>();
    /** How long a caption still looks at its picture's size each frame, after a zoom. */
    private float settling;
    /** How long the oldest has waited. */
    private float waited;
    /** Holes beat a frozen frame, as {@code CgPictureHold} has it. */
    private static final float LONGEST_WAIT = 0.5f;

    private void takeRoom(@Nullable Room room) {
        if (room == null) return;
        layout(l -> l.width(room.width).height(room.height).marginRight(room.gap));
        WindowFrame frame = frame();
        if (frame != null) frame.setCaptionZoom(room.zoom);
    }

    /**
     * Takes {@code room} once the page's picture at that zoom is on show, so that the title bar and the page grow
     * together: a picture waits for its letters, a few frames at a size nothing was drawn at yet.
     */
    private void hear(Room room) {
        settling = LONGEST_WAIT;
        WindowFrame frame = frame();
        if (coming.isEmpty() && (frame == null || frame.captionZoom() == 0f || frame.captionZoom() == room.zoom)) {
            takeRoom(room);
            return;
        }
        if (coming.isEmpty()) waited = 0f;
        coming.add(room);
        follow(0f);   // often there already
    }

    private void follow(float seconds) {
        if (settling > 0f) {
            settling -= seconds;
            repaint();   // its picture may change size without a word
        }
        if (coming.isEmpty()) return;
        ClientPortal page = windowContent();
        Room shown = null;
        for (Room each : coming) if (page == null || page.shows(each.zoom)) shown = each;
        waited += seconds;
        if (shown == null && waited > LONGEST_WAIT) shown = coming.peekLast();
        if (shown == null) return;
        while (coming.poll() != shown) { }
        waited = 0f;
        takeRoom(shown);
    }

    /** Whether its picture is as high as the slot will be under a title bar at {@code zoom}. */
    private boolean shows(float zoom) {
        Surface picture = client.picture();
        return picture == null || sentBar == 0f || Math.abs(picture.pictureDeviceHeight() - slotAt(zoom)) < 1.5f;
    }

    private float slotAt(float zoom) {
        return sentHeight - sentBar * (zoom - sentCaptionZoom);
    }

    /** The pointer looks as the application's document says it does over what this shows. */
    @Override
    public Cursor cursorAt(float x, float y) {
        // The busy ring over a ghost, as Windows shows over a window that does not answer.
        return appDocument.ghosted() ? Cursor.WAIT : appDocument.cursor();
    }

    @Override
    public CgCursorService.Image cursorImageAt(float x, float y) {
        return appDocument.ghosted() ? null : appDocument.cursorImage();
    }

    /**
     * Where the application's text caret is, in the shell's surface pixels, for an input method to open its list beside:
     * the application's own, moved to where its window is.
     */
    @Override
    @Nullable
    public float[] textInputArea() {
        float[] area = appDocument.caret();
        if (area == null) return null;
        ClientPortal window = appDocument.activePage();
        Box origin = window != null && window.box() != null ? window.box() : box();
        if (origin == null) return null;
        return new float[] {origin.worldX() + area[0], origin.worldY() + area[1], area[2], area[3]};
    }

    private CgBackdropFilter shownGlass = CgBackdropFilter.NONE;

    /**
     * Puts the page's {@code backdrop-filter} on its window, in place of the window's own, or on this where no window is
     * around it (a screen). On the whole frame rather than this: a pane beside the title bar would blur its colours in.
     */
    private void showGlass() {
        CgBackdropFilter now = client.glass();
        if (caption || now.equals(shownGlass)) return;
        shownGlass = now;
        WindowFrame frame = frame();
        UIElement pane = frame != null ? frame : this;
        boolean any = now != CgBackdropFilter.NONE;
        if (any) StyleGroup.inlinePipeline(pane.getStyle().getGeneralGroup(), g -> g.backdropFilter(now));
        else pane.getStyle().removeCandidates(StylePropertyRegistry.BACKDROP_FILTER, slot -> slot.origin() == StyleOrigin.INLINE);
        if (frame != null) frame.setState(WindowFrame.PAGE_GLASS_STATE, any);
    }

    @Nullable
    private WindowFrame frame() {
        for (UIElement node = composedParent(); node != null; node = node.composedParent()) {
            if (node instanceof WindowFrame found) return found;
        }
        return null;
    }

    /** What it draws: the client's picture as it last painted, or null before the first. */
    @Nullable
    public Surface picture() {
        return client.picture();
    }

    /** Where in its picture the window's own part lies, or null. @see com.crystalgui.desktop.window.WindowChrome#OWN_PART_CLASS */
    @Nullable
    public LastLook.Span ownPart() {
        return client.ownPart();
    }

    /** Whether this shows a window's caption rather than its content. */
    boolean caption() {
        return caption;
    }

    /**
     * The portal that shows the content of the window this one is in: itself for a content portal, the window's content
     * for a caption. Null where the window shows none.
     */
    @Nullable
    ClientPortal windowContent() {
        if (page != null) return page;
        if (!caption) return this;
        WindowFrame frame = frame();
        return frame == null ? null : contentIn(frame.content());
    }

    @Nullable
    private ClientPortal contentIn(@Nullable UIElement root) {
        if (root == null) return null;
        if (root instanceof ClientPortal portal && !portal.caption && portal.appDocument == appDocument) return portal;
        for (UIElement child : root.composedChildren()) {
            ClientPortal found = contentIn(child);
            if (found != null) return found;
        }
        return null;
    }

    /** Whether the client's picture was as large as this when it was last painted. */
    public boolean drawnToSize() {
        return drawnToSize;
    }

    /** Tells the application's document how large this window's client area is, once it has one. */
    void reportSize() {
        if (sentWidth > 0f) appDocument.sized(this, sentWidth, sentHeight);
    }

    /** The document the client lives in. */
    public AppDocument application() {
        return appDocument;
    }

    /** What the application's content needs, so the window around it stops where the content would clip. */
    @Override
    public float minimumSize(boolean vertical) {
        return client.minimum(vertical) / units();
    }

    // The application's units in one of the shell's: its document keeps a zoom of its own
    private float units() {
        return AppDocument.zoomOf(this) / appDocument.scale();
    }

    /** The portal {@code frame} shows its content through, or null when that is in the frame's own document. */
    @Nullable
    static ClientPortal of(WindowFrame frame) {
        for (UIElement each : frame.content().children()) {
            if (each instanceof ClientPortal portal) return portal;
        }
        return null;
    }

    AppDocument appDocument() {
        return appDocument;
    }

    /** The client this shows. */
    public ClientRoot client() {
        return client;
    }

    private final Surface.Watch shown = new Surface.Watch();

    /** Everything that changes what it draws repaints it, so the window around it keeps its picture. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        BoxTree shell = document().boxes();
        client.reserve((int) Math.ceil(shell.viewportWidth()), (int) Math.ceil(shell.viewportHeight()));
        // The slot's device pixels: the client divides by its own zoom as it lays out, so a zoom resizes it that frame
        float s = box.zoom();
        float width = box.width() * s, height = box.height() * s;
        WindowFrame frame = frame();
        float zoom = frame == null ? 0f : frame.captionZoom();
        if (client.isShownBy(this) && (width != sentWidth || height != sentHeight || zoom != sentCaptionZoom)) {
            sentWidth = width;
            sentHeight = height;
            sentCaptionZoom = zoom;
            Box bar = caption || zoom == 0f ? null : frame.titleBar().box();
            float barAt1 = sentBar = bar == null ? 0f : bar.height() * bar.zoom() / zoom;
            appDocument.sized(this, width, height);
            appDocument.execute(() -> client.setClientSize(width, height, barAt1, zoom));
        }
        // On a canvas that stands in the world its drawing is replayed, a picture being soft there: the application
        // records it on its own thread
        // A panel paints onto its wall and into its far picture alike, so a portal once on a wall stays a wall's
        standsOnWall |= ctx != null && ctx.direct();
        if (ctx != null && client.isShownBy(this) && client.onWall(standsOnWall)) appDocument.execute(client::repaint);
        if (ctx != null && standsOnWall && replay(ctx, s)) return;
        // At the size it was drawn: zoom changed, the last picture holds unscaled until the new one lands, as a browser's
        Surface picture = client.picture();
        // Within a pixel and a half: the picture's size is a whole number of pixels
        drawnToSize = picture != null && Math.abs(picture.pictureDeviceWidth() - width) < 1.5f
                && Math.abs(picture.pictureDeviceHeight() - height) < 1.5f;
        if (picture != null) {
            float shownWidth = picture.pictureDeviceWidth() / s, shownHeight = picture.pictureDeviceHeight() / s;
            // A picture for a title bar that grows next frame is already where it will be: at the slot's bottom
            boolean ahead = !drawnToSize && sentBar != 0f && client.barZoom() != zoom && shows(client.barZoom());
            // A bar's is ready before the page's or after it, so until both are it is fitted to the room the bar has
            if (caption && !drawnToSize && Math.abs(shownWidth / box.width() - shownHeight / box.height()) < 0.05f) {
                shownWidth = box.width();
                shownHeight = box.height();
            }
            float left = 0f, top = ahead ? box.height() - shownHeight : 0f;
            // On whole pixels, or all of the page is a little blurred: a title bar zoomed by 1.1 ends partway down one.
            // Not in a window that opens or closes, whose scale would make it step
            CgCanvas canvas = ctx.canvas();
            if (canvas.rectilinear() && Math.abs(canvas.deviceScale() - s) < 0.001f) {
                left = canvas.snapX(left);
                top = canvas.snapY(top);
            }
            // Taking over a view drawn at another frame's size, or left for a newer portal: the picture fills the slot
            // until one of its own size lands, rather than sit in a corner of it
            arrived |= drawnToSize;
            if (!caption && (!arrived || !client.isShownBy(this))) {
                shownWidth = box.width();
                shownHeight = box.height();
            }
            if (!caption) paintPanes(ctx, left, top);
            picture.drawPicture(ctx, left, top, shownWidth, shownHeight);
            paintGutter(ctx, box.width(), box.height(), shownWidth, shownHeight, 1f / s);
            if (!caption && !lookTaken && frame != null && frame.isClosing() && frame.isApplicationMain()
                    && frame.desktop() != null) {
                lookTaken = true;
                frame.desktop().keepLook(ctx, frame, picture, box.width(), box.height());
            }
        }
        // DWM'S GHOST: the last picture stays, opaque, washed out; the frame around it is untouched.
        if (!caption) paintVeil(ctx, box.width(), box.height());
    }

    private boolean standsOnWall;

    /* The client's last drawing at this slot: its document's device pixels, this one's s of them to a unit */
    private boolean replay(CgUiPaintContext ctx, float s) {
        ClientRoot.Drawing drawing = client.drawing();
        if (drawing == null) return false;
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        canvas.scale(1f / s, 1f / s);
        canvas.translate(-drawing.x(), -drawing.y());
        boolean drawn = canvas.replay(drawing.chunk());
        canvas.restore();
        if (!drawn) {
            client.stale(drawing);
            appDocument.execute(client::repaint);
        }
        return drawn;
    }

    /** The page's glass that reads past this window's, under its picture. */
    private void paintPanes(CgUiPaintContext ctx, float left, float top) {
        float units = units();
        for (ClientRoot.Pane pane : client.panes()) {
            ctx.canvas().box(left + pane.x() / units, top + pane.y() / units, pane.width() / units, pane.height() / units)
                    .radius(Math.min(pane.radius(), pane.height() / 2f) / units)
                    .backdropFilter(pane.filter()).draw();
        }
    }

    /**
     * The page's background where a window being made larger is ahead of the picture, whose window has no background of
     * its own under the page's glass. Nothing within a {@code pixel}: that is rounding, not a picture behind.
     */
    private void paintGutter(CgUiPaintContext ctx, float width, float height, float shownWidth, float shownHeight, float pixel) {
        int argb = client.gutter();
        if (argb >>> 24 == 0) return;
        float right = width - shownWidth, bottom = height - shownHeight;
        if (right > pixel) ctx.canvas().fill(shownWidth, 0f, right, height, argb);
        if (bottom > pixel) ctx.canvas().fill(0f, shownHeight, right > pixel ? shownWidth : width, bottom, argb);
    }

    /** What a ghosted window's client is veiled with: pale and translucent, so its frozen picture reads as washed out. */
    private static final int GHOST_VEIL_RGB = 0xF2F2F2;
    private static final int GHOST_VEIL_ALPHA = 0x66;
    private static final double GHOST_FADE_SECONDS = 0.25;

    private float veil;
    private float veilFrom;
    private float veilTarget;
    private double veilStart;

    /** Fades the veil in as the window ghosts and out as it recovers, repainting until it settles. */
    private void paintVeil(CgUiPaintContext ctx, float width, float height) {
        double now = UIDocument.timeOf(this);
        float target = appDocument.ghosted() ? 1f : 0f;
        if (target != veilTarget) {
            veilTarget = target;
            veilFrom = veil;
            veilStart = now;
        }
        float t = (float) Math.min(1, (now - veilStart) / GHOST_FADE_SECONDS);
        t = t * t * (3f - 2f * t);
        veil = veilFrom + (veilTarget - veilFrom) * t;
        if (veil > 0f) {
            int alpha = Math.round(GHOST_VEIL_ALPHA * veil);
            ctx.canvas().fill(0f, 0f, width, height, (alpha << 24) | GHOST_VEIL_RGB);
        }
        if (veil != veilTarget) repaint();
    }

    /**
     * A pointer of its own for this application, at {@code x, y} in the desktop's pixels, whatever the real pointer is
     * doing: a script's gesture in one window beside another's, as the documentation's picture studio makes. A move is
     * {@code button} -1; a position outside this leaves the application with nothing hovered. On the desktop's thread.
     *
     * <pre>{@code
     * portal.scriptPointer(x, y, -1, false, 0f);   // hover
     * portal.scriptPointer(x, y, 0, true, 0f);     // press, then false to release
     * }</pre>
     */
    public void scriptPointer(float x, float y, int button, boolean pressed, float wheel) {
        pointer(new ReadOnlyVec2f(new Vector2f(x, y)), button, pressed, wheel);
    }

    private void pointer(ReadOnlyVec2f at, int button, boolean pressed, float wheel) {
        UIDocument shell = document();
        if (shell == null) return;
        if (pressed) appDocument.activate(this);
        // A DRAG THAT STARTED HERE AND IS NOW OVER ANOTHER WINDOW OF THE SAME APPLICATION goes to that window's client: a tab
        // dropped from one window onto the other lands where the pointer is, not where it would be in this one.
        ClientPortal target = this;
        if (shell.input().pointerCaptureTarget() == this) {
            appDocument.carry(shell, at.x(), at.y(), button >= 0 && !pressed);
            ClientPortal under = appDocument.portalAt(shell, at.x(), at.y());
            if (under != null) target = under;
        }
        Vector2f there = target.toApplication(at.x(), at.y());
        appDocument.aim(target.client);
        appDocument.mouse(new CgSystemInput.Mouse.Event(Math.round(there.x), Math.round(there.y), 0, 0,
                button, pressed, wheel, System.currentTimeMillis()));
    }

    /** Where no application has anything: a title bar's client is above its page's corner, at negative positions. */
    private static final int NOWHERE = -1_000_000;

    /**
     * Tells the application the pointer is over none of it. Not where the pointer went: that is often still inside this
     * page's bounds, under the window in front, and the page would go on hovering what is there.
     */
    private void pointerLeft(ReadOnlyVec2f at) {
        UIDocument shell = document();
        if (shell == null) return;
        // A drag that started here keeps its moves
        if (shell.input().pointerCaptureTarget() == this) {
            pointer(at, -1, false, 0f);
            return;
        }
        appDocument.mouse(new CgSystemInput.Mouse.Event(NOWHERE, NOWHERE, 0, 0, -1, false, 0f,
                System.currentTimeMillis()));
    }

    /**
     * Hands a key to the application, and keeps the shell from acting on it as well: Tab moves the application's focus,
     * not the shell's. What the application leaves goes back to the host with the desktop's own unhandled keys.
     */
    private void key(KeyboardEvent event, boolean pressed) {
        event.stopPropagation();
        event.preventDefault();
        appDocument.key(new CgSystemInput.Keyboard.Event(event.getCharacter(), event.getKeyCode(), pressed,
                event.isRepeat(), event.getMillis()));
    }
}
