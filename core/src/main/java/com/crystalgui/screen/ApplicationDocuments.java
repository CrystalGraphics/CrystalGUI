package com.crystalgui.screen;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.variable.CgVar;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.AppDocuments;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.desktop.app.PopupLayer;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.viewport.Readouts;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;

/**
 * The documents applications run in, one viewport each: built when an application launches, framed on every host
 * frame before the shell's own (so the surfaces a window's frame shows have been drawn), and ended on the render
 * thread once their application has quit.
 *
 * <p>A document here shows nothing on the screen itself: its viewport executes its passes and composites nothing, and
 * the shell draws each client's surface inside the window's frame.</p>
 */
final class ApplicationDocuments implements AppDocuments {

    private static final class Entry implements AppDocument.Backend {
        final CgUiViewport viewport;
        final CgUiViewport.Content content;
        /** What keeps the document's zoom: the desktop's scale, or a fixed one while it is shown elsewhere. */
        Connection scale;
        final Supplier<Connection> desktopScale;
        final String app;
        final ApplicationDocuments owner;
        AppDocument document;
        /** Its instance is hidden: not framed, so it lays nothing out and its lane is empty. */
        volatile boolean suspended;

        Entry(ApplicationDocuments owner, CgUiViewport viewport, CgUiViewport.Content content, String app,
              Supplier<Connection> desktopScale) {
            this.owner = owner;
            this.viewport = viewport;
            this.content = content;
            this.app = app;
            this.desktopScale = desktopScale;
            this.scale = desktopScale.get();
        }

        @Override
        public void showAt(float deviceZoom) {
            scale.disconnect();
            scale = deviceZoom > 0f ? UiScale.bindAt(document.document(), app, deviceZoom) : desktopScale.get();
        }

        /** Asked from any thread: ended by the render thread at the start of its next frame. */
        @Override
        public void close() {
            owner.closing.add(this);
        }

        @Override
        public void suspend(boolean suspended) {
            this.suspended = suspended;
        }

        @Override
        public long presentedFrames() {
            return viewport.presentedFrames();
        }

        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            return viewport.consumeMouseEvent(event);
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            return viewport.consumeKeyboardEvent(event);
        }

        @Override
        public boolean consumeComposition(String text, int caret) {
            return viewport.consumeComposition(text, caret);
        }

        @Override
        public Thread runningThread() {
            return viewport.runningThread();
        }

        @Override
        public boolean readNow(Runnable work, long timeoutNanos) {
            return viewport.readNow(work, timeoutNanos);
        }

        @Override
        public void abort() {
            viewport.abort();
        }

        @Override
        public void interrupt() {
            viewport.interrupt();
        }

        @Override
        public void abandon() {
            viewport.abandon();
        }

