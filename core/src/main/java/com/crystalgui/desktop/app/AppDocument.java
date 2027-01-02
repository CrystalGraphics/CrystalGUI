package com.crystalgui.desktop.app;

import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.application.Application;

import com.crystalgui.application.ApplicationDocument;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgraphics.platform.service.CgCursorService;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.ForeignDrag;
import com.crystalgui.ui.service.DragPresenter;
import com.crystalgui.ui.service.DragPreview;
import org.joml.Vector2f;

/**
 * The document one application runs in, on a thread of its own: its windows' client roots live here, and the shell's
 * document, which holds their frames, shows what they draw.
 *
 * <pre>{@code
 * AppDocument document = documents.open(kind);
 * Application app = document.ask(() -> kind.factory().apply(context));   // built on its own thread
 * document.execute(() -> view.refresh());                                 // anything else that touches its tree
 * }</pre>
 *
 * <ul>
 *   <li>Only its thread touches its tree: {@link #execute} posts, or runs at once when already there.</li>
 *   <li>{@link #ask} is the shell's wait for it: for a launch, never per frame. While it waits, the shell's thread
 *       serves what the application asks of the shell ({@link #callShell}), so building a window cannot deadlock it.
 *       It throws once the document's thread has stopped, which drops what is posted to it.</li>
 *   <li>The host builds it ({@link AppDocuments}); the registry closes it when its application quits.</li>
 * </ul>
 */
public final class AppDocument implements ApplicationDocument {

    /** What the host ends the document with, and the input it takes: a viewport is one. */
    public interface Backend extends CgSystemInput.Mouse, CgSystemInput.Keyboard {
        /** @see AppDocument#showAt */
        default void showAt(float deviceZoom) {
        }

        /** Offers the document an input method's run in progress; an empty {@code text} ends it. */
        default boolean consumeComposition(String text, int caret) {
            return false;
        }

        /** The thread running the document's work now, or null when idle: what a hang report takes the stack of. Any thread. */
        @Nullable
        default Thread runningThread() {
            return null;
        }

        /** Rung 1 of closing a document that does not answer: its engine checkpoints throw {@code ApplicationAborted}. Any thread. */
        /**
         * Runs {@code work}, which only reads the document, as the document on the calling thread, if that takes no longer
         * than {@code timeoutNanos} to get hold of. False, having run nothing, otherwise.
         */
        default boolean readNow(Runnable work, long timeoutNanos) {
            return false;
        }

        default void abort() {
        }

        /** Rung 2: interrupts the thread running it. Any thread. */
        default void interrupt() {
        }

        /** Rung 3: gives its thread up so {@link #close} does not wait for it. Any thread. */
        default void abandon() {
        }

        /** Whether its thread has ended, by unwinding at a checkpoint or by being abandoned. Any thread. */
        default boolean stopped() {
            return false;
        }

        /** Stops or restarts framing it: its instance hidden or shown. Any thread. */
        default void suspend(boolean suspended) {
        }

        /** How many frames of it have been presented: none while a held first frame waits. Any thread. */
        default long presentedFrames() {
            return 0L;
        }

        /** Ends the thread and frees what the document drew with; the host's thread, once. */
        void close();
    }

    private final UIDocument document;
    private final Backend backend;
    private final AppHealth health;
    /** Exceptions that escaped the document's thread, awaiting the shell. */
    private final Queue<Throwable> faults = new ConcurrentLinkedQueue<>();

    /** What the application is called in a fault's report; set by the registry at launch. */
    private volatile String name = "Application";
    /** The caption's note while the windows are dimmed: "(Not responding)", "(Stopped working)", or empty. */
    private volatile String ghost = "";

    /** The application's theme, or null for the player's. Written on the shell's thread. */
    @Nullable
    private volatile String theme;
    /** What shows the application in the shell and follows its theme: its windows' frames, its screen. The shell's thread. */
    private final List<UIElement> themed = new ArrayList<>();

    /** The shell's frames for this document's windows, which the shell dims while it does not answer. */
    private final List<WindowFrame> frames = new CopyOnWriteArrayList<>();
    private final List<ClientRoot> clients = new CopyOnWriteArrayList<>();
    /** What the application asked of the shell while the shell waits for it. */
    private final Queue<Runnable> pump = new ConcurrentLinkedQueue<>();
    private volatile boolean waiting;

