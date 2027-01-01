package com.crystalgui.lifecycle;

import com.crystalgui.widget.media.WorldScreenPicture;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.media.CgScreenPictures;
import com.crystalgui.app.frameprofiler.FrameProfiler;

import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgraphics.gauntlet.CgGauntlet;
import com.crystalgraphics.lifecycle.CgLifecycleListener;
import com.crystalgraphics.loading.CgLoadingScreen;
import com.crystalgraphics.loading.task.CgLoadPlan;
import com.crystalgraphics.mc.CgReloadListener;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.app.screens.ScreenExample;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.gauntlet.AuthorContainersMpTest;
import com.crystalgui.gauntlet.AuthorContainersTest;
import com.crystalgui.gauntlet.BankTest;
import com.crystalgui.gauntlet.PageScriptsTest;
import com.crystalgui.gauntlet.ContainerWindowTest;
import com.crystalgui.gauntlet.DesktopScriptTest;
import com.crystalgui.gauntlet.DesktopTest;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.gauntlet.GalleryTest;
import com.crystalgui.gauntlet.ContainerScreensTest;
import com.crystalgui.gauntlet.AppScreenTest;
import com.crystalgui.gauntlet.HostSwitchTest;
import com.crystalgui.gauntlet.InventoryTest;
import com.crystalgui.gauntlet.RecipeViewersTest;
import com.crystalgui.gauntlet.studio.StudioTest;
import com.crystalgui.gauntlet.OpenCloseTest;
import com.crystalgui.render.CgUiRenderer;
import com.crystalgui.render.UiPaintWarmup;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.widget.svg.SvgElement;

/**
 * CrystalGUI's client lifecycle: the desktop, the loading screen's tasks, resource reloads and teardown, in one
 * explicit order.
 *
 * <p>Declared {@code client} in {@code META-INF/crystalgraphics/listeners}: the engine registers it on every client,
 * for reloads too, and a dedicated server never loads it.</p>
 */
public final class CgUiClientLifecycle implements CgLifecycleListener, CgReloadListener {

    /** The one listener; what the engine's discovery registers. */
    public static final CgUiClientLifecycle INSTANCE = new CgUiClientLifecycle();

    private CgUiClientLifecycle() {
    }

    /** The desktop, its keys, its tests for an unattended run, and CrystalGUI's start on a worker. */
    @Override
    public void onPreInit() {
        // Its stages, its input and its key, before any key can be pressed.
        CgUiScreen.install();
        ScreenExample.declareKey();
        InventoryScreen.declareKey();
        // The profiler's command and the readout's door: how a client reaches it, so not a server's business.
        FrameProfiler.register();
        CgUiStart.ahead();
        CgUiRenderer.precache();
        // Watch party screens in the world show a UIVideo, for its subtitles
        CgPlatform.provide(CgScreenPictures.SERVICE, WorldScreenPicture::new);
        gauntlet();
    }

    /** The autotests we register. **/
    private void gauntlet() {
        CgGauntlet.register(DesktopTest.ID, DesktopTest::new);
        CgGauntlet.register(OpenCloseTest.ID, OpenCloseTest::new);
        CgGauntlet.register(DesktopScriptTest.ID, DesktopScriptTest::new);
        CgGauntlet.register(GameGallery.ID, () -> new GalleryTest(GameGallery.KIND, GameGallery.GALLERY, GameGallery::panel));
        CgGauntlet.register(InventoryTest.ID, InventoryTest::new);
        CgGauntlet.register(AppScreenTest.ID, AppScreenTest::new);
        CgGauntlet.register(HostSwitchTest.ID, HostSwitchTest::new);
        CgGauntlet.register(ContainerScreensTest.ID, ContainerScreensTest::new);
        CgGauntlet.register(RecipeViewersTest.ID, RecipeViewersTest::new);
        CgGauntlet.register(AuthorContainersTest.ID, AuthorContainersTest::new);
        CgGauntlet.register(ContainerWindowTest.ID, ContainerWindowTest::new);
        CgGauntlet.register(BankTest.ID, BankTest::new);
        CgGauntlet.register(PageScriptsTest.ID, PageScriptsTest::new);
        CgGauntlet.register(StudioTest.ID, StudioTest::new);
        CgGauntlet.register(AuthorContainersMpTest.ID, AuthorContainersMpTest::new);
    }
    
    /** The paint preload, then the desktop built and rehearsed behind the loading screen. */
    @Override
    public void onLoad(CgLoadPlan plan) {
        UiPaintWarmup preload = UiPaintWarmup.preload(UiScale.desktop());
        plan.task("crystalgui:paint").render(task -> {
            // Behind the start: a paint class initialising beside its style classes could deadlock on one.
            if (!CgUiStart.done()) {
                task.nextFrame();
                return false;
            }
            return preload.step(task);
        }).start();
        // Built behind the screen, so opening it is a resume.
        plan.task("crystalgui:desktop").after("crystalgui:paint").render(task -> {
            if (CgUiScreen.isInstalled()) CgUiScreen.preload();
            return true;
        }).start();
        // Its first paint rehearsed into a hidden target, out of the open animation. After the engine's programs,
        // which its canvas's glass and text use, unless the screen doesn't wait for them: the draws then build their own.
        String[] after = CgLoadingScreen.waitsFor("crystalgraphics:programs")
                ? new String[] {"crystalgui:desktop", "crystalgraphics:programs"} : new String[] {"crystalgui:desktop"};
        plan.task("crystalgui:desktop-warm").after(after).render(task -> {
            return !CgUiScreen.isInstalled() || CgUiScreen.rehearseStep();
        }).start();
    }

    /** The end of every host frame, title screen included: the desktop's tick (the game read, the next mode). */
    @Override
    public void onFrame(long frame) {
        CgUiScreen.tick();
    }

    /** F3+T and a resource pack change: re-reads the stylesheets, the themes and the drawings on pages. Icons, sprite sheets and fonts are CrystalGraphics'. */
    @Override
    public void onReload() {
        FileIconTheme.invalidateCache();
        int sheets = StyleEngine.reloadStylesheets();
        int themes = UiThemeManager.getInstance().reloadFromDisk();
        SvgElement.reloadFiles();
        CrystalGuiCore.LOGGER.info("CrystalGUI resource reload: {} stylesheet(s) and {} theme(s) re-read", sheets, themes);
    }

    /** A file saved in a dev run, any mod's: a stylesheet or a theme shows at each document's next frame, with no F3+T. */
    @Override
    public void onChanged(String id) {
        if (id.endsWith(".css") && (StyleSheetRegistry.reload(id) || UiThemeManager.getInstance().reload(id))) {
            CrystalGuiCore.LOGGER.info("CrystalGUI hot reload: {}", id);
        }
    }
    
    /**
     * Frees every open view's textures, which no registry holds. Only at game shutdown, before CrystalGraphics
     * frees anything; caches and documents die with the process.
     */
    @Override
    public void onContextDestroy() {
        try {
            CgUiRenderer.contextDestroyed();
        } catch (Throwable t) {
            CrystalGuiCore.LOGGER.warn("CgUiClientLifecycle: failed to free the UI views' textures", t);
        }
    }
}
