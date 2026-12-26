package com.crystalgui.gauntlet;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.DesktopCommands;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.desktop.window.LoadingMark;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.text.UIText;

/**
 * {@code crystalgui:host-switch}: an application moved between the desktop's hosts the way a player moves it, each step
 * through the host's own input: a window shown as a screen, the screen closed by Escape, the desktop opened again, the
 * application's taskbar entry and window used; a container application's window frame used; an application over
 * server state opened, its loading view gone once its states have arrived.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:host-switch
 * }</pre>
 */
public final class HostSwitchTest extends CgGauntletController {

    public static final String ID = "crystalgui:host-switch";

    private static final float START_AFTER = 3f;
    /** Frames between steps: a show, a switch and a window's animation each take a few. */
    private static final int STEP = 40;

    private boolean started;
    private int frame;
    private int pointerX, pointerY;

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onTick(float seconds) {
        if (!started) {
            if (!state().equals(CgGauntletState.IN_WORLD) || timeInState() < START_AFTER) return;
            started = true;
            markHeartbeatActive("in a world");
            CgUiScreen.open();
            return;
        }
        // A WALK HOLDS THE SCRIPT: the steps after a press read what the press did
        if (walk()) return;
        frame++;
        switch (frame) {
            // THE LAUNCHER'S OWN GESTURE, behind its loading window
            case STEP -> CgUiScreen.run(() -> DesktopCommands.open(CgUiScreen.desktop(), GameGallery.KIND));
            case 2 * STEP -> CgUiScreen.run(() -> {
                say("gallery in a window");
                Application app = running(GameGallery.KIND);
                if (app == null) fail("host-switch.gallery", "the Gallery did not open");
                else CgUiScreen.desktop().applicationHost().present(app, Presentation.SCREEN);
            });
            case 3 * STEP -> {
                CgUiScreen.run(() -> say("gallery as a screen"));
                key(CgKeyCodes.KEY_ESCAPE);
            }
            case 4 * STEP -> {
                CgUiScreen.run(() -> say("after Escape"));
                CgUiScreen.open();
            }
            case 5 * STEP -> CgUiScreen.run(() -> {
                say("desktop again");
                Application app = running(GameGallery.KIND);
                UIElement entry = CgUiScreen.desktop().taskbar().pinEntryFor(GameGallery.KIND);
                check("host-switch.entry-kept", app != null && entry != null && !entry.hasState(Taskbar.LAUNCH_STATE),
                        "the Gallery runs and its taskbar entry says so: running " + (app != null) + ", entry "
                                + (entry == null ? "none" : entry.classes()));
                check("host-switch.no-stranded-entry", CgUiScreen.desktop().querySelectorAll(":state(" + Taskbar.EXITING_STATE + ")").isEmpty(),
                        "no entry is left half-gone");
                if (entry != null) press(entry);
            });
            case 6 * STEP -> CgUiScreen.run(() -> {
                say("after its entry's click");
                Application app = running(GameGallery.KIND);
                ApplicationFrame frame = app == null ? null : DesktopApplicationHost.frameOf(app);
                check("host-switch.entry-brings-back", frame != null && !frame.isClosed()
                        && frame.presentation() == Presentation.SCREEN
                        && CgUiScreen.desktop().applications().lifeOf(app) == ApplicationRegistry.Life.SHOWN,
                        "its entry showed it as its screen again: " + describe(app));
                if (app != null && CgUiScreen.desktop().applications().lifeOf(app) == ApplicationRegistry.Life.HIDDEN) {
                    info("host-switch.probe", "activating it directly");
                    CgUiScreen.desktop().applicationHost().activate(app);
                }
            });
            case 13 * STEP / 2 -> CgUiScreen.run(() -> {
                say("after activating it");
                Application app = running(GameGallery.KIND);
                // the screen's own "Show in a window"
                if (app != null) CgUiScreen.desktop().applicationHost().present(app, Presentation.WINDOW);
            });
            case 7 * STEP -> CgUiScreen.run(() -> {
                say("back in a window");
                WindowFrame window = windowOf(GameGallery.KIND);
                check("host-switch.window-again", window != null
                        && CgUiScreen.desktop().querySelectorAll(":state(" + Taskbar.EXITING_STATE + ")").isEmpty(),
                        "back in a window, on the bar: " + (window == null ? "no window" : window.state()));
                if (window != null) press(window.closeButton());
            });
            case 8 * STEP -> CgUiScreen.run(() -> {
                say("after the Gallery's close");
                check("host-switch.closed", running(GameGallery.KIND) == null, "its window's close ended it");
                if (running(GameGallery.KIND) != null) close(GameGallery.KIND);
                DesktopCommands.open(CgUiScreen.desktop(), InventoryScreen.KIND);
            });
            case 9 * STEP -> CgUiScreen.run(() -> {
                say("inventory in a window");
                WindowFrame window = windowOf(InventoryScreen.KIND);
                if (window == null) {
                    fail("host-switch.inventory", "the inventory has no window");
                    return;
                }
                chrome(window);
                sweep(window);
            });
            case 19 * STEP / 2 -> CgUiScreen.run(() -> {
                WindowFrame window = windowOf(InventoryScreen.KIND);
                if (window != null) {
                    chrome(window);
                    pressSlot(window, InventoryScreen.slotId(36));
                }
            });
            case 10 * STEP -> CgUiScreen.run(() -> {
                say("after a slot's press");
                WindowFrame window = windowOf(InventoryScreen.KIND);
                if (window != null) press(window.minimizeButton());
            });
            case 11 * STEP -> CgUiScreen.run(() -> {
                say("after the inventory's minimise");
                WindowFrame window = windowOf(InventoryScreen.KIND);
                check("host-switch.inventory-chrome", window != null && (window.state() == WindowState.HIDDEN || window.isMinimizing()),
                        "its minimise button minimised it: " + (window == null ? "no window" : window.state()));
                close(InventoryScreen.KIND);
                DesktopCommands.open(CgUiScreen.desktop(), MachineExample.KIND);
            });
            case 13 * STEP -> CgUiScreen.run(() -> {
                say("machine");
                Application app = running(MachineExample.KIND);
                WindowFrame window = windowOf(MachineExample.KIND);
                boolean covered = window != null && find(window.content(), LoadingMark.COVER_CLASS) != null;
                check("host-switch.machine-loaded", app != null && !covered, "the machine is open and its loading view gone: "
                        + (app == null ? "not running" : states(app) + ", cover " + covered));
                close(MachineExample.KIND);
            });
            case 14 * STEP -> endTest();
            default -> {
            }
        }
    }

