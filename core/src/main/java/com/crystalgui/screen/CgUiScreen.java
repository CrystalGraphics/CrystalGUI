package com.crystalgui.screen;

import com.crystalgraphics.input.CgHostInput;
import com.crystalgraphics.world.placement.client.CgPlacing;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.fs.Resource;
import com.crystalgui.application.Presentation;

import com.crystalgui.application.ApplicationKind;

import com.crystalgui.application.ApplicationFrame;

import com.crystalgui.desktop.app.DesktopApplicationHost;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.input.CgDragDrop;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgui.ui.box.Box;
import com.crystalgraphics.loading.CgLoadingScreen;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgKeyBindings;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.render.CgFrameClock;
import com.crystalgraphics.lifecycle.rehearsal.CgRehearsal;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.storage.config.CgLocalConfigStorage;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.settings.UserSettingsStore;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.storage.CrystalGuiDownloads;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ApplicationView;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgraphics.api.canvas.CgCanvasPresenter;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.CgUiViewport;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Consumer;
import com.crystalgui.widget.game.ContainerSlots;

/**
 * <b>The client's one desktop, and its screen.</b> A game builds and throws away its screen object constantly, so the
 * desktop, its windows and the applications in them live here and outlive every screen: they paint at CrystalGraphics'
 * GUI stages, take input at its {@code SCREEN} input stage, and put the desktop up as the engine's screen
 * ({@code CgScreens}).
 *
 * <pre>{@code
 * CgUiScreen.install();             // once, at client start: what CgUiClientLifecycle does
 * CgUiScreen.open();                // the Show Desktop key: the desktop, nothing on it touched
 * CgUiScreen.openApplication();     // the primary application forward, launched if nothing runs it
 * CgUiScreen.close();               // the game has the mouse back at once; the desktop plays itself off over it
 * MyApp.KIND.open().as(Presentation.SCREEN).show();   // an application over the game, no desktop; one at a time
 * CgUiScreen.closeScreen();         // that screen, at the next tick
 * CgUiScreen.dispose();             // game shutdown
 * }</pre>
 *
 * <p>What a host or a tool reads and adds:</p>
 *
 * <pre>{@code
 * if (CgUiScreen.mode() == CgUiScreen.Mode.HUD) ...           // decided once a host frame
 * CgUiScreen.run(() -> desktop.minimise(window));             // on the desktop's document, waited for
 * Runnable off = CgUiScreen.onHotKey(key -> hud.key(key));    // before the desktop, unless a text field has focus
 * Runnable off = CgUiScreen.onKeyLeft(key -> hud.key(key));   // what the desktop left, before the game
 * }</pre>
 *
 * <ul>
 *   <li>Nothing opens while CrystalGraphics' loading screen shows: the open is dropped, and logged.</li>
 *   <li>Closing the screen destroys nothing: the desktop, its windows and every running application outlive it. Only
 *       {@link #dispose} ends them, at shutdown.</li>
 *   <li>{@link #tick} runs at the end of every host frame (the client lifecycle's {@code onFrame}): it reads the game,
 *       binds the workspace to the connection, retries a launch and decides the next frame's {@link Mode}. A host
 *       opening an application before its first frame calls it once itself.</li>
 *   <li>Static and the render thread's; what the desktop's document writes back is volatile.</li>
 * </ul>
 */
public final class CgUiScreen {

    /** The order the desktop paints and takes input at, on {@code HUD} and {@code SCREEN}: the game's own interface. */
    public static final int ORDER = CgRenderStage.SCREEN_WIDGETS;

    /** The class the desktop's document carries: a theming hook. */
    public static final String ROOT_CLASS = "host-root";

    /** What the desktop is showing this host frame. */
    public enum Mode {
        /** Our screen is up: the whole desktop, taking input. */
        DESKTOP,
        /** An application's screen is up, a layer of the shell; pinned windows draw over it and take their presses. */
        GAME_SCREEN,
        /** Another screen is up over pinned windows: the window layer, taking the presses that land on it. */
        OVERLAY,
        /** No screen is up and windows are pinned: the window layer over the game, taking no input. */
        HUD,
        /** Our screen has closed and the desktop is playing itself off over the game, taking no input. */
        LEAVING,
        /** Nothing shows. */
        NONE;

        /**
         * What the desktop shows, from what is up and what the desktop holds.
         *
         * @param ourScreenUp the desktop's screen is the one in front
         * @param gameScreenUp one of our game screens is the one in front
         * @param anyScreenUp some screen is up, ours or another's
         * @param attached    the desktop is in its document's tree
         * @param pinned      a window is pinned
         */
        public static Mode of(boolean ourScreenUp, boolean gameScreenUp, boolean anyScreenUp, boolean attached,
                              boolean pinned) {
            if (ourScreenUp) return DESKTOP;
            if (gameScreenUp) return GAME_SCREEN;
            if (!attached || !pinned) return NONE;
            return anyScreenUp ? OVERLAY : HUD;
        }

        /** Whether it takes input. */
        public boolean isInteractive() {
            return this == DESKTOP || this == GAME_SCREEN || this == OVERLAY;
        }

        /** Whether menus, dialogs and tooltips paint with it. */
        public boolean paintsTopLayer() {
            return isInteractive();
        }

        /** Whether the whole desktop is drawn, taskbar and all: up, or playing itself off. */
        public boolean paintsWhole() {
            return this == DESKTOP || this == LEAVING;
        }

        /** Whether it is the whole desktop and has the surface, its input with it. */
        public boolean coversSurface() {
            return this == DESKTOP;
        }
    }

    private static final boolean TRACE = Boolean.getBoolean("crystalgui.startup.trace");
    /** How long a close waits for the desktop to play itself off: past it, the screen closes whatever still plays. */
    private static final long LEAVE_LONGEST_NANOS = 1_000_000_000L;
    /** The key category the desktop's keys are declared in. */
    private static final String KEY_CATEGORY = "crystalgui:keys";
    /** Under which the desktop's arrangement is recorded. */
    private static final String DESKTOP_ID = "client";