        @Override
        public boolean stopped() {
            return viewport.stopped();
        }
    }

    /** What an inline application's frame may cost the host before it is named once, in milliseconds. */
    private static final int INLINE_BUDGET_MS = CgVar.integer("crystalgui.ui.inlineBudgetMs", 8, 1, 1000, CgVar.DEV,
            "An INLINE application's frame (layout and paint on the host's thread) longer than this is logged once, naming it.")
            .get();

    private final List<Entry> open = new CopyOnWriteArrayList<>();
    private final Queue<Entry> closing = new ConcurrentLinkedQueue<>();

    ApplicationDocuments() {
        ZoomCommands.register();
        WorldDesktop.registerCommands();
    }

    @Override
    public AppDocument open(ApplicationKind kind) {
        return open("app:" + kind.id(), kind.id(), CgUiViewport.Threading.fromFlags(), kind.screen());
    }

    /** Longest a game-scale page's first frame waits for its content and pictures. */
    private static final long HOLD_NANOS = 500_000_000L;

    /** A view still showing nothing (unsized, or its empty paint kept); only while holding, so the walk is the first frames'. */
    private static boolean waiting(UIDocument document) {
        for (UIElement e : document.querySelectorAll("*")) {
            if (e instanceof PictureView v && v.waiting()) return true;
        }
        return false;
    }

    /** A document in the game's GUI units: its zoom the GUI scale the game's overlay frame last drew at. */
    private static Connection followGameScale(UIDocument document) {
        float[] applied = {0f};
        return CgUiScreen.onHostFrame(() -> {
            float now = CgStageHost.frame(CgRenderStage.HUD).guiScale();
            if (now == applied[0] || !(now > 0f)) return;
            applied[0] = now;
            document.execute(() -> document.styles().setZoom(now, 1f));
        });
    }

    private static Connection followScale(UIDocument document, String app, ApplicationKind.Screen screen) {
        if (screen.followsGameScale()) return followGameScale(document);
        return screen.hasDesignSize() ? UiScale.bind(document, app, screen) : UiScale.bind(document, app);
    }

    /** {@code app}: whose zoom it draws at. */
    private AppDocument open(String name, String app, CgUiViewport.Threading threading, ApplicationKind.Screen screen) {
        UIDocument document = CgUiScreen.newDocument();
        document.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + PopupLayer.SHEET));
        document.useTopLayer(new PopupLayer());
        CgUiViewport viewport = CgUiViewport.open(document, threading, name);
        // Its frames execute and show nothing: the shell draws what they leave in the clients' surfaces.
        viewport.presenter().composites(false);
        AppDocument[] made = new AppDocument[1];
        CgUiViewport.Content whole = CgUiViewport.Content.whole(document);
        boolean inline = threading == CgUiViewport.Threading.INLINE;
        // The frame's cost to the host, which an inline application is a part of: named once, past the budget.
        long[] spent = {0L};
        boolean[] named = {false};
        CgUiViewport.Content content = new CgUiViewport.Content() {
            @Override
            public boolean frame(float deltaSeconds, int width, int height) {
                long began = inline ? System.nanoTime() : 0L;
                try {
                    // At the active window's size, so what centres does so in the window; popups may go past it
                    AppDocument app = made[0];
                    if (app == null || app.windowDeviceWidth() <= 0f) return whole.frame(deltaSeconds, width, height);
                    app.applyPopupArea();
                    document.frame(deltaSeconds, app.windowDeviceWidth(), app.windowDeviceHeight());
                    // Unseen, it runs and paints nothing: its picture holds until something shows it again
                    return app.isSeen();
                } finally {
                    if (inline) spent[0] = System.nanoTime() - began;
                }
            }

            @Override
            public long pictureVersion() {
                return whole.pictureVersion();
            }

            @Override
            public void paint(CgUiPaintContext ctx) {
                long began = inline ? System.nanoTime() : 0L;
                whole.paint(ctx);
                if (!inline || named[0]) return;
                long took = spent[0] + System.nanoTime() - began;
                if (took > INLINE_BUDGET_MS * 1_000_000L) {
                    named[0] = true;
                    CrystalGuiCore.LOGGER.warn("[cgui] the INLINE application '{}' took {} ms of the host's thread in one "
                            + "frame, past its {} ms budget (-Dcrystalgui.ui.inlineBudgetMs)", name, took / 1_000_000L,
                            INLINE_BUDGET_MS);
                }
            }

            // Chromium's paint holding, for a page drawn as the game draws a screen: until its content is built and a
            // frame shows every picture it asks for, nothing is presented, as vanilla's screen opens with its items
            // drawn; a picture that never comes releases it after HOLD_NANOS
            private long holdingSince;
            private boolean contentful = !screen.followsGameScale();

            @Override
            public boolean holds(CgUiPaintContext ctx) {
                if (contentful) return false;
                long now = System.nanoTime();
                if (holdingSince == 0L) holdingSince = now;
                AppDocument app = made[0];
                boolean pending = app == null || !app.hasClient() || ctx.canvas().picturesPending() > 0 || waiting(document);
                if (!pending || now - holdingSince > HOLD_NANOS) contentful = true;
                return !contentful;
            }

            @Override
            public void readouts(Readouts out) {
                if (made[0] != null) made[0].committed();
            }

            @Override
            public void failed(Throwable cause) {
                if (made[0] != null) made[0].fault(cause);
            }
        };
        Entry entry = new Entry(this, viewport, content, app, () -> followScale(document, app, screen));
        made[0] = new AppDocument(document, entry);
        entry.document = made[0];
        viewport.onFault(made[0]::fault);
        open.add(entry);
        return made[0];
    }

    /** Runs what was sent to the documents on this thread, whatever the host is drawing. Render thread, every host frame. */
    void drain() {
        Thread self = Thread.currentThread();
        // The host waiting on the shell serves these too, or a launch waiting on the host and the host waiting on the
        // launch's turn wait for each other for good.
        if (host != self) {
            host = self;
            UiSequence.serveWhileWaiting(self, this::drain);
        }
        for (Entry entry : open) entry.viewport.drain();
    }

    /** The thread that drains: the render thread. */
    private volatile Thread host;

    /** Ends what has quit, then frames every document at {@code stage}. Render thread, before the shell's frame. */
    void frame(CgStageFrame stage) {
        for (Entry gone; (gone = closing.poll()) != null; ) {
            open.remove(gone);
            gone.scale.disconnect();
            gone.viewport.close();
        }
        for (Entry entry : open) {
            if (entry.suspended) continue;
            entry.viewport.frame(stage, entry.content);
            // What the application left, such as an Escape nothing in it took, goes where the desktop's own go.
            CgUiScreen.input().returnUnhandledKeys(entry.viewport);
        }
    }

    /** Ends every document, as the client shuts down. Render thread. */
    void dispose() {
        for (Entry entry : open) {
            entry.scale.disconnect();
            entry.viewport.close();
        }
        open.clear();
        closing.clear();
    }
}
