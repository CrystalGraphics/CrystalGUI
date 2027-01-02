package com.crystalgui.harness;

import com.crystalgraphics.harness.HarnessExtension;
import com.crystalgraphics.harness.SceneRegistry;
import com.crystalgraphics.harness.config.SceneDescriptor;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgGameDirectory;
import com.crystalgui.harness.scene.conformance.CgConformanceScene;
import com.crystalgui.harness.scene.CgGpuTraceProbeScene;
import com.crystalgui.harness.scene.CgUiClientSurfaceProbeScene;
import com.crystalgui.harness.scene.CgUiImageAnimationScene;
import com.crystalgui.harness.scene.CgUiMotionStressScene;
import com.crystalgui.harness.scene.CgUiExitAnimationScene;
import com.crystalgui.harness.scene.CgUiSequenceHudScene;
import com.crystalgui.harness.scene.CgUiWatchPartyScene;
import com.crystalgui.harness.scene.CgUiWorldPlacementScene;
import com.crystalgui.harness.scene.CgUiWorldInputScene;
import com.crystalgui.harness.scene.CgUiWorldBackdropScene;
import com.crystalgui.harness.scene.CgUiSpringInterruptionScene;
import com.crystalgui.harness.scene.CgUiSvgCostScene;
import com.crystalgui.harness.scene.CgUiSvgScene;
import com.crystalgui.harness.scene.CgSceneBlendScene;
import com.crystalgui.harness.scene.CgUiBlendScene;
import com.crystalgui.harness.scene.CgUiTextMotionScene;
import com.crystalgui.harness.scene.CgUiMaskScene;
import com.crystalgui.harness.scene.CgUiMaterialArgsScene;
import com.crystalgui.harness.scene.CgUiMaterialFiltersScene;
import com.crystalgui.harness.scene.CgUiMaterialPrecacheScene;
import com.crystalgui.harness.scene.CgColorGlyphScene;
import com.crystalgui.harness.scene.CgUiMaterialsScene;
import com.crystalgui.harness.scene.CgUiPictureEffectsScene;
import com.crystalgui.harness.scene.CgUiProjectFilesScene;
import com.crystalgui.harness.scene.CgUiPictureMontageScene;
import com.crystalgui.harness.scene.CgUiPictureZoomScene;
import com.crystalgui.harness.scene.CgUiTextRasterScene;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.harness.scene.GalleryScene;
import com.crystalgui.harness.scene.CgUiDesktopScene;
import com.crystalgui.harness.scene.CgUiGalleryScene;
import com.crystalgui.harness.scene.CgUiNewEngineGalleryScene;
import com.crystalgui.harness.scene.CgUiSpriteStressScene;
import com.crystalgui.harness.scene.CgUiStylingScene;
import com.crystalgui.harness.scene.CgSvgCanvasScene;
import com.crystalgui.harness.scene.CgUiIconSheetScene;
import com.crystalgui.harness.scene.CgUiSvgIconScene;
import com.crystalgui.harness.scene.CgUiTextGammaScene;
import com.crystalgui.harness.scene.CgUiTextScene;
import com.crystalgui.harness.scene.CgUiConcurrencyScene;
import com.crystalgui.harness.scene.CgUiTextStressScene;
import com.crystalgui.harness.scene.CgUiThemesScene;
import com.crystalgui.harness.scene.CgUiTimelineScene;
import com.crystalgui.harness.scene.CgUiVisualLayersScene;
import com.crystalgui.harness.scene.rpg.RpgConsoleScene;
import com.crystalgui.harness.scene.StudioScene;
import com.crystalgui.harness.scene.VfxLabScene;

import java.nio.file.Path;
import java.util.List;

/**
 * CrystalGUI's own scenes in the harness, and its shaders for the compile audit.
 *
 * <p>Found through {@code ServiceLoader}; the {@code harness-scenes} build puts it on
 * {@code :gl-debug-harness:runHarness}' classpath. CrystalGUI itself, its start, its theme reload and the desktop
 * over a 3D scene, is the harness's own.</p>
 */
public final class CrystalGuiHarness implements HarnessExtension {

