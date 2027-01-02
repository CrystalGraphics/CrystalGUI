package com.crystalgui.screen;

import com.crystalgui.ui.box.Box;
import com.crystalgui.desktop.window.WindowRegistry;
import java.util.Locale;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ApplicationView;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.desktop.window.LoadingView;

/**
 * An application shown as a game screen, or pinned over the game on the HUD: the {@link Presentation#SCREEN} and
 * {@link Presentation#HUD} hosts: a full-window layer of the shell, under every pinned window, holding a portal to the
 * application's {@link ApplicationView}.
 */
final class ApplicationScreen implements ScreenUp, ApplicationFrame {

    /** Its layer: the whole window, its content centred. */
    static final String ROOT_CLASS = "game-screen";
    /** The panel a fault becomes, in its host over the content. */
    static final String FAULT_CLASS = "screen-fault";
    static final String FAULT_HOST_CLASS = "screen-fault-host";
    static final String FAULT_TITLE_CLASS = "screen-fault-title";
    static final String FAULT_DETAIL_CLASS = "screen-fault-detail";

    static final String APP_SCREEN_CLASS = "app-screen";
    /** What holds the page and its window, which grows and shrinks as one while the layer fades. */
    static final String STAGE_CLASS = "app-screen-stage";
    /** The strip at its top edge: the content's caption actions, and the switch back to a window. */
    static final String BAR_CLASS = "app-screen-bar";
    static final String FRAMED_CLASS = "app-screen-framed";
    static final String TO_WINDOW_CLASS = "app-screen-to-window";

    @Nullable
    private final Application application;
    private final ApplicationKind kind;
    private final Presentation presentation;
    @Nullable
    private final AppDocument document;
    private final Desktop desktop;
    private final Runnable quit;
    /** Told as it hides and shows: the instance's life. */
    private final Consumer<Boolean> visible;
    /** Hidden, it counts against the desktop's one cap of hidden things; past it, evicted. */
    private final WindowRegistry.Retained retained;
    private final UIElement layer = new UIElement();
    private final UIElement stage = new UIElement();
    /* The layer's opening or closing motion; the shell's thread */
    @Nullable
    private Connection motion;
    private boolean closing;
    /* The window about it, as on the desktop; null for a frameless screen */
    @Nullable
    private WindowFrame frame;
    /* Whether its window goes round content smaller than the screen, once that is known */
    private boolean decided, fitted;
    /* Opened over the desktop, which its close button goes back to */
    private volatile boolean fromDesktop;
    private volatile float[] measured;
    /** Its close is a destroy: {@code close()} or {@code release()}, not the player's close of a kept screen. */
    private boolean destroying;
    /** On the HUD, toggled off. */
    private boolean hudHidden;
    @Nullable
    private final ApplicationView view;
    /** Where its content shows in the shell: what its menu's panel is, as a container application. */
    @Nullable
    private ClientPortal portal;

    private volatile boolean closeRequested;
    /** An open is on its way to the client's thread. */
    private volatile boolean opening;
    /* Given up to another frame, which the application now shows in */
    private boolean left;
    private boolean ended;