    private static volatile boolean installed;
    /** The stages, the input stage and the key outlive a dispose: registered once, they read what is installed. */
    private static boolean attached;
    /** The one input router, at the {@code SCREEN} input stage. */
    private static final CgUiScreenInput INPUT = new CgUiScreenInput();
    /** {@link CgFrameClock#frameIndex()} of the last frame an arm painted in. Render thread. */
    private static long paintedFrame = -1L;
    /** A probe's one-shot paint in place of the next. Render thread. */
    @Nullable
    private static BiConsumer<CgStageFrame, CgCanvasPresenter> replacement;

    @Nullable
    private static volatile GameState game;
    @Nullable
    private static volatile UIDocument document;
    @Nullable
    private static volatile Desktop desktop;
    @Nullable
    private static volatile DesktopConnection connection;
    @Nullable
    private static volatile CgUiViewport viewport;
    @Nullable
    private static volatile DesktopContent[] contents;
    /** What the applications that run in documents of their own are framed from, before the desktop. */
    private static final ApplicationDocuments appDocuments = new ApplicationDocuments();
    /** The primary application, once launched. Written on the document. */
    @Nullable
    private static volatile Application primary;

    /** The game screen up, between the host's {@code shown} and {@code hidden}; null for none. */
    @Nullable
    private static volatile ScreenUp gameScreen;

    /** What this host frame shows. Decided at the end of the last, and when the desktop's own screen comes or goes. */
    private static volatile Mode mode = Mode.NONE;
    private static boolean foreignScreenWasUp;

    /** The key asked for the primary application forward; consumed once it is raised. */
    private static volatile boolean raiseOnShow;
    /** A launch was wanted and could not be done; retried each host frame until a window exists. */
    private static volatile boolean launchPending;
    /** What the pending launch opens; empty for the application itself. */
    private static volatile List<Resource> launchOpens = List.of();
    /** Whether the last session's applications were relaunched. On the document. */
    private static boolean sessionRestored;

    /** The close waiting for the desktop to play itself off, and since when. */
    @Nullable
    private static volatile boolean leaving;
    private static volatile long leavingSince;
    /** The desktop has played itself off. Written on the document. */
    private static volatile boolean left;
    /** Whether the desktop is on screen, so a reopen plays it in only from off screen. The document's. */
    private static boolean onScreen = true;

    @Nullable
    private static DesktopRehearsal rehearsal;
    private static boolean rehearsed;
    private static volatile boolean painted;
    private static long traceNanos;

    /** The desktop as the engine's screen: what opens it, hears it come and go, and takes its Escape. */
    private static final CgScreens.Owner OWNER = new CgScreens.Owner() {
        @Override
        public void shown() {
            CgUiScreen.shown();
        }

        @Override
        public void hidden() {
            CgUiScreen.hidden();
        }

        @Override
        public void escape() {
            close();
        }

        @Override
        public boolean covers(float x, float y) {
            return input().covers(x, y);
        }

        /** It covers the window, so the HUD drawn over screens (1.21.6 to 26.0) would land on it. */
        @Override
        public boolean hidesHud() {
            return true;
        }

        @Override
        public boolean textInputArea(float[] out) {
            // A panel in the world being typed in, else the desktop's own field
            if (CgHostInput.textInputArea(out)) return true;
            float[] area = CgUiScreen.textInputArea();
            if (area == null) return false;
            System.arraycopy(area, 0, out, 0, 4);
            return true;
        }
    };

    /**
     * The window a menu shows in, on the desktop: its client box is the host container screen's panel. Set by the menu's
     * owner as the menu opens; read on the document by its readout.
     */
    @Nullable
    static volatile UIElement menuPanel;
    /** The document of the application its menu shows in: whose slots the host's screen reads. */
    @Nullable
    private static volatile UIDocument menuDocument;
    /** The desktop's screen comes back at the next tick, without playing in: a menu shown on it closed. */
    private static volatile boolean returnAfterMenu;

    /** The desktop as a menu's target: it stays up and draws as it does, its panel the window's client box. */
    private static final CgScreens.Owner DESKTOP_TARGET = new CgScreens.Owner() {
        @Override
        public void shown() {
            returnAfterMenu = false;
            // IN PLACE: the desktop's own screen was replaced, not closed, so it does not play in again
            onScreen = true;
            CgUiScreen.shown();
        }

        @Override
        public void hidden() {
            CgUiScreen.hidden();
            returnAfterMenu = true;
        }

        @Override
        public boolean hidesHud() {
            return true;
        }

        @Override
        public boolean textInputArea(float[] out) {
            return OWNER.textInputArea(out);
        }

        @Override
        public boolean covers(float x, float y) {
            return OWNER.covers(x, y);
        }

        @Override
        public boolean panel(float[] out) {
            return menuPanelRect(out);
        }
    };

    /** Where the menu's host screen goes now: the desktop, or an application shown as a screen. */
    private static volatile CgScreens.Owner menuTarget = DESKTOP_TARGET;

    /**
     * The owner of every menu a container application shows: the host's container screen over the game's menu, drawn by
     * its target. Answered at once as the menu opens; its application, arriving later, retargets it.
     */
    private static final CgScreens.Owner MENU_OWNER = new CgScreens.Owner() {
        @Override
        public void shown() {
            // ANOTHER MENU than the paired one (it replaced it while a screen covered it): its application pairs afresh
            if (menuTarget != DESKTOP_TARGET && openMenuId() != pairedMenu) unpair();
            menuTarget.shown();
        }

        @Override
        public void hidden() {
            CgScreens.Owner was = menuTarget;
            was.hidden();
            // THE PAIRING ENDS WITH ITS MENU, not with a screen covering it (a recipe viewer's, handed back by Escape):
            // the game resets the player's menu before its screen goes
            if (was != DESKTOP_TARGET && openMenuId() != pairedMenu) unpair();
        }

        @Override
        public void escape() {
            CgScreens.close(this);
        }

        @Override
        public boolean pausesGame() {
            return menuTarget.pausesGame();
        }

        @Override
        public boolean hidesHud() {
            return menuTarget.hidesHud();
        }

        @Override
        public boolean textInputArea(float[] out) {
            return menuTarget.textInputArea(out);
        }

        @Override
        public boolean panel(float[] out) {
            return menuPanelRect(out);
        }

        @Override
        public int hoveredSlot() {
            ContainerSlots slots = menuSlots();
            return slots == null ? -1 : slots.hovered();
        }

        /** A mod's container places its slots where the application's are; a vanilla menu's stay where they were. */
        @Override
        public float[] slotPlaces() {
            ContainerSlots slots = menuSlots();
            float[] places = slots == null || !slots.placesSlots() ? null : slots.places();
            if (places == null) return null;
            float scale = guiScale();
            float[] out = new float[places.length];
            for (int i = 0; i < out.length; i++) out[i] = places[i] / scale;
            return out;
        }
    };

