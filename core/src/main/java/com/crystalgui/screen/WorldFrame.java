package com.crystalgui.screen;

import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.control.Button;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.widget.CgWidgetContent;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ApplicationView;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.property.visual.border.BorderRadiusProperties;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.world.CgDocumentContent;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/*
 * An application on a panel in the world: its client, shown by a portal in a document of the panel's own, which a
 * CgWidgetComponent draws. What ApplicationScreen is to the game window. Nothing takes input from it yet.
 */
final class WorldFrame implements ApplicationFrame {

    /* Made and framed on the render thread: a document's signals belong to the thread that made it */
    private UIDocument panel;
    private final AppDocument document;
    private final Runnable quit;
    private final Consumer<Boolean> visible;
    private final ApplicationView view;
    @Nullable
    private Application application;
    /* Where it was asked to stand, and the width it is laid out at */
    private DesktopApplicationHost.Standing stands;
    /* Render thread */
    @Nullable
    private CgWidgetComponent component;
    @Nullable
    private WindowFrame framed;
    private volatile boolean closed, hidden, following, held;
    private volatile float corners;

    private static final int MOST_PIXELS = 2560;
    private static final long LONGEST_LEAVE_NANOS = 1_000_000_000L;

    private static final AtomicInteger UP = new AtomicInteger();
    /* The frame showing each application's document on a wall. Render thread */
    private static final Map<AppDocument, WorldFrame> STANDING = new HashMap<>();

    /* Whether an application is on a panel, which keeps its documents framed */
    static boolean anyUp() {
        return UP.get() > 0;
    }

    boolean following() {
        return following;
    }

    boolean held() {
        return held;
    }

