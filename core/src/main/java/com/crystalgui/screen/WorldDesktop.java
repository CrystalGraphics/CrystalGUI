package com.crystalgui.screen;

import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import com.crystalgui.world.PanelContent;
import com.crystalgui.ui.box.Box;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.world.DesktopWall;
import com.crystalgraphics.platform.world.CgLevels;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgui.ui.ThemeSounds;
import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.render.host.CgHostFrame;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgraphics.widget.CgWidgetContent;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.world.placement.CgPlacementRules;
import com.crystalgraphics.world.placement.session.CgPlacementSession;
import com.crystalgraphics.world.placement.client.CgPlacing;
import com.crystalgraphics.world.placement.session.CgPlaced;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.viewport.CgUiViewport;
import java.util.List;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.Application;
import com.crystalgui.viewport.Readouts;

import javax.annotation.Nullable;

/**
 * The desktop on a panel in the world: the same windows, taskbar and launcher, at the screen's own size so nothing
 * moves, used with the crosshair. Only its player sees it.
 *
 * <pre>{@code
 * WorldDesktop.hold();                 // pick a wall with the ghost, as a screen is placed
 * WorldDesktop.hang(placement);        // or put it somewhere from code
 * WorldDesktop.takeDown();
 * }</pre>
 *
 * <ul>
 *   <li>While the desktop's own screen is up, the panel shows the same picture as the screen.</li>
 *   <li>With windows pinned over the game, it shows what the game's screen shows: the pinned windows.</li>
 * </ul>
 */
public final class WorldDesktop {

    private static final String HIDE = "desktop.hideWorldPanels", SHOW = "desktop.showWorldPanels";
    private static final String PUT_APP = "application.putInWorld", BRING_BACK = "desktop.bringPanelsBack";
    private static final String PUT = "desktop.putInWorld";
    private static final String FOLLOW_APP = "application.panelFollows", HOLD_APP = "application.panelInHand";
    private static final String FOLLOW = "desktop.wallFollows", IN_HAND = "desktop.wallInHand";
    private static final String TAKE = "desktop.takeFromWorld";
    private static final String WINDOW_APP = "application.panelToWindow";
    /* The World submenu of an application's menus, and of the desktop's; either is left out while it has no rows */
    private static final MenuId APP_WORLD = MenuId.of("world/application")
            .nestedIn(MenuId.TASKBAR_ENTRY, "World", "3_world", 10)
            .nestedIn(MenuId.APPLICATION, "World", "3_world", 10)
            .nestedIn(MenuId.WINDOW_SYSTEM, "World", "3_world", 10);
    private static final MenuId DESKTOP_WORLD = MenuId.of("world/desktop")
            .nestedIn(MenuId.DESKTOP_CONTEXT, "World", "3_world", 10);
    private static final float REACH = 8, HELD_WIDTH = 4.8f, APP_WIDTH = 3.2f;

    /* Render thread */
    @Nullable
    private static CgWidgetComponent component;
    private static volatile boolean up, hidden, following, held;

    private WorldDesktop() {
    }

    public static boolean isUp() {
        return up;
    }

    /** Puts it on a panel at {@code at}, moving it if it is up. Its picture is the screen's size, so keep that shape. */
    public static void hang(CgPlacement at) {
        up = true;
        following = held = false;
        remember(at);
        stand(at, REACH);
    }

    /* The panel at {@code at}, made if there is none; reach 0 leaves it out of the crosshair's way */
    private static void stand(CgPlacement at, float reach) {
        up = true;
        CgHostThread.RENDER.run(() -> {
            if (!up) return;
            if (component != null && component.state() == CgWidgetComponent.State.LIVE) {
                component.at(at).interactive(reach);
                return;
            }
            component = CgWidgetComponent.world(new Panel(), at)
                    .pixels(CgStageHost.frame(CgRenderStage.HUD).width()).backdrop(true).interactive(reach);
        });
    }