    /** The menu the paired application shows, by id; -1 for none. */
    private static volatile int pairedMenu = -1;

    private static void unpair() {
        menuTarget = DESKTOP_TARGET;
        menuPanel = null;
        menuDocument = null;
        pairedMenu = -1;
    }

    /** The open container's menu id; -1 for none, only the player's inventory. */
    private static int openMenuId() {
        CgContainers.Menu open = CgContainers.menu();
        return open == null || open.isPlayerInventory() ? -1 : open.id();
    }

    /** Whether the player has no container open: only their own inventory's menu. */
    static boolean menuClosed() {
        CgContainers.Menu open = CgContainers.menu();
        return open == null || open.isPlayerInventory();
    }

    /** The owner the host is given for a container application's menu. Client thread. */
    public static CgScreens.Owner menuOwner() {
        return MENU_OWNER;
    }

    /** A container application's menu shows in {@code window} on the desktop: its client box is the panel. */
    public static void menuInWindow(WindowFrame window) {
        menuPanel = window.content();
        retarget(DESKTOP_TARGET);
    }

    /** A container application's menu shows as its screen, whose owner is {@code screen}, in {@code panel}. */
    static void menuInScreen(CgScreens.Owner screen, UIElement panel) {
        menuPanel = panel;
        retarget(screen);
    }

    /** The host's screen's panel, in the game's GUI units: where the application's content shows. */
    private static boolean menuPanelRect(float[] out) {
        CgUiViewport shown = viewport;
        float[] rect = shown == null ? null : shown.readout(DesktopContent.MENU_PANEL);
        if (rect == null) return false;
        // the game's GUI units, which the host's screen is laid out in
        float scale = guiScale();
        for (int i = 0; i < 4; i++) out[i] = rect[i] / scale;
        return true;
    }

    private static float guiScale() {
        return Math.max(1e-3f, CgStageHost.frame(CgRenderStage.HUD).guiScale());
    }

    /** The paired application's slots, or null. */
    @Nullable
    private static ContainerSlots menuSlots() {
        UIDocument own = menuDocument;
        return own == null ? null : ContainerSlots.of(own);
    }

    /** Moves a shown menu to {@code next}: the one it leaves hidden, the next shown. */
    private static void retarget(CgScreens.Owner next) {
        CgScreens.Owner was = menuTarget;
        if (was == next) return;
        menuTarget = next;
        if (!CgScreens.isOpen(MENU_OWNER)) return;
        // LEAVING THE DESKTOP for an application's screen: the desktop goes away, not back
        if (was == DESKTOP_TARGET) CgUiScreen.hidden();
        else was.hidden();
        next.shown();
    }


    /** Whether the desktop is in front: its own screen, or a menu's host screen it draws. */
    private static boolean oursInFront() {
        return CgScreens.isOpen(OWNER) || CgScreens.isOpen(MENU_OWNER) && menuTarget == DESKTOP_TARGET;
    }

    /** Whether a container application's menu shows now. */
    public static boolean showsMenu() {
        return installed && CgScreens.isOpen(MENU_OWNER);
    }

    /** What is dragged over the window from another program, taken while the desktop's screen is in front. */
    private static final CgDragDrop.Target DROPS = new CgDragDrop.Target() {
        @Override
        public int over(CgDragDrop.Incoming drag) {
            CgUiViewport shown = viewport;
            return shown != null && isOpen() ? shown.over(drag) : CgDragDrop.NONE;
        }

        @Override
        public void leave() {
            CgUiViewport shown = viewport;
            if (shown != null) shown.leave();
        }

        @Override
        public int drop(CgDragDrop.Incoming drag) {
            CgUiViewport shown = viewport;
            return shown != null && isOpen() ? shown.drop(drag) : CgDragDrop.NONE;
        }
    };

    private CgUiScreen() {
    }

    /** Declares this client's desktop: its stages, its input and its key. Once, at client start; idempotent. */
    public static synchronized void install() {
        if (installed) return;
        installed = true;
        // THE CLIENT'S RUNTIME FROM ANYWHERE, its shell built at the first ask: a screen opens in a world where the desktop
        // was never shown.
        ApplicationRuntime.useClient(() -> {
            if (game == null) preload();
            Desktop shell = desktop;
            return shell == null ? null : shell.runtime();
        });
        if (attached) return;
        attached = true;
        CgInputStage.SCREEN.register(ORDER, INPUT);
        // EVERY MENU A CONTAINER APPLICATION HOLDS: the host's container screen, drawn where its application shows
        CgScreens.replaceMenus(new CgScreens.MenuScreen() {
            @Override
            public CgScreens.Owner open(String menuType) {
                ApplicationRuntime runtime = ApplicationRuntime.client();
                if (runtime == null) return null;
                for (ApplicationKind kind : runtime.applications().installed()) {
                    if (!menuType.equals(kind.menuType())) continue;
                    // THE GAME'S OWN MENU: nothing else opens its application, so the client does, over it
                    if (kind.container() == null) runtime.host().execute(() -> {
                        // uninstalled since the menu opened: the game's own screen is gone, the desktop draws it
                        if (!runtime.applications().installed().contains(kind)) return;
                        Application app = runtime.applications().open(kind, runtime.workspace(), kind.presents());
                        if (app != null) runtime.host().menu(app, -1);
                    });
                    return MENU_OWNER;
                }
                return null;
            }
        });
        CgRenderStage.HUD.register(ORDER, frame -> paint(frame, false));
        CgRenderStage.SCREEN.register(ORDER, frame -> paint(frame, true));
        // Touches no window, so a desktop left with everything minimised comes back that way
        CgKeyBindings.declare("crystalgui:desktop", CgKeyCodes.KEY_LMENU, KEY_CATEGORY, () -> {
            // While something is held, Alt is the hold's; 1.7.10-1.12.2 cannot keep the key from reaching here
            if (installed && CgPlacing.current() == null) open();
        });
    }