    private final CgScreens.Owner owner = new CgScreens.Owner() {
        @Override
        public void shown() {
            CgUiScreen.gameScreenShown(ApplicationScreen.this);
            CgUiScreen.execute(() -> {
                desktop.windowManager().registry().release(retained);
                CgUiScreen.showApplicationLayer(layer);
                play(WindowAnimator.OPENING, () -> { });
                // THE KEYBOARD IS ITS FROM THE OPEN, as a game screen's: a number key over a slot before any click
                if (portal != null) CgUiScreen.shellDocument().focus().requestPointerFocus(portal);
            });
            if (!left) visible.accept(true);
        }

        /** Closed by the player: kept and hidden, unless its kind or a close destroys it. Covered over an open menu: kept up. */
        @Override
        public void hidden() {
            CgUiScreen.execute(ApplicationScreen.this::putAway);
            CgUiScreen.gameScreenLeft(ApplicationScreen.this);
            // COVERED, ITS MENU STILL OPEN (a recipe viewer over it, handed back by Escape): neither hidden nor closed, so
            // a container's session keeps its menu
            boolean menuOpen = kind.menuType() != null && !CgUiScreen.menuClosed();
            if (menuOpen && !destroying && application != null) return;
            // A GAME'S MENU'S APPLICATION ENDS WITH THE MENU
            boolean menuEnded = kind.menuType() != null && kind.container() == null;
            if (destroying || application == null || kind.screen().destroysOnClose() || menuEnded) {
                dispose();
                return;
            }
            visible.accept(false);
            CgUiScreen.execute(() -> desktop.windowManager().registry().retain(retained));
        }

        @Override
        public boolean pausesGame() {
            return kind.screen().pausesGame();
        }

        /** A screen with a background covers the window, so the HUD drawn over screens would land on it. */
        @Override
        public boolean hidesHud() {
            return kind.screen().background() != ApplicationKind.Screen.Background.NONE;
        }

        @Override
        public boolean textInputArea(float[] out) {
            float[] area = CgUiScreen.textInputArea();
            if (area == null) return false;
            System.arraycopy(area, 0, out, 0, 4);
            return true;
        }

        @Override
        public boolean panel(float[] out) {
            return false;
        }

        @Override
        public int hoveredSlot() {
            return -1;
        }

        @Override
        public float[] slotPlaces() {
            return null;
        }
    };

    private ApplicationScreen(@Nullable Application application, ApplicationKind kind, Presentation presentation,
                              @Nullable AppDocument document, @Nullable ApplicationView view, Desktop desktop,
                              Runnable quit,
                              Consumer<Boolean> visible, Runnable evict) {
        this.visible = visible;
        this.retained = new WindowRegistry.Retained() {
            @Override
            public boolean canDiscard() {
                return true;
            }

            @Override
            public void evict() {
                evict.run();
            }
        };
        this.application = application;
        this.kind = kind;
        this.presentation = presentation;
        this.document = document;
        this.view = view;
        this.desktop = desktop;
        this.quit = quit;
    }