    /** The window whose client last took input: the one the popups belong to, when more than one is open. */
    @Nullable
    private volatile ClientPortal active;
    /** The documents that show this one's popups, a portal each: the shell, and a game screen while one shows its tree. */
    private final Map<UIDocument, PopupPortal> popupPortals = new ConcurrentHashMap<>();
    /** The client the pointer is aimed at, which is on top of the others. */
    @Nullable
    private volatile ClientRoot aimed;

    /**
     * Draws the document at {@code deviceZoom} device pixels a unit in place of the desktop's, for one shown somewhere
     * with pixels of its own, as a panel in the world; 0 goes back. Its page zoom is kept. Render thread.
     */
    public void showAt(float deviceZoom) {
        backend.showAt(deviceZoom);
    }

    public AppDocument(UIDocument document, Backend backend) {
        this.document = document;
        this.backend = backend;
        this.health = new AppHealth(backend, () -> name);
        // What the pointer looks like over a window is what the shell shows there, asked of this document.
        document.input().presentsCursor(false);
        // An application is opened by somebody asking for it: that is its user's first act in it
        document.userActivate();
    }

    /** Where the focus owner's text caret was at the last commit, in the document's surface pixels, or null. */
    @Nullable
    private volatile float[] caret;

    /** The caret of the application's focus owner as of its last frame, {x, y, width, height}; null when there is none. Any thread. */
    @Nullable
    float[] caret() {
        return caret;
    }

    /** Offers the document an input method's run in progress. */
    void composition(String text, int caret) {
        backend.consumeComposition(text, caret);
    }

    /** The cursor the application's document wants where its pointer is. Any thread. */
    Cursor cursor() {
        return document.input().currentCursor();
    }

    /** The picture it asked for in place of {@link #cursor}'s, or null. Any thread. */
    CgCursorService.Image cursorImage() {
        return document.input().currentCursorImage();
    }

    /** The document's popups as a surface, or null where its host did not install a {@link PopupLayer}. */
    @Nullable
    public PopupLayer popups() {
        return document.topLayerNodeIfPresent() instanceof PopupLayer layer ? layer : null;
    }

    /** Closes every open popup of the document, as a press outside them does. Any thread. */
    public void dismissPopups() {
        document.execute(() -> document.dismiss().lightDismiss(null));
    }

    @Nullable
    ClientPortal active() {
        return active;
    }

    /** The page of the window that last took input, which the document's corner is at: what its popups are placed from. */
    @Nullable
    ClientPortal activePage() {
        ClientPortal window = active;
        ClientPortal page = window == null ? null : window.windowContent();
        return page == null ? window : page;
    }

    void activate(ClientPortal portal) {
        active = portal;
        // A caption is a strip of its window: the document is as large as the window's content, never as its caption.
        ClientPortal content = portal.windowContent();
        if (content != null) {
            sizing = content;
            content.reportSize();
        }
    }

    /** The content portal whose size the document lays out at. */
    @Nullable
    private volatile ClientPortal sizing;
    /** That window's client area in device pixels; 0 before there is one. */
    private volatile float windowWidth, windowHeight;
    /** The document's uiScale as of its last commit: its zoom is its own, so its units are not the shell's. */
    private volatile float scale = 1f;

    /**
     * The shell's thread: {@code portal}'s client area is now this large, in device pixels. Only the window the
     * document follows is kept.
     */
    void sized(ClientPortal portal, float width, float height) {
        if (portal != sizing) return;
        windowWidth = width;
        windowHeight = height;
    }

    /** Where its popups may go, in device pixels from the followed window's corner; null before the shell says. */
    @Nullable
    private volatile float[] popupArea;

    /** The shell's thread: popups may cover this, device pixels from the followed window's corner. */
    void popupArea(float x, float y, float width, float height) {
        float[] now = popupArea;
        if (now != null && now[0] == x && now[1] == y && now[2] == width && now[3] == height) return;
        popupArea = new float[] {x, y, width, height};
    }

