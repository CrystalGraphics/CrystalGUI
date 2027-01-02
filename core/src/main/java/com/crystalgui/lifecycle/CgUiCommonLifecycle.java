package com.crystalgui.lifecycle;

import com.crystalgui.world.DesktopWall;
import com.crystalgui.CrystalGuiPlugins;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntlet;
import com.crystalgraphics.lifecycle.CgEngineLifecycle;
import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgraphics.platform.service.CgServers;
import com.crystalgraphics.probe.CgServerSmoke;
import com.crystalgui.fs.server.ServerWorkspaceHost;
import com.crystalgui.fs.server.WorkspaceHost;
import com.crystalgui.example.container.ContainerExamples;
import com.crystalgui.gauntlet.AuthorContainersMpTest;
import com.crystalgui.gauntlet.WebWindowTest;
import com.crystalgui.gauntlet.AuthorContainersTest;
import com.crystalgui.gauntlet.ContainerWindowTest;
import com.crystalgui.gauntlet.ConnectionTest;
import com.crystalgui.gauntlet.RecipeViewersTest;
import com.crystalgui.gauntlet.ServerTest;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.session.OpenCommand;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.gauntlet.BankTest;

/**
 * CrystalGUI's start on both sides, which no host names: the window protocol, the workspace a server serves, every
 * listed application's server half, and its tests for a dedicated server's run.
 *
 * <p>Declared {@code common} in {@code META-INF/crystalgraphics/listeners}; {@link CgUiClientLifecycle} is the client's.</p>
 */
public final class CgUiCommonLifecycle implements CgLifecycleListener {

    /** The one listener; what the engine's discovery registers. */
    public static final CgUiCommonLifecycle INSTANCE = new CgUiCommonLifecycle();

    /** One server tick, in seconds. */
    private static final float SERVER_TICK_SECONDS = 1f / 20f;

    @Nullable
    private WorkspaceHost workspace;

    private CgUiCommonLifecycle() {
    }

    /** Its tests for an unattended run, and the class a dedicated server must never load. */
    @Override
    public void onPreInit() {
        // EVERY JAR'S LIST, ONCE, BEFORE THE GAME'S REGISTRIES CLOSE: a container type a plug-in lists is a menu type.
        CrystalGuiPlugins.load();
        // What a server may mount on a client without its mod: its pages and sheets, held to this build's page format
        ApplicationFiles.allowKinds();
        // Before any connection opens: the hello lists what a session sends
        AppSession.declare();
        DesktopWall.declare();
        CgGauntlet.register("crystalgui:server", ServerTest::new);
        CgGauntlet.register(ConnectionTest.ID, ConnectionTest::new);
        // The worked containers, both sides, only for the runs that open them: a shipped jar adds no menu type
        if (CgGauntlet.plays(AuthorContainersTest.ID) || CgGauntlet.plays(ContainerWindowTest.ID) || CgGauntlet.plays(AuthorContainersMpTest.ID) || CgGauntlet.plays(RecipeViewersTest.ID)
                || Boolean.getBoolean(ContainerExamples.PROPERTY)) ContainerExamples.register();
        CgGauntlet.register(WebWindowTest.ID, WebWindowTest::new);
        // A window only the server has, showing a web picture: for the run that names one
        WebWindowTest.serve();
        // A bank only the server has, served to clients without it: for the runs that open it
        if (CgGauntlet.plays(BankTest.ID) || Boolean.getBoolean(BankExample.PROPERTY)) BankExample.register();
        OpenCommand.register();
        // The entry to every GPU resource CrystalGUI owns: loading it means something asked a server to paint. Every
        // kind is listed here, the Frame Profiler's page among them, which paints through it: a page's class may load
        // on a server (its factory is linked), and none may run.
        CgServerSmoke.clientOnly("com.crystalgui.render.CgUiPaintContext");
        // How a desktop shows applications: a server lists the kinds and never shows one.
        CgServerSmoke.clientOnly("com.crystalgui.desktop.app.DesktopApplicationHost");
    }

    /** After the network installs: contributors bind onto every connection opened from here. */
    @Override
    public void onInit() {
        if (CgGauntlet.plays(ConnectionTest.ID)) ConnectionTest.declare();
        CgNetwork.onPeerClosed(this::forget);
        // Every listed application's server half, once: a mod lists its kind and calls nothing
        CrystalGuiPlugins.serveApplications();
        CgEngineLifecycle.onServerTick(this::serverTick);
    }

    @Override
    public synchronized void onServerStarting(@Nullable Object server) {
        if (workspace != null || !CgServers.running()) return;
        CrystalGuiCore.LOGGER.info("[cgui] the server knows {} application kinds",
                ApplicationRuntime.server().applications().installed().size());
        workspace = new WorkspaceHost(ServerWorkspaceHost.INSTANCE);
        workspace.contribute();
    }

    @Override
    public synchronized void onServerStopping() {
        if (workspace != null) workspace.reset();
    }

    private synchronized void forget(Object peer) {
        if (workspace != null) workspace.forget(peer);
    }

    private synchronized void serverTick() {
        if (workspace != null) workspace.tick(SERVER_TICK_SECONDS);
    }
}