    /* Beside the viewer, or held; one at a time, as the panel's own rule is */
    void carry(boolean follows, boolean hold) {
        following = follows && !hold;
        held = hold;
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.inHand(hold).following(follows && !hold);
        });
    }

    private WorldFrame(AppDocument document, ApplicationView view, Runnable quit, Consumer<Boolean> visible) {
        this.document = document;
        this.view = view;
        this.quit = quit;
        this.visible = visible;
    }

    /* The shell's thread */
    static ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                                 @Nullable ApplicationView view, @Nullable DesktopApplicationHost.Standing stands, Runnable quit,
                                 Consumer<Boolean> visible) {
        Objects.requireNonNull(document, "an application in the world has a document of its own");
        Objects.requireNonNull(stands, "and a place to stand");
        Objects.requireNonNull(view, "and a view");
        WorldFrame frame = new WorldFrame(document, view, quit, visible);
        frame.application = application;
        frame.stands = stands;
        UP.incrementAndGet();
        // The panel's tree is the render thread's, which frames it: nothing of it is made on the shell's
        CgHostThread.RENDER.run(() -> {
            if (frame.closed) return;
            int pixels = Math.min(MOST_PIXELS, stands.cssWidth() * 2);
            // The application draws at the panel's pixels, or its page is laid out in a room of another size
            document.showAt(pixels / (float) stands.cssWidth());
            frame.component = CgWidgetComponent.world(frame.new Panel(kind, stands.cssWidth()),
                    stands.placement()).pixels(pixels).backdrop(true).interactive(WorldDesktop.within(8, stands.placement()));
            // The application's own document is where its widgets are, not the panel's
            document.document().soundsAt(stands.placement());
            document.document().fullscreen().elsewhere(WallFullScreen::take);
            STANDING.put(document, frame);
        });
        visible.accept(true);
        return frame;
    }

    /*
     * The panel's document, made at its first frame: a document's signals belong to the sequence that made them, and
     * on an inline shell the render thread can still be inside the desktop's.
     */
    private final class Panel implements CgWidgetContent {

        private final ApplicationKind kind;
        private final int cssWidth;
        @Nullable
        private CgDocumentContent shown;
        /* The width its application was last told to draw for */
        private int drawnAt;

        Panel(ApplicationKind kind, int cssWidth) {
            this.kind = kind;
            this.cssWidth = cssWidth;
        }

        @Override
        @Nullable
        public CgTexture draw(CgStageFrame stage, int width, int height, @Nullable CgTexture backdrop) {
            drawnFor(width);
            CgTexture picture = shown.draw(stage, width, height, backdrop);
            round();
            return picture;
        }

        @Override
        public boolean paint(CgStageFrame stage, CgCanvas canvas, int width, int height) {
            drawnFor(width);
            boolean painted = shown.paint(stage, canvas, width, height);
            round();
            return painted;
        }

        /*
         * Made at its first frame. Its application's own pixels are told the panel's width, or they are stretched as it
         * nears.
         */
        private void drawnFor(int width) {
            if (shown == null) {
                build(kind);
                shown = new CgDocumentContent(panel, cssWidth).relayouts();
            }
            if (width == drawnAt || closed) return;   // closing, its application is no longer this panel's to size
            drawnAt = width;
            document.showAt(width / (float) cssWidth);
        }

        private void round() {
            if (framed == null || framed.box() == null) return;
            corners = corners(framed);
            if (component != null) component.radius(corners);
        }

        @Override
        @Nullable
        public CgInputSurface input() {
            return shown == null ? null : shown.input();
        }

        @Override
        public void close() {
            if (shown != null) shown.close();
        }
    }

    /* A window's corner radius as a share of its width */
    static float corners(WindowFrame window) {
        float width = window.box().width();
        return window.computedStyle().get(BorderRadiusProperties.TOP_LEFT_X).resolve(width) / width;
    }

    float corners() {
        return corners;
    }

    private void build(ApplicationKind kind) {
        panel = new UIDocument();
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(panel.styles());
        themes.followUserSettings();
        // The window it has on the desktop, standing alone: its caption, corners and glass are the theme's
        WindowFrame window = new WindowFrame(kind.displayName());
        framed = window;
        if (kind.icon() != null) window.setIcon(kind.icon());
        window.setApplication(kind);
        window.setTheme(kind.theme());
        window.addClass(WindowFrame.applicationClass(kind.id()));
        window.setActive(true);
        window.minimizeButton().setDisplayed(false);
        window.maximizeButton().setDisplayed(false);
        window.layout(layout -> layout.widthPercent(100).heightPercent(100));
        if (application != null) {
            // Its own controls, so it is managed where it stands
            Button move = action("panel-move", "Move\u2026", () -> CgUiScreen.execute(() -> WorldDesktop.holdApp(kind)));
            Button follow = action("panel-follow", "Following Me", () -> {
            });
            follow.attachListener(() -> {
                carry(!following, false);
                follow.setState("on", following);
            });
            Button toWindow = action("panel-to-window", "Show as Window", () -> CgUiScreen.execute(() -> {
                CgUiScreen.desktop().applicationHost().present(application, Presentation.WINDOW);
                CgUiScreen.open();
            }));
            window.controls().insertAt(0, toWindow);
            window.controls().insertAt(0, follow);
            window.controls().insertAt(0, move);
        }
        // After our buttons, so the application's own sit to their left, as beside a window's
        WindowChrome caption = view.caption();
        if (caption != null) {
            window.setState(WindowFrame.ADOPTED_STATE, true);
            window.adoptChrome(caption);
        }
        // THE HOST'S MARK on a server's application: on a wall it could otherwise pose as anything
        String server = kind.fromServer();
        if (server != null) window.markFromServer(server);
        ClientPortal portal = view.portal(false);
        portal.layout(layout -> layout.widthPercent(100).heightPercent(100));
        window.content().append(portal);
        // Until the application's first drawing, the cover a desktop window opens with
        if (!portal.hasDrawn()) {
            LoadingView cover = LoadingView.cover(kind, null);
            window.content().append(cover);
            panel.scheduler().every(cover, seconds -> {
                if (portal.hasDrawn() && !cover.hasState(LoadingView.LEAVING_STATE)) cover.leave();
            });
        }
        window.onDestroyed.connect(() -> {
            if (!closed) quit.run();
        });
        document.keepThemed(window);
        panel.append(window);
        document.showPopupsIn(panel);
        window.animator().playOpen();
    }

    private static Button action(String style, String tip, Runnable pressed) {
        Button button = new Button("");
        button.addClass(WindowChrome.CAPTION_ACTION_CLASS);
        button.addClass(style);
        button.attachListener(pressed);
        Tooltip.attach(button, tip).addClass(Tooltip.WAIT_CLASS);
        return button;
    }

    /* Under a placement's ghost: moved with the aim, and out of the crosshair's way. Render thread */
    void carried(CgPlacement to) {
        if (component != null) component.at(to).interactive(0);
    }

    void letGo(CgPlacement to) {
        following = held = false;
        if (component != null) component.at(to).interactive(WorldDesktop.within(8, to));
    }

    DesktopApplicationHost.Standing standing() {
        return stands;
    }

    @Override
    public Presentation presentation() {
        return Presentation.WORLD;
    }

    @Override
    public void activate() {
        if (hidden) setShown(true);
    }

    @Override
    public void hide() {
        if (!hidden) setShown(false);
    }

    /* Minimised and restored with the window's own motions, which with no taskbar here are its close and open */
    private void setShown(boolean shown) {
        hidden = !shown;
        CgHostThread.RENDER.run(() -> {
            CgWidgetComponent on = component;
            if (on == null) return;
            if (shown) {
                on.visible(true);
                on.interactive(WorldDesktop.within(8, on.placement()));
                if (framed != null) framed.animator().playRestore();
            } else if (framed == null) {
                on.visible(false);
            } else {
                on.interactive(0);
                framed.animator().playMinimize(() -> {
                    if (hidden) on.visible(false);
                });
            }
        });
        visible.accept(shown);
    }

    @Override
    public void close() {
        if (closed) return;
        leave();
        quit.run();
    }

    @Override
    public void leave() {
        if (closed) return;
        closed = true;
        UP.decrementAndGet();
        CgHostThread.RENDER.run(() -> {
            if (component != null) goOut(component);
            component = null;
            // Placed again, its application is the newer frame's to size and to place sounds from
            if (STANDING.remove(document, this)) {
                document.showAt(0);
                document.document().soundsAt(null);
                document.document().fullscreen().elsewhere(null);
            }
        });
    }

    /*
     * Takes the panel down once its window has played off. Removed from the host's frame, never from inside the panel's
     * own paint, and after a second regardless: a panel out of sight is not painted, and its motion never lands. Render
     * thread.
     */
    private void goOut(CgWidgetComponent going) {
        // Closed by its own button, the window has already played out
        if (hidden || framed == null || framed.document() == null) {
            going.remove();
            return;
        }
        going.interactive(0);
        boolean[] played = new boolean[1];
        framed.animator().playLeave(() -> played[0] = true);   // holds at its end, until removed
        long until = System.nanoTime() + LONGEST_LEAVE_NANOS;
        Connection[] waiting = new Connection[1];
        waiting[0] = CgUiScreen.onHostFrame(() -> {
            if (!played[0] && System.nanoTime() < until) return;
            waiting[0].disconnect();
            going.remove();
        });
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    @Override
    public void showLoading(boolean loading) {
    }

    /* Nowhere on a panel to say it yet: the log has it */
    @Override
    public void showFault(FaultReport report) {
        close();
    }

    @Override
    @Nullable
    public UIElement overflowing() {
        return null;
    }
}