    public static void takeDown() {
        up = false;
        following = held = false;
        remember(null);
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.remove();
            component = null;
            ThemeSounds.unplacedAt(null);
        });
    }

    /* Written by the client's thread, which owns the object */
    private static void remember(@Nullable CgPlacement at) {
        CgHostThread.CLIENT.run(() -> {
            CgNetObject mine = DesktopWall.mine();
            if (mine == null) return;
            Object level = CgLevels.clientLevel();
            mine.set(DesktopWall.WALL, at == null || level == null ? null
                    : new DesktopWall.Wall(CgLevels.dimension(level), at));
        });
    }

    /* Each client tick: back on its wall after a relog, a restart or a return to its dimension */
    static void restore() {
        if (up || CgPlacing.current() != null) return;
        CgNetObject mine = DesktopWall.mine();
        DesktopWall.Wall saved = mine == null ? null : mine.get(DesktopWall.WALL);
        Object level = saved == null ? null : CgLevels.clientLevel();
        if (level != null && saved.dimension().equals(CgLevels.dimension(level))) hang(saved.at());
    }

    /**
     * Floats the desktop's panel beside the viewer, or holds it small in the view; neither leaves it where it is, or
     * puts a held one back. Where it stood stays its saved place.
     *
     * <pre>{@code
     * WorldDesktop.carry(true, false);     // follow me
     * }</pre>
     */
    public static void carry(boolean follows, boolean hold) {
        if (!up) return;
        following = follows && !hold;
        held = hold;
        CgHostThread.RENDER.run(() -> {
            if (component != null) component.inHand(hold).following(follows && !hold);
        });
    }

    /** As {@link #carry}, for a running application's panel. Nothing if it has none. The desktop's thread. */
    public static void carry(@Nullable ApplicationKind kind, boolean follows, boolean hold) {
        WorldFrame panel = panelOf(kind);
        if (panel != null) panel.carry(follows, hold);
    }

    @Nullable
    private static WorldFrame panelOf(@Nullable ApplicationKind kind) {
        if (kind == null || !CgUiScreen.isInstalled()) return null;
        for (Application each : CgUiScreen.desktop().applications().running(kind)) {
            if (DesktopApplicationHost.frameOf(each) instanceof WorldFrame panel) return panel;
        }
        return null;
    }

    /** Whether panels in the world are hidden from this player. */
    public static boolean panelsHidden() {
        return hidden;
    }

    /** Hides every panel in the world from this player, or shows them again. */
    public static void hidePanels(boolean hide) {
        hidden = hide;
        CgHostThread.RENDER.run(() -> CgWidgetComponent.hideWorld(hide));
    }

    /** Closes the desktop's screen and holds it to place in the world; cancelled, the screen opens again. */
    public static void hold() {
        CgHostThread.CLIENT.run(() -> {
            if (CgPlacing.current() != null) return;
            if (CgUiScreen.isOpen()) CgUiScreen.close();
            CgHostFrame screen = CgStageHost.frame(CgRenderStage.HUD);
            CgPlacement was = up && component != null ? component.placement() : null;
            CgPlacing.hold(CgPlacementSession.pick(CgPlacementRules.of(screen.width() / (float) screen.height()))
                    .width(was == null ? HELD_WIDTH : was.width())
                    .target(at -> {
                        hang(at);
                        return CgReply.of(PLACED);
                    })
                    .onEnd(session -> {
                        if (session.state() == CgPlacementSession.State.PLACED) return;
                        if (was != null) {
                            stand(was, REACH);
                            return;
                        }
                        takeDown();
                        CgUiScreen.open();
                    }), (canvas, width, height) -> {
            }).shows(at -> stand(at, 0));
        });
    }

    private static final CgPlaced PLACED = new CgPlaced() {
        @Override
        public void move(CgPlacement to) {
            hang(to);
        }

        @Override
        public void remove() {
            takeDown();
        }
    };

    /* The running application of {@code kind} that a panel can show: one with a document of its own */
    @Nullable
    private static Application placeable(@Nullable ApplicationKind kind) {
        if (kind == null || !CgUiScreen.isInstalled()) return null;
        var applications = CgUiScreen.desktop().applications();
        for (Application each : applications.running(kind)) {
            if (applications.documentOf(each) instanceof AppDocument) return each;
        }
        return null;
    }

    /**
     * Picks a running application's window up to place in the world, as its menu's <i>Put in World</i>: the panel takes
     * the window's shape and pixels. Nothing for a kind not running, or with no document of its own. The desktop's
     * thread.
     */
    public static void holdApp(@Nullable ApplicationKind kind) {
        Application app = placeable(kind);
        if (app == null) return;
        Desktop desktop = CgUiScreen.desktop();
        // Already on a wall it keeps its shape and size there; else its window's own, caption and all
        WorldFrame standing = panelOf(kind);
        float width, height, blocks = APP_WIDTH, rounded;
        if (standing != null) {
            CgPlacement at = standing.standing().placement();
            width = standing.standing().cssWidth();
            height = width * at.height() / at.width();
            blocks = at.width();
            rounded = standing.corners();
        } else {
            WindowFrame window = DesktopApplicationHost.windowOf(app);
            Box box = window == null ? null : window.box();
            if (box == null || !(box.width() > 0 && box.height() > 0)) return;
            width = box.width();
            height = box.height();
            rounded = WorldFrame.corners(window);
        }
        float held = blocks;
        CgPlacement was = standing == null ? null : standing.standing().placement();
        // The panel the aim carries: the one standing, or one made at the first aimed frame
        AtomicReference<WorldFrame> carried = new AtomicReference<>(standing);
        AtomicBoolean asked = new AtomicBoolean(standing != null);
        Consumer<CgPlacement> stands = to -> CgUiScreen.execute(() -> {
            desktop.applicationHost().stands(kind, to, Math.round(width));
            desktop.applicationHost().present(app, Presentation.WORLD);
            carried.set(panelOf(kind));
        });
        CgPlaced placed = new CgPlaced() {
            @Override
            public void move(CgPlacement to) {
                stands.accept(to);
            }

            @Override
            public void remove() {
                CgUiScreen.execute(() -> desktop.applicationHost().present(app, Presentation.WINDOW));
            }
        };
        CgHostThread.CLIENT.run(() -> {
            if (CgPlacing.current() != null) return;
            if (CgUiScreen.isOpen()) CgUiScreen.close();
            CgPlacing.hold(CgPlacementSession.pick(CgPlacementRules.of(width / height))
                    .width(held)
                    .target(at -> {
                        WorldFrame panel = carried.get();
                        if (panel != null) panel.letGo(at);
                        else placed.move(at);
                        return CgReply.of(placed);
                    })
                    .onEnd(session -> {
                        if (session.state() == CgPlacementSession.State.PLACED) return;
                        if (was != null) {
                            if (carried.get() != null) carried.get().letGo(was);
                            return;
                        }
                        placed.remove();
                        CgUiScreen.open();
                    }), (canvas, w, h) -> {
            }).corners(rounded).shows(to -> {
                WorldFrame panel = carried.get();
                if (panel != null) panel.carried(to);
                else if (asked.compareAndSet(false, true)) stands.accept(to);
            });
        });
    }

    /* One application off its panel, back in a window. The shell's thread */
    private static void toWindow(@Nullable ApplicationKind kind) {
        Application app = panelOf(kind) == null ? null : placeable(kind);
        if (app != null) CgUiScreen.desktop().applicationHost().present(app, Presentation.WINDOW);
    }

    /* Every application on a panel, back in a window. The shell's thread */
    private static void bringBack() {
        Desktop desktop = CgUiScreen.desktop();
        for (Application each : List.copyOf(desktop.applications().running())) {
            ApplicationFrame frame = DesktopApplicationHost.frameOf(each);
            if (frame != null && frame.presentation() == Presentation.WORLD) {
                desktop.applicationHost().present(each, Presentation.WINDOW);
            }
        }
    }

    /* A row in an application's menus, shown while it is on a panel */
    private static Command appRow(String id, String label, int order) {
        return Command.of(id, label)
                .menu(APP_WORLD, "2_on", order)
                .shownWhen(context -> panelOf(context.data().get(ApplicationKind.DATA_KEY)) != null);
    }

    /* A window dragged onto the desktop's drop pill is picked up, as by its menu */
    static void offerDrop(Desktop desktop) {
        desktop.windowDrop().set("Put in World",
                frame -> placeable(frame.application()) != null,
                frame -> holdApp(frame.application()));
    }

    /* The desktop's right-click rows */
    static void registerCommands() {
        Commands registry = Commands.process();
        if (registry.contains(PUT)) return;
        registry.register(Command.of(PUT_APP, "Put in World")
                .menu(APP_WORLD, "1_put", 10)
                .run(context -> holdApp(context.data().get(ApplicationKind.DATA_KEY)))
                .shownWhen(context -> placeable(context.data().get(ApplicationKind.DATA_KEY)) != null)
                .enabledWhen(context -> CgPlacing.current() == null
                        && placeable(context.data().get(ApplicationKind.DATA_KEY)) != null));
        registry.register(appRow(WINDOW_APP, "Show in a Window", 10)
                .run(context -> toWindow(context.data().get(ApplicationKind.DATA_KEY))));
        registry.register(appRow(FOLLOW_APP, "Panel Follows Me", 20)
                .run(context -> {
                    WorldFrame panel = panelOf(context.data().get(ApplicationKind.DATA_KEY));
                    if (panel != null) panel.carry(!panel.following(), false);
                })
                .toggledWhen(context -> {
                    WorldFrame panel = panelOf(context.data().get(ApplicationKind.DATA_KEY));
                    return panel != null && panel.following();
                }));
        registry.register(appRow(HOLD_APP, "Hold Panel in Hand", 30)
                .run(context -> {
                    WorldFrame panel = panelOf(context.data().get(ApplicationKind.DATA_KEY));
                    if (panel != null) panel.carry(false, !panel.held());
                })
                .toggledWhen(context -> {
                    WorldFrame panel = panelOf(context.data().get(ApplicationKind.DATA_KEY));
                    return panel != null && panel.held();
                }));
        registry.register(Command.of(FOLLOW, "Desktop Follows Me")
                .menu(DESKTOP_WORLD, "1_put", 20)
                .run(context -> carry(!following, false))
                .shownWhen(context -> up)
                .toggledWhen(context -> following));
        registry.register(Command.of(IN_HAND, "Hold Desktop in Hand")
                .menu(DESKTOP_WORLD, "1_put", 30)
                .run(context -> carry(false, !held))
                .shownWhen(context -> up)
                .toggledWhen(context -> held));
        registry.register(Command.of(BRING_BACK, "Bring Panels Back")
                .menu(DESKTOP_WORLD, "2_all", 10)
                .run(context -> bringBack())
                .enabledWhen(context -> WorldFrame.anyUp()));
        registry.register(Command.of(PUT, "Put Desktop in the World")
                .menu(DESKTOP_WORLD, "1_put", 10)
                .run(context -> hold())
                .enabledWhen(context -> CgPlacing.current() == null));
        registry.register(Command.of(TAKE, "Take Desktop out of the World")
                .menu(DESKTOP_WORLD, "1_put", 15)
                .run(context -> takeDown())
                .enabledWhen(context -> up));
        // Any viewer may put every panel out of sight, a server's included
        registry.register(Command.of(HIDE, "Hide Panels in the World")
                .menu(DESKTOP_WORLD, "2_all", 20)
                .run(context -> hidePanels(true))
                .enabledWhen(context -> !hidden));
        registry.register(Command.of(SHOW, "Show Panels in the World")
                .menu(DESKTOP_WORLD, "2_all", 30)
                .run(context -> hidePanels(false))
                .enabledWhen(context -> hidden));
    }

    /* The panel's content: the shell's own viewport, framed here while no screen frames it */
    private static final class Panel implements CgWidgetContent {

        /* The shell's desktop as the panel draws it, made once: a new one would be recorded every frame */
        @Nullable
        private PanelContent page;
        /* The width the desktop is laid out at on the wall, the first picture's */
        private int layoutWidth;
        @Nullable
        private CgPlacement at;

        @Override
        @Nullable
        public CgTexture draw(CgStageFrame frame, int width, int height, @Nullable CgTexture backdrop) {
            CgUiViewport shell = CgUiScreen.shell();
            if (shell == null) return null;
            // With no screen up, what is clicked is on this wall
            ThemeSounds.unplacedAt(CgUiScreen.mode() == CgUiScreen.Mode.NONE ? at : null);
            if (CgUiScreen.mode() == CgUiScreen.Mode.NONE) {
                Desktop desktop = CgUiScreen.desktop();
                // Closing the screen takes the desktop off its document: put it back for the panel
                if (!Boolean.TRUE.equals(shell.readout(DesktopContent.ATTACHED))) {
                    CgUiScreen.execute(() -> {
                        if (desktop.parent() != null) return;
                        desktop.resume();
                        desktop.arrive();
                    });
                }
                if (page == null) {
                    page = new PanelContent(CgUiScreen.content(CgUiScreen.Mode.DESKTOP));
                    layoutWidth = width;
                }
                shell.presenter().composites(false);
                page.sized(width, height, layoutWidth, backdrop).show(shell, frame);
                shell.presenter().composites(true);
            }
            CgCanvasFrame shown = shell.presenter().presented();
            return shown == null ? null : shown.picture();
        }

        @Override
        public void placed(CgPlacement to) {
            at = to;
        }

        @Override
        public boolean mouse(CgSystemInput.Mouse.Event event) {
            CgUiViewport shell = walled();
            return shell != null && page != null && shell.consumeMouseEvent(page.toPage(event));
        }

        @Override
        public boolean key(CgSystemInput.Keyboard.Event event) {
            CgUiViewport shell = walled();
            return shell != null && shell.consumeKeyboardEvent(event);
        }

        @Override
        public boolean composition(String text, int caret) {
            CgUiViewport shell = walled();
            return shell != null && shell.consumeComposition(text, caret);
        }

        /* The shell, while the panel is what frames it; null while a screen of its own does */
        @Nullable
        private static CgUiViewport walled() {
            return CgUiScreen.mode() == CgUiScreen.Mode.NONE ? CgUiScreen.shell() : null;
        }

        @Override
        public void close() {
            up = false;
            ThemeSounds.unplacedAt(null);
        }
    }
}