    public static boolean isInstalled() {
        return installed;
    }

    // ── Opening and closing ─────────────────────────────────────────────────────────────────────

    /** Puts the desktop up, touching no window on it. Client thread. */
    public static void open() {
        requireInstalled();
        if (!mayOpen()) return;
        CgScreens.open(OWNER);
    }

    /**
     * Puts the desktop up with the primary application forward: restored, shown, raised and given the keyboard,
     * launched if nothing runs it, retried each host frame until a window exists. Client thread.
     */
    public static void openApplication() {
        openApplication(List.of());
    }

    /**
     * {@link #openApplication()} on {@code open}: the application is launched with them, so one that keeps a window
     * a project opens that project's.
     *
     * <pre>{@code
     * CgUiScreen.openApplication(List.of(Resource.of(CgPath.ofProject("quest-board"))));
     * }</pre>
     */
    public static void openApplication(List<Resource> open) {
        requireInstalled();
        if (!mayOpen()) return;
        launchOpens = List.copyOf(open);
        raiseOnShow = true;
        launchPending = true;
        CgScreens.open(OWNER);
    }

    /** {@link #open} while the loading screen shows, for a host whose first frame is the desktop. Client thread. */
    public static void openBehindLoadingScreen() {
        requireInstalled();
        CgScreens.open(OWNER);
    }

    // Opened again while it plays itself off: its screen is still up, so the open alone changes nothing and the close
    // would land after it. The close is called off and the desktop plays back in
    /**
     * Closes the desktop's screen: the game has the mouse and keys back at once, and the desktop plays itself off over
     * it. Client thread.
     */
    public static void close() {
        requireInstalled();
        if (oursInFront()) playOff();
        CgScreens.close(OWNER);
    }

    /** Whether the desktop's screen is the one in front. */
    public static boolean isOpen() {
        return installed && oursInFront();
    }

    /** Closes the game screen at the host's next tick, if one is up. Any thread. */
    public static void closeScreen() {
        CgHostThread.CLIENT.run(() -> {
            ScreenUp up = gameScreen;
            if (up != null) CgScreens.close(up.owner());
        });
    }

    /** A game screen is up (the host's {@code shown}, again on every resize). */
    static void gameScreenShown(ScreenUp screen) {
        if (covered != null && covered != screen) covered.dispose();
        covered = null;
        gameScreen = screen;
        decideMode(oursInFront());
        INPUT.pointerWhereItIs();
    }

    /**
     * A game screen is down: closed, or another screen took its place. A screen over it may hand it back (a recipe
     * viewer's page returns to its parent), and vanilla's own survive that, so it is kept, covered, until it cannot
     * come back: nothing open, or another game screen shown.
     */
    static void gameScreenHidden(ScreenUp screen) {
        if (gameScreen == screen) gameScreen = null;
        if (covered != null && covered != screen) covered.dispose();
        covered = screen;
        decideMode(oursInFront());
    }

    /** A screen gone from the game that the caller keeps itself: never the one covered, so nothing disposes it. */
    static void gameScreenLeft(ScreenUp screen) {
        if (gameScreen == screen) gameScreen = null;
        decideMode(oursInFront());
    }

    /** The game screen last covered by another screen, kept in case that screen hands it back. */
    @Nullable
    private static ScreenUp covered;

    /** Never while the loading screen shows, which nothing opens over. */
    private static boolean mayOpen() {
        if (!CgLoadingScreen.shown()) return true;
        CrystalGuiCore.LOGGER.info("[cgui] not opening the desktop: the loading screen shows");
        return false;
    }

    /** Its screen is up: builds the desktop the first time and resumes it every time after, a resize included. */
    static void shown() {
        // The render thread's share of an open, which a first open in the game spends most in.
        long opening = CgTrace.stamp(UiTrace.FLOW);
        boolean cameBack = leaving;
        leaving = false;
        left = false;
        if (game == null) build();
        else execute(CgUiScreen::resumeDesktop);
        // Caught on its way off: never put away, so resuming does not play it in
        if (cameBack && desktop != null) execute(desktop::arrive);
        execute(CgUiScreen::bringForward);
        decideMode(true);
        CgTrace.zoneDone(UiTrace.FLOW, "screen:shown", opening);
    }

    /**
     * Its screen went away, and nothing is destroyed: the desktop records its arrangement and each application its
     * session. A pending launch is abandoned, or it would open a window the next time the desktop appeared.
     */
    static void hidden() {
        if (returnAfterMenu) return;
        launchPending = false;
        // A desktop playing itself off is put away when it has
        if (desktop != null && !leaving) execute(CgUiScreen::putDesktopAway);
        decideMode(false);
    }

    /** On the document: the windows the HUD hid back, then the desktop, played in only from off screen. */
    private static void resumeDesktop() {
        Desktop shown = desktop;
        // exitHudMode FIRST: it puts back the windows the HUD hid, onto the desktop the resume brings back.
        shown.windowManager().exitHudMode();
        shown.resume();
        if (!onScreen) shown.arrive();
        onScreen = true;
    }

    /**
     * On the document: puts {@code layer}, an application's screen or HUD, on the desktop, with the desktop on the tree
     * for it as for a pinned window: its other windows put away, as the HUD does, unless its own screen is up.
     */
    static void showApplicationLayer(UIElement layer) {
        Desktop shown = desktop;
        if (shown == null) return;
        if (!onScreen && !shown.showsScreen()) {
            // WHAT IT FOUND, so the layer's going puts back exactly that
            layerResumed = shown.isSuspended();
            layerEnteredHud = !shown.windowManager().isHudMode();
            shown.windowManager().enterHudMode();
            shown.resume();
        }
        shown.showScreen(layer);
    }

