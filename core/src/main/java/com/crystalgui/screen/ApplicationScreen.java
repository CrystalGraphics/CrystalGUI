package com.crystalgui.screen;

import com.crystalgui.ui.box.Box;
import com.crystalgui.desktop.window.ScreenFrame;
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
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ClientRoot;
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
 * {@link Presentation#HUD} hosts. Its document stays where it runs; a full-window layer of the shell holds a portal to
 * its client, under every pinned window, so switching it to a window and back moves a portal and nothing else.
 */
final class ApplicationScreen implements ScreenUp, ApplicationFrame, DesktopApplicationHost.Releasable {

    /** Its layer: the whole window, its content centred. */
    static final String ROOT_CLASS = "game-screen";
    /** The panel a fault becomes, in its host over the content. */
    static final String FAULT_CLASS = "screen-fault";
    static final String FAULT_HOST_CLASS = "screen-fault-host";
    static final String FAULT_TITLE_CLASS = "screen-fault-title";
    static final String FAULT_DETAIL_CLASS = "screen-fault-detail";

    static final String APP_SCREEN_CLASS = "app-screen";
    /** The strip at its top edge: the content's caption actions, and the switch back to a window. */
    static final String BAR_CLASS = "app-screen-bar";
    static final String FILLING_CLASS = "app-screen-filling";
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
    @Nullable
    private ScreenFrame frame;
    private volatile float[] measured;
    /** Its close is a destroy: {@code close()} or {@code release()}, not the player's close of a kept screen. */
    private boolean destroying;
    /** On the HUD, toggled off. */
    private boolean hudHidden;
    @Nullable
    private ClientRoot client;
    /** Where its content shows in the shell: what its menu's panel is, as a container application. */
    @Nullable
    private ClientPortal portal;
    @Nullable
    private ClientRoot actionsClient;

    private volatile boolean closeRequested;
    /** An open is on its way to the client's thread. */
    private volatile boolean opening;
    private boolean released;
    private boolean ended;

    private final CgScreens.Owner owner = new CgScreens.Owner() {
        @Override
        public void shown() {
            CgUiScreen.gameScreenShown(ApplicationScreen.this);
            CgUiScreen.execute(() -> {
                desktop.windowManager().registry().release(retained);
                CgUiScreen.showApplicationLayer(layer);
                // THE KEYBOARD IS ITS FROM THE OPEN, as a game screen's: a number key over a slot before any click
                if (portal != null) CgUiScreen.shellDocument().focus().requestPointerFocus(portal);
            });
            visible.accept(true);
        }

        /** Closed by the player: kept and hidden, unless its kind or a close destroys it. Covered over an open menu: kept up. */
        @Override
        public void hidden() {
            CgUiScreen.execute(() -> CgUiScreen.hideApplicationLayer(layer));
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
                              @Nullable AppDocument document, Desktop desktop, Runnable quit,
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
        this.desktop = desktop;
        this.quit = quit;
    }

    /** {@link DesktopApplicationHost.Screens}: shows {@code content} as a screen or on the HUD. The shell's thread. */
    static ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                                 UIElement content, Presentation presentation, Runnable quit,
                                 Consumer<Boolean> visible, Runnable evict) {
        Desktop desktop = CgUiScreen.desktop();
        ApplicationScreen screen = new ApplicationScreen(application, kind, presentation, document, desktop, quit,
                visible, evict);
        screen.build(content);
        if (presentation == Presentation.HUD) CgUiScreen.showApplicationLayer(screen.layer);
        // A MENU'S SCREEN IS THE HOST'S CONTAINER SCREEN, which pairs with it as the menu opens: a container's or the game's
        else if (kind.menuType() == null) CgHostThread.CLIENT.run(screen::open);
        return screen;
    }

    /** The shell's thread. */
    private void build(UIElement content) {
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
        // ASKED WHERE THE CONTENT LIVES: what it builds there belongs to its document's sequence.
        WindowChrome chrome = document == null ? WindowChrome.of(content) : document.ask(() -> WindowChrome.of(content));
        UIElement actions = chrome == null ? null
                : document == null ? chrome.captionActions() : document.ask(chrome::captionActions);
        // Its window, behind what it shows; not over the HUD, where an application is a bare overlay
        if (presentation != Presentation.HUD && application != null && document != null && kind.screen().isFramed()) {
            frame = new ScreenFrame(kind.displayName(), kind.icon(), this::hide);
            if (kind.screen().filling()) layer.addClass(FILLING_CLASS);
            layer.append(frame.backing());
        }
        if (document == null) {
            layer.append(content);
        } else {
            // CENTRED IN ITS CLIENT, at its own size, unless it fills: a portal has no size but the one it is given.
            client = document.ask(() -> kind.screen().filling() ? document.openClient(content) : centred(content));
            portal = document.portalTo(client);
            layer.append(portal);
            // ITS POPUPS IN THE SHELL'S TOP LAYER, as a window's are.
            document.showPopupsIn(CgUiScreen.shellDocument());
            // ITS CAPTION ACTIONS IN A CLIENT OF THEIR OWN, as a window adopts them, beside the switch.
            if (actions != null) actionsClient = document.ask(() -> {
                actions.setState(WindowFrame.ADOPTED_CHROME_STATE, true);
                return document.openClient(actions);
            });
        }
        if (presentation == Presentation.HUD || application == null) return;
        Button toWindow = new Button("");
        toWindow.addClass(WindowChrome.CAPTION_ACTION_CLASS);
        toWindow.addClass(TO_WINDOW_CLASS);
        toWindow.attachListener(() -> desktop.applicationHost().present(application, Presentation.WINDOW));
        Tooltip.attach(toWindow, "Show in a window").addClass(Tooltip.WAIT_CLASS);
        if (frame != null) {
            if (kind.fromServer() != null) frame.markFromServer(kind.fromServer());
            if (actionsClient != null) frame.addChrome(document.portalTo(actionsClient).beside(portal));
            else if (actions != null) frame.addChrome(actions);
            frame.addButton(toWindow);
            layer.append(frame.caption());
            layer.onConnected(() -> layer.document().scheduler().every(layer, seconds -> placeFrame()));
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
        if (actionsClient != null) bar.append(document.portalTo(actionsClient).beside(portal));
        else if (actions != null) bar.append(actions);
        bar.append(toWindow);
        layer.append(bar);
    }

    /* Each frame on the shell's thread: the window round the content, wherever the content is */
    private void placeFrame() {
        Box slot = portal == null ? null : portal.box();
        if (slot == null || ended) return;
        if (kind.screen().filling()) {
            frame.around(slot.x(), slot.y(), slot.width(), slot.height());
            return;
        }
        // Its content's own box is the application's thread's to read: this frame shows the last answer
        float shell = slot.zoom();
        document.execute(() -> {
            UIElement centre = client.content();
            Box shown = centre.children().isEmpty() ? null : centre.children().get(0).box();
            if (shown != null) {
                float scale = shown.zoom() / shell;
                measured = new float[]{shown.worldX() * scale, shown.worldY() * scale,
                        shown.width() * scale, shown.height() * scale};
            }
        });
        float[] at = measured;
        if (at == null) return;
        // Content that takes the whole page leaves its window nowhere to show: it is inset, as a filling one is
        if (at[2] >= slot.width() - 0.5f || at[3] >= slot.height() - 0.5f) layer.addClass(FILLING_CLASS);
        frame.around(slot.x() + at[0], slot.y() + at[1], at[2], at[3]);
    }

    /* The box is in the document before it takes the content, which must not leave it */
    private ClientRoot centred(UIElement content) {
        UIElement centre = new UIElement();
        centre.addClass(ClientRoot.CENTRED);
        ClientRoot opened = document.openClient(centre);
        centre.append(content);
        return opened;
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
    public void release() {
        released = true;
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
        ClientRoot shown = client;
        return shown == null ? null : shown.overflowing();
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
            CgUiScreen.hideApplicationLayer(layer);
            if (document != null) document.stopTheming(layer);
        });
        ClientRoot shown = client, actions = actionsClient;
        if (document != null && shown != null) document.execute(() -> document.removeClient(shown));
        if (document != null && actions != null) document.execute(() -> document.removeClient(actions));
        if (!released) quit.run();
    }
}