    /** The application's thread, before a frame: hands the document how far past its window its popups may go. */
    public void applyPopupArea() {
        float[] area = popupArea;
        if (area == null) return;
        float zoom = document.styles().layoutZoom();
        float x = area[0] / zoom, y = area[1] / zoom, width = area[2] / zoom, height = area[3] / zoom;
        AnchoredPlacement.Rect now = document.popupBounds();
        if (now != null && now.x() == x && now.y() == y && now.width() == width && now.height() == height) return;
        document.setPopupBounds(new AnchoredPlacement.Rect(x, y, width, height));
    }

    /**
     * The width the document lays out at, in logical pixels: its active window's, so a popup flips and centres within the
     * window it belongs to. 0 until a window has been sized.
     */
    public float windowWidth() {
        return windowWidth / document.styles().layoutZoom();
    }

    /** The followed window's client area in device pixels, what the document is framed at; 0 before it has one. */
    public float windowDeviceWidth() {
        return windowWidth;
    }

    /** @see #windowDeviceWidth */
    public float windowDeviceHeight() {
        return windowHeight;
    }

    /** @see #windowWidth */
    public float windowHeight() {
        return windowHeight / document.styles().layoutZoom();
    }

    /**
     * The document's {@code uiScale} as of its last commit; any thread. A shell showing the document converts with it: one
     * of the shell's units is {@code shellScale / scale()} of the document's.
     */
    float scale() {
        return scale;
    }

    /** {@code shown}'s thread: shows the document's popups, once, in {@code shown}'s top layer: the shell's, or a game screen's. */
    public void showPopupsIn(UIDocument shown) {
        PopupLayer layer = popups();
        if (layer == null || popupPortals.containsKey(shown)) return;
        PopupPortal portal = new PopupPortal(this, layer);
        popupPortals.put(shown, portal);
        shown.append(portal);
        shown.promote(portal);
    }

    /** A game screen that showed the popups has closed: they are shown there no more. */
    public void hidePopupsIn(UIDocument gone) {
        popupPortals.remove(gone);
    }

    /** How long after nothing shows it an application keeps painting: past a hitch, short of being noticed. */
    private static final long UNSEEN_NANOS = 250_000_000L;
    /** When something last showed it; ahead at first, so a new application paints before anything has asked. */
    private volatile long seenNanos = System.nanoTime() + 2_000_000_000L;

    /** Something on screen shows this application this frame. Any thread. */
    void seen() {
        seenNanos = System.nanoTime();
    }

    /**
     * Whether this application needs painting: something showed it lately, or it has a popup or a tooltip open, which
     * shows wherever its window is. Its document still runs while unseen. The application's thread.
     */
    public boolean isSeen() {
        return System.nanoTime() - seenNanos < UNSEEN_NANOS || document.hasTopLayerContent();
    }

    public UIDocument document() {
        return document;
    }

    /** Runs {@code work} on the document's thread, and waits for it. */
    public void run(Runnable work) {
        ask(() -> {
            work.run();
            return null;
        });
    }