    /** On the document: takes {@code layer} off, and the desktop back to how the first layer found it. */
    static void hideApplicationLayer(UIElement layer) {
        Desktop shown = desktop;
        if (shown == null) return;
        shown.hideScreen(layer);
        if (onScreen || shown.showsScreen()) return;
        if (layerEnteredHud) shown.windowManager().exitHudMode();
        if (layerResumed) shown.suspend();
        layerEnteredHud = false;
        layerResumed = false;
    }

    /** The shell's document, which a suspended desktop is off but which is always there once built. */
    @Nullable
    static UIDocument shellDocument() {
        return document;
    }

    /** What the first application layer over the game found: the desktop suspended, the HUD not entered. */
    private static boolean layerResumed, layerEnteredHud;

    /** On the document: pinned windows stay over the game; otherwise the desktop is suspended. */
    private static void putDesktopAway() {
        Desktop away = desktop;
        onScreen = false;
        if (away.showsScreen()) {
            // An application's screen came while it played off: as showApplicationLayer would have found it put away
            layerResumed = true;
            layerEnteredHud = !away.windowManager().isHudMode();
            away.windowManager().enterHudMode();
        } else if (away.windowManager().hasPinnedWindows()) {
            away.windowManager().enterHudMode();
        } else {
            away.suspend();
        }
    }

    /* The desktop starts off screen, drawn over the game until it has gone: nothing with animations off */
    private static void playOff() {
        Desktop gone = desktop;
        if (gone == null || !WindowAnimator.isEnabled()) return;
        left = false;
        leavingSince = System.nanoTime();
        leaving = true;
        execute(() -> gone.leave(() -> left = true));
    }

    // ── The host frame ──────────────────────────────────────────────────────────────────────────

    /** Work run once every host frame, on the host's thread: {@link #onHostFrame}. */
    private static final List<Runnable> HOST_FRAME = new CopyOnWriteArrayList<>();

    /**
     * Runs {@code work} on the host's thread once every host frame, where the game may be asked, until the answer is
     * disconnected: what a document outside a game screen follows the game by. Hand what it finds to the document with
     * {@code document.execute}.
     *
     * <pre>{@code
     * Connection follow = CgUiScreen.onHostFrame(() -> {
     *     Menu now = CgContainers.menu();                   // the game's thread
     *     document.execute(() -> show(now));                // the document's
     * });
     * }</pre>
     *
     * Work tied to a document stops itself when that document is released ({@link UIDocument#isReleased}). Any thread.
     */
    public static Connection onHostFrame(Runnable work) {
        Objects.requireNonNull(work, "work");
        HOST_FRAME.add(work);
        return () -> HOST_FRAME.remove(work);
    }

    /**
     * One host frame's tick, at its end: the game read, a finished close run, the connection and language posted, a
     * pending launch retried, the next {@link Mode} decided. The client lifecycle's {@code onFrame}. Render thread.
     */
    public static void tick() {
        // BEFORE ANYTHING THAT MAY RETURN: an inline application's launch is sent from the shell and waits for this, in
        // the loading screen, with no desktop up and on a game screen, where nothing is painted.
        appDocuments.drain();
        UiScale.poll();
        GameState state = game;
        if (state == null) return;
        long ticking = CgTrace.stamp(UiTrace.FLOW);
        state.read();
        WorldDesktop.restore();
        if (returnAfterMenu && !CgScreens.anyOpen()) {
            returnAfterMenu = false;
            unpair();
            onScreen = true;
            CgScreens.open(OWNER);
        }
        if (leaving && (left || System.nanoTime() - leavingSince > LEAVE_LONGEST_NANOS)) {
            leaving = false;
            left = false;
            if (desktop != null && !oursInFront()) execute(CgUiScreen::putDesktopAway);
        }
        connection.frame(state);
        for (Runnable work : HOST_FRAME) {
            try {
                work.run();
            } catch (RuntimeException failed) {
                CrystalGuiCore.LOGGER.error("host-frame work failed", failed);
            }
        }
        // Back in the world nothing can hand a covered screen back
        if (covered != null && !CgScreens.anyOpen()) {
            covered.dispose();
            covered = null;
        }
        ScreenUp up = gameScreen;
        if (up != null && up.takeCloseRequest()) CgScreens.close(up.owner());
        if (launchPending) execute(CgUiScreen::bringForward);
        decideMode(oursInFront());
        CgTrace.zoneDone(UiTrace.FLOW, "screen:tick", ticking);
    }

    private static boolean takingDrops;

    // Only while our screen is in front: a target on the window also takes the drops the game's own screens would
    private static void takeDrops(boolean take) {
        if (takingDrops) CgDragDrop.pump();
        if (take == takingDrops) return;
        takingDrops = take;
        CgDragDrop.watch(take ? DROPS : null);
    }

    /** The next frame's mode, from what is up and what the newest frame says the desktop holds. */
    private static void decideMode(boolean ours) {
        takeDrops(ours);
        CgUiViewport shown = viewport;
        if (shown == null) {
            mode = Mode.NONE;
            return;
        }
        boolean any = CgScreens.anyOpen();
        boolean foreignUp = any && !ours;
        if (foreignUp != foreignScreenWasUp) {
            foreignScreenWasUp = foreignUp;
            INPUT.foreignScreenChanged(foreignUp);
        }
        Boolean attachedNow = shown.readout(DesktopContent.ATTACHED);
        // Before the first commit the desktop is attached and holds nothing pinned, as it was built.
        mode = leaving && !ours && gameScreen == null ? Mode.LEAVING
                : Mode.of(ours, gameScreen != null, any, attachedNow == null || attachedNow,
                        Boolean.TRUE.equals(shown.readout(DesktopContent.PINNED)));
    }

    /** What the desktop shows this host frame. */
    public static Mode mode() {
        return mode;
    }

    private static volatile boolean hostPointerHeld;

    /**
     * Holds back the host's pointer, for a run that drives the pointer itself: the real cursor over the window would
     * otherwise move it between the run's own events. Release it when the run ends.
     * <pre>{@code
     * CgUiScreen.holdHostPointer(true);    // the checks inject moves and presses into the document
     * ...
     * CgUiScreen.holdHostPointer(false);   // the user's mouse again
     * }</pre>
     */
    public static void holdHostPointer(boolean held) {
        hostPointerHeld = held;
    }