    @Override
    public void registerScenes(SceneRegistry reg) {
        studioGameFolder();
        soonerOnScreen();
        reg.register(
            SceneDescriptor.builder("cgui-picture-effects").uiOnly()
                .description("A picture's outline, glows and shadows from its silhouette: CgCanvas.pictureEffects on a star")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiPictureEffectsScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-text-raster")
                .description("The wiki's text-raster pictures: a glyph's bitmap and distance field, and each seen close up in 3D")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .build(),
            () -> new CgUiTextRasterScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-text-motion").uiOnly()
                .description("The gate for moving text: every letter follows its box's transform, and lands as it was")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .build(),
            () -> new CgUiTextMotionScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-color-glyphs").uiOnly()
                .description("Colour fonts' painted glyphs, the GPU's drawing against the CPU raster's")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgColorGlyphScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-picture-zoom").uiOnly()
                .description("A star file and an icon, stroked and glowing, magnified 5x into one PNG")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiPictureZoomScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-picture-montage")
                .description("A montage of effect looks over many shapes into one PNG (-Dcrystalgui.harness.montage)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiPictureMontageScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-conformance")
                .description("web-platform-tests picture tests, many documents at once, judged against Chrome's (-Dcrystalgui.harness.conformance.manifest, .chrome, .out)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(1f, 1f, 1f, 1.0f)
                .build(),
            () -> new CgConformanceScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-image-animation")
                .description("image-animation on an animated picture: normal, running, stopped and paused (-Dcrystalgui.harness.imageAnimation.exit=true ends it)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiImageAnimationScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-project-files").uiOnly()
                .description("Every kind of file an editor project can hold, loaded as @project:path and reloaded on save")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiProjectFilesScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-motion-stress")
                .description("The animation engine under load: 1200 cells looping keyframes, a quarter retargeting transitions every 30 frames")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiMotionStressScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-spring-interruptions").uiOnly()
                .description("What an interrupted transition keeps of its speed: a row per case, each sent elsewhere at 0.3 s")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSpringInterruptionScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-watch-party").uiOnly()
                .description("A watch party's screen in the world, driven by the Crystal Cinema app (F4, or the launcher)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgUiWatchPartyScene()
        );
        reg.register(
            SceneDescriptor.builder("cgui-world-placement")
                .description("Picking a screen up and hanging it in a room: snapping, sizing, floating")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgUiWorldPlacementScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-world-input")
                .description("Scripted input on a panel in the world: drag off it, right-click, free mouse, Escape. Ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgUiWorldInputScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-world-backdrop")
                .description("A tilted world panel whose picture begins with the world behind it, for glass")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgUiWorldBackdropScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-sequence-hud").uiOnly()
                .description("A HUD keeping time with a sequence: group and sequence effects on its playhead, sought back at 3.5 s")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSequenceHudScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-exit-animations").uiOnly()
                .description("Removals that wait for an exit: a toast that leaves, one added back, one whose box goes")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiExitAnimationScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-svg").uiOnly()
                .description("SVG as elements: shapes styled by CSS inside an svg (-Dcrystalgui.harness.svg.exit=true ends it)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSvgScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-svg-cost")
                .description("What an svg costs a frame, still and moving, plain and filtered; prints a table and ends")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSvgCostScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-materials").uiOnly()
                .description("UI materials behind boxes from CSS: material() as a background, rounded and bordered, an overlay, under a gradient")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiMaterialsScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-styling").uiOnly()
                .description("CrystalGUI stylesheet test: selectors, combinators, pseudo-classes, transitions")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiStylingScene()
        );

        reg.register(
            SceneDescriptor.builder("vfx-lab")
                .description("VFX Lab over an empty world: search effects, spawn in front of the camera, drag parameters live (in the launcher of every 3D scene)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new VfxLabScene()
        );

        reg.register(
            SceneDescriptor.builder("game-gallery")
                .description("Game Gallery over an empty world on the stand-in pictures host: its pages, and every check run and logged (-Dcrystalgui.gallery.page=...)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new GalleryScene(GameGallery.KIND, GameGallery.GALLERY, GameGallery::panel)
        );

        reg.register(
            SceneDescriptor.builder("ui-material-args").checksPixels()
                .description("material()'s arguments: boxes and text under different values, read back from one frame; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0f, 0f, 0f, 1f)
                .build(),
            () -> new CgUiMaterialArgsScene()
        );

        reg.register(
            SceneDescriptor.builder("ui-material-filters").checksPixels()
                .description("material() in filter, backdrop-filter, box-shadow and image changes: reach, arguments, blending, what is left out; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0f, 0f, 0f, 1f)
                .build(),
            () -> new CgUiMaterialFiltersScene()
        );

        reg.register(
            SceneDescriptor.builder("ui-material-precache")
                .description("A loaded UI material is built in every keyword combination: its draws miss no pipeline; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0f, 0f, 0f, 1f)
                .build(),
            () -> new CgUiMaterialPrecacheScene()
        );

        reg.register(
            SceneDescriptor.builder("ui-mask").checksPixels()
                .description("CSS mask: a square per kind of mask image, read back and checked at pixels it keeps or hides; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0f, 0f, 0f, 1f)
                .build(),
            () -> new CgUiMaskScene()
        );

        reg.register(
            SceneDescriptor.builder("ui-blend").checksPixels()
                .description("Every blend mode over known colours, read back against the web's formulas; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0f, 0f, 0f, 1f)
                .build(),
            () -> new CgUiBlendScene()
        );

        reg.register(
            SceneDescriptor.builder("scene-blend").checksPixels()
                .description("Materials under MULTIPLY, DARKEN and LIGHTEN in a 3D scene, read back; ends itself")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgSceneBlendScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-visual-layers").uiOnly()
                .description("CrystalGUI Visual Layers: opacity isolation + overflow:hidden mask/scissor, minimal side-by-side on/off comparisons")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiVisualLayersScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-text").uiOnly()
                .description("CrystalGUI UIText: auto-sizing, wrapping, font-family fallback, a live bound text (SPACE to cycle)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiTextScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-concurrency")
                .description("Ten documents on ten sequences relaying out and repainting through the shared caches for 30 s, with text, icons and theme switches; prints problems=N and captures 'final', which must equal the -Dcrystalgui.ui.singleSequence=true run's")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiConcurrencyScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-client-surface").uiOnly()
                .description("One document drawing another's surface in one firing: the client's root in a surface of its own, a shell document's frame showing its picture; captures 'probe'")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiClientSurfaceProbeScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-text-stress")
                .description("CrystalGUI UIText load benchmark: 100 labels, three update patterns (static / same-length / varying-length), prints a summary table")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiTextStressScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-text-gamma").uiOnly()
                .description("Text gamma and contrast: off, Chromium, strong, heavy, and the default fading strong into heavy by size, on the UI faces, dark and light panels, UI scale 1 and 2 (G cycles, S toggles scale)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiTextGammaScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-themes").uiOnly()
                .description("Themes side by side in one document: a panel in the player's theme, one in Crystal Light, and one in Crystal Light with Crystal Dark inside it (T swaps the themed ones)")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiThemesScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-new-gallery").uiOnly()
                .description("M6 NEW ENGINE: every ported widget in one scrolling column, over UIDocument + the box tree -- the counterpart to cgui-gallery, and the only thing that can see whether a ported widget actually DRAWS")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiNewEngineGalleryScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-desktop").uiOnly()
                .description("CrystalOS on the harness's desktop over an empty world: stacking windows, drag, resize, cascade, the taskbar, per-window modality, maximise, Crystal as a window; Escape is game mode")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new CgUiDesktopScene()
        );

        reg.register(
            SceneDescriptor.builder("studio")
                .description("The docs' picture studio on the harness: takes tools/studio/studio.py's jobs from crystalgui.studio.folder over the desktop, with no Minecraft")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .build(),
            () -> new StudioScene()
        );

        reg.register(
            SceneDescriptor.builder("rpg-console").usesEngineKit().uiOnly()
                .description("RPG-Core's V menu on a sample character: Q and E change tab, drag turns the fighter, Ctrl+R re-reads its CSS. -Dcrystalgui.rpg.shots=true takes its pictures and exits")
                .defaultWidth(1920)
                .defaultHeight(1080)
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(true)
                .clearColor(0.01f, 0.03f, 0.04f, 1.0f)
                .build(),
            () -> new RpgConsoleScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-sprite-stress")
                .description("CrystalGUI 9-slice sprite stress: N sprite-backed cells in a grid, for measuring what a sprite costs to draw. -Dcrystalgui.spritestress.count / .cell / .rotate")
                .defaultWidth(1920)
                .defaultHeight(1080)
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSpriteStressScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-svg-icon").uiOnly()
                .description("Every shipped icon in a labelled grid -- red = failed to load, amber = drew nothing. Scroll to scale.")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiSvgIconScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-icon-sheet").uiOnly()
                .description("SVG files side by side on light and dark, from the list -Dcrystalgui.iconsheet names")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiIconSheetScene()
        );

        reg.register(
            SceneDescriptor.builder("ui-svg")
                .description("cgui-svg-icon's study strip and icon grid on CrystalGraphics' canvas: truth.py and the grid's cost")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgSvgCanvasScene()
        );

        reg.register(
            SceneDescriptor.builder("gpu-trace-probe")
                .description("DIAGNOSTIC, exits on its own: GPU timer queries land in their frame within 3 frames and match a fence-waited control within 5%")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.09f, 0.09f, 0.11f, 1.0f)
                .build(),
            () -> new CgGpuTraceProbeScene()
        );

        reg.register(
            SceneDescriptor.builder("cgui-timeline").uiOnly()
                .description("CrystalGUI timeline primitives: 10,000 spans and 600 frame bars — wheel zoom, drag pan, frame stepping, range selection")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.09f, 0.09f, 0.11f, 1.0f)
                .build(),
            () -> new CgUiTimelineScene()
        );

        // The front door: every widget, one page each, with a live Ore <-> default theme toggle.
        // Deliberately no defaultWidth/defaultHeight — nothing reads SceneDescriptor's, and the
        // gallery's root is `width: 100%`, so `--width=1000 --height=700` gives it more room.
        reg.register(
            SceneDescriptor.builder("cgui-gallery").uiOnly()
                .description("CrystalGUI gallery: every widget, one page each, with a live theme toggle")
                .lifecycleMode(SceneDescriptor.LifecycleMode.INTERACTIVE)
                .category(SceneDescriptor.Category.SCENE)
                .needsFbo(false)
                .needsDepthBuffer(false)
                .clearColor(0.1f, 0.1f, 0.1f, 1.0f)
                .build(),
            () -> new CgUiGalleryScene()
        );
    }

    @Override
    public List<String> shaderNamespaces() {
        return List.of("crystalgui");
    }

    /**
     * A studio run's game folder is its own, so no picture shows this machine's emoji packs, emoji history or
     * settings. Provided before the engine reads any of them.
     */
    private static void studioGameFolder() {
        String studio = System.getProperty("crystalgui.studio.folder");
        if (studio == null) return;
        Path game = Path.of(studio, "game").toAbsolutePath();
        CgPlatform.provide(CgGameDirectory.HOST, new CgGameDirectory.Host() {
            @Override public Path game() { return game; }
            @Override public Path world() { return null; }
        });
    }

    /**
     * The desktop is on screen sooner: a {@code cgui-} scene rehearses nothing and does not wait for glyphs, and any
     * other rehearses for 0.2 s. A run that times frames keeps the whole of both.
     */
    private static void soonerOnScreen() {
        for (String timing : new String[]{"bench", "frameTimes", "profile"}) {
            if (System.getProperty("crystalgraphics.harness." + timing) != null) return;
        }
        // The scene is not handed to an extension: its command line has it
        boolean ui = System.getProperty("sun.java.command", "").contains("--mode=cgui-");
        byDefault("crystalgui.rehearsal.maxMillis", ui ? "0" : "200");
        if (ui) byDefault("crystalgui.paint.glyphWaitMillis", "0");
    }

    private static void byDefault(String property, String value) {
        if (System.getProperty(property) == null) System.setProperty(property, value);
    }
}