    /** {@link DesktopApplicationHost.Screens}: shows {@code content} as a screen or on the HUD. The shell's thread. */
    static ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                                 @Nullable ApplicationView view, UIElement content, Presentation presentation, Runnable quit,
                                 Consumer<Boolean> visible, Runnable evict) {
        Desktop desktop = CgUiScreen.desktop();
        ApplicationScreen screen = new ApplicationScreen(application, kind, presentation, document, view, desktop, quit,
                visible, evict);
        screen.fromDesktop = CgUiScreen.isOpen();
        screen.build(content);
        if (presentation == Presentation.HUD) CgUiScreen.showApplicationLayer(screen.layer);
        // A MENU'S SCREEN IS THE HOST'S CONTAINER SCREEN, which pairs with it as the menu opens: a container's or the game's
        else if (kind.menuType() == null) CgHostThread.CLIENT.run(screen::open);
        return screen;
    }

    /** The shell's thread. */
    private void build(UIElement content) {
        stage.addClass(STAGE_CLASS);
        layer.append(stage);
        layer.addClass(ROOT_CLASS);
        layer.addClass(APP_SCREEN_CLASS);
        layer.addClass(WindowFrame.applicationClass(kind.id()));
        if (presentation == Presentation.HUD) {
            // ON THE HUD IT TAKES NO INPUT: presses go through to the game.
            layer.set(Attribute.HIT_TRANSPARENT, true);
        } else {
            layer.addClass("app-screen-" + kind.screen().background().name().toLowerCase(Locale.ROOT));
        }
        if (document != null) document.keepThemed(layer);
        else layer.setTheme(kind.theme());
        // A screen with no view (no document of its own, or a launch that failed) holds the content itself
        WindowChrome chrome = view != null ? null : WindowChrome.of(content);
        UIElement actions = view == null ? chrome == null ? null : chrome.captionActions() : null;
        if (view != null) {
            WindowChrome caption = view.caption();
            if (caption != null) actions = caption.captionActions();
        }
        // The window it has on the desktop, standing alone; not over the HUD, where an application is a bare overlay
        if (presentation != Presentation.HUD && application != null && view != null && kind.screen().isFramed()) {
            layer.addClass(FRAMED_CLASS);
            frame = window();
            stage.append(frame);
        }
        if (view == null) {
            stage.append(content);
        } else {
            // CENTRED, at its own size, unless it fills: a portal has no size but the one it is given.
            portal = view.portal(!kind.screen().filling());
            if (frame == null) stage.append(portal);
            else {
                portal.layout(l -> l.widthPercent(100f).heightPercent(100f));
                frame.content().append(portal);
            }
            // ITS POPUPS IN THE SHELL'S TOP LAYER, as a window's are.
            document.showPopupsIn(CgUiScreen.shellDocument());
        }
        if (presentation == Presentation.HUD || application == null) return;
        Button toWindow = new Button("");
        toWindow.addClass(frame != null ? WindowFrame.MAXIMIZE_CLASS : WindowChrome.CAPTION_ACTION_CLASS);
        toWindow.addClass(TO_WINDOW_CLASS);
        toWindow.attachListener(() -> desktop.applicationHost().present(application, Presentation.WINDOW));
        Tooltip.attach(toWindow, "Show in a window").addClass(Tooltip.WAIT_CLASS);
        if (frame != null) {
            // Where the window's maximise is
            frame.controls().insertAt(frame.controls().children().indexOf(frame.closeButton()), toWindow);
            if (!kind.screen().filling()) layer.onConnected(() -> layer.document().scheduler().every(layer, seconds -> fit()));
            return;
        }
        UIElement bar = new UIElement();
        bar.addClass(BAR_CLASS);
        bar.setState(WindowFrame.ADOPTED_CHROME_STATE, true);
        // THE HOST'S MARK on a server's application, in the shell's strip where its documents cannot reach
        if (kind.fromServer() != null) {
            UIText mark = new UIText(kind.fromServer());
            mark.addClass(WindowFrame.SERVER_MARK_CLASS);
            Tooltip.attach(mark, "From the server: " + kind.fromServer()).addClass(Tooltip.WAIT_CLASS);
            bar.append(mark);
        }
        if (actions instanceof ClientPortal its) bar.append(its.beside(portal));
        else if (actions != null) bar.append(actions);
        bar.append(toWindow);
        stage.append(bar);
    }

    /* Plays the layer's motion under a window's state name, then {@code done}. The shell's thread */
    private void play(String state, Runnable done) {
        stopMotion();
        motion = layer.playState(state, () -> {
            done.run();
            stopMotion();
        });
    }

    private void stopMotion() {
        Connection was = motion;
        motion = null;
        closing = false;
        if (was != null) was.disconnect();
    }

    /* Off the screen: it closes as a window does, then leaves the shell. The shell's thread */
    private void putAway() {
        if (closing) return;
        play(WindowAnimator.CLOSING, () -> {
            CgUiScreen.hideApplicationLayer(layer);
            if (ended && document != null) document.stopTheming(layer);
        });
        closing = motion != null;
    }

    /* Before the portal goes in: its glass and its caption are the window's, found by looking up from it */
    private WindowFrame window() {
        WindowFrame window = new WindowFrame(kind.displayName());
        if (kind.icon() != null) window.setIcon(kind.icon());
        window.setApplication(kind);
        window.addClass(WindowFrame.applicationClass(kind.id()));
        window.setActive(true);
        window.minimizeButton().setDisplayed(false);
        window.maximizeButton().setDisplayed(false);
        // THE CLOSE BUTTON PUTS THE SCREEN AWAY, unless the screen's own close ends it (destroyOnClose)
        window.standAlone(kind.screen().destroysOnClose() ? this::close : this::putScreenDown, this::close);
        if (!kind.screen().destroysOnClose()) window.setCloseTip(WindowFrame.MINIMIZE_TOOLTIP);
        WindowChrome caption = view.caption();
        if (caption != null) {
            window.setState(WindowFrame.ADOPTED_STATE, true);
            window.adoptChrome(caption);
        }
        // THE HOST'S MARK on a server's application, in the caption, which its documents cannot reach
        if (kind.fromServer() != null) window.markFromServer(kind.fromServer());
        return window;
    }

    /* Off the screen by its close button: back to the desktop where it came from one, as a minimised window is */
    private void putScreenDown() {
        boolean back = fromDesktop && !kind.screen().destroysOnClose();
        CgHostThread.CLIENT.run(() -> {
            if (CgUiScreen.screenUp() != this) return;
            CgScreens.close(owner);
            if (back) CgUiScreen.open();
        });
    }

    /*
     * Each frame on the shell's thread: content smaller than the screen gets a window its own size, once the client is
     * laid out at the screen's; content that takes the whole page leaves the window as large as the screen.
     */
    private void fit() {
        Box slot = portal == null ? null : portal.box();
        if (slot == null || ended || (decided && !fitted) || frame.box() == null) return;
        float shell = slot.zoom();
        document.execute(() -> {
            Box page = view.client().box();
            UIElement content = view.content();
            Box shown = content == null ? null : content.box();
            if (page != null && shown != null) {
                measured = new float[]{page.width() * page.zoom() / shell, page.height() * page.zoom() / shell,
                        shown.width() * shown.zoom() / shell, shown.height() * shown.zoom() / shell};
            }
        });
        float[] at = measured;
        if (at == null || Math.abs(at[0] - slot.width()) > 1.5f || Math.abs(at[1] - slot.height()) > 1.5f
                || !(at[2] > 0 && at[3] > 0)) return;
        boolean smaller = at[2] < slot.width() - 0.5f && at[3] < slot.height() - 0.5f;
        if (!decided) {
            decided = true;
            fitted = smaller;
        }
        // Once fitted, only a page that has grown moves it
        if (!fitted || (at[2] <= slot.width() + 0.5f && at[3] <= slot.height() + 0.5f && !smaller)) return;
        Box around = frame.box();
        frame.resizeTo(at[2] + around.width() - slot.width(), at[3] + around.height() - slot.height());
    }

    /** The client's thread. */
    private void open() {
        opening = false;
        CgScreens.open(owner);
        if (CgUiScreen.screenUp() != this) {
            // No host took it (a server, a test): nothing will call hidden, so it ends here.
            CrystalGuiCore.LOGGER.warn("[cgui] '{}' did not open as a screen: no host screen", kind.id());
            dispose();
        }
    }

    // ── ApplicationFrame ────────────────────────────────────────────────────────────────────────────────────────

    @Override
    public Presentation presentation() {
        return presentation;
    }

    @Override
    public void activate() {
        if (presentation == Presentation.HUD) {
            if (!hudHidden) return;
            hudHidden = false;
            desktop.windowManager().registry().release(retained);
            CgUiScreen.showApplicationLayer(layer);
            visible.accept(true);
            return;
        }
        fromDesktop = CgUiScreen.isOpen();
        // ONE OPEN AT A TIME: a launcher activates the instance it finds, then the one it was answered
        if (CgUiScreen.screenUp() != this && !opening) {
            opening = true;
            CgHostThread.CLIENT.run(this::open);
        }
    }

    @Override
    public void hide() {
        if (presentation == Presentation.HUD) {
            if (hudHidden) return;
            hudHidden = true;
            CgUiScreen.hideApplicationLayer(layer);
            visible.accept(false);
            desktop.windowManager().registry().retain(retained);
            return;
        }
        CgHostThread.CLIENT.run(() -> {
            if (CgUiScreen.screenUp() == this) CgScreens.close(owner);
        });
    }

    @Override
    public void close() {
        destroying = true;
        if (presentation == Presentation.HUD || hudHidden) {
            dispose();
            return;
        }
        CgHostThread.CLIENT.run(() -> {
            if (CgUiScreen.screenUp() == this) CgScreens.close(owner);
            else dispose();
        });
    }

    @Override
    public void leave() {
        left = true;
        close();
    }

    /** The loading view over the content while one shows; a HUD shows none and says so. */
    @Override
    public void showLoading(boolean loading) {
        if (presentation == Presentation.HUD) {
            if (loading) CrystalGuiCore.LOGGER.info("[cgui] '{}' is pinned over the game before its state has arrived", kind.id());
            return;
        }
        CgUiScreen.execute(() -> {
            if (loading == (loadingCover != null)) return;
            if (loading) {
                loadingCover = LoadingView.cover(kind, this::close);
                layer.append(loadingCover);
            } else {
                loadingCover.leave();
                loadingCover = null;
            }
        });
    }

    @Override
    public void loading(String doing, float progress) {
        CgUiScreen.execute(() -> {
            if (loadingCover != null) loadingCover.says(doing, progress);
        });
    }

    @Nullable
    private LoadingView loadingCover;

    /** The fault view, in place of the content: the player closes it and the application with it. */
    @Override
    public void setTheme(@Nullable String id) {
        layer.setTheme(id);
    }

    @Override
    public void showFault(FaultReport report) {
        CgUiScreen.execute(() -> {
            layer.removeAll();
            layer.set(Attribute.HIT_TRANSPARENT, false);
            UIElement host = new UIElement();
            host.addClass(FAULT_HOST_CLASS);
            UIElement panel = new UIElement();
            panel.addClass(FAULT_CLASS);
            UIText title = new UIText(report.title());
            title.addClass(FAULT_TITLE_CLASS);
            UIText why = new UIText(report.reason());
            why.addClass(FAULT_DETAIL_CLASS);
            Button close = new Button("Close");
            close.onPressed.connect(this::close);
            panel.append(title, why, close);
            host.append(panel);
            layer.append(host);
        });
    }

    @Override
    public boolean isClosed() {
        return ended;
    }

    @Override
    @Nullable
    public UIElement overflowing() {
        return view == null ? null : view.client().overflowing();
    }

    // ── ScreenUp ────────────────────────────────────────────────────────────────────────────────────────────────

    /** Where its content shows in the shell, its layer when it has no document of its own. */
    UIElement panelElement() {
        return portal != null ? portal : layer;
    }

    @Override
    public long presentedFrames() {
        return document != null ? document.presentedFrames() : -1L;
    }

    /** Whether its content is {@code shown}'s. */
    boolean shows(UIDocument shown) {
        return document != null && document.document() == shown;
    }

    @Override
    public CgScreens.Owner owner() {
        return owner;
    }



    @Override
    public boolean closesOn(int key) {
        return kind.screen().closesOn(key);
    }

    @Override
    public void requestClose() {
        closeRequested = true;
    }

    @Override
    public boolean takeCloseRequest() {
        boolean asked = closeRequested;
        closeRequested = false;
        return asked;
    }


    @Override
    public void run(Consumer<UIDocument> work) {
        if (document != null) document.run(() -> work.accept(document.document()));
        else CgUiScreen.run(() -> work.accept(desktop.document()));
    }

    /** Gone for good: its layer and client go, and the application quits unless another host took it. */
    @Override
    public void dispose() {
        if (ended) return;
        ended = true;
        CgUiScreen.execute(() -> {
            desktop.windowManager().registry().release(retained);
            // Closing, it leaves the shell as its motion ends
            if (closing) return;
            CgUiScreen.hideApplicationLayer(layer);
            if (document != null) document.stopTheming(layer);
        });
        if (!left) quit.run();
    }
}