    static boolean hostPointerHeld() {
        return hostPointerHeld;
    }

    // ── Building ────────────────────────────────────────────────────────────────────────────────

    /** Builds the desktop behind the loading screen, so the first open only resumes it. Render thread. */
    public static void preload() {
        requireInstalled();
        if (game != null) return;
        build();
        GameState state = game;
        UIDocument built = document;
        execute(() -> built.update(state.surfaceWidth(), state.surfaceHeight()));
    }

    private static void build() {
        long building = CgTrace.stamp(UiTrace.FLOW);
        trace("begin");
        GameState state = new GameState();
        // THE LANGUAGE BEFORE ANY TEXT, so no font family is built in the JVM's and rebuilt a frame later.
        FontFamilyCache.useLocale(state.locale());
        // THE SETTINGS BEFORE ANY DOCUMENT, so the first frame has the player's theme.
        UserSettingsStore.attach(new CgLocalConfigStorage(CrystalGuiStorage.configIn(state.installationDirectory())));
        UIDocument built = newDocument();
        UiScale.bind(built, null);
        // THE HOST SAYS WHERE crystalgui/ IS AND NOTHING ELSE: the desktop derives its config, its cache and its
        // arrangement from that one directory.
        Desktop made = Desktop.of(built);
        made.runtime().useStorage(state.installationDirectory());
        CrystalGuiDownloads.LOCATIONS.useCacheRoot(made.runtime().cacheRoot());
        made.runtime().useLocalWorld(state::localWorldDirectory);
        DesktopConnection wire = new DesktopConnection(built);
        made.runtime().useWorkspace(wire::workspace);
        made.runtime().useConnection(wire::bound);
        made.persistAs(DESKTOP_ID);

        game = state;
        document = built;
        desktop = made;
        connection = wire;
        made.applicationHost().useDocuments(appDocuments);
        // AN APPLICATION AS A SCREEN, OR ON THE HUD: a layer of this desktop's, under its pinned windows.
        WorldDesktop.offerDrop(made);
        made.applicationHost().useScreens(new DesktopApplicationHost.Screens() {
            @Override
            public ApplicationFrame show(@Nullable Application application, ApplicationKind kind,
                                         @Nullable AppDocument document, @Nullable ApplicationView view,
                                         UIElement content, Presentation as,
                                         Runnable quit, Consumer<Boolean> visible, Runnable evict) {
                if (as == Presentation.WORLD) {
                    return WorldFrame.show(application, kind, document, view,
                            desktop.applicationHost().standingOf(kind), quit, visible);
                }
                return ApplicationScreen.show(application, kind, document, view, content, as, quit, visible, evict);
            }

            @Override
            public void showDesktop() {
                CgHostThread.CLIENT.run(() -> {
                    if (!isOpen()) open();
                });
            }

            @Override
            public void menu(ApplicationFrame frame, @Nullable WindowFrame window, @Nullable UIDocument appDocument) {
                CgHostThread.CLIENT.run(() -> {
                    pairedMenu = openMenuId();
                    menuDocument = appDocument;
                    if (window != null) menuInWindow(window);
                    else if (frame instanceof ApplicationScreen screen) menuInScreen(screen.owner(), screen.panelElement());
                });
            }
        });
        viewport = CgUiViewport.open(built, CgUiViewport.Threading.fromFlags(), "desktop");
        Mode[] modes = Mode.values();
        DesktopContent[] byMode = new DesktopContent[modes.length];
        for (Mode each : modes) byMode[each.ordinal()] = new DesktopContent(made, built, each);
        contents = byMode;
        trace("built");
        CgTrace.zoneDone(UiTrace.FLOW, "screen:build", building);
    }

    /**
     * A document as the desktop and every application have it: with the themes' sheets and the player's theme. The
     * caller gives it its scale ({@link UiScale#bind}) and a viewport.
     */
    static UIDocument newDocument() {
        UIDocument built = new UIDocument();
        // NOT INSTALLED FOR YOU: without the sheets nothing matches, and without a theme every token falls back.
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(built.styles());
        themes.followUserSettings();
        built.addClass(ROOT_CLASS);
        return built;
    }

    /**
     * On the document: the primary application forward, if that was asked for; launched if nothing runs it. The bare
     * desktop key launches nothing, so an empty desktop stays empty.
     */
    private static void bringForward() {
        Desktop shown = desktop;
        if (shown != null && !sessionRestored) {
            // THE LAST SESSION'S APPLICATIONS, once the desktop is first shown: each in its own document, with its state.
            sessionRestored = true;
            connection.bind(game.connection());
            shown.applications().restoreSession(connection.workspace());
        }
        if (shown == null || !raiseOnShow) return;
        if (shown.applications().primary() == null) {
            raiseOnShow = false;
            launchPending = false;
            return;
        }
        // THE WORKSPACE FIRST: the launch reads one, and the first open comes before any tick has bound it.
        connection.bind(game.connection());
        List<Resource> opens = launchOpens;
        CgReply<Application> opening = opens.isEmpty() ? shown.applicationHost().openPrimary(connection.workspace())
                : shown.applicationHost().launchBehindLoading(shown.applications(), shown.applications().primary(),
                connection.workspace(), opens);
        launchPending = false;
        raiseOnShow = false;
        launchOpens = List.of();
        // An answer already there was never sent to build, so it is asked again; one that failed while building says
        // so in its loading window
        boolean sent = !opening.isDone();
        opening.then(app -> {
            if (app != null) {
                raise(shown, app);
            } else if (!sent) {
                raiseOnShow = true;
                launchPending = true;
                launchOpens = opens;
            }
        });
    }

    private static void raise(Desktop shown, Application app) {
        WindowFrame window = DesktopApplicationHost.mainOf(app).frame();
        if (app != primary) {
            primary = app;
            // Its X quits it: the next open launches a fresh one rather than reporting one that is gone
            window.onDestroyed.connect(() -> {
                if (primary == app) primary = null;
            });
            trace("launch");
        }
        if (window.state() == WindowState.HIDDEN) window.show(true);
        shown.windowManager().activate(window);
    }

