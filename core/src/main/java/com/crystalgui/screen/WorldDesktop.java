package com.crystalgui.screen;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.world.placement.client.CgEye;
import com.crystalgraphics.render.view.CgView;
import java.util.function.Predicate;
import com.crystalgui.desktop.DesktopCommands;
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

    private static final String HIDE = "desktop.hideWorldPanels", BRING_BACK = "desktop.bringPanelsBack";
    private static final String PUT = "desktop.putInWorld", TAKE = "desktop.takeFromWorld";
    private static final String FOLLOW = "desktop.wallFollows", IN_HAND = "desktop.wallInHand";
    private static final String PUT_APP = "application.putInWorld", MOVE_APP = "application.movePanel";
    private static final String FOLLOW_APP = "application.panelFollows", HOLD_APP = "application.panelInHand";
    /* The desktop's right-click: where it is shown, and what to do with every application in the world */
    private static final MenuId SHOW_DESKTOP = MenuId.of("desktop/showAs")
            .nestedIn(MenuId.DESKTOP_CONTEXT, "Show Desktop", "3_world", 10);
    private static final MenuId WORLD_APPS = MenuId.of("desktop/worldApps")
            .nestedIn(MenuId.DESKTOP_CONTEXT, "World Apps", "3_world", 20);
    /* How far in front of the viewer something that follows or is held first stands */
    private static final double AHEAD = 2.5;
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
                component.at(at).interactive(within(reach, at));
                return;
            }
            component = CgWidgetComponent.world(new Panel(), at)
                    .pixels(CgStageHost.frame(CgRenderStage.HUD).width()).backdrop(true).interactive(within(reach, at));
        });
    }

    /* A screen is watched from about as far off as it is wide, and stays usable from there */
    static double within(float reach, CgPlacement at) {
        return reach > 0 ? reach + at.width() : 0;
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

    /* Facing the viewer, before it follows them or is held: neither needs aiming */
    private static CgPlacement ahead(float width, float height) {
        CgEye eye = CgEye.of(CgView.main().camera());
        double yaw = Math.toRadians(eye.yaw());
        return new CgPlacement(eye.x() + Math.sin(yaw) * AHEAD, eye.y(), eye.z() + Math.cos(yaw) * AHEAD,
                eye.yaw() + 180, 0, width, height);
    }

    /* A running application following the viewer or held, put in the world first if it is not there. Desktop's thread */
    private static void carryApp(@Nullable ApplicationKind kind, boolean follows, boolean hold) {
        Application app = placeable(kind);
        if (app == null) return;
        if (panelOf(kind) == null) {
            WindowFrame window = DesktopApplicationHost.windowOf(app);
            Box box = window == null ? null : window.box();
            if (box == null || !(box.width() > 0 && box.height() > 0)) return;
            Desktop desktop = CgUiScreen.desktop();
            desktop.applicationHost().stands(kind, ahead(APP_WIDTH, APP_WIDTH * box.height() / box.width()),
                    Math.round(box.width()));
            desktop.applicationHost().present(app, Presentation.WORLD);
        }
        carry(kind, follows, hold);
    }

    /* As carryApp, for the desktop itself */
    private static void carryDesktop(boolean follows, boolean hold) {
        if (!up) {
            CgHostFrame screen = CgStageHost.frame(CgRenderStage.HUD);
            hang(ahead(HELD_WIDTH, HELD_WIDTH * screen.height() / screen.width()));
        }
        carry(follows, hold);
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

    /* An application's row under Show As, ticked while it is on a panel carried this way */
    private static Command worldRow(String id, String label, int order, Predicate<WorldFrame> is) {
        return Command.of(id, label)
                .menu(DesktopCommands.SHOW_AS, "1_show", order)
                .shownWhen(context -> placeable(context.data().get(ApplicationKind.DATA_KEY)) != null)
                .toggledWhen(context -> {
                    WorldFrame panel = panelOf(context.data().get(ApplicationKind.DATA_KEY));
                    return panel != null && is.test(panel);
                });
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
        registry.register(worldRow(PUT_APP, "In the World\u2026", 30, panel -> !panel.following() && !panel.held())
                .run(context -> holdApp(context.data().get(ApplicationKind.DATA_KEY)))
                .enabledWhen(context -> CgPlacing.current() == null));
        registry.register(worldRow(FOLLOW_APP, "Following Me", 40, WorldFrame::following)
                .run(context -> carryApp(context.data().get(ApplicationKind.DATA_KEY), true, false)));
        registry.register(worldRow(HOLD_APP, "In My Hand", 50, WorldFrame::held)
                .run(context -> carryApp(context.data().get(ApplicationKind.DATA_KEY), false, true)));
        registry.register(Command.of(MOVE_APP, "Move\u2026")
                .menu(DesktopCommands.SHOW_AS, "2_move", 10)
                .run(context -> holdApp(context.data().get(ApplicationKind.DATA_KEY)))
                .shownWhen(context -> panelOf(context.data().get(ApplicationKind.DATA_KEY)) != null)
                .enabledWhen(context -> CgPlacing.current() == null));

        registry.register(Command.of(TAKE, "On Screen")
                .menu(SHOW_DESKTOP, "1_show", 10)
                .run(context -> takeDown())
                .toggledWhen(context -> !up));
        registry.register(Command.of(PUT, "In the World\u2026")
                .menu(SHOW_DESKTOP, "1_show", 20)
                .run(context -> hold())
                .enabledWhen(context -> CgPlacing.current() == null)
                .toggledWhen(context -> up && !following && !held));
        registry.register(Command.of(FOLLOW, "Following Me")
                .menu(SHOW_DESKTOP, "1_show", 30)
                .run(context -> carryDesktop(true, false))
                .toggledWhen(context -> following));
        registry.register(Command.of(IN_HAND, "In My Hand")
                .menu(SHOW_DESKTOP, "1_show", 40)
                .run(context -> carryDesktop(false, true))
                .toggledWhen(context -> held));
        registry.register(Command.of(BRING_BACK, "Bring All Back")
                .menu(WORLD_APPS, "1_all", 10)
                .run(context -> bringBack())
                .enabledWhen(context -> WorldFrame.anyUp()));
        // Any viewer may put every panel out of sight, a server's included
        registry.register(Command.of(HIDE, "Hide All")
                .menu(WORLD_APPS, "1_all", 20)
                .run(context -> hidePanels(!hidden))
                .toggledWhen(context -> hidden));
    }

    /* The panel's content: the shell's own viewport, framed here while no screen frames it */
    private static final class Panel implements CgWidgetContent {

        /* The shell's desktop as the panel draws it, made once: a new one would be recorded every frame */
        @Nullable
        private PanelContent page;
        /* The wall's desktop: the shell's document and the applications shown in it */
        private final ShellSurface shellSurface = new ShellSurface(Panel::walled, () -> true, () -> true, true, held -> { });
        private final CgInputSurface input = new CgInputSurface() {
            @Override
            public void pick(float x, float y, CgPick out) {
                if (page == null) return;
                CgSurfaceMapping toPage = page.pageMapping();
                float[] at = new float[2];
                toPage.in(x, y, at);
                out.child(shellSurface, toPage);
            }

            @Override
            public boolean focusable() {
                return false;
            }
        };
        /* The width the desktop is laid out at on the wall, the first picture's */
        private int layoutWidth;
        @Nullable
        private CgPlacement at;

        @Override
        @Nullable
        public CgTexture draw(CgStageFrame frame, int width, int height, @Nullable CgTexture backdrop) {
            CgUiViewport shell = shellOnWall();
            if (shell == null) return null;
            if (CgUiScreen.mode() == CgUiScreen.Mode.NONE) {
                show(shell, page(width).walled(false).sized(width, height, layoutWidth, backdrop), frame);
            }
            CgCanvasFrame shown = shell.presenter().presented();
            return shown == null ? null : shown.picture();
        }

        /*
         * Near, the shell's drawing is replayed, recorded on its own thread; while a screen frames it, its last picture
         * is what there is
         */
        @Override
        public boolean paint(CgStageFrame frame, CgCanvas canvas, int width, int height) {
            if (CgUiScreen.mode() != CgUiScreen.Mode.NONE) return false;
            CgUiViewport shell = shellOnWall();
            if (shell == null) return false;
            PanelContent content = page(width);
            if (content.refused()) return false;
            CgTexture picture = show(shell, content.walled(true).sized(width, height, layoutWidth, null), frame);
            if (content.replay(canvas)) return true;
            // Before the first drawing lands, its picture: rows run up in it
            if (picture != null) canvas.box(0f, 0f, width, height).fill(picture).premultiplied().region(0f, 1f, 1f, 0f).draw();
            return true;
        }

        @Nullable
        private static CgTexture show(CgUiViewport shell, PanelContent content, CgStageFrame frame) {
            shell.presenter().composites(false);
            CgTexture picture = content.show(shell, frame);
            shell.presenter().composites(true);
            return picture;
        }

        /* The shell, its desktop put back on it for the wall; null with no shell */
        @Nullable
        private CgUiViewport shellOnWall() {
            CgUiViewport shell = CgUiScreen.shell();
            if (shell == null) return null;
            // With no screen up, what is clicked is on this wall
            boolean walled = CgUiScreen.mode() == CgUiScreen.Mode.NONE;
            ThemeSounds.unplacedAt(walled ? at : null);
            // Closing the screen takes the desktop off its document: put it back for the panel
            if (walled && !Boolean.TRUE.equals(shell.readout(DesktopContent.ATTACHED))) {
                Desktop desktop = CgUiScreen.desktop();
                CgUiScreen.execute(() -> {
                    if (desktop.parent() != null) return;
                    desktop.resume();
                    desktop.arrive();
                });
            }
            return shell;
        }

        private PanelContent page(int width) {
            if (page == null) {
                page = new PanelContent(CgUiScreen.content(CgUiScreen.Mode.DESKTOP));
                layoutWidth = width;
            }
            return page;
        }

        @Override
        public void placed(CgPlacement to) {
            at = to;
        }

        @Override
        public CgInputSurface input() {
            return input;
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
