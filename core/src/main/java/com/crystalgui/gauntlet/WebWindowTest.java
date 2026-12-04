package com.crystalgui.gauntlet;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.lifecycle.CgEngineLifecycle;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.variable.CgVar;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;

/**
 * {@code crystalgui:web-window}: between a real dedicated server and a client that lacks the application's mod, a
 * window the server serves shows a picture from the web, fetched by the server. The site's log then shows the
 * server's request and no client's.
 *
 * <pre>{@code
 * // the server: a picture its window shows, from a local site, and leave to fetch it from this machine
 * -Dcrystalgui.web.window=http://127.0.0.1:8765/banner.png -Dcrystalgraphics.web.route.local=true
 * // the client that joins it
 * -Dcrystalgraphics.gauntlet=crystalgui:web-window
 * }</pre>
 */
public final class WebWindowTest extends CgGauntletController {

    public static final String ID = "crystalgui:web-window";

    private static final String PICTURE = CgVar.text("crystalgui.web.window", "", CgVar.DEV | CgVar.RESTART,
            "The web picture a window the server serves shows, for the web window's probe").get();

    private static final String APP = "cguiwebwindow:app";
    private static final double WAIT = 60;

    private double clock;

    /** Server, at start, where the run names a picture: serves the window and opens it for every player. */
    public static void serve() {
        if (PICTURE.isEmpty()) return;
        try {
            Path folder = Files.createTempDirectory("cgui-web-window");
            write(folder, "ui/main.cgui", "{ \"cgui\": 2, \"stylesheets\": [], \"root\": "
                    + "{ \"kind\": \"element\", \"id\": \"picture\" } }");
            write(folder, "ui/styles/window.css", "#picture { width: 128px; height: 128px; background-image: url("
                    + PICTURE + "); }");
            ApplicationFiles.source("cguiwebwindow", folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ApplicationKind kind = ApplicationKind.define(APP).title("Web window").sheet("cguiwebwindow:window")
                .routes(r -> r.page("main", "cguiwebwindow:ui/main")).start("main").offered().build();
        kind.serve();
        Set<UUID> opened = new HashSet<>();
        CgEngineLifecycle.onServerTick(() -> CgNetwork.forEachPlayer(id -> {
            if (opened.contains(id) || CgNetwork.forPlayer(id) == null
                    || !CgNetwork.helloKnown(CgNetwork.forPlayer(id))) {
                return;
            }
            opened.add(id);
            AppSession session = kind.open(id).show();
            CrystalGuiCore.LOGGER.info("web window probe: opened {} for {}: {}", APP, id, session);
        }));
    }

    private static void write(Path folder, String path, String text) throws IOException {
        Path to = folder.resolve(path);
        Files.createDirectories(to.getParent());
        Files.write(to, text.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    protected int timeoutSeconds() {
        return 240;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onTick(float seconds) {
        if (!state().equals(CgGauntletState.IN_WORLD)) return;
        clock += seconds;
        CgUiImage image = windowPicture();
        CgUiImagePainter.LoadState load = image == null ? null : CgUiImagePainter.loadState(image);
        if (load == null || load == CgUiImagePainter.LoadState.LOADING) {
            if (clock < WAIT) return;
            fail("webwindow.arrived", image == null ? "the server's window never showed a picture" : "still loading " + image);
            endTest();
            return;
        }
        check("webwindow.arrived", load == CgUiImagePainter.LoadState.READY, load + " " + image);
        String path = image instanceof CgUiImage.Picture picture ? picture.path() : String.valueOf(image);
        check("webwindow.servers", CgWeb.isOfServer(path), path);
        endTest();
    }

    @Nullable
    private CgUiImage windowPicture() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        ApplicationKind kind = runtime == null ? null : runtime.applications().byId(APP);
        if (kind == null) return null;
        List<Application> running = runtime.applications().running(kind);
        if (running.isEmpty()) return null;
        ApplicationDocument document = runtime.applications().documentOf(running.get(0));
        UIElement element = document == null ? null : document.document().getElementById("picture");
        if (element == null) return null;
        CgUiImage image = element.getStyle().getComputed(StylePropertyRegistry.BACKGROUND_IMAGE);
        return image == CgUiImage.NONE ? null : image;
    }
}