    // ── Rehearsing ──────────────────────────────────────────────────────────────────────────────

    /** Rehearses the desktop behind the loading screen, a pass or a few a call; true once over. Render thread. */
    public static boolean rehearseStep() {
        if (!installed || rehearsed || game == null || DesktopRehearsal.MAX_MILLIS <= 0) return true;
        if (rehearsal == null) rehearsal = new DesktopRehearsal();
        if (!rehearsal.step()) return false;
        rehearsal = null;
        rehearsed = true;
        return true;
    }

    // ── Shutdown ────────────────────────────────────────────────────────────────────────────────

    /** Takes the desktop down. Game shutdown only, never a screen close. */
    public static synchronized void dispose() {
        if (!installed) return;
        Runnable down = () -> {
            Desktop gone = desktop;
            if (gone == null) return;
            // The arrangement first, with every window still up
            gone.savePersistedState();
            // Every application quits, not the primary alone: one holding ticks or stage draws releases them here
            for (Application app : new ArrayList<>(gone.applications().running())) gone.applications().dispose(app);
            // A copy: destroying a window takes it out of the list being walked
            for (WindowFrame frame : new ArrayList<>(gone.windowManager().windows())) frame.destroy();
            gone.suspend();
        };
        ScreenUp screenUp = gameScreen;
        gameScreen = null;
        if (screenUp != null) screenUp.dispose();
        takeDrops(false);
        CgUiViewport shown = viewport;
        if (shown == null) down.run();
        else {
            shown.run(down);
            shown.close();
        }
        appDocuments.dispose();
        installed = false;
        ApplicationRuntime.useClient(() -> null);
        INPUT.reset();
        viewport = null;
        contents = null;
        primary = null;
        desktop = null;
        document = null;
        connection = null;
        game = null;
        painted = false;
        mode = Mode.NONE;
        foreignScreenWasUp = false;
        raiseOnShow = false;
        launchPending = false;
        sessionRestored = false;
        leaving = false;
        left = false;
        onScreen = true;
        rehearsal = null;
        rehearsed = false;
        paintedFrame = -1L;
        replacement = null;
    }

    // ── What a host reads ───────────────────────────────────────────────────────────────────────

    /** The desktop's document; null until built. */
    @Nullable
    public static UIDocument document() {
        return document;
    }

    /** What puts the desktop's document on screen; null until built. */
    @Nullable
    public static CgUiViewport viewport() {
        return viewport;
    }

    /** The client's desktop; null until built. */
    @Nullable
    public static Desktop desktop() {
        return desktop;
    }

    /** The workspace on the client's connection; null before a tick has bound one. */
    @Nullable
    public static WorkspaceClient workspace() {
        DesktopConnection wire = connection;
        return wire == null ? null : wire.workspace();
    }

    /** The running primary application; null before one was launched. */
    @Nullable
    public static Application application() {
        return primary;
    }

    /** Whether the desktop has ever painted: a capture reports it beside its picture. */
    public static boolean hasPainted() {
        return painted;
    }

    /** The focus owner's caret area in surface pixels, {@code [x, y, width, height]}, of the frame on screen; or null. */
    @Nullable
    public static float[] textInputArea() {
        CgUiViewport shown = viewport;
        return shown == null ? null : shown.readout(CgUiViewport.TEXT_INPUT_AREA);
    }

    /** Where a host delivers an input event to the desktop by hand, as the {@code SCREEN} input stage does. */
    public static CgSystemInput.Mouse mouse() {
        return input();
    }

    /** {@link #mouse}'s keyboard half: hot keys first, then the desktop. */
    public static CgSystemInput.Keyboard keyboard() {
        return input();
    }

    // ── The document ────────────────────────────────────────────────────────────────────────────

    /** Runs {@code work} on the desktop's document and waits: for a probe or a script, never per frame. */
    public static void run(Runnable work) {
        CgUiViewport shown = viewport;
        if (shown == null) work.run();
        else shown.run(work);
    }

    /**
     * Runs {@code work} on the game screen's document, if one is up, and waits: for a probe driving a screen, never per
     * frame. False with no game screen up.
     *
     * <pre>{@code
     * CgUiScreen.runOnScreen(document -> press(document.getElementById(InventoryScreen.slotId(36))));
     * }</pre>
     */
    public static boolean runOnScreen(Consumer<UIDocument> work) {
        ScreenUp up = gameScreen;
        if (up == null) return false;
        up.run(work);
        return true;
    }

    /**
     * How many host frames have shown the game screen's document; 0 with none up, or before its first. What a capture
     * of a screen's first frame waits on, since a sequenced document shows nothing for its first frames. Render thread.
     */
    public static long presentedFrames() {
        ScreenUp up = gameScreen;
        if (up == null) return 0L;
        long presented = up.presentedFrames();
        if (presented >= 0L) return presented;
        CgUiViewport shell = viewport;
        return shell == null ? 0L : shell.presentedFrames();
    }

    /** Runs {@code work} on the desktop's document without waiting: a feed that edits the desktop's tree. */
    public static void execute(Runnable work) {
        CgUiViewport shown = viewport;
        if (shown == null) work.run();
        else shown.execute(work);
    }

    // ── Keys around the desktop ─────────────────────────────────────────────────────────────────

    /**
     * Hears each key before the desktop does, unless a text field has focus: for a key the desktop would take itself.
     * True takes it. Render thread.
     *
     * @return what removes the listener
     */
    public static Runnable onHotKey(Predicate<CgSystemInput.Keyboard.Event> listener) {
        return input().onHotKey(listener);
    }

    /**
     * Hears each key the desktop left, before the game does: a HUD's keys that work with the desktop up. True takes
     * it. Render thread.
     *
     * @return what removes the listener
     */
    public static Runnable onKeyLeft(Predicate<CgSystemInput.Keyboard.Event> listener) {
        return input().onKeyLeft(listener);
    }

    /** Offers {@code key} to the {@link #onKeyLeft} listeners in order; true if one took it. */
    public static boolean offerLeftKey(CgSystemInput.Keyboard.Event key) {
        return input().offerLeftKey(key);
    }

