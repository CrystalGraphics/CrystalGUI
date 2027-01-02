package com.crystalgui.screen;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.control.Button;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.widget.CgWidgetContent;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.desktop.app.DesktopApplicationHost;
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
final class WorldFrame implements ApplicationFrame, DesktopApplicationHost.Releasable {

    /* Made and framed on the render thread: a document's signals belong to the thread that made it */
    private UIDocument panel;
    private final AppDocument document;
    private final Runnable quit;
    private final Consumer<Boolean> visible;
    private final ClientRoot client;
    /* What the content puts in its window's title bar */
    @Nullable
    private AppDocument.Caption caption;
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

    private WorldFrame(AppDocument document, ClientRoot client, Runnable quit, Consumer<Boolean> visible) {
        this.document = document;
        this.client = client;
        this.quit = quit;
        this.visible = visible;
    }

    /* The shell's thread */
    static ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                                 UIElement content, @Nullable DesktopApplicationHost.Standing stands, Runnable quit,
                                 Consumer<Boolean> visible) {
        Objects.requireNonNull(document, "an application in the world has a document of its own");
        Objects.requireNonNull(stands, "and a place to stand");
        ClientRoot client = document.ask(() -> document.openClient(content));
        WorldFrame frame = new WorldFrame(document, client, quit, visible);
        frame.caption = document.ask(() -> document.openCaption(WindowChrome.of(content), client));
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
                    stands.placement()).pixels(pixels).backdrop(true).interactive(8);
            // The application's own document is where its widgets are, not the panel's
            document.document().soundsAt(stands.placement());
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
            if (width == drawnAt) return;
            drawnAt = width;
            document.showAt(width / (float) cssWidth);
        }

        private void round() {
            if (framed == null || framed.box() == null) return;
            corners = corners(framed);
            if (component != null) component.radius(corners);
        }

        @Override
        public boolean mouse(CgSystemInput.Mouse.Event event) {
            return shown != null && shown.mouse(event);
        }

        @Override
        public boolean key(CgSystemInput.Keyboard.Event event) {
            return shown != null && shown.key(event);
        }

        @Override
        public boolean composition(String text, int caret) {
            return shown != null && shown.composition(text, caret);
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
        if (caption != null) {
            window.setState(WindowFrame.ADOPTED_STATE, true);
            window.adoptChrome(document.captionOf(caption));
        }
        // THE HOST'S MARK on a server's application: on a wall it could otherwise pose as anything
        String server = kind.fromServer();
        if (server != null) window.markFromServer(server);
        UIElement portal = document.portalTo(client);
        portal.layout(layout -> layout.widthPercent(100).heightPercent(100));
        window.content().append(portal);
        window.onDestroyed.connect(() -> {
            if (!closed) quit.run();
        });
        document.keepThemed(window);
        panel.append(window);
        document.showPopupsIn(panel);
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
        if (component != null) component.at(to).interactive(8);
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

    private void setShown(boolean shown) {
        hidden = !shown;
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.visible(shown);
        });
        visible.accept(shown);
    }

    @Override
    public void close() {
        if (closed) return;
        release();
        quit.run();
    }

    @Override
    public void release() {
        if (closed) return;
        closed = true;
        UP.decrementAndGet();
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.remove();
            component = null;
            // Placed again, its application is the newer frame's to size and to place sounds from
            if (STANDING.remove(document, this)) {
                document.showAt(0);
                document.document().soundsAt(null);
            }
        });
        document.execute(() -> {
            document.closeCaption(caption);
            document.removeClient(client);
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
