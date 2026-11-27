package com.crystalgui.gauntlet;

import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.example.container.ContainerExamples;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.box.Box;
import com.crystalgui.widget.game.ContainerSlots;

/**
 * The Vault's application in a desktop window: the host's container screen under the desktop, the window's client box
 * its panel, its slots bound; minimised, its menu closes and the application stays; restored, the menu is back; closed,
 * both end.
 */
public final class ContainerWindowTest extends CgGauntletController {

    public static final String ID = "crystalgui:container-window";
    private static final String VAULT = "crystalgui:example_vault";
    private static final float SETTLE = 3f, WAIT = 6f;

    private enum Phase { WORLD, DESKTOP, MENU, HIDE, HIDDEN, SHOW, SHOWN, CLOSE, CLOSED, DONE }

    private Phase phase = Phase.WORLD;
    private float clock, since;

    @Override
    protected int timeoutSeconds() {
        return 120;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onEnd() {
        CgScreens.closeFront();
    }

    private void next(Phase to) {
        phase = to;
        since = clock;
    }

    @Override
    protected void onTick(float seconds) {
        clock += seconds;
        if (!state().equals(CgGauntletState.IN_WORLD)) return;
        CgWorldStimulus stimulus = CgPlatform.get(CgWorldStimulus.SERVICE);
        float in = clock - since;
        switch (phase) {
            case WORLD -> {
                if (since == 0) {
                    stimulus.keepRunning();
                    since = clock;
                    return;
                }
                if (in < SETTLE) return;
                CgUiScreen.open();
                next(Phase.DESKTOP);
            }
            case DESKTOP -> {
                if (!CgUiScreen.isOpen() || in < 1f) return;
                stimulus.command(ContainerExamples.COMMAND + " vault-window");
                next(Phase.MENU);
            }
            case MENU -> {
                WindowFrame window = window();
                Application app = application();
                ContainerSlots slots = slotsOf(app);
                float[] panel = new float[4];
                CgScreens.Owner front = CgPlatform.get(CgScreens.HOST).front();
                boolean placed = front != null && front.panel(panel) && panel[2] > 0f;
                boolean up = vaultOpen() && CgUiScreen.showsMenu() && window != null && placed && slots != null
                        && slots.slotElement(0) != null;
                if (!up && in < WAIT) return;
                check("window.menu-under-desktop", vaultOpen() && CgUiScreen.showsMenu() && CgUiScreen.isOpen(),
                        "the vault's menu " + menuType() + ", its screen " + (CgUiScreen.showsMenu() ? "in front" : "not in front")
                                + ", the desktop " + (CgUiScreen.isOpen() ? "up" : "not up") + ", mode " + CgUiScreen.mode()
                                + ", the host's front " + front + ", the vault's kind " + (installed() ? "installed" : "not installed"));
                check("window.opened-in-a-window", window != null, "no window of the vault's application");
                Box client = window == null ? null : window.content().box();
                float scale = Math.max(1e-3f, CgStageHost.frame(CgRenderStage.HUD).guiScale());
                boolean matches = client != null && Math.abs(panel[2] - client.width() * client.zoom() / scale) < 1f;
                check("window.panel-is-the-client-box", placed && matches, "the host's panel " + panel[0] + "," + panel[1]
                        + " " + panel[2] + "x" + panel[3] + " GUI units, the client box "
                        + (client == null ? "none" : client.width() * client.zoom() / scale + " wide"));
                check("window.slots-bound", slots != null && slots.slotElement(0) != null && slots.slotElement(53) != null,
                        slots == null ? "no slots for the application" : slots.slotCount() + " slots in the menu, the first "
                                + (slots.slotElement(0) == null ? "unbound" : "bound"));
                next(Phase.HIDE);
            }
            case HIDE -> {
                if (in < 1f) return;
                WindowFrame window = window();
                if (window != null) CgUiScreen.run(window::minimize);
                next(Phase.HIDDEN);
            }
            case HIDDEN -> {
                boolean closed = !vaultOpen();
                boolean back = CgUiScreen.isOpen() && !CgUiScreen.showsMenu();
                if (!(closed && back) && in < WAIT) return;
                check("window.hide-closes-the-menu", closed, "the menu " + menuType());
                check("window.desktop-stays", back, "the desktop " + (CgUiScreen.isOpen() ? "up" : "not up")
                        + ", its menu screen " + (CgUiScreen.showsMenu() ? "still in front" : "gone"));
                check("window.application-kept", application() != null, "the vault's application ended with its hide");
                next(Phase.SHOW);
            }
            case SHOW -> {
                if (in < 1f) return;
                WindowFrame window = window();
                // AS THE TASKBAR BRINGS IT BACK: shown and activated
                Desktop desktop = CgUiScreen.desktop();
                if (window != null && desktop != null) CgUiScreen.run(() -> desktop.windowManager().activate(window));
                next(Phase.SHOWN);
            }
            case SHOWN -> {
                boolean up = vaultOpen() && CgUiScreen.showsMenu();
                if (!up && in < WAIT) return;
                check("window.show-reopens-the-menu", up, "the menu " + menuType() + ", its screen "
                        + (CgUiScreen.showsMenu() ? "in front" : "not in front"));
                next(Phase.CLOSE);
            }
            case CLOSE -> {
                if (in < 1f) return;
                WindowFrame window = window();
                if (window != null) CgUiScreen.run(window::requestClose);
                next(Phase.CLOSED);
            }
            case CLOSED -> {
                boolean ended = !vaultOpen() && application() == null;
                if (!ended && in < WAIT) return;
                check("window.close-ends-both", ended, "the menu " + menuType() + ", the application "
                        + (application() == null ? "ended" : "still running"));
                next(Phase.DONE);
                endTest();
            }
            default -> { }
        }
    }

    private static boolean installed() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        return runtime != null && runtime.applications().installed().contains(ContainerExamples.VAULT_APP);
    }

    private static boolean vaultOpen() {
        CgContainers.Menu menu = CgContainers.menu();
        return menu != null && VAULT.equals(menu.type());
    }

    private static String menuType() {
        CgContainers.Menu menu = CgContainers.menu();
        return menu == null ? "none" : menu.type();
    }

    @Nullable
    private static Application application() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        if (runtime == null) return null;
        List<Application> running = runtime.applications().running(ContainerExamples.VAULT_APP);
        return running.isEmpty() ? null : running.get(0);
    }

    @Nullable
    private static ContainerSlots slotsOf(@Nullable Application app) {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        if (app == null || runtime == null) return null;
        ApplicationDocument document = runtime.applications().documentOf(app);
        return document == null ? null : ContainerSlots.of(document.document());
    }

    @Nullable
    private static WindowFrame window() {
        Desktop desktop = CgUiScreen.desktop();
        if (desktop == null) return null;
        for (WindowFrame window : desktop.windowManager().registry().windows()) {
            if (window.isApplicationMain() && window.application() == ContainerExamples.VAULT_APP) return window;
        }
        return null;
    }
}