    /**
     * Runs {@code paint} once, at the next frame the desktop paints and in its place, with the frame's stage and the
     * document's presenter: a probe presenting a frame itself. Render thread.
     *
     * <pre>{@code
     * CgUiScreen.replaceNextPaint((stage, presenter) -> presenter.presentAgain(stage));
     * }</pre>
     */
    public static void replaceNextPaint(BiConsumer<CgStageFrame, CgCanvasPresenter> paint) {
        requireInstalled();
        replacement = paint;
    }

    // ── Painting ────────────────────────────────────────────────────────────────────────────────

    /**
     * A turn at {@code HUD} or {@code SCREEN} ({@code screenStage}), at {@link #ORDER}: one arm a frame, the one the
     * {@link Mode} decided. {@code HUD} paints only the HUD arm; {@code SCREEN} paints whichever is current, so a screen
     * that closed itself while it drew still gets its HUD arm after the {@code HUD} stage's turn has passed. Render
     * thread.
     *
     * <ul>
     *   <li>Once a frame: a frame with a screen up fires both stages, and painting twice lets the second win the hit
     *       test's geometry.</li>
     *   <li>While CrystalGraphics rehearses, {@code SCREEN} draws the throwaway desktop instead.</li>
     *   <li>A fault must not take the game down: it runs inside the game's render loop, where nothing can be closed to
     *       escape it, so the HUD mode is dropped and the windows kept.</li>
     * </ul>
     */
    private static void paint(CgStageFrame stage, boolean screenStage) {
        if (!installed) return;
        if (CgRehearsal.active()) {
            DesktopRehearsal playing = rehearsal;
            if (screenStage && playing != null) playing.paint(stage);
            return;
        }
        CgUiViewport shown = viewport;
        DesktopContent[] byMode = contents;
        if (shown == null || byMode == null) return;
        Mode now = mode;
        long frameIndex = CgFrameClock.frameIndex();
        // With nothing of the desktop up, an application on a panel in the world still needs its frames
        if (now == Mode.NONE && !screenStage && paintedFrame != frameIndex && (WorldFrame.anyUp() || WorldDesktop.isUp())) {
            paintedFrame = frameIndex;
            appDocuments.frame(stage);
            return;
        }
        if (now == Mode.NONE || paintedFrame == frameIndex || !screenStage && now != Mode.HUD && now != Mode.LEAVING) return;
        paintedFrame = frameIndex;
        INPUT.frame();
        INPUT.returnUnhandledKeys();
        BiConsumer<CgStageFrame, CgCanvasPresenter> replaced = replacement;
        if (replaced != null) {
            replacement = null;
            replaced.accept(stage, shown.presenter());
            return;
        }
        long painting = CgTrace.stamp(UiTrace.FLOW);
        try {
            // THE CLIENTS FIRST: their surfaces have executed when the desktop's frame draws them.
            appDocuments.frame(stage);
            // An application's screen is the shell's own layer, so the shell always frames under one.
            if (shown.frame(stage, byMode[now.ordinal()])) {
                painted = true;
            }
            CgTrace.zoneDone(UiTrace.FLOW, "screen:paint", painting);
        } catch (RuntimeException | LinkageError failed) {
            CrystalGuiCore.LOGGER.error("[cgui] the desktop's paint failed; leaving HUD mode", failed);
            Desktop gone = desktop;
            if (gone != null) execute(gone.windowManager()::exitHudMode);
        }
    }

    // ── For the package ─────────────────────────────────────────────────────────────────────────

    /* The shell's viewport, and what it paints in a mode: for the desktop on a panel in the world */
    @Nullable
    static CgUiViewport shell() {
        return viewport;
    }

    static CgUiViewport.Content content(Mode mode) {
        return contents[mode.ordinal()];
    }

    @Nullable
    static ScreenUp screenUp() {
        return gameScreen;
    }

    /**
     * Sends a pointer event at {@code x, y} in {@code document}'s pixels as the host's pointer, so every document on the
     * path (the shell, a screen's application through its portal) sees the same pointer: a scripted gesture's press,
     * delivered while {@link #holdHostPointer} keeps the real one out. A move is {@code button} -1. Any thread.
     *
     * <pre>{@code
     * CgUiScreen.hostPointer(document, x, y, 0, true);    // a left press where a slot is
     * }</pre>
     */
    public static void hostPointer(UIDocument document, float x, float y, int button, boolean pressed) {
        float ox = 0f, oy = 0f;
        // An application's screen shows in the shell through its portal: the shell's pixels are the portal's offset on
        if (gameScreen instanceof ApplicationScreen app && app.shows(document)) {
            Box at = app.panelElement().box();
            if (at != null) {
                ox = at.worldX();
                oy = at.worldY();
            }
        }
        CgSystemInput.Mouse.Event event = new CgSystemInput.Mouse.Event(Math.round(x + ox), Math.round(y + oy), 0, 0,
                button, pressed, 0f, button < 0 ? -1L : System.currentTimeMillis());
        CgHostThread.CLIENT.run(() -> INPUT.hostPointer(event));
    }

    /**
     * Sends {@code key} pressed or released as the host's keyboard: a scripted gesture's key, in order with its
     * {@link #hostPointer} events. Any thread.
     */
    public static void hostKey(int key, boolean pressed) {
        CgSystemInput.Keyboard.Event event = new CgSystemInput.Keyboard.Event((char) 0, key, pressed, false,
                System.currentTimeMillis());
        CgHostThread.CLIENT.run(() -> INPUT.hostKey(event));
    }

    static CgUiScreenInput input() {
        requireInstalled();
        return INPUT;
    }

    private static void requireInstalled() {
        if (!installed) throw new IllegalStateException("No desktop: call CgUiScreen.install() when the client starts.");
    }

    /** {@code -Dcrystalgui.startup.trace=true}: where the first open's time goes, a line a phase. */
    private static void trace(String phase) {
        if (!TRACE) return;
        long now = System.nanoTime();
        if (traceNanos != 0L) CrystalGuiCore.LOGGER.info("[startup] {} — {} ms", phase, (now - traceNanos) / 1_000_000);
        traceNanos = now;
    }
}