    /**
     * Runs {@code work} on the document's thread and answers what it answered, waiting for it. From the shell's thread
     * the wait serves the application's {@link #callShell} requests.
     */
    public <T> T ask(Supplier<T> work) {
        if (document.isCurrent()) {
            try (UIDocument.Running ignored = document.makeCurrent()) {
                return work.get();
            }
        }
        CompletableFuture<T> done = new CompletableFuture<>();
        waiting = true;
        try {
            document.execute(() -> {
                try {
                    done.complete(work.get());
                } catch (Throwable failed) {
                    done.completeExceptionally(failed);
                }
            });
            while (!done.isDone()) {
                Runnable request = pump.poll();
                if (request != null) {
                    request.run();
                } else if (backend.stopped() && !done.isDone()) {
                    // A STOPPED THREAD DROPS WHAT IS POSTED, so this answer is never coming.
                    throw new IllegalStateException("the document of '" + name + "' has stopped");
                } else {
                    LockSupport.parkNanos(100_000L);
                }
            }
        } finally {
            waiting = false;
        }
        try {
            return done.get();
        } catch (ExecutionException failed) {
            Throwable cause = failed.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(cause);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    /**
     * As {@link #ask} for {@code work} that only reads the document, run on the calling thread and never waiting more than
     * {@code timeoutNanos} for an application that is busy: false, having run nothing, then. For the render thread.
     *
     * <pre>{@code
     * if (!app.readNow(() -> BoxPainter.paintSubtree(page, ctx), 2_000_000L)) picture.drawPicture(ctx, x, y, w, h);
     * }</pre>
     */
    public boolean readNow(Runnable work, long timeoutNanos) {
        if (document.isReleased()) return false;
        Runnable current = () -> {
            try (UIDocument.Running ignored = document.makeCurrent()) {
                work.run();
            }
        };
        if (!document.isCurrent()) return backend.readNow(current, timeoutNanos);
        current.run();
        return true;
    }

    /**
     * Runs {@code work} on the document's thread: at once when already there, else without waiting. Dropped once the
     * document has ended, as it has no thread.
     */
    public void execute(Runnable work) {
        // ENDED, IT WOULD RUN HERE, on whichever thread asked, over a tree whose signals belong to the one that is gone
        if (document.isReleased()) return;
        document.execute(work);
    }

    /**
     * What the application asks of the shell and waits for: builds what must belong to the shell's thread (a window's
     * frame, its portal), since a signal is used only by the sequence that first used it. Runs at once on the shell's
     * thread; from another, when the shell next takes a turn, or while it waits in {@link #ask}.
     *
     * <p>Blocks the caller until then. A window is opened this way; nothing per frame is.</p>
     */
    public <T> T callShell(UIDocument shell, Supplier<T> work) {
        if (shell == null || shell.isCurrent()) return work.get();
        FutureTask<T> task = new FutureTask<>(work::get);
        if (!shell.runHeld(task)) {
            if (waiting) pump.add(task);
            else shell.execute(task);
        }
        try {
            return task.get();
        } catch (ExecutionException failed) {
            Throwable cause = failed.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new IllegalStateException(cause);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(interrupted);
        }
    }

    /** Offers the document a pointer event, in its own surface pixels. */
    void mouse(CgSystemInput.Mouse.Event event) {
        if (event.button() >= 0 && event.state() && health.state() == AppHealth.State.NOT_RESPONDING) hungPoke.run();
        health.offered();
        backend.consumeMouseEvent(event);
    }

    /**
     * Aims the pointer at {@code client}: clients share the document's corner, so the one the next event is for goes on
     * top first. The shell's thread; the change lands with the document's next commit.
     */
    void aim(ClientRoot client) {
        ClientRoot was = aimed;
        if (was == client) return;
        aimed = client;
        document.execute(() -> {
            if (was != null) was.front(false);
            client.front(true);
        });
    }

    /** The portal of this application under a point of the shell's document, or null when none is. The shell's thread. */
    @Nullable
    ClientPortal portalAt(UIDocument shell, float x, float y) {
        Box under = shell.boxes().hitTest(x, y);
        for (UIElement node = under == null ? null : under.node(); node != null; node = node.parentElement()) {
            if (node instanceof ClientPortal portal && portal.application() == this) return portal;
        }
        return null;
    }

    /** Whether this application's document would take the outside drag over it, as of its last move. */
    private volatile boolean dragAccepted;

    /**
     * A drag from another program is at ({@code x}, {@code y}) of this application's document. Answers as of the move
     * before, since the document hears this on its own thread; the system asks again while the pointer rests.
     */
    boolean dragOver(Object payload, float x, float y) {
        execute(() -> {
            ForeignDrag in = document.input().foreignDrag();
            in.move(payload, x, y);
            dragAccepted = in.accepted();
        });
        return dragAccepted;
    }

    void dragDrop(float x, float y) {
        dragAccepted = false;
        execute(() -> document.input().foreignDrag().drop(x, y));
    }

    void dragLeave() {
        dragAccepted = false;
        execute(() -> document.input().foreignDrag().leave());
    }

    /** The application whose document a drag of this one's is over, which hears it as a foreign drag. The shell's thread. */
    @Nullable
    private AppDocument crossing;

    /**
     * The shell's thread, for each pointer event while this document holds the pointer: draws the document's running drag
     * (its preview, wherever the pointer is) and, when it carries a value, offers it to what the pointer is over. Another
     * application's window hears it as a drag of its own; the bare desktop on release opens it in a window of this
     * application ({@link DesktopApplicationHost#openDropped}).
     *
     * <p>A drag whose payload holds nodes is not portable and never leaves; only its ghost is the shell's.</p>
     */
    void carry(UIDocument shell, float x, float y, boolean released) {
        DragPreview preview = document.input().dragPreview();
        Object payload = document.input().portableDrag();
        showGhost(shell, preview, x, y, released);
        Desktop desktop = Desktop.ifPresent(shell);
        if (payload == null) {
            leaveCrossing();
            return;
        }
        ClientPortal portal = null;
        boolean chrome = false;
        Box under = shell.boxes().hitTest(x, y);
        for (UIElement node = under == null ? null : under.node(); node != null; node = node.parentElement()) {
            if (node instanceof ClientPortal found) {
                portal = found;
                break;
            }
            if (node instanceof WindowFrame) chrome = true;
        }
        AppDocument receiver = portal == null || portal.application() == this ? null : portal.application();
        if (receiver != crossing) {
            leaveCrossing();
            crossing = receiver;
        }
        if (receiver != null) {
            Vector2f there = portal.toApplication(x, y);
            float at = there.x, down = there.y;
            if (released) {
                crossing = null;
                receiver.execute(() -> {
                    boolean taken = receiver.document.input().foreignDrag().drop(at, down);
                    if (!taken && desktop != null) shell.execute(() -> desktop.applicationHost().offerDropped(receiver, payload));
                });
            } else {
                receiver.execute(() -> receiver.document.input().foreignDrag().move(payload, at, down));
            }
        } else if (released && portal == null && !chrome && desktop != null) {
            desktop.applicationHost().openDropped(this, payload);
        }
    }

    /**
     * Draws the running drag's preview for as long as this shell carries it: the source's own is cut off at its document's
     * edge, so the source is told to hide it ({@code handOverGhost}) and the shell's own presenter draws it, under the
     * pointer wherever that is.
     */
    private void showGhost(UIDocument shell, @Nullable DragPreview preview, float x, float y, boolean released) {
        DragPresenter presenter = shell.input().presenter();
        if (presenter == null) return;
        if (released || preview == null) {
            presenter.hide();
            return;
        }
        document.input().handOverGhost(true);
        presenter.show(preview, x, y);
    }

    private void leaveCrossing() {
        AppDocument was = crossing;
        crossing = null;
        if (was != null) was.execute(() -> was.document.input().foreignDrag().leave());
    }

    /** Offers the document a key. */
    void key(CgSystemInput.Keyboard.Event event) {
        health.offered();
        backend.consumeKeyboardEvent(event);
    }

    /**
     * Puts {@code content} in a client root of this document, as a window's client area. The document's thread.
     *
     * <pre>{@code
     * ClientRoot client = document.openClient(tree);
     * ClientPortal view = document.portalTo(client);    // shown by whichever document the window is in
     * }</pre>
     */
    public ClientRoot openClient(UIElement content) {
        ClientRoot client = new ClientRoot();
        // IN THE DOCUMENT FIRST: content moved between clients must never leave it, or it disconnects
        addClient(client);
        client.setContent(content);
        return client;
    }

    /** What a content puts in its window's title bar, each in a client of its own; either may be null. */
    public record Caption(@Nullable ClientRoot bar, @Nullable ClientRoot actions) {
    }

    /**
     * Moves {@code provider}'s title bar content into clients of its own, for the frame that shows {@code window} to
     * put in its caption: an application's chrome cannot be moved across documents. Null where it offers none. The
     * document's thread.
     *
     * <pre>{@code
     * Caption caption = document.ask(() -> document.openCaption(WindowChrome.of(tree), client));
     * frame.setState(WindowFrame.ADOPTED_STATE, true);
     * frame.adoptChrome(document.captionOf(caption));      // on the frame's thread
     * // when the window goes:
     * document.execute(() -> document.closeCaption(caption));
     * }</pre>
     */
    @Nullable
    public Caption openCaption(@Nullable WindowChrome provider, ClientRoot window) {
        if (provider == null) return null;
        UIElement bar = provider.captionChrome(), actions = provider.captionActions();
        if (bar == null && actions == null) return null;
        return new Caption(bar == null ? null : captionClient(bar, window),
                actions == null ? null : captionClient(actions, window));
    }

    /** {@code caption} as a frame takes it: a portal to each part. The frame's thread. */
    public WindowChrome captionOf(Caption caption) {
        ClientPortal bar = caption.bar() == null ? null : new ClientPortal(this, caption.bar(), true);
        ClientPortal actions = caption.actions() == null ? null : new ClientPortal(this, caption.actions(), true);
        return new WindowChrome() {
            @Override
            public UIElement captionChrome() {
                return bar;
            }

            @Override
            public UIElement captionActions() {
                return actions;
            }
        };
    }

    /** Takes {@code caption}'s clients out of the document. The document's thread. */
    public void closeCaption(@Nullable Caption caption) {
        if (caption == null) return;
        if (caption.bar() != null) removeClient(caption.bar());
        if (caption.actions() != null) removeClient(caption.actions());
    }

    private ClientRoot captionClient(UIElement content, ClientRoot window) {
        ClientRoot client = new ClientRoot();
        client.asCaption(window);
        content.setState(WindowFrame.ADOPTED_CHROME_STATE, true);
        client.setContent(content);
        addClient(client);
        return client;
    }

    /** How many of its frames have been presented: the first is its first with content. Any thread. */
    public long presentedFrames() {
        return backend.presentedFrames();
    }

    /** Whether any client root holds content yet: false while the application's content is being built. Any thread. */
    public boolean hasClient() {
        return !clients.isEmpty();
    }

    /** A portal that shows {@code client} in another document, and hands it that document's input. Built where it is shown. */
    public ClientPortal portalTo(ClientRoot client) {
        return new ClientPortal(this, client);
    }

    /** Puts a client root in the document. The document's thread. */
    void addClient(ClientRoot client) {
        clients.add(client);
        document.append(client);
    }

    /** Takes a client root out of the document. The document's thread. */
    public void removeClient(ClientRoot client) {
        if (!clients.remove(client)) return;
        if (aimed == client) aimed = null;
        document.remove(client);
    }

    /** What the shell does when a press lands on a window that does not answer: shows its dialog. */
    private volatile Runnable hungPoke = () -> { };
    private long hungSince;

    void hungPoke(Runnable poke) {
        this.hungPoke = poke;
    }

    /** The shell's thread: the verdict that it does not answer was reached at {@code now}. */
    void hungSince(long now) {
        hungSince = now;
    }

    /** How long, in nanoseconds, the shell has shown it as not answering; 0 while it answers. */
    long hungFor(long now) {
        return health.state() == AppHealth.State.NOT_RESPONDING ? now - hungSince : 0L;
    }

    /** Any thread: an exception escaped a frame or a task of this document; the shell takes it on its next frame. */
    public void fault(Throwable cause) {
        faults.add(cause);
    }

    /** The shell's thread: the next unreported fault, or null. */
    @Nullable
    Throwable pollFault() {
        return faults.poll();
    }

    AppHealth health() {
        return health;
    }

    @Override
    public boolean answers() {
        return health.state() == AppHealth.State.RESPONDING && !backend.stopped();
    }

    @Override
    public synchronized void suspend(boolean suspended) {
        this.suspended = suspended;
        backend.suspend(suspended && previews.isEmpty());
    }

    /** Frames a suspended document while {@code by} shows its picture: a minimised window's preview. Any thread. */
    synchronized void preview(Object by, boolean shown) {
        if (shown ? !previews.add(by) : !previews.remove(by)) return;
        backend.suspend(suspended && previews.isEmpty());
    }

    private boolean suspended;
    private final Set<Object> previews = new HashSet<>();

    /** What the application is called in a fault's report. */
    @Override
    public void name(String name) {
        this.name = name;
    }

    /** The shell's thread: {@code frame} shows one of this document's windows. */
    void windowOpened(WindowFrame frame) {
        frames.add(frame);
        frame.onDestroyed.connect(() -> {
            frames.remove(frame);
            themed.remove(frame);
        });
        frame.setGhosted(ghost);
    }

    /** The application's theme, or null for the player's. */
    @Nullable
    public String theme() {
        return theme;
    }

    /**
     * Puts the application in the theme {@code id}, null for the player's: its document, so its popups too, and what
     * shows it in the shell. The shell's thread.
     */
    public void setTheme(@Nullable String id) {
        theme = id;
        document.execute(() -> document.setTheme(id));
        for (UIElement each : themed) each.setTheme(id);
    }

    /**
     * Keeps {@code shown}, an element of the shell's that shows this application, in the application's theme, until
     * {@link #stopTheming}; a window's frame stops as it is destroyed. The shell's thread.
     */
    public void keepThemed(UIElement shown) {
        themed.add(shown);
        shown.setTheme(theme);
    }

    /**
     * Puts one window in a theme of its own, frame, content and caption: {@code frame}, which shows {@code client}. Null
     * for the application's again. The shell's thread.
     */
    void themeWindow(WindowFrame frame, ClientRoot client, @Nullable String id) {
        if (!frames.contains(frame)) return;
        stopTheming(frame);
        if (id == null) keepThemed(frame);
        else frame.setTheme(id);
        document.execute(() -> {
            for (ClientRoot each : clients) {
                if (each.isOf(client)) each.setTheme(id);
            }
        });
    }

    /** @see #keepThemed */
    public void stopTheming(UIElement shown) {
        themed.remove(shown);
    }

    /** The shell's frames for this document's windows. */
    List<WindowFrame> frames() {
        return frames;
    }

    private boolean stoppedWorking;

    /** The shell's thread: a fault was reported; the windows stay dimmed, captioned "(Stopped working)", until it is closed. */
    void stoppedWorking() {
        stoppedWorking = true;
        showHealth();
        // Its page stays up to be looked at, but nothing of it goes on
        document.end();
    }

    boolean isStoppedWorking() {
        return stoppedWorking;
    }

    /** Device pixels per CSS pixel of {@code node}: its box's zoom, or its document's before it has one. */
    static float zoomOf(UIElement node) {
        Box box = node.box();
        if (box != null) return box.zoom();
        UIDocument document = node.document();
        return document == null ? 1f : document.styles().layoutZoom();
    }

    /** The shell's thread: dims or restores the windows to match what the document is doing. */
    void showHealth() {
        String now = health.state() != AppHealth.State.RESPONDING ? "(Not responding)"
                : stoppedWorking ? "(Stopped working)" : "";
        boolean changed = !now.equals(ghost);
        ghost = now;
        for (WindowFrame frame : frames) {
            frame.setGhosted(now);
            // Asked every frame: a portal repainted each time would redraw its window each time
            if (changed) repaintPortals(frame.content());
        }
    }

    /** The veil is painted by each client portal, whose picture is kept until something in it changes: so it is told. */
    private static void repaintPortals(UIElement node) {
        if (node instanceof ClientPortal portal) portal.repaint();
        for (UIElement child : node.composedChildren()) repaintPortals(child);
    }

    /** Whether the windows are ghosted: not responding or stopped working. The shell's thread. */
    boolean ghosted() {
        return !ghost.isEmpty();
    }

    /** The document's thread, after each commit: tells the windows whose client changed. */
    public void committed() {
        health.committed();
        scale = document.styles().layoutZoom();
        caret = document.input().textInputArea();
        for (ClientRoot client : clients) client.committed();
        PopupLayer layer = popups();
        if (layer != null) layer.committed();
    }

    /** Ends the document: its thread stops and what it drew with is freed. The host's thread. */
    public void close() {
        // Left behind, a portal would close the popups of a document that has no thread, at the next press anywhere
        popupPortals.forEach((shown, portal) -> {
            if (!shown.isReleased()) shown.execute(() -> shown.remove(portal));
        });
        popupPortals.clear();
        backend.close();
        // An owned backend has ended it already; one that shares the shell's thread has not
        document.end();
    }
}