    /** Where {@code window} and its caption's buttons are, and what the shell's hit test finds at each. */
    private void chrome(WindowFrame window) {
        Box frame = window.box(), content = window.content().box();
        StringBuilder out = new StringBuilder("window " + box(frame) + ", content " + box(content));
        UIElement[] buttons = {window.minimizeButton(), window.closeButton()};
        for (UIElement b : buttons) {
            Box at = b == null ? null : b.box();
            Box hit = at == null ? null : CgUiScreen.desktop().document().boxes().hitTest(at.worldX() + at.width() / 2f,
                    at.worldY() + at.height() / 2f);
            out.append(", ").append(describe(b)).append(' ').append(box(at)).append(" hits ")
                    .append(hit == null ? "nothing" : describe(hit.node()));
        }
        info("host-switch.chrome", out.toString());
    }

    /** The pointer moved across {@code window}'s content in steps, as a hand does before a press. */
    private void sweep(WindowFrame window) {
        Box content = window.content().box();
        if (content == null) return;
        float scale = UiScale.desktop();
        for (int i = 0; i <= 8; i++) {
            int x = Math.round((content.worldX() + content.width() * i / 8f) * scale);
            int y = Math.round((content.worldY() + content.height() * i / 8f) * scale);
            CgInput.movePointer(x, y);
            CgInputStage.SCREEN.mouseMoved(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, -1L));
        }
    }

    private static String box(@Nullable Box b) {
        return b == null ? "no box" : Math.round(b.worldX()) + "," + Math.round(b.worldY()) + " " + Math.round(b.width())
                + "x" + Math.round(b.height());
    }

    /** A press on the element {@code id} of {@code window}'s application, through its window's client box. */
    private void pressSlot(WindowFrame window, String id) {
        Application app = running(InventoryScreen.KIND);
        // THE MIDDLE OF ITS CLIENT, where the application's own content takes the press
        Box client = window.content().box();
        if (app == null || client == null) {
            info("host-switch.press-slot", "no client laid out");
            return;
        }
        float x = client.worldX() + client.width() / 2f, y = client.worldY() + client.height() / 2f;
        float scale = UiScale.desktop();
        pointerX = Math.round(x * scale);
        pointerY = Math.round(y * scale);
        CgInput.movePointer(pointerX, pointerY);
        Box hit = CgUiScreen.desktop().document().boxes().hitTest(x, y);
        boolean down = CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(pointerX, pointerY, 0, 0, 0, true, 0f,
                System.currentTimeMillis()));
        boolean up = CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(pointerX, pointerY, 0, 0, 0, false, 0f,
                System.currentTimeMillis()));
        info("host-switch.press-slot", "at " + pointerX + "," + pointerY + ", hit " + (hit == null ? "nothing" : describe(hit.node()))
                + ", taken " + down + "/" + up + ", mode " + CgUiScreen.mode());
        // NOTHING OF THE APPLICATION'S RIDES UNDER THE POINTER: a press-taking stand-in for its carried stack followed the
        // pointer onto the window's caption, which no press then reached
        check("host-switch.content-takes-the-press", hit != null && hit.node() instanceof ClientPortal,
                "a press over its content reaches the window's content: " + (hit == null ? "nothing" : describe(hit.node())));
    }

    /** A line of what the desktop and the Gallery hold now. On the document. */
    private void say(String when) {
        Desktop desktop = CgUiScreen.desktop();
        List<String> windows = new ArrayList<>();
        for (UIElement child : desktop.windowLayer().children()) {
            if (child instanceof WindowFrame w) {
                windows.add(w.getTitle() + "[" + w.state() + (desktop.windowManager().registry().taskbarOrder().contains(w) ? "" : ", unlisted") + "]");
            } else if (child.hasClass("app-screen")) {
                windows.add("screen layer");
            }
        }
        List<String> entries = new ArrayList<>();
        for (UIElement entry : desktop.querySelectorAll("." + Taskbar.ENTRY_CLASS)) entries.add(text(entry));
        info("host-switch." + when.replace(' ', '-'), "mode " + CgUiScreen.mode() + ", suspended " + desktop.isSuspended()
                + ", hud " + desktop.windowManager().isHudMode() + ", layer " + windows + ", taskbar " + entries
                + ", gallery " + describe(running(GameGallery.KIND)));
    }

    private static String describe(@Nullable Application app) {
        if (app == null) return "not running";
        ApplicationFrame frame = DesktopApplicationHost.frameOf(app);
        return "life " + CgUiScreen.desktop().applications().lifeOf(app) + ", frame "
                + (frame == null ? "none" : frame.presentation() + (frame.isClosed() ? " closed" : ""));
    }

    /** Each declared state of {@code app}: whether it has arrived. */
    private static String states(Application app) {
        ApplicationRegistry registry = CgUiScreen.desktop().applications();
        AppContext context = registry.contextOf(app);
        if (context == null) return "no context";
        StringBuilder out = new StringBuilder();
        for (StateKey<?> key : context.kind().states()) {
            out.append(key.name()).append(' ').append(context.state(key).present().get()).append("; ");
        }
        return out.toString();
    }

    /**
     * A left press and release in the middle of {@code target}, into the host's screen input stage, after the pointer has
     * walked there a step a frame, as a hand moves it: what is drawn under the pointer follows it frame by frame.
     */
    private void press(@Nullable UIElement target) {
        Box box = target == null ? null : target.box();
        if (box == null) {
            info("host-switch.press", "nothing laid out to press");
            return;
        }
        float scale = UiScale.desktop();
        walkFromX = pointerX;
        walkFromY = pointerY;
        walkToX = Math.round((box.worldX() + box.width() / 2f) * scale);
        walkToY = Math.round((box.worldY() + box.height() / 2f) * scale);
        walkStep = 0;
        walkTarget = target;
    }

    /** One step of a walk a frame; the press once it has arrived. False when no walk is under way. */
    private boolean walk() {
        UIElement target = walkTarget;
        if (target == null) return false;
        walkStep++;
        float f = Math.min(1f, walkStep / (float) WALK_STEPS);
        pointerX = Math.round(walkFromX + (walkToX - walkFromX) * f);
        pointerY = Math.round(walkFromY + (walkToY - walkFromY) * f);
        CgInput.movePointer(pointerX, pointerY);
        CgInputStage.SCREEN.mouseMoved(new CgSystemInput.Mouse.Event(pointerX, pointerY, 0, 0, -1, false, 0f, -1L));
        if (f < 1f) return true;
        walkTarget = null;
        CgUiScreen.run(() -> {
            float s = UiScale.desktop();
            Box hit = CgUiScreen.desktop().document().boxes().hitTest(pointerX / s, pointerY / s);
            boolean down = CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(pointerX, pointerY, 0, 0, 0, true, 0f,
                    System.currentTimeMillis()));
            boolean up = CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(pointerX, pointerY, 0, 0, 0, false, 0f,
                    System.currentTimeMillis()));
            info("host-switch.press", "at " + pointerX + "," + pointerY + " on " + describe(target) + ", hit "
                    + (hit == null ? "nothing" : describe(hit.node())) + ", taken " + down + "/" + up + ", mode " + CgUiScreen.mode());
        });
        return true;
    }

    private static final int WALK_STEPS = 20;
    private int walkFromX, walkFromY, walkToX, walkToY, walkStep;
    @Nullable
    private UIElement walkTarget;

    private static void key(int key) {
        CgUiScreen.hostKey(key, true);
        CgUiScreen.hostKey(key, false);
    }

    private static String describe(@Nullable UINode node) {
        if (node == null) return "null";
        return node.getClass().getSimpleName() + (node instanceof UIElement e ? e.classes() : "");
    }

    @Nullable
    private static Application running(ApplicationKind kind) {
        Desktop desktop = CgUiScreen.desktop();
        if (desktop == null) return null;
        var all = desktop.applications().running(kind);
        return all.isEmpty() ? null : all.get(0);
    }

    private static void close(ApplicationKind kind) {
        Application app = running(kind);
        if (app != null) CgUiScreen.desktop().applicationHost().close(app);
    }

    @Nullable
    private static WindowFrame windowOf(ApplicationKind kind) {
        for (WindowFrame w : CgUiScreen.desktop().windowManager().registry().taskbarOrder()) {
            if (w.application() == kind) return w;
        }
        return null;
    }

    private static String text(UIElement in) {
        StringBuilder out = new StringBuilder();
        collect(in, out);
        return out.toString();
    }

    private static void collect(UIElement in, StringBuilder out) {
        if (in instanceof UIText t) out.append(t.getText());
        for (UIElement child : in.children()) collect(child, out);
    }

    @Nullable
    private static UIElement find(@Nullable UIElement in, String cssClass) {
        if (in == null) return null;
        if (in.hasClass(cssClass)) return in;
        for (UIElement child : in.children()) {
            UIElement found = find(child, cssClass);
            if (found != null) return found;
        }
        return null;
    }
}
