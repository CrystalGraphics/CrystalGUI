package com.crystalgui.harness.scene;

import com.crystalgui.workbench.EditorOpenOptions;
import com.crystalgui.fs.Resource;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.core.settings.UserSettingsStore;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgraphics.gpu.resource.CgTexture2D;
import com.crystalgraphics.api.texture.CgTextures;
import java.util.concurrent.CompletableFuture;
import com.crystalgraphics.loading.task.CgLoadPlan;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.easing.CgEasings;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgui.style.animation.AnimatedValue;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.desktop.app.DesktopApplicationHost;

import com.crystalgui.screen.CgUiScreen;
import com.crystalgraphics.harness.ui.HarnessServer;
import com.crystalgraphics.harness.ui.HarnessUi;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.app.crystal.Crystal;
import com.crystalgui.workbench.app.WorkbenchApplication;
import com.crystalgui.core.window.WindowPolicy;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.DesktopCommands;
import com.crystalgraphics.trace.CgFrameImages;
import com.crystalgraphics.trace.CgFrameRecord;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.trace.CgTraceSnapshot;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import com.crystalgui.widget.display.SpanTrack;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.app.frameprofiler.ChainsTab;
import com.crystalgui.app.frameprofiler.FrameImageView;
import com.crystalgui.app.frameprofiler.AnimationsTab;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.app.frameprofiler.FrameProfilerPanel;
import com.crystalgui.app.frameprofiler.HintsTab;
import com.crystalgui.app.frameprofiler.ProfilerModel;
import com.crystalgui.app.frameprofiler.ProfilerSettings;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgraphics.api.canvas.CgCanvasPresenter;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.style.FlexDirection;
import com.crystalgui.ui.box.Box;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.input.keymap.KeyChord;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.widget.canvas.CanvasView;
import com.crystalgui.widget.graph.GraphNode;
import com.crystalgui.widget.graph.GraphView;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.display.FrameStripTrack;
import com.crystalgui.widget.collection.tree.TreeView;
import com.crystalgui.core.collection.tree.TreeRow;
import com.crystalgui.app.frameprofiler.CallTreeTab;
import com.crystalgui.widget.layout.SplitView;
import com.crystalgui.widget.config.control.MaskControl;
import com.crystalgui.widget.display.FrameStatsOverlay;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.ClientPortal;
import com.crystalgui.desktop.app.PopupLayer;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.toolwindow.ToolWindowManager;
import com.crystalgui.workbench.toolwindow.ToolWindowType;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgui.fs.CgPath;
import com.crystalgui.app.shadergraph.ShaderGraphDocument;
import com.crystalgui.document.Document;
import com.crystalgui.graph.NodeData;
import com.crystalgui.harness.DesktopBaselineProbe;
import com.crystalgui.harness.FileActionProbe;
import com.crystalgui.harness.EmojiScrollProbe;
import com.crystalgui.harness.FilePictureProbe;
import com.crystalgui.harness.FileScrollProbe;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.composite.emoji.EmojiPicker;
import com.crystalgui.harness.HoverSweepProbe;
import com.crystalgui.harness.ShaderGraphCostProbe;
import com.crystalgui.harness.TraceCostProbe;

import com.crystalgui.app.vfxlab.VfxLab;
import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.style.theme.ThemeRegistry;
import com.crystalgui.style.theme.UiTheme;
import com.crystalgui.style.theme.UiThemeManager;

import javax.annotation.Nullable;

import com.crystalgui.core.data.Transform2D;
import com.crystalgui.application.Application;
import com.crystalgui.application.page.ScriptedPage;
import com.crystalgui.core.settings.UserSettings;
import org.joml.Vector2f;


/**
 * CrystalOS, hands-on — the compositor scene, and the one place any of it can be driven by hand.
 *
 * <h3>This is the {@code windowing} scene, on the M6 engine</h3>
 *
 * <p>A PORT of that file rather than a fresh scene, and deliberately: it is the compositor's manual,
 * written a W at a time as {@code plan/shell-windowing.md} shipped, and everything it tells you to try is a
 * thing somebody built the demonstration for on the day. Rewriting it would have thrown that away and
 * quietly replaced it with whatever this engine happened to make easy — the difference between a scene
 * that can find a regression and one that can only show what already works.</p>
 *
 * <p>So far: W1 geometry and chrome, W2 stacking and activation, W3 the lifecycle, W4 the taskbar,
 * W5 window-scoped modality, W6 maximise and restore, W7 the editor as a window, W8 tool-window
 * tear-out, W10 the switcher, W12 persistence and the no-steal rule, W13a the window command set and
 * its system menu, W13b Alt-drag, fullscreen and snap, W14 game mode.</p>
 *
 * <h3>What to do in here</h3>
 * <ul>
 *   <li><b>Drag a title bar.</b> The clamp is Windows', not a panel's: a window may hang off the sides
 *       and the bottom, and its caption can never leave the top. Push one into a corner to see which
 *       edges give. <i>(W1)</i></li>
 *   <li><b>Drag any edge or corner.</b> All eight handles come from {@code resize: both} in
 *       {@code desktop/taskbar.css} — nothing in {@code WindowFrame} builds them. <i>(W1)</i></li>
 *   <li><b>Overlap them and click the one behind.</b> It comes forward <em>and the click still
 *       lands</em> — press a button in a background window and watch it both raise the window and
 *       press. The caption of the active one is coloured; the rest go quiet. <i>(W2)</i></li>
 *   <li><b>Click a button in one window, switch to another, and click back.</b> Focus returns to the
 *       button you left, not to the first thing in the window — and clicking a title bar to drag does
 *       not count as leaving it. <i>(W2)</i></li>
 *   <li><b>Click bare desktop.</b> No window is active, which is a legal state and what every desktop
 *       does when you click its background. <i>(W2)</i></li>
 *   <li><b>Resize the harness window.</b> Every frame re-clamps against the new work area, and windows
 *       pushed in by a shrinking desktop go back to where you put them when the room returns.
 *       <i>(W1)</i></li>
 *   <li><b>F2 opens another window</b>, placed by the Win32 cascade — one caption height further along
 *       each time, wrapping back to the origin when the next step would put it off the work area.
 *       <i>(W1)</i></li>
 *   <li><b>Minimise a window and watch its tick counter stop.</b> That counter is the whole point of
 *       the freeze: a hidden window is <em>detached</em>, so it lays out nothing, paints nothing, holds
 *       no input state and runs nothing either. Its taskbar entry brings it back and the counter
 *       <em>resumes from where it stopped</em>, which is retention working rather than a window being
 *       rebuilt. <i>(W3)</i></li>
 *   <li><b>The strip along the bottom.</b> One entry per window that exists — a minimised one is
 *       dimmed, never dropped, because the entry IS the way back. Click an entry to bring its window
 *       forward; click the entry of the window you are already in and it minimises, which is the toggle
 *       that makes a taskbar a taskbar. The entries never move: open order, whatever you activate.
 *       <i>(W4)</i></li>
 *   <li><b>Press "Modal" and the dialog blocks ONE window.</b> The window it belongs to stops
 *       answering clicks and dims behind a backdrop; every other window, and the taskbar, stays
 *       completely live — drag them, click their buttons, minimise them. Escape closes the dialog
 *       first and the window second, which is the cascade in one gesture. <i>(W5)</i></li>
 *   <li><b>Maximise, or double-click a caption.</b> A maximised window fills the WORK AREA — the
 *       taskbar's row is not part of it, because the strip is laid out rather than overlaid — its
 *       resize handles go away, and its glyph turns into "restore". Then <b>drag its title bar</b>: it
 *       comes loose under the pointer, keeping the same fraction across the caption. A press alone does
 *       nothing, or a double-click could never work. <i>(W6)</i></li>
 *   <li><b>Crystal is a window here.</b> The whole workbench — file tree, tabs, dock,
 *       panels — inside a {@code WindowFrame}, over the harness's own workspace, sharing the desktop
 *       with everything else. <b>Its menu lives in the window's caption</b> — client-side decorations,
 *       so there is one header rather than two stacked on each other. <i>(W7)</i></li>
 *   <li><b>The close button</b> destroys by default, and the window behind it takes over. The Welcome
 *       window is deliberately {@code HIDE_ON_CLOSE} instead — close it and it minimises. <i>(W3)</i></li>
 *   <li><b>F4 opens a window WITHOUT taking focus</b> — the no-steal rule. Type in the editor while you
 *       press it: the caret never moves, the editor keeps its lit caption, and the new window goes in
 *       <em>behind</em> it. Its taskbar entry is highlighted until you click it, carries a <b>badge</b>,
 *       and <b>fills with progress</b> for four seconds before both go away. <b>Middle-click any
 *       entry</b> to close its window through its own policy. <i>(W12)</i></li>
 *   <li><b>Move the windows, quit, and run it again.</b> They come back where you left them, in the
 *       order you left them, with the minimised ones still minimised. <i>(W12)</i></li>
 *   <li><b>Right-click a title bar. Right-click a taskbar entry. Press {@code Alt+-}.</b> The same
 *       four rows in three places, because they are one command set with three renderers — Restore,
 *       Minimize, Maximize, Close, each greyed exactly when it does not apply. <b>Restore and Maximize
 *       are two rows</b>, as Win32's are, rather than one whose label changes under you. <i>(W13a)</i></li>
 *   <li><b>Right-click the entry of a window that is NOT in front, and choose Minimize.</b> It
 *       minimises <em>that</em> window, not the one you were looking at. A taskbar entry is not inside
 *       the window it stands for, so it has to say which window it means. <i>(W13a)</i></li>
 *   <li><b>Hold Alt and drag anywhere inside a window</b> — over its content, over a button, over the
 *       editor's text. The Linux WM staple, and the answer for a window whose title bar is tiny or
 *       covered by adopted chrome. It takes the press in the CAPTURE phase, which is the whole of what
 *       makes "anywhere" true. <i>(W13b)</i></li>
 *   <li><b>Drag a window's caption to the left or right edge.</b> A translucent rectangle shows where
 *       it will land — <em>behind</em> the window you are dragging, so it reads as a hole in the desktop
 *       rather than a sheet over your hand — and releasing snaps it to that half. <b>Drag to the top</b>
 *       to maximise. Press Escape mid-drag and the preview goes with it. <i>(W13b)</i></li>
 *   <li><b>F11 fullscreens</b> the active window: it fills the desktop and the taskbar goes with it.
 *       Nothing special had to be built — the strip is <em>laid out</em>, so hiding it re-flows the work
 *       area and the maximised window follows. <i>(W13b)</i></li>
 *   <li><b>Open the system menu and choose Move, then use the arrows.</b> Enter keeps the result,
 *       Escape puts the window back <em>exactly</em> where it was, Shift nudges finely, and any other
 *       key ends the mode and still does whatever it was going to do. This is the only way to move a
 *       window whose title bar has ended up off the work area. <i>(W13c)</i></li>
 *   <li><b>Click the thin strip at the taskbar's right edge</b> for <b>Show Desktop</b>.
 *       Everything minimises; click again and exactly what it took comes back. <i>(W13c)</i></li>
 *   <li><b>Look for a chord beside Close. There isn't one.</b> {@code Ctrl+W} closes an editor tab —
 *       frequent, cheap, undoable — and a window takes its content with it, so the destructive one is
 *       deliberately not a keystroke away from the common one. <i>(W13a)</i></li>
 * </ul>
 *
 * <h3>It is the harness's desktop</h3>
 *
 * <p>The desktop is the one the harness keeps over every 3D scene ({@code HarnessUi}, {@code CgUiScreen}), opened at
 * the scene's start over an empty world, as a game's sits over its world: Escape closes it to game mode, where only
 * <b>pinned</b> windows paint over the world and keep ticking, and Escape opens it again. VFX Lab and the Frame Profiler
 * are in its launcher. F7 and F8 are the frame readout, the commands every desktop has.</p>
 *
 * <p>The readout window is deliberately a <em>live</em> one rather than text painted over the scene: it
 * is the only way to watch the clamp arithmetic while dragging, and it doubles as content that proves a
 * window clips what it holds.</p>
 *
 * <h3>What the port changed, and none of it is a choice</h3>
 * <ul>
 *   <li><b>The tick counter is an OWNED hook.</b> The old one was a {@code UIFrameTicker} that had to
 *       return false once its element left the tree, and re-register itself from {@code onShown}
 *       because registration was one-way — the widget's half of the freeze, and the half that is
 *       invisible when it is missing. {@code FrameScheduler.every(owner, hook)} is dropped when the owner
 *       is frozen, so the counter is only a counter now. The demonstration is unchanged; the contract
 *       it was demonstrating is gone.</li>
 *   <li><b>The modal is {@code attachOwned}</b> where the old scene called
 *       {@code uiWindow.addOverlay(dialog, owner.content())}. Same surface, named by the frame.</li>
 *   <li><b>Every size here is in LOGICAL pixels</b>, which is half the surface at this scene's 2x. The
 *       old scene ran at 1x and its numbers are its own — a 560x380 editor there is the whole desktop
 *       here, which is exactly what the first run of this port did.</li>
 * </ul>
 */
public class CgUiDesktopScene implements InteractiveSceneLifecycle, CgSystemInput.Keyboard {

    private HarnessUi ui;
    private UIDocument document;
    private Desktop desktop;
    /** The desktop's document's: on this thread, or on a sequence with {@code -Dcrystalgui.ui.async}. */
    private CgUiViewport viewport;

    /** The live geometry readout, refreshed per frame. */
    private UIText readout;

    /** Numbers the cascade, so a new window is identifiable once there are six of them. */
    private int spawned;


    private WorkbenchApplication editor;
    private CompletableFuture<CgTexture2D> backdrop;
    /** -Dcrystalgui.harness.desktop.actions=true: times the editor's file actions. @see FileActionProbe */
    private FileActionProbe actions;

    /** Runs {@code work} on the editor's own document: its tree is touched by that thread alone. */
    private void onEditor(Runnable work) {
        DesktopApplicationHost.mainOf(editor).execute(work);
    }
    private int backgroundWindows;

    @Override
    public void init(HarnessContext ctx) {
        // In Settings beside the shipped themes: what one made of variables alone can change
        if (ThemeRegistry.get("harness:phosphor") == null) ThemeRegistry.registerTheme("harness:phosphor");
        ui = ctx.getUi();
        ui.sceneKeys(this::desktopKey);
        if (!PICTURE.equals("none")) {
            loadPicture();
            world = CgRenderStage.HUD.register(1000, this::drawPicture);
        }
        if (CLOSED) {
            ui.afterFrames(frame -> buildAtFirstOpen(ctx));
            return;
        }
        ui.afterFrames(frame -> afterDesktop(ctx, frame));
        ui.openAtStart(() -> build(ctx));
        document = CgUiScreen.document();
        viewport = CgUiScreen.viewport();
        if (BASELINE) baseline = baselineProbe(ctx);
    }

    /** {@code -Dcrystalgui.harness.desktop.closed=true}: the desktop stays shut until Escape, as a game's does. */
    private static final boolean CLOSED = Boolean.getBoolean("crystalgui.harness.desktop.closed");

    /** {@link #CLOSED}: the windows go up when the desktop is first shown. */
    private void buildAtFirstOpen(HarnessContext ctx) {
        if (viewport != null || !ui.shown()) return;
        document = CgUiScreen.document();
        viewport = CgUiScreen.viewport();
        viewport.execute(() -> build(ctx));
    }

    private void build(HarnessContext ctx) {
        // Here as well as in init: inline, this runs inside openAtStart, before init has read them
        document = CgUiScreen.document();
        desktop = Desktop.of(document);
        if (LAUNCHER || LAUNCH) return;       // the bare desktop, and what its launcher opens
        if (!windows()) {
            if (EDITOR_AT <= 0) openEditorWindow();
            return;
        }

        WindowFrame welcome = desktop.addWindow(new WindowFrame("Welcome"));
        // HIDE_ON_CLOSE, so one window in the scene demonstrates the other half of the policy: its
        // close button minimises rather than destroys.
        welcome.setPolicy(WindowPolicy.HIDE_ON_CLOSE).setKey("desktop:welcome");
        welcome.setIcon("crystalgui:symbols/package");
        welcome.moveTo(48, 48).resizeTo(500, 420);
        welcome.content().append(paragraph(
                "CrystalOS — geometry, chrome, stacking.",
                "",
                "Drag the title bar to move me.",
                "Drag any edge or corner to resize me.",
                "My caption cannot leave the top of the",
                "desktop, but my body may hang off the",
                "sides and the bottom.",
                "",
                "F2 opens a window; the strip below",
                "brings one back. Minimise me and my",
                "counter stops.",
                "",
                "F3 floats the editor's Project panel.",
                "F4 opens one WITHOUT taking focus.",
                "Escape is GAME MODE: only PINNED",
                "windows paint, and they keep ticking.",
                "",
                // READ FROM THE KEYMAP, never spelled. The chord is a command's declared default and any
                // keymap above overrides it, so a literal here is a promise the scene cannot keep -- the
                // same rule every tooltip and menu accelerator in the engine follows.
                switcherHint()));
        installTickCounter(welcome);
        // TWO BUTTONS PER WINDOW, so focus memory has somewhere to be remembered: focus one, click the
        // other window, click back, and the same button should still hold it. One button per window
        // would pass by coincidence -- the focus delegate is the first focusable, which with one
        // control IS the remembered one.
        welcome.content().append(focusRow("Alpha", "Beta"));
        welcome.content().append(modalButton(welcome));

        // OVERLAPPING ON PURPOSE, and added second so it is the one on top: equal z-index sorts
        // later-inserted-first, and paint walks that list in reverse. Two windows that never touch
        // demonstrate nothing about stacking.
        WindowFrame inspector = desktop.addWindow(new WindowFrame("Geometry"));
        // A KEY IS WHAT A RECORD CAN NAME A WINDOW BY; without one a window is anonymous and comes back
        // at its default place every run.
        inspector.setKey("desktop:geometry");
        inspector.setIcon("crystalgui:files/any");
        inspector.moveTo(300, 500).resizeTo(600, 300);
        readout = new UIText("");
        inspector.content().append(readout);
        // After layout, so the numbers are this frame's boxes
        document.scheduler().afterLayout(inspector, delta -> {
            refreshReadout();
        });
        // -Dcrystalgui.harness.desktop.follow=true: the document takes FOLLOW_BUSY_MS a frame while the drag runs
        if (FOLLOW_SHOT) document.scheduler().every(inspector, delta -> {
            if (followBusy) sleepQuietly(FOLLOW_BUSY_MS);
        });
        inspector.content().append(focusRow("Gamma", "Delta"));
        inspector.content().append(modalButton(inspector));

        // Where it writes and the arrangement it restores are the host's: every window here carries a key, which is
        // what the record names a window by, so each comes back where it was left.
        // The baseline launches the editor itself, late, to time its first open.
        if (EDITOR_AT <= 0 && !BASELINE) openEditorWindow();
    }

    /**
     * "Ctrl+Tab cycles windows", with the chord <b>resolved</b> rather than written down.
     *
     * <p>Null scope on purpose: nothing is focused when the scene is built, and {@code acceleratorFor}
     * falls through to the command's own declared default — which is what a keymap-less harness has.</p>
     */
    private static String switcherHint() {
        KeyChord chord = Keymap.acceleratorFor(null, DesktopCommands.SWITCH_WINDOW);
        return chord == null ? "The window switcher is unbound." : chord + " cycles windows (MRU).";
    }

    /**
     * The whole editor, as one window on the desktop — W7's shape, run in the harness.
     *
     * <p>Opened <b>floating</b> here and maximised in game, and the difference is the point rather than
     * an inconsistency: in game there is nothing else on the desktop yet, so a maximised frame is the
     * full-screen editor that was there before W7 and nobody notices the migration. Here the whole
     * exercise is seeing it share a desktop, so it starts at a size that leaves the other windows
     * visible. Double-click its caption for the in-game default.</p>
     *
     * <p>{@code ScriptWorkbench} IS installed here now. It used to be {@code cgui-dock}'s, on the
     * division that this scene is about the compositor and that one about the editor with everything
     * on — sound while both could run the editor, and gone the moment `ScriptWorkbench` moved to the
     * new engine: {@code cgui-dock} is the old engine's and is deleted at 6.9b, so without this there
     * would be no scene that runs the Run panel at all.</p>
     */
    private void openEditorWindow() {
        // ONE CALL, AND NO ASSEMBLY. The title, the key, the policy, the icon, the storage, the
        // extensions, the project ask, the session restore and the initial focus were all written here
        // and in the 1.7.10 screen, twice, and they are the same answer on both -- so they are the
        // manifest's and the engine's. What is left is what this SCENE decides: where the window sits,
        // and a class for the readout to style it by.
        //
        // Beside the scratch workspace, never inside it: a session record is private and must not become
        // part of a project a resource pack ships. The dock scene keeps its own for the same reason.
        // As a player: with no project, so what was open comes back, or the welcome screen. A probe works on the scratch
        // project instead, and leaves that record alone. -Dcrystalgui.harness.desktop.welcome=true is a player's run.
        boolean driven = drivesTheEditor();
        if (driven) System.setProperty("crystalgui.projects.remember", "false");
        List<Resource> open = driven ? List.of(Resource.of(CgPath.ofProject(HarnessServer.PROJECT_ID))) : List.of();
        // The baseline times what a player gets: behind the loading window
        if (BASELINE) {
            desktop.applicationHost().launchBehindLoading(desktop.applications(), Crystal.KIND,
                    CgUiScreen.workspace(), open).then(this::editorOpened);
        } else {
            editorOpened(desktop.applications().launch(Crystal.KIND, CgUiScreen.workspace(), open));
        }
    }

    /** Whether this run drives the editor itself: any {@code crystalgui.harness.desktop.*} switch but the player's two. */
    private static boolean drivesTheEditor() {
        return System.getProperties().stringPropertyNames().stream()
                .anyMatch(name -> name.startsWith("crystalgui.harness.desktop.")
                        && !name.equals("crystalgui.harness.desktop.welcome")
                        && !name.equals("crystalgui.harness.desktop.picture"));
    }

    private void editorOpened(Application launched) {
        if (!(launched instanceof WorkbenchApplication)) return;
        editor = (WorkbenchApplication) launched;
        if (GRAPH_COST) graphCost = graphCostProbe();
        if (HOVER_SWEEP) hoverSweep = hoverSweepProbe();
        if (EMOJI_SCROLL) emojiScroll = emojiScrollProbe();
        if (!FILE_SCROLL.isEmpty()) fileScroll = fileScrollProbe();
        if (!FILE_PICTURE.isEmpty()) filePicture = filePictureProbe();
        if (Boolean.getBoolean("crystalgui.harness.desktop.actions")) {
            actions = new FileActionProbe(editor.workbench(), HarnessServer.PROJECT_ID);
        }
        // The Frame Profiler open for the whole run, live: what its own refresh costs a frame being profiled.
        if (GRAPH_COST && Boolean.getBoolean("crystalgui.harness.desktop.graphCost.viewer")) FrameProfiler.openOn(desktop);
        // The bank, an application from a server's files, on its fixture: no server behind it
        if (Boolean.getBoolean("crystalgui.harness.desktop.bank") || BANK_CANVAS) {
            // THE PROBE'S RUN IS ITS OWN: the server's scripts allowed for it, as a player who said yes
            if (BANK_CANVAS) UserSettings.update(p -> p.with(ScriptedPage.CONSENT_PREFIX + BankExample.NAMESPACE, "allow"));
            Application bank = BankExample.openFixture(desktop.applications(), CgUiScreen.workspace());
            if (BANK_CANVAS && bank != null) bankCanvas = new BankCanvasProbe(desktop.applications(), bank);
        }
        // A SIZE THIS SCENE CHOOSES, over whatever the arrangement record says: the whole exercise here
        // is watching the editor share a desktop, so it starts small enough to see the other windows.
        // Alone, it stays where it was left.
        if (windows()) DesktopApplicationHost.mainOf(editor).moveTo(600, 110).resizeTo(1200, 800);
    }

    /** {@code -Dcrystalgui.harness.desktop.windows=true}: the Welcome and Geometry windows too, as the runs that drive them have. */
    private static boolean windows() {
        return Boolean.getBoolean("crystalgui.harness.desktop.windows")
                || BASELINE || FOLLOW_SHOT || MINIMISE_SHOT || MOTION_CLIPS || NODES_SHOT || PRESENT_AGAIN || PROFILER_SHOT;
    }

    private CgRenderStage.Registration world;

    /** Covers the window before the desktop draws, so its glass filters it as it does a game's world. */
    /** Decodes {@link #PICTURE} on a worker, which held the render thread 400 ms; the loading screen waits for it. */
    private void loadPicture() {
        CgLoadPlan.Span task = CgLoadPlan.get().begin("harness:picture");
        backdrop = CompletableFuture.supplyAsync(() -> {
            CgTexture2D texture = CgTextures.of(PICTURE);
            texture.getWidth();     // decodes; off the render thread the upload waits for it
            return texture;
        }, CgJob.executor(CgJobLane.BACKGROUND)).whenComplete((texture, failed) -> task.close());
    }

    private void drawPicture(CgStageFrame stage) {
        // Not before it is decoded: a texture counts as loaded from the moment a thread starts loading it
        if (!backdrop.isDone()) return;
        CgTexture2D picture = backdrop.join();
        float scale = Math.max((float) stage.width() / picture.getWidth(), (float) stage.height() / picture.getHeight());
        float w = picture.getWidth() * scale, h = picture.getHeight() * scale;
        stage.canvas().image(picture, (stage.width() - w) / 2f, (stage.height() - h) / 2f, w, h);
    }

    private UIElement paragraph(String... lines) {
        UIElement box = new UIElement();
        for (String line : lines) box.append(new UIText(line));
        return box;
    }

    /**
     * A per-window counter that ticks while the window is on the desktop and <b>stops dead while it is
     * hidden</b> — the freeze, made watchable.
     *
     * <p><b>An OWNED hook, where the old scene needed the widget's own half of the contract.</b> That
     * version was a {@code UIFrameTicker} which had to return false once its element left the tree, and
     * re-register itself from {@code onShown} because registration was one-way. Both are gone:
     * {@code FrameScheduler.every} is dropped when its owner is frozen or disconnected, and the
     * {@code onShown} line below asks for it back. Restoring resumes the count rather than resetting
     * it, which is the difference between retention and a window that was rebuilt.</p>
     */
    private void installTickCounter(WindowFrame frame) {
        UIText label = new UIText("ticks 0");
        frame.content().append(label);
        int[] ticks = {0};
        FrameScheduler.Hook tick =   delta -> {
            label.setText("ticks " + (++ticks[0]));
        };
        // IF ABSENT: a hidden window's hook is frozen, not dropped, so a show would otherwise add a second.
        frame.onShown.connect(persisted -> document.scheduler().everyIfAbsent(frame, tick));
        document.scheduler().everyIfAbsent(frame, tick);
    }

    /**
     * Opens a modal <b>owned by this window</b> — the W5 demonstration.
     *
     * <p>{@code attachOwned} parents it on the window's own overlay slot rather than in the global top
     * layer, which is what scopes the modality. Everything outside the window carries on working, which
     * is the entire point.</p>
     */
    private UIElement modalButton(WindowFrame owner) {
        Button open = new Button("Modal");
        open.onPressed.connect(() -> {
            Dialog dialog = new Dialog("Owned by " + owner.getTitle());
            owner.attachOwned(dialog);
            dialog.append(new UIText("This blocks " + owner.getTitle() + "."));
            dialog.append(new UIText("Everything else still works."));
            dialog.showModal();
        });
        UIElement row = new UIElement();
        row.layout(l -> l.flexDirection(FlexDirection.ROW).paddingTop(8));
        row.append(open);
        return row;
    }

    /** Two focusable controls that do nothing but hold focus — which is the whole point of them. */
    private UIElement focusRow(String first, String second) {
        UIElement row = new UIElement();
        row.layout(l -> l.flexDirection(FlexDirection.ROW).gapAll(8).paddingTop(8));
        row.append(new Button(first));
        row.append(new Button(second));
        return row;
    }

    /** Before the desktop's frame: the editor's late launch, and a probe presenting a frame. */
    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        workStart = System.nanoTime();

        float delta = frame.getDeltaTime();
        int w = ctx.getScreenWidth();
        int h = ctx.getScreenHeight();
        if (EDITOR_AT > 0 && frame.getFrameNumber() == EDITOR_AT) {
            // Posted, as a player's open arrives: on the document's thread when it has one
            viewport.execute(() -> {
                long at = System.nanoTime();
                openEditorWindow();
                System.out.println("[editor-open] launched in " + (System.nanoTime() - at) / 1_000_000L + " ms");
            });
        }

        if (NODES_SHOT) driveNodesShot(ctx, frame.getFrameNumber(), w, h);
        if (PRESENT_AGAIN && frame.getFrameNumber() > 60 && frame.getFrameNumber() % 2 == 1) {
            long n = frame.getFrameNumber();
            ui.replaceNextFrame((stage, presenter) -> {
                viewport.run(() -> document.frame(delta, w, h));
                presenter.presentAgain(stage);
                if (n == 101) ctx.getArtifactService().requestCapture("present-again");
            });
        }
        if (PRESENT_AGAIN && frame.getFrameNumber() == 100) ctx.getArtifactService().requestCapture("presented");
    }

    private long workStart;

    /** After the desktop's frame: the probes, which read and drive the tree. */
    private void afterDesktop(HarnessContext ctx, FrameInfo frame) {
        // Waited for, which is why they are off unless asked.
        if (probing()) viewport.run(() -> afterFrame(ctx, frame, workStart));
        if (FOLLOW_SHOT) driveFollowShot(ctx);
        // Once the desktop has settled, as the startup capture waits for
        if (MOTION_CLIPS && viewport.presentedFrames() > 60) {
            if (motionClips == null) motionClips = new MotionClipsProbe(desktop, viewport, ui::hide, ui::showDesktop);
            String shot = motionClips.frame();
            if (shot != null && MOTION_CLIPS_CAPTURE) ctx.getArtifactService().requestClipFrame(shot);
            motionClipsDone = motionClips.done();
        }
        if (LAUNCH && viewport.presentedFrames() > 60) {
            if (launch == null) launch = new LaunchProbe(desktop);
            long at = System.nanoTime(), presented = viewport.presentedFrames();
            // Timing, it never waits for the document: what a frame took is the render thread's alone
            if (LaunchProbe.CLIP || LaunchProbe.STATES) {
                String shot = viewport.ask(() -> launch.frame(at, presented));
                if (shot != null) ctx.getArtifactService().requestClipFrame(shot);
            } else {
                viewport.execute(() -> launch.frame(at, presented));
            }
            launchDone = launch.done();
        }
        if (baseline != null && baseline.frame()) baselineDone = true;
        // Late enough that the first window's placement, the entry animations and the editor's own
        // deferred rebuilds have all settled -- a capture at frame 5 photographs a desktop that is
        // still assembling itself and every diff against it is noise. Counted in frames that showed the
        // document: one recording on its own presents nothing until its first frame is done.
        if (viewport.presentedFrames() == 40) ctx.getArtifactService().requestCapture("startup");
        // -Dcrystalgui.harness.desktop.splitLoop=true: the first split swung a little every frame from 100 to 500, as a hand
        // dragging it does -- what makes a document commit as fast as it can.
        if (SPLIT_LOOP) {
            long shown = viewport.presentedFrames();
            if (shown == 100) {
                float[] at = viewport.ask(() -> {
                    SplitView split = firstSplit(document);
                    return split == null ? null : at(split.divider(), 0.5f, 0.5f);
                });
                splitAt = at;
                if (at != null) {
                    pointer(new CgSystemInput.Mouse.Event((int) at[0], (int) at[1], 0, 0, CgMouseCodes.NONE, false, 0f, -1L));
                    pointer(new CgSystemInput.Mouse.Event((int) at[0], (int) at[1], 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f,
                            System.currentTimeMillis()));
                }
            } else if (splitAt != null && shown > 100 && shown <= 400 && shown != splitShown) {
                splitShown = shown;
                int d = (int) (60 * Math.sin(shown * 0.12));
                pointer(new CgSystemInput.Mouse.Event((int) splitAt[0] + d, (int) splitAt[1] + d, 0, 0, CgMouseCodes.NONE,
                        false, 0f, -1L));
            } else if (splitAt != null && shown == 401) {
                pointer(new CgSystemInput.Mouse.Event((int) splitAt[0], (int) splitAt[1], 0, 0, CgMouseCodes.LEFT_BUTTON, false,
                        0f, System.currentTimeMillis()));
                splitAt = null;
            }
        }
        // -Dcrystalgui.harness.desktop.everyFrame=FIRST..LAST: a capture of every presented frame in the range, for a
        // picture that is wrong for one frame at a time.
        if (EVERY_FRAME != null) {
            long shown = viewport.presentedFrames();
            if (shown >= EVERY_FRAME[0] && shown <= EVERY_FRAME[1] && shown != lastEveryFrame) {
                lastEveryFrame = shown;
                ctx.getArtifactService().requestCapture("f" + shown);
            }
        }
    }

    /** A pointer event into the desktop, through the host's input as a real one arrives. Render thread. */
    private static void pointer(CgSystemInput.Mouse.Event event) {
        CgUiScreen.mouse().consumeMouseEvent(event);
    }

    // ── -Dcrystalgui.harness.desktop.follow=true: a window dragged across a busy document ──

    /**
     * Makes the document take {@link #FOLLOW_BUSY_MS} a frame, then drags a window's caption {@link #FOLLOW_STEP} px a
     * host frame and photographs it mid-drag ({@code follow-mid}). With compositor motion the window is under the
     * pointer in every host frame; with {@code -Dcrystalgui.ui.compositorMotion=false} it moves only when the document
     * commits. Async. Prints {@code [follow-probe]} lines.
     */
    private static final boolean FOLLOW_SHOT = Boolean.getBoolean("crystalgui.harness.desktop.follow");
    private static final long FOLLOW_BUSY_MS = 60L;
    private static final int FOLLOW_STEP = 8;

    private volatile boolean followBusy;
    private WindowFrame followWindow;
    private int followX, followY;

    private void driveFollowShot(HarnessContext ctx) {
        long n = viewport.presentedFrames();
        if (n == 60) viewport.run(() -> {
            for (WindowFrame window : desktop.windowManager().windows()) {
                if (!window.isMaximized() && window.box() != null) {
                    desktop.windowManager().activate(window);
                    // FROM ONE PLACE EVERY RUN: the session keeps where the last drag left it.
                    window.moveTo(48f, 48f);
                    followWindow = window;
                    break;
                }
            }
        });
        if (followWindow == null || n < 90 || n > 135) return;
        if (n == 90) {
            float[] at = viewport.ask(() -> new float[] {followWindow.titleBar().box().worldX(), followWindow.titleBar().box().worldY(),
                    followWindow.titleBar().box().height() * followWindow.titleBar().box().zoom()});
            followX = Math.round(at[0] + 40f);
            followY = Math.round(at[1] + at[2] / 2f);
            followBusy = true;
            pointer(new CgSystemInput.Mouse.Event(followX, followY, 0, 0, 0, true, 0f, System.currentTimeMillis()));
            System.out.println("[follow-probe] pressed '" + followWindow.getTitle() + "' at " + followX + "," + followY);
            return;
        }
        if (n <= 130) {
            int x = followX + (int) (n - 90) * FOLLOW_STEP;
            pointer(new CgSystemInput.Mouse.Event(x, followY, FOLLOW_STEP, 0, -1, false, 0f, -1L));
            if (n == 110) {
                ctx.getArtifactService().requestCapture("follow-mid");
                System.out.println("[follow-probe] mid-drag: pointer at " + x + ", document's window at "
                        + viewport.ask(() -> followWindow.left()) + " (layout px)");
            }
            return;
        }
        if (n == 131) {
            followBusy = false;
            pointer(new CgSystemInput.Mouse.Event(followX + 40 * FOLLOW_STEP, followY, 0, 0, 0, false, 0f,
                    System.currentTimeMillis()));
            System.out.println("[follow-probe] released");
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private boolean probing() {
        return actions != null || traceCost != null || hoverSweep != null || emojiScroll != null || fileScroll != null || filePicture != null || closeWhenClean || graphCost != null || PROFILER_SHOT
                || MINIMISE_SHOT || THEMED || LAUNCHER || bankCanvas != null || PROFILER_ANIMATIONS;
    }

    private void afterFrame(HarnessContext ctx, FrameInfo frame, long workStart) {
        if (traceCost != null && traceCost.frame(System.nanoTime() - workStart)) traceCostDone = true;
        if (hoverSweep != null && hoverSweep.frame(System.nanoTime() - workStart)) hoverSweepDone = true;
        if (emojiScroll != null && emojiScroll.frame()) emojiScrollDone = true;
        if (fileScroll != null && !fileScrollDone && fileScroll.frame()) fileScrollDone = true;
        if (actions != null) onEditor(actions::frame);
        if (filePicture != null) {
            if (viewport.presentedFrames() == 100) viewport.run(() -> {
                for (WindowFrame window : desktop.windowManager().windows()) if (!window.isMaximized()) window.maximize();
            });
            String shot = filePicture.frame();
            if (shot != null) ctx.getArtifactService().requestCapture(shot);
        }
        if (closeWhenClean) {
            Document graph = graphDocument();
            if (graph == null || !graph.isDirty()) {
                closeWhenClean = false;
                if (editor != null) onEditor(() -> editor.workbench().dock().closePanel(editor.workbench().refFor(GRAPH_COST_FILE)));
            }
        }
        String graphShot = graphCost == null ? null : graphCost.captureNow();
        if (graphShot != null) ctx.getArtifactService().requestCapture(graphShot);
        if (graphCost != null && graphCost.frame()) graphCostDone = true;
        if (PROFILER_SHOT && !PROFILER_ANIMATIONS) driveProfilerShot(ctx, frame.getFrameNumber());
        if (PROFILER_ANIMATIONS) driveAnimationsTab(ctx, frame.getFrameNumber());
        if (MINIMISE_SHOT) driveMinimiseShot(ctx);
        if (bankCanvas != null && bankCanvas.frame()) bankCanvas = null;
        // Once the desktop has settled, as the startup capture waits for
        if (THEMED && viewport.presentedFrames() > 60) {
            if (themed == null) themed = new ThemedAppProbe(desktop);
            String shot = themed.frame();
            if (shot != null) ctx.getArtifactService().requestCapture(shot);
            themedDone = themed.done();
        }
        if (LAUNCHER && viewport.presentedFrames() > 60) {
            if (launcher == null) launcher = new LauncherProbe(desktop);
            String shot = launcher.frame();
            if (shot != null && LauncherProbe.CLIP) ctx.getArtifactService().requestClipFrame(shot);
            else if (shot != null) ctx.getArtifactService().requestCapture(shot);
            launcherDone = launcher.done();
        }
    }

    /** {@code -Dcrystalgui.harness.desktop.launcher=true}. @see LauncherProbe */
    private static final boolean LAUNCHER = Boolean.getBoolean("crystalgui.harness.desktop.launcher");

    private LauncherProbe launcher;
    private volatile boolean launcherDone;

    /** {@code -Dcrystalgui.harness.desktop.launch=true}. @see LaunchProbe */
    private static final boolean LAUNCH = Boolean.getBoolean("crystalgui.harness.desktop.launch");

    private LaunchProbe launch;
    private volatile boolean launchDone;

    /** {@code -Dcrystalgui.harness.desktop.themed=true}. @see ThemedAppProbe */
    private static final boolean THEMED = Boolean.getBoolean("crystalgui.harness.desktop.themed");

    private ThemedAppProbe themed;
    private volatile boolean themedDone;

    /** {@code -Dcrystalgui.harness.desktop.motionClips=true}. @see MotionClipsProbe */
    private static final boolean MOTION_CLIPS = Boolean.getBoolean("crystalgui.harness.desktop.motionClips");
    /** {@code .motionClips.capture=false} plays the motions with nothing photographed: their trace, without a capture's cost. */
    private static final boolean MOTION_CLIPS_CAPTURE =
            !"false".equals(System.getProperty("crystalgui.harness.desktop.motionClips.capture"));

    private MotionClipsProbe motionClips;
    private boolean motionClipsDone;

    /** {@code -Dcrystalgui.harness.desktop.bank.canvas=true}: the bank's scripted chart measured. @see BankCanvasProbe */
    private static final boolean BANK_CANVAS = Boolean.getBoolean("crystalgui.harness.desktop.bank.canvas");
    @Nullable
    private BankCanvasProbe bankCanvas;

    /**
     * {@code -Dcrystalgui.harness.desktop.presentAgain=true}: from frame 61 every odd frame paints nothing and shows the
     * last frame again ({@link CgCanvasPresenter#presentAgain}). {@code present-again} (frame 101) must match {@code presented}.
     */
    private static final boolean PRESENT_AGAIN = Boolean.getBoolean("crystalgui.harness.desktop.presentAgain");

    /**
     * {@code -Dcrystalgui.harness.desktop.editorAt=<frame>}: the editor launched at that frame rather than in the build,
     * as a player opens it in game; logs {@code [editor-open]}. Pair with {@code hitchDumpMs} for the frames after.
     */
    private static final int EDITOR_AT = Integer.getInteger("crystalgui.harness.desktop.editorAt", 0);

    // ── -Dcrystalgui.harness.desktop.nodes=true: a scroll and a window move as property values ──

    /**
     * At frame 91, moves a window and scrolls a box by writing the presented frame's values and executing it again
     * ({@link CgCanvasPresenter#redraw}), with nothing recorded or built: {@code nodes-redraw}. At frame 92, makes the same changes
     * in the document and photographs the frame it records: {@code nodes-recorded}. The two must match but for the
     * band the scroll revealed, which the first recording never held. Prints {@code [nodes-probe]} lines. Inline only:
     * run with {@code -Dcrystalgui.ui.async=false}.
     */
    private static final boolean NODES_SHOT = Boolean.getBoolean("crystalgui.harness.desktop.nodes");

    private static final boolean SPLIT_LOOP = Boolean.getBoolean("crystalgui.harness.desktop.splitLoop");
    private float[] splitAt;
    private long splitShown;

    @Nullable
    private static SplitView firstSplit(UIElement node) {
        if (node instanceof SplitView split) return split;
        for (UIElement child : node.composedChildren()) {
            SplitView found = firstSplit(child);
            if (found != null) return found;
        }
        return null;
    }

    private static final long[] EVERY_FRAME = everyFrame(System.getProperty("crystalgui.harness.desktop.everyFrame"));
    private long lastEveryFrame = -1;

    private static long[] everyFrame(String range) {
        if (range == null) return null;
        int dots = range.indexOf("..");
        String[] ends = {range.substring(0, dots), range.substring(dots + 2)};
        return new long[] {Long.parseLong(ends[0].trim()), Long.parseLong(ends[1].trim())};
    }
    private static final float NODES_MOVE_X = 40f, NODES_MOVE_Y = 30f, NODES_SCROLL = 24f;

    private WindowFrame nodesWindow;
    private Box nodesScroller;

    /** At frame 91, the redraw presents in place of the desktop's frame. */
    private void driveNodesShot(HarnessContext ctx, long frameNumber, int w, int h) {
        // The window to move goes on top first: one behind the maximised editor would move unseen.
        if (frameNumber == 30) {
            viewport.run(() -> {
                for (WindowFrame window : desktop.windowManager().windows()) {
                    if (!window.isMaximized() && window.box() != null) {
                        desktop.windowManager().activate(window);
                        break;
                    }
                }
            });
        }
        if (frameNumber == 90) ctx.getArtifactService().requestCapture("nodes-before");
        if (frameNumber == 91) {
            CgCanvasFrame shown = viewport.presenter().presented();
            if (shown == null || viewport.isSequenced()) {
                System.out.println("[nodes-probe] SKIPPED: needs a presented frame, inline (-Dcrystalgui.ui.async=false)");
                return;
            }
            long id = shown.frameId();
            for (WindowFrame window : desktop.windowManager().windows()) {
                Box box = window.box();
                if (box != null && box.movedNode(id) != 0 && !window.isMaximized()) {
                    nodesWindow = window;
                    break;
                }
            }
            Box root = document.boxes().root();
            nodesScroller = root == null ? null : scrolledBox(root, id);
            if (nodesWindow == null || nodesScroller == null) {
                System.out.println("[nodes-probe] SKIPPED: window " + nodesWindow + ", scroller " + nodesScroller);
                return;
            }
            ui.replaceNextFrame((stage, presenter) -> {
                int moved = nodesWindow.box().movedNode(id), scrolled = nodesScroller.scrolledNode(id);
                float scale = document.styles().layoutZoom();
                shown.values().translate(moved, NODES_MOVE_X * scale, NODES_MOVE_Y * scale);
                shown.values().translate(scrolled, 0f, -NODES_SCROLL * scale);
                // NOT KEEPING requested textures: the scroll may be inside the window's surface, whose pass must run again.
                presenter.redraw(stage);
                ctx.getArtifactService().requestCapture("nodes-redraw");
                System.out.println("[nodes-probe] frame " + id + " redrawn: window node " + moved + " ('" + nodesWindow.getTitle()
                        + "' at " + nodesWindow.left() + "," + nodesWindow.top() + "), scroll node " + scrolled + " ("
                        + nodesScroller.node().tagName() + " scrolled " + nodesScroller.scrollTop() + " of "
                        + nodesScroller.maxScrollTop() + ", inside the window " + isInside(nodesScroller, nodesWindow.box())
                        + ")");
            });
            return;
        }
        if (frameNumber == 92 && nodesWindow != null && nodesScroller != null) {
            CgCanvasFrame presented = viewport.presenter().presented();
            long before = presented == null ? -1 : presented.frameId();
            viewport.run(() -> {
                nodesWindow.moveTo(nodesWindow.left() + NODES_MOVE_X, nodesWindow.top() + NODES_MOVE_Y);
                nodesScroller.setScroll(nodesScroller.scrollLeft(), nodesScroller.scrollTop() + NODES_SCROLL);
            });
            ctx.getArtifactService().requestCapture("nodes-recorded");
            System.out.println("[nodes-probe] frame " + before + " was presented last; recording the same changes: window at "
                    + nodesWindow.left() + "," + nodesWindow.top() + ", scrolled " + nodesScroller.scrollTop());
        }
    }

    /** The first box whose content frame {@code frame} scrolled under a node, with room to scroll on, and not virtualised. */
    private static Box scrolledBox(Box box, long frame) {
        if (box.scrolledNode(frame) != 0 && box.node().scrollExtent(false) < 0f
                && box.maxScrollTop() - box.scrollTop() >= NODES_SCROLL) return box;
        for (Box child : box.children()) {
            Box found = scrolledBox(child, frame);
            if (found != null) return found;
        }
        return null;
    }

    private static boolean isInside(Box box, Box ancestor) {
        for (Box at = box; at != null; at = at.host()) if (at == ancestor) return true;
        return false;
    }

    // ── -Dcrystalgui.harness.desktop.minimise=true: a window's surface, in flight ──

    /**
     * Minimises the active window -- the editor -- and restores it, photographing each flight halfway: what flies is the
     * window's surface, so {@code minimise-mid} and {@code restore-mid} show whether it was drawn, {@code
     * minimised-preview} its taskbar preview drawn from the surface it kept, and {@code restored} against {@code
     * minimise-before} whether the window came back as it left. ~7s after the desktop is up.
     */
    private static final boolean MINIMISE_SHOT = Boolean.getBoolean("crystalgui.harness.desktop.minimise");

    private WindowFrame minimiseTarget;

    /** {@code -Dcrystalgui.harness.desktop.minimise.window=<title>} picks the window; the active one otherwise. */
    private static final String MINIMISE_WINDOW = System.getProperty("crystalgui.harness.desktop.minimise.window");
    /**
     * {@code -Dcrystalgui.harness.desktop.minimise.action=maximise} maximises and restores twice instead,
     * photographing nothing: the trace holds only the second cycle, so the exit report is two warm gestures alone.
     */
    private static final boolean MAXIMISE = "maximise".equals(System.getProperty("crystalgui.harness.desktop.minimise.action"));

    private void driveMinimiseShot(HarnessContext ctx) {
        int n = (int) viewport.presentedFrames();
        if (n == 99) {
            minimiseTarget = viewport.ask(() -> {
                for (WindowFrame window : desktop.windowManager().windows()) {
                    if (window.getTitle().equals(MINIMISE_WINDOW)) return window;
                }
                return desktop.windowManager().activeWindow();
            });
        }
        if (minimiseTarget == null) return;
        if (MAXIMISE) {
            driveMaximise(n);
            return;
        }
        switch (n) {
            case 99 -> ctx.getArtifactService().requestCapture("minimise-before");
            case 100 -> viewport.run(minimiseTarget::minimize);
            case 106 -> ctx.getArtifactService().requestCapture("minimise-mid");
            case 150 -> ctx.getArtifactService().requestCapture("minimised");
            // Its taskbar preview: the surface it kept, drawn at rest.
            case 151 -> viewport.run(() -> {
                float[] entry = at(desktop.taskbar().entryFor(minimiseTarget), 0.5f, 0.5f);
                document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event((int) entry[0], (int) entry[1], 0, 0,
                        CgMouseCodes.NONE, false, 0f, -1L));
            });
            case 300 -> ctx.getArtifactService().requestCapture("minimised-preview");
            case 310 -> viewport.run(() -> minimiseTarget.show(true));
            case 316 -> ctx.getArtifactService().requestCapture("restore-mid");
            case 380 -> ctx.getArtifactService().requestCapture("restored");
            default -> { }
        }
    }

    /**
     * Maximises and restores twice, tracing only the second, warm cycle: the first reveals text the glyph cache has
     * never drawn, which is a cost paid once rather than what a repeated gesture feels like.
     */
    private void driveMaximise(int n) {
        switch (n) {
            case 100, 220 -> viewport.run(minimiseTarget::maximize);
            case 160, 280 -> viewport.run(minimiseTarget::restore);
            case 210 -> CgTrace.clear();
            case 340 -> {
                CgTrace.disable("crystalgui");
                CgTrace.disable("crystalgraphics");
            }
            default -> { }
        }
    }

    /**
     * -Dcrystalgui.harness.desktop.traceCost=true: what the trace engine costs a frame with every channel
     * off, measured against every channel on. Prints {@code [trace-cost]} lines and exits. @see TraceCostProbe
     */
    private static final boolean TRACE_COST = Boolean.getBoolean("crystalgui.harness.desktop.traceCost");

    private final TraceCostProbe traceCost = TRACE_COST ? new TraceCostProbe(240) : null;
    private boolean traceCostDone;

    /**
     * -Dcrystalgui.harness.desktop.baseline=true: the desktop as a user feels it, measured the same way every run: the
     * editor's first open, three applications open, steady state, theme switches keeping the editor busy, a large file
     * opened. Prints {@code [baseline]} lines, writes {@code baseline.txt} and exits. @see DesktopBaselineProbe
     */
    private static final boolean BASELINE = Boolean.getBoolean("crystalgui.harness.desktop.baseline");

    /** {@code -Dcrystalgui.harness.desktop.picture=<image>}: what is behind the desktop, a garden in Minecraft unless named; {@code none} is an empty world. */
    private static final String PICTURE = System.getProperty("crystalgui.harness.desktop.picture",
            BASELINE ? "none" : "harness:textures/moon-gate.webp");
    /** The large file the baseline opens, generated in the scratch project on first use. */
    private static final String BASELINE_FILE = "src/BaselineLarge.java";
    private static final int BASELINE_FILE_METHODS = 2000;

    @Nullable
    private DesktopBaselineProbe baseline;
    private boolean baselineDone;

    private DesktopBaselineProbe baselineProbe(HarnessContext ctx) {
        // Before the run, so the workspace has it before the open
        writeLargeFile();
        return new DesktopBaselineProbe(GRAPH_COST_WARMUP, new DesktopBaselineProbe.Target() {
            @Override
            public CgUiViewport viewport() {
                return viewport;
            }

            @Override
            public void openEditor() {
                openEditorWindow();
            }

            @Override
            public void openOthers() {
                desktop.applications().launch(VfxLab.KIND, CgUiScreen.workspace());
                FrameProfiler.openOn(desktop);
            }

            @Override
            public void describeWindows() {
                float scale = desktop.document().styles().layoutZoom();
                for (WindowFrame each : desktop.windowManager().windows()) {
                    Box box = each.box();
                    if (box == null) continue;
                    System.out.printf(Locale.ROOT, "[windows] %-24s %s x=%d y=%d w=%d h=%d%n", each.getTitle(), each.state(),
                            Math.round(box.x() * scale), Math.round(box.y() * scale), Math.round(box.width() * scale),
                            Math.round(box.height() * scale));
                }
            }

            private AppDocument popupApplication() {
                for (WindowFrame each : desktop.windowManager().windows()) {
                    if (!each.content().children().isEmpty() && each.content().children().get(0) instanceof ClientPortal portal) {
                        return portal.application();
                    }
                }
                return null;
            }

            @Override
            public void stallApplication(long millis) {
                AppDocument application = popupApplication();
                if (application == null) return;
                application.execute(() -> {
                    long until = System.nanoTime() + millis * 1_000_000L;
                    while (System.nanoTime() < until) Thread.onSpinWait();
                });
            }

            @Override
            public void showPopup() {
                AppDocument application = popupApplication();
                if (application == null) {
                    System.out.println("[popup] no application on its own document");
                    return;
                }
                application.execute(() -> {
                    Popover popover = new Popover();
                    popover.append(new UIText("A menu in the application's own document"));
                    application.document().append(popover);
                    popover.showAt(24f, 40f, null);
                });
            }

            @Override
            public void describePopup() {
                AppDocument application = popupApplication();
                PopupLayer layer = application == null ? null : application.popups();
                float[] occupied = layer == null ? null : layer.occupied();
                System.out.println("[popup] in the application's document: " + Arrays.toString(occupied));
                if (application != null) {
                    application.execute(() -> System.out.println("[popup] its thread: layer="
                            + application.document().topLayerNodeIfPresent() + " content="
                            + application.document().hasTopLayerContent() + " promoted="
                            + application.document().promotedNodes().size()));
                }
                for (UIElement each : desktop.document().promotedNodes()) {
                    Box box = each.box();
                    if (box != null && each.getClass().getSimpleName().equals("PopupPortal")) {
                        System.out.printf(Locale.ROOT, "[popup] shown by the shell at x=%.0f y=%.0f w=%.0f h=%.0f%n",
                                box.worldX(), box.worldY(), box.width(), box.height());
                    }
                }
            }

            @Override
            public void switchTheme() {
                UiThemeManager themes = UiThemeManager.getInstance();
                List<UiTheme> all = ThemeRegistry.themes();
                if (all.size() < 2) return;
                int at = 0;
                for (int i = 0; i < all.size(); i++) if (all.get(i).id().equals(themes.activeThemeId())) at = i;
                String next = all.get((at + 1) % all.size()).id();
                // As the player chooses it, and written to no file: a measurement changes nobody's desktop.
                UserSettingsStore.detachForTesting();
                UserSettings.update(p -> p.with(UserSettings.THEME, next));
            }

            @Override
            public void openLargeFile(Runnable onOpened) {
                if (editor == null) return;
                onEditor(() -> editor.workbench().open(Resource.of(CgPath.of(HarnessServer.PROJECT_ID, BASELINE_FILE)), EditorOpenOptions.DEFAULT.then(onOpened)));
            }

            @Override
            public void closeLargeFile() {
                if (editor != null) onEditor(() -> editor.workbench().dock().closePanel(
                        editor.workbench().refFor(CgPath.of(HarnessServer.PROJECT_ID, BASELINE_FILE))));
            }

            @Override
            public float[] taskbarPoint(int which) {
                return at(desktop.taskbar(), which == 0 ? 0.3f : 0.6f, 0.5f);
            }

            @Override
            public void dispatch(CgSystemInput.Mouse.Event event) {
                document.input().consumeMouseEvent(event);
            }
        }, Paths.get(ctx.getOutputSettings().getOutputDir()));
    }

    /** About 20,000 lines of Java, written once into the scratch project. */
    private static void writeLargeFile() {
        Path file = CrystalGuiStorage.projectsIn(Paths.get(".").toAbsolutePath().normalize())
                .resolve("scratch").resolve(BASELINE_FILE);
        if (Files.exists(file)) return;
        StringBuilder source = new StringBuilder("public class BaselineLarge {").append('\n');
        for (int i = 0; i < BASELINE_FILE_METHODS; i++) {
            source.append("    /** Method ").append(i).append(", one of many, so the file is long. */").append('\n')
                    .append("    public static int method").append(i).append("(int value) {").append('\n')
                    .append("        int sum = value;").append('\n')
                    .append("        for (int i = 0; i < ").append(i % 17 + 3).append("; i++) sum += i * value;").append('\n')
                    .append("        String text = \"value \" + sum;").append('\n')
                    .append("        if (text.length() > 12) return sum - ").append(i).append(";").append('\n')
                    .append("        return sum + text.length();").append('\n')
                    .append("    }").append('\n').append('\n');
        }
        source.append("}").append('\n');
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, source.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException failed) {
            throw new IllegalStateException("could not write " + file, failed);
        }
    }

    /**
     * -Dcrystalgui.harness.desktop.hoverSweep=true: what moving the pointer across the editor costs a frame, against
     * the pointer parked. Prints {@code [hover-sweep]} lines and exits. @see HoverSweepProbe
     */
    private static final boolean HOVER_SWEEP = Boolean.getBoolean("crystalgui.harness.desktop.hoverSweep");

    @Nullable
    private HoverSweepProbe hoverSweep;
    private boolean hoverSweepDone;

    /**
     * -Dcrystalgui.harness.desktop.emojiScroll=true: the emoji picker wheeled to the bottom, cold and again warm, at
     * {@code .emojiScroll.rate} notches a second (36). Prints {@code [emoji-scroll]} lines and exits;
     * {@code .emojiScroll.endless=true} instead keeps scrolling up and down until the run ends.
     * @see EmojiScrollProbe
     */
    private static final boolean EMOJI_SCROLL = Boolean.getBoolean("crystalgui.harness.desktop.emojiScroll");

    @Nullable
    private EmojiScrollProbe emojiScroll;
    private boolean emojiScrollDone;

    /**
     * -Dcrystalgui.harness.desktop.fileScroll=<project:path, separated by commas>: each file wheeled through as
     * its text, its preview and both. Prints {@code [file-scroll]} lines and exits. @see FileScrollProbe
     */
    private static final String FILE_SCROLL = System.getProperty("crystalgui.harness.desktop.fileScroll", "");

    @Nullable
    private FileScrollProbe fileScroll;
    private boolean fileScrollDone;

    /**
     * -Dcrystalgui.harness.desktop.filePicture=<project:path[@row][~word], separated by commas>: a capture of each file open beside its
     * preview, or with the documentation of a word in it, then exits. @see FilePictureProbe
     */
    private static final String FILE_PICTURE = System.getProperty("crystalgui.harness.desktop.filePicture", "");

    @Nullable
    private FilePictureProbe filePicture;

    private FilePictureProbe filePictureProbe() {
        List<FilePictureProbe.Shot> shots = new ArrayList<>();
        for (String written : FILE_PICTURE.split(",")) {
            int word = written.indexOf('~');
            String each = word < 0 ? written : written.substring(0, word);
            int colon = each.indexOf(':'), row = each.lastIndexOf('@');
            shots.add(new FilePictureProbe.Shot(CgPath.of(each.substring(0, colon).trim(), each.substring(colon + 1, row < 0 ? each.length() : row).trim()),
                    row < 0 ? 0 : Integer.parseInt(each.substring(row + 1).trim()), word < 0 ? null : written.substring(word + 1).trim()));
        }
        return new FilePictureProbe(200, shots, (AppDocument) desktop.applications().documentOf(editor), editor.workbench());
    }

    private FileScrollProbe fileScrollProbe() {
        List<CgPath> files = new ArrayList<>();
        for (String each : FILE_SCROLL.split(",")) {
            int colon = each.indexOf(':');
            files.add(CgPath.of(colon < 0 ? HarnessServer.PROJECT_ID : each.substring(0, colon).trim(), each.substring(colon + 1).trim()));
        }
        return new FileScrollProbe(300, files, (AppDocument) desktop.applications().documentOf(editor), editor.workbench());
    }

    private EmojiScrollProbe emojiScrollProbe() {
        WindowFrame window = desktop.addWindow(new WindowFrame("Emoji"));
        window.moveTo(40, 40).resizeTo(500, 120);
        TextField field = new TextField();
        // WRAPPED: a popover from a widget directly in a shell window's content has nowhere to attach
        UIElement holder = new UIElement();
        holder.append(field);
        window.content().append(holder);
        double rate = Double.parseDouble(System.getProperty("crystalgui.harness.desktop.emojiScroll.rate", "36"));
        boolean endless = Boolean.getBoolean("crystalgui.harness.desktop.emojiScroll.endless");
        return new EmojiScrollProbe(GRAPH_COST_WARMUP, rate, endless, new EmojiScrollProbe.Target() {
            @Override
            public void open() {
                field.emojiPicker().openPicker();
            }

            @Override
            public void wheel(float notches) {
                UIElement grid = grid();
                if (grid == null) return;
                // Endless, the pointer wanders as a hand does, so hovers keep changing
                double t = endless ? System.nanoTime() / 1e9 : 0;
                CgUiDesktopScene.this.wheel(grid, 0.5f + 0.45f * (float) Math.sin(t * 1.7),
                        0.5f + 0.45f * (float) Math.sin(t * 2.9), notches);
            }

            @Override
            public float[] scroll() {
                UIElement grid = grid();
                Box box = grid == null ? null : grid.box();
                return box == null ? null : new float[]{box.scrollTop(), box.maxScrollTop()};
            }

            @Override
            public void rewind() {
                UIElement grid = grid();
                if (grid != null && grid.box() != null) {
                    grid.box().setScroll(0f, 0f);
                    grid.scrollTo(0f, 0f);
                }
            }

            private UIElement grid() {
                return document.querySelector("." + EmojiPicker.GRID_CLASS);
            }
        });
    }

    private HoverSweepProbe hoverSweepProbe() {
        return new HoverSweepProbe(GRAPH_COST_WARMUP, new HoverSweepProbe.Target() {
            @Override
            public void moveTo(float x, float y) {
                document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                        (int) x, (int) y, 0, 0, CgMouseCodes.NONE, false, 0f, -1L));
            }

            @Override
            public float[] region() {
                UIElement window = editor == null ? null : DesktopApplicationHost.mainOf(editor).frame();
                float[] corner = at(window, 0f, 0f);
                float[] far = at(window, 1f, 1f);
                return new float[]{corner[0], corner[1], far[0] - corner[0], far[1] - corner[1]};
            }
        });
    }

    /**
     * -Dcrystalgui.harness.desktop.graphCost=true: what the scratch shader graph costs a frame while open and
     * untouched, against the same desktop without it. Prints {@code [graph-cost]} lines and exits.
     * @see ShaderGraphCostProbe
     */
    private static final boolean GRAPH_COST = Boolean.getBoolean("crystalgui.harness.desktop.graphCost");

    /** The desktop runs the language stack and generates glyphs for seconds after it opens. */
    private static final int GRAPH_COST_WARMUP = Integer.getInteger("crystalgui.harness.desktop.graphCost.warmup", 900);

    private static final CgPath GRAPH_COST_FILE = CgPath.of(HarnessServer.PROJECT_ID, "src/other/new.shadergraph");

    @Nullable
    private ShaderGraphCostProbe graphCost;
    private boolean graphCostDone;

    private ShaderGraphCostProbe graphCostProbe() {
        return new ShaderGraphCostProbe(GRAPH_COST_WARMUP, new ShaderGraphCostProbe.Target() {
            @Override
            public boolean isOpen() {
                return editor != null && editor.workbench().openPaths().contains(GRAPH_COST_FILE);
            }

            @Override
            public void open() {
                if (editor != null) onEditor(() -> editor.workbench().open(Resource.of(GRAPH_COST_FILE)));
            }

            /**
             * Closes the graph, discarding the probe's edits first: a dirty document asks before it closes, and the
             * question would sit on screen through the block meant to measure the desktop without it.
             */
            @Override
            public void close() {
                if (editor == null) return;
                Document graph = graphDocument();
                if (graph != null && graph.isDirty()) {
                    onEditor(() -> editor.workbench().documents().revert(graph));
                    closeWhenClean = true;
                    return;
                }
                onEditor(() -> editor.workbench().dock().closePanel(editor.workbench().refFor(GRAPH_COST_FILE)));
            }

            @Override
            public int hooks() {
                return document.scheduler().hookCount();
            }

            @Override
            public int afterLayoutHooks() {
                return document.scheduler().afterLayoutCount();
            }

            /** An unwired input's constant, the way a port editor writes it, and the recompile its binder asks for. */
            @Override
            public void edit(int n) {
                Document open = graphDocument();
                if (open == null || !(open.model() instanceof ShaderGraphDocument graph)) return;
                NodeData node = graph.graph().node(GRAPH_COST_NODE);
                if (node == null) return;
                graph.graph().replaceNode(node.withProperty("B", String.valueOf(0.3f + 0.1f * n)));
                graph.shader().requestRecompile();
            }

            /** The probe's node, moved as one frame of a drag moves it: its widget and the document together. */
            @Override
            public void moveNode(float dx, float dy) {
                for (UIElement each : document.composedSubtree()) {
                    if (!(each instanceof GraphView graph)) continue;
                    GraphNode node = graph.widgetFor(GRAPH_COST_NODE);
                    NodeData data = graph.getDocument().node(GRAPH_COST_NODE);
                    if (node != null && data != null) graph.moveNode(node, data.x() + dx, data.y() + dy);
                    return;
                }
            }

            /** The open graph's canvas, panned through the same setView a drag goes through. */
            @Override
            public void pan(float dx, float dy) {
                for (UIElement each : document.composedSubtree()) {
                    if (!(each instanceof GraphView graph)) continue;
                    for (UIElement inner : graph.composedSubtree()) {
                        if (inner instanceof CanvasView canvas) {
                            canvas.panBy(dx, dy);
                            return;
                        }
                    }
                }
            }
        });
    }

    /** The open shader graph's document, or null. */
    @Nullable
    private Document graphDocument() {
        if (editor == null) return null;
        for (Document open : editor.workbench().documents().all()) {
            if (open.model() instanceof ShaderGraphDocument) return open;
        }
        return null;
    }

    /** Set by the probe's close while a revert is in flight; the panel closes once the document is clean. */
    private boolean closeWhenClean;

    /** A Multiply in the scratch graph whose B is unwired, with four previews and the output downstream of it. */
    private static final String GRAPH_COST_NODE = "htsi617tga";

    // ── -Dcrystalgui.harness.desktop.profiler=true: open the profiler, drive it, photograph it ──

    /**
     * A scripted run for iterating on the Frame Profiler without a hand on the mouse.
     *
     * <p>Opens it maximised, presses Record, lets the ring fill, then drives every gesture the window
     * has through the REAL input path -- a click on the strip, on a zone, a wheel zoom, a pan, a range
     * drag, the tabs, a counter row, Live -- photographing after each and printing what the model says
     * happened. The printout is half the point: a photograph of a highlighted bar cannot say whether the
     * click selected the frame under it or one twice as far along.</p>
     */
    private static final boolean PROFILER_SHOT = Boolean.getBoolean("crystalgui.harness.desktop.profiler");

    /** When the script starts driving -- enough frames for the 4Hz refresh to have run several times. */
    private static final int PROFILER_SHOT_AT = Integer.getInteger("crystalgui.harness.desktop.profiler.at", 180);

    private FrameProfilerPanel profilerPanel;

    /** What {@code profiler.open} does: close the profiler if it is in front, else open it. */
    private void toggleProfiler() {
        if (profilerWindow == desktop.windowManager().activeWindow()) profilerWindow.requestClose();
        else FrameProfiler.openOn(desktop);
    }
    private boolean profilerShotDone;
    private HarnessContext shotContext;

    private void driveProfilerShot(HarnessContext ctx, long frameNumber) {
        shotContext = ctx;
        if (frameNumber == 50) {
            // THE READOUT OFF: it sits over the window's caption buttons, and every
            // photograph of the profiler would be a photograph of the readout's corner too.
            FrameStatsOverlay readout = FrameStatsOverlay.of(document);
            if (readout != null && readout.isShowing()) FrameStatsOverlay.toggleOn(document);
            // RECORD FROM LAUNCH, checked before the window exists: what is already in the ring was
            // recorded by the autostart alone.
            log("before opening: recording " + CgTrace.isRecording() + ", frames already recorded "
                    + CgTrace.frameCount() + ", keeps first " + CgTrace.firstFrames() + " + newest " + CgTrace.newestFrames()
                    + ", record-at-launch " + profilerSettings().get(ProfilerSettings.RECORD_AT_LAUNCH));
            WindowFrame window = FrameProfiler.openOn(desktop).frame();
            profilerWindow = window;
            window.maximize();
            // THE COMPOSED TREE, not content(): the window hosts what it is given in a slot of its
            // own, so the panel is a descendant rather than the content element itself.
            for (UIElement each : window.composedSubtree()) {
                if (each instanceof FrameProfilerPanel panel) {
                    profilerPanel = panel;
                    break;
                }
            }
            if (profilerPanel != null && !profilerPanel.model().isCapturing()) {
                profilerPanel.model().toggleRecording();
            }
            log("opened; panel found: " + (profilerPanel != null) + "; enabled: " + CgTrace.enabledNames());
            return;
        }
        if (profilerPanel == null) {
            if (frameNumber > 60) profilerShotDone = true;
            return;
        }
        FrameProfilerPanel panel = profilerPanel;
        ProfilerModel model = panel.model();
        long step = frameNumber - PROFILER_SHOT_AT;
        if (step < 0) return;

        switch ((int) step) {
            case 0 -> {
                logGc(model);
                log("live: frames " + model.frameCount() + ", following " + model.isFollowing()
                        + ", selected " + model.selectedIndex() + ", zones " + model.zonesOfSelection().size()
                        + ", tracks " + panel.chart().tracks().size() + ", counters " + model.counterSeries().size());
                shot("01-live");
                FrameStripTrack strip = panel.strip();
                float[] thumb = panel.scrollbar().thumb();
                log("opening view: " + (int) strip.visible() + " of " + strip.frames() + " frames across, from "
                        + (int) strip.viewFrom() + ", thumb " + (int) thumb[1] + " of "
                        + (int) panel.scrollbar().box().width() + " px");
            }

            // A CLICK ON THE STRIP, 70% along: it must select the frame under the pointer and pause.
            case 4 -> {
                Box box = panel.strip().box();
                float[] p = at(panel.strip(), 0.70f, 0.6f);
                log("strip box: worldX " + box.worldX() + " worldY " + box.worldY() + " w " + box.width()
                        + " h " + box.height() + " zoom " + box.zoom()
                        + " -> sent (" + p[0] + ", " + p[1] + ") -> toLocal " + panel.strip().toLocal(p[0], p[1]));
                hover(panel.strip(), 0.70f, 0.6f);
            }
            case 6 -> press(panel.strip(), 0.70f, 0.6f, true);
            case 7 -> press(panel.strip(), 0.70f, 0.6f, false);
            case 10 -> {
                int expected = (int) (panel.strip().viewFrom() + 0.70f * panel.strip().visible());
                log("strip click: selected " + model.selectedIndex() + " (pointer over ~" + expected
                        + "), following " + model.isFollowing());
                shot("02-strip-click");
            }
            // A CLICK ON A ZONE in the frame thread's top row.
            case 14 -> hover(firstTrack(panel), 0.30f, 9f / trackHeight(panel));
            case 16 -> press(firstTrack(panel), 0.30f, 9f / trackHeight(panel), true);
            case 17 -> press(firstTrack(panel), 0.30f, 9f / trackHeight(panel), false);
            case 20 -> {
                log("zone click: selected zone " + model.selectedZone() + ", following " + model.isFollowing());
                shot("03-zone-click");
            }
            // A WHEEL ZOOM, three notches UP about the middle -- a NEGATIVE scroll (HostPointer.scroll),
            // which must zoom IN: the span must shrink.
            case 24 -> {
                hover(firstTrack(panel), 0.5f, 0.3f);
                spanBefore = panel.chart().axis().spanNanos();
            }
            case 25, 26, 27 -> wheel(firstTrack(panel), 0.5f, 0.3f, -1f);
            case 30 -> {
                log("wheel up: span " + spanBefore / 1000 + "us -> " + panel.chart().axis().spanNanos() / 1000
                        + "us (must shrink)");
                log("zoom: axis span " + panel.chart().axis().spanNanos() / 1000 + "us of "
                        + (panel.chart().axis().extentTo() - panel.chart().axis().extentFrom()) / 1000 + "us");
                shot("04-zoom");
            }
            // A PAN, dragged right-to-left and released over a zone: must pan, and must NOT select.
            case 34 -> press(firstTrack(panel), 0.60f, 0.3f, true);
            case 35 -> hover(firstTrack(panel), 0.50f, 0.3f);
            case 36 -> hover(firstTrack(panel), 0.40f, 2.5f);
            case 37 -> press(firstTrack(panel), 0.40f, 2.5f, false);
            case 40 -> {
                log("pan: axis from +" + (panel.chart().axis().from() - panel.chart().axis().extentFrom()) / 1000
                        + "us, selected zone still " + model.selectedZone());
                shot("05-pan");
            }
            // A RANGE DRAG across the strip, released below it: capture must carry the release home.
            case 44 -> press(panel.strip(), 0.20f, 0.5f, true);
            case 45 -> hover(panel.strip(), 0.26f, 0.5f);
            case 46 -> hover(panel.strip(), 0.32f, 1.8f);
            case 47 -> press(panel.strip(), 0.32f, 1.8f, false);
            case 50 -> {
                log("range: " + model.hasRange() + " " + model.rangeFrom() + ".." + model.rangeTo()
                        + ", zones " + model.zonesOfSelection().size());
                shot("06-range");
            }
            case 54 -> click(panel.countersTab());
            // A WHEEL OVER A COUNTER ROW scrolls the tab and leaves the frame axis alone: the rows fill
            // the tab, so a row that zoomed on the wheel left nothing to scroll with.
            case 56 -> {
                countersSpan = panel.strip().visible();
                if (!panel.counters().rows().isEmpty()) wheel(panel.counters().rows().get(0), 0.5f, 0.6f, 3f);
            }
            case 58 -> {
                Box tabBox = panel.counters().scroller().box();
                log("counters wheel: scrollTop " + panel.counters().scroller().scrollTop() + " (must be > 0), strip span "
                        + (int) countersSpan + " -> " + (int) panel.strip().visible() + " (must not move); tab "
                        + (tabBox == null ? "no box" : "h " + tabBox.height() + " client " + tabBox.clientHeight()
                        + " content " + tabBox.contentHeight()) + ", rows " + panel.counters().rows().size());
                shot("07-counters");
            }
            case 60 -> {
                if (!panel.counters().rows().isEmpty()) hover(panel.counters().rows().get(1), 0.5f, 0.5f);
            }
            case 61 -> {
                if (!panel.counters().rows().isEmpty()) press(panel.counters().rows().get(1), 0.5f, 0.5f, true);
            }
            case 62 -> {
                if (!panel.counters().rows().isEmpty()) press(panel.counters().rows().get(1), 0.5f, 0.5f, false);
            }
            case 65 -> {
                log("counter click: selected " + model.selectedIndex() + " (pointer over ~"
                        + (int) (panel.strip().viewFrom() + 0.5f * panel.strip().visible()) + "), range " + model.hasRange());
                shot("08-counter-click");
            }
            // A PRESS ON A COUNTER'S LABEL is not a pick: the selection must not move.
            case 66 -> {
                labelBefore = model.selectedIndex();
                if (!panel.counters().rows().isEmpty()) press(panel.counters().rows().get(1), 0.2f, 0.15f, true);
            }
            case 67 -> {
                if (!panel.counters().rows().isEmpty()) press(panel.counters().rows().get(1), 0.2f, 0.15f, false);
            }
            case 68 -> {
                log("counter label press: selected " + labelBefore + " -> " + model.selectedIndex() + " (must not move)");
                click(panel.callTreeTab());
            }
            case 71 -> {
                TreeView<CallTreeTab.CallNode> tree = panel.callTree().calleeTree();
                log("call tree: " + tree.visibleRows().size() + " rows, open " + tree.expandedItems());
                shot("09-calltree");
            }
            // A CLICK ON A CALLEE ROW selects that zone everywhere, and the callers side answers for it.
            case 72 -> click(calleeRow(panel, 1));
            case 74 -> {
                TreeView<CallTreeTab.CallNode> tree = panel.callTree().calleeTree();
                TreeRow<CallTreeTab.CallNode> row = tree.rowAt(1);
                TreeView<CallTreeTab.CallNode> up = panel.callTree().callerTree();
                log("callee click: row 1 is " + (row == null ? null : row.item().name()) + ", selected zone "
                        + model.selectedZone() + ", callers rows " + up.visibleRows().size()
                        + (up.visibleRows().isEmpty() ? "" : " rooted at " + up.visibleRows().get(0).item().name()));
                shot("09b-callee-selected");
            }
            // THE TWISTY of the first row folds it, and only it: the selection must not move.
            case 75 -> {
                UIElement row = calleeRow(panel, 0);
                twistyWasOpen = panel.callTree().calleeTree().rowAt(0).expanded();
                twistyRows = panel.callTree().calleeTree().visibleRows().size();
                if (row != null) click(row.children().get(0));
            }
            case 77 -> {
                TreeView<CallTreeTab.CallNode> tree = panel.callTree().calleeTree();
                log("twisty: row 0 open " + twistyWasOpen + " -> " + tree.rowAt(0).expanded() + ", rows "
                        + twistyRows + " -> " + tree.visibleRows().size() + ", selected zone still "
                        + model.selectedZone());
            }
            case 78 -> click(panel.zonesTab());
            case 79 -> shot("10-zones");
            case 80 -> click(panel.liveButton());
            case 88 -> {
                log("live button: following " + model.isFollowing() + ", selected " + model.selectedIndex()
                        + " of " + model.frameCount());
                shot("11-live-again");
            }
            // A RANGE DRAGGED WHILE LIVE: the press must pause the window before the refresh can move
            // the frames under the pointer.
            case 92 -> press(panel.strip(), 0.55f, 0.5f, true);
            case 93 -> hover(panel.strip(), 0.62f, 0.5f);
            case 94 -> hover(panel.strip(), 0.70f, 1.6f);
            case 95 -> press(panel.strip(), 0.70f, 1.6f, false);
            case 98 -> {
                int n = model.frameCount();
                log("live range: " + model.hasRange() + " " + model.rangeFrom() + ".." + model.rangeTo()
                        + " (pointer over ~" + (int) (0.55f * n) + ".." + (int) (0.70f * n) + "), following "
                        + model.isFollowing());
                shot("12-live-range");
            }
            case 99 -> click(panel.callTreeTab());
            case 101 -> shot("12b-range-calltree");
            // KEYBOARD: a click on the strip, then three Right arrows -- one frame per press.
            case 102 -> click(panel.strip());
            case 105 -> {
                keyStart = model.selectedIndex();
                key(CgKeyCodes.KEY_RIGHT);
            }
            case 106 -> key(CgKeyCodes.KEY_RIGHT);
            case 107 -> key(CgKeyCodes.KEY_RIGHT);
            case 110 -> {
                log("keyboard: " + keyStart + " -> " + model.selectedIndex() + " after 3 x Right (focus on "
                        + (document.focus().focused() == null ? "nothing" : document.focus().focused().name()) + ")");
                shot("13-keyboard");
            }
            case 112 -> click(worstButton(panel));
            case 115 -> {
                long worst = 0L;
                int worstAt = -1;
                for (int i = 0; i < model.frameCount(); i++) {
                    long wall = model.frames().get(i).wallNanos();
                    if (wall > worst) {
                        worst = wall;
                        worstAt = i;
                    }
                }
                firstWorst = model.selectedIndex();
                log("worst frame: selected " + model.selectedIndex() + " at "
                        + model.frames().get(model.selectedIndex()).wallNanos() / 1_000_000 + " ms (slowest overall is "
                        + worstAt + ", " + worst / 1_000_000 + " ms)");
                shot("14-worst");
            }
            case 116 -> click(worstButton(panel));
            case 117 -> {
                int second = model.selectedIndex();
                log("worst again: " + firstWorst + " -> " + second + " at "
                        + model.frames().get(second).wallNanos() / 1_000_000 + " ms (must be a different, "
                        + "no-slower frame)");
            }
            case 118 -> click(panel.recordButton());
            case 121 -> {
                log("record off: capturing " + model.isCapturing() + ", frozen " + model.isFrozen()
                        + ", enabled " + CgTrace.enabledNames());
                shot("15-record-off");
            }
            case 123 -> click(panel.recordButton());
            case 126 -> log("record on: capturing " + model.isCapturing() + ", enabled " + CgTrace.enabledNames());
            case 128 -> click(channelsToggle(panel));
            // PAST THE FADE: a popover opens over 120 ms, and a photograph inside that reads as a
            // translucent menu.
            case 140 -> shot("16-channels-open");
            case 142 -> click(channelBox(panel, "crystalgui.blame"));
            case 150 -> {
                log("tick blame: enabled " + CgTrace.enabledNames() + ", menu still open "
                        + channelsOpen(panel));
                shot("17-channels-ticked");
            }
            case 152 -> click(channelBox(panel, "crystalgui.blame"));
            case 156 -> log("untick blame: enabled " + CgTrace.enabledNames());
            // THE DIVIDER, dragged down 60 px: the split must follow the pointer.
            case 162 -> {
                UIElement divider = splitDivider(panel);
                splitBefore = splitOf(panel);
                if (divider != null) press(divider, 0.5f, 0.5f, true);
            }
            case 163 -> {
                UIElement divider = splitDivider(panel);
                if (divider != null) {
                    float[] p = at(divider, 0.5f, 0.5f);
                    document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                            (int) p[0], (int) p[1] + 60, 0, 60, CgMouseCodes.NONE, false, 0f, -1L));
                }
            }
            case 164 -> {
                UIElement divider = splitDivider(panel);
                if (divider != null) {
                    float[] p = at(divider, 0.5f, 0.5f);
                    document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                            (int) p[0], (int) p[1], 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, System.currentTimeMillis()));
                }
            }
            case 167 -> {
                log("divider drag: split " + splitBefore + "% -> " + splitOf(panel) + "%");
                shot("18-split-dragged");
            }
            case 168 -> {
                int at = -1;
                for (int i = model.frameCount() - 1; i >= 0; i--) {
                    if (model.frames().get(i).hadGc()) {
                        at = i;
                        break;
                    }
                }
                if (at >= 0) {
                    model.setFollowing(false);
                    model.selectFrame(at);
                }
                CgFrameRecord frame = model.selectedFrame();
                log("gc frame: " + at + (frame == null ? "" : " -> " + frame.gcSummary() + " of "
                        + frame.wallNanos() / 1_000_000 + " ms"));
            }
            case 169 -> {
                logGc(model);
                shot("19-gc-frame");
            }
            // THE GEAR in the caption opens the settings page in place of the bands.
            case 172 -> click(gear());
            case 176 -> {
                log("gear: settings open " + panel.isSettingsOpen() + ", gear lit "
                        + (gear() != null && gear().hasState(WindowChrome.ACTION_ON_STATE))
                        + ", summary: " + panel.settingsPage().summaryText());
                shot("20-settings");
            }
            // WHAT THE PAGE'S ROWS WRITE: the first 300 frames and no newest -- keep the start, then stop.
            case 178 -> {
                profilerSettings().set(ProfilerSettings.FIRST_FRAMES, 300);
                profilerSettings().set(ProfilerSettings.FRAMES, 0);
            }
            case 181 -> {
                log("settings changed: keeps first " + CgTrace.firstFrames() + " + newest " + CgTrace.newestFrames()
                        + ", summary: " + panel.settingsPage().summaryText());
                shot("21-settings-changed");
            }
            case 183 -> click(panel.settingsPage().doneButton());
            case 186 -> {
                log("done: settings open " + panel.isSettingsOpen() + ", capturing " + model.isCapturing());
                keepFirstWaiting = true;
            }
            default -> driveAfterSettings(panel, model, step);
        }
    }

    private static Button worstButton(FrameProfilerPanel panel) {
        for (UIElement each : panel.composedSubtree()) {
            if (each instanceof Button button && "Worst frame".equals(button.getText())) return button;
        }
        return null;
    }

    private static UIElement channelsToggle(FrameProfilerPanel panel) {
        for (UIElement each : panel.composedSubtree()) {
            if (each instanceof MaskControl mask) return mask.toggle();
        }
        return null;
    }

    private int firstWorst;
    private WindowFrame profilerWindow;
    private boolean keepFirstWaiting;
    private long fullAt = -1L;
    private double viewBefore;

    private Button gear() {
        if (profilerWindow == null) return null;
        for (UIElement each : profilerWindow.composedSubtree()) {
            if (each instanceof Button button && button.hasClass(WindowChrome.SETTINGS_ACTION_CLASS)) return button;
        }
        return null;
    }

    /** From the ring filling onwards: keep-first, the strip zoom, Home, and putting everything back. */
    private void driveAfterSettings(FrameProfilerPanel panel, ProfilerModel model, long step) {
        if (keepFirstWaiting) {
            if (CgTrace.isFull()) {
                keepFirstWaiting = false;
                fullAt = step;
            } else if (step > 186 + 900) {
                log("keep-first: the ring never filled");
                keepFirstWaiting = false;
                fullAt = step;
            }
            return;
        }
        if (fullAt < 0L) return;
        long at = step - fullAt;
        FrameStripTrack strip = panel.strip();
        if (at == 2) {
            model.refresh();
        } else if (at == 4) {
            List<CgFrameRecord> frames = model.frames();
            log("keep-first: full " + CgTrace.isFull() + ", recording " + CgTrace.isRecording()
                    + ", frames " + frames.size() + " from #" + (frames.isEmpty() ? -1 : frames.get(0).index())
                    + ", stop reason: " + model.stopReason() + ", record button '" + panel.recordButton().getText() + "'");
            shot("22-kept-first");
        } else if (at == 6) {
            hover(strip, 0.1f, 0.5f);
            viewBefore = strip.visible();
        } else if (at >= 7 && at <= 12) {
            wheel(strip, 0.1f, 0.5f, -1f);
        } else if (at == 14) {
            log("strip wheel up x6: " + viewBefore + " -> " + strip.visible() + " frames across, from "
                    + strip.viewFrom() + ", zoomed " + strip.isZoomed() + ", counters follow "
                    + (panel.counters().rows().isEmpty() ? "n/a" : panel.counters().rows().get(0).visible()));
            shot("23-strip-zoomed");
        } else if (at == 15) {
            // SCRUB TO THE ORIGIN: select the last frame, then Home -- frame 0 must be selected AND in view.
            model.selectFrame(model.frameCount() - 1);
        } else if (at == 17) {
            click(strip);
        } else if (at == 19) {
            model.selectFrame(model.frameCount() - 1);
        } else if (at == 21) {
            key(CgKeyCodes.KEY_HOME);
        } else if (at == 24) {
            CgFrameRecord first = model.selectedFrame();
            log("home: selected " + model.selectedIndex() + " (#" + (first == null ? -1 : first.index())
                    + "), strip view from " + strip.viewFrom() + " across " + strip.visible());
            shot("24-origin");
        } else if (at == 25) {
            key(CgKeyCodes.KEY_A);
        } else if (at == 27) {
            log("A: zoomed " + strip.isZoomed());
        // THE SCROLLBAR: the thumb's right end dragged to the middle zooms to half the ring.
        } else if (at == 28) {
            hover(panel.scrollbar(), 0.997f, 0.5f);
        } else if (at == 29) {
            press(panel.scrollbar(), 0.997f, 0.5f, true);
        } else if (at == 30) {
            hover(panel.scrollbar(), 0.5f, 0.5f);
        } else if (at == 31) {
            press(panel.scrollbar(), 0.5f, 0.5f, false);
        } else if (at == 33) {
            log("scrollbar end dragged to half: " + strip.visible() + " frames across of " + strip.frames()
                    + ", from " + strip.viewFrom());
            viewBefore = strip.viewFrom();
        // ...and its body dragged 30% along scrubs by 30% of the ring.
        } else if (at == 34) {
            float[] thumb = panel.scrollbar().thumb();
            float mid = (thumb[0] + thumb[1] * 0.5f) / panel.scrollbar().box().width();
            barMid = mid;
            hover(panel.scrollbar(), mid, 0.5f);
            press(panel.scrollbar(), mid, 0.5f, true);
        } else if (at == 35) {
            hover(panel.scrollbar(), barMid + 0.3f, 0.5f);
        } else if (at == 36) {
            press(panel.scrollbar(), barMid + 0.3f, 0.5f, false);
        } else if (at == 38) {
            log("scrollbar body dragged 30%: from " + viewBefore + " -> " + strip.viewFrom()
                    + " (must move ~" + (int) (0.3f * strip.frames()) + " frames)");
            shot("25-scrollbar");
            viewBefore = strip.viewFrom();
        // A MIDDLE-BUTTON DRAG on the strip pans; it must not make a range.
        } else if (at == 39) {
            hover(strip, 0.6f, 0.5f);
            middle(strip, 0.6f, 0.5f, true);
        } else if (at == 40) {
            hover(strip, 0.4f, 0.5f);
        } else if (at == 41) {
            middle(strip, 0.4f, 0.5f, false);
        } else if (at == 43) {
            log("middle drag: from " + viewBefore + " -> " + strip.viewFrom() + " (must be later), range "
                    + model.hasRange());
        } else if (at == 48) {
            click(gear());
        } else if (at == 51) {
            for (UIElement each : panel.settingsPage().composedSubtree()) {
                if (each instanceof Button button && "Restore defaults".equals(button.getText())) click(button);
            }
        } else if (at == 54) {
            log("restore defaults: keeps first " + CgTrace.firstFrames() + " + newest " + CgTrace.newestFrames()
                    + ", summary: " + panel.settingsPage().summaryText());
            click(panel.settingsPage().doneButton());
        } else if (at == 56) {
            if ("arm-launch".equals(System.getProperty("crystalgui.harness.desktop.profiler.phase"))) {
                profilerSettings().set(ProfilerSettings.RECORD_AT_LAUNCH, true);
                log("armed record-at-launch for the next run");
            } else if (profilerSettings().get(ProfilerSettings.RECORD_AT_LAUNCH)) {
                profilerSettings().set(ProfilerSettings.RECORD_AT_LAUNCH, false);
                log("record-at-launch switched back off");
            }
        // THE START AND THE NEWEST: 60 kept from the start, 120 newest, then run past both. Frame #0 must
        // still be there, with a gap marked before the newest.
        } else if (at == 58) {
            profilerSettings().set(ProfilerSettings.FIRST_FRAMES, 40);
            profilerSettings().set(ProfilerSettings.FRAMES, 150);
            if (!model.isCapturing()) model.toggleRecording();
            model.setFollowing(true);
        } else if (at == 330) {
            model.refresh();
        } else if (at == 332) {
            List<CgFrameRecord> frames = model.frames();
            int gap = -1;
            for (int i = 1; i < frames.size(); i++) {
                if (frames.get(i).index() != frames.get(i - 1).index() + 1) {
                    gap = i;
                    break;
                }
            }
            log("start and newest: recorded " + CgTrace.frameCount() + ", kept " + frames.size() + " from #"
                    + frames.get(0).index() + ", gap at " + gap + (gap < 0 ? ""
                    : " (#" + frames.get(gap - 1).index() + " then #" + frames.get(gap).index() + ")")
                    + ", still recording " + model.isCapturing());
            float[] thumb = panel.scrollbar().thumb();
            log("opening view after the clear: " + (int) strip.visible() + " of " + strip.frames()
                    + " across, from " + (int) strip.viewFrom() + ", thumb " + (int) thumb[1] + " of "
                    + (int) panel.scrollbar().box().width() + " px");
            shot("26-start-and-newest");
        // THE THUMB, dragged hard left from the opening view: it must reach frame #0.
        } else if (at == 333) {
            float[] thumb = panel.scrollbar().thumb();
            barMid = (thumb[0] + thumb[1] * 0.5f) / panel.scrollbar().box().width();
            hover(panel.scrollbar(), barMid, 0.5f);
            press(panel.scrollbar(), barMid, 0.5f, true);
        } else if (at == 334) {
            hover(panel.scrollbar(), 0f, 0.5f);
        } else if (at == 335) {
            press(panel.scrollbar(), 0f, 0.5f, false);
        } else if (at == 336) {
            log("thumb dragged hard left: strip from " + (int) strip.viewFrom() + " across "
                    + (int) strip.visible() + ", first shown #" + model.frames().get((int) strip.viewFrom()).index()
                    + ", following " + model.isFollowing());
            shot("26b-thumb-left");
            click(strip);
        } else if (at == 337) {
            key(CgKeyCodes.KEY_HOME);
        } else if (at == 338) {
            CgFrameRecord first = model.selectedFrame();
            log("home after the ring rolled: #" + (first == null ? -1 : first.index()) + ", zones "
                    + model.zonesOfSelection().size());
            shot("27-first-frame");
        // ZOOMED ACROSS THE GAP, on a fractional view, with a frame selected just after it: the marks must
        // sit exactly on their bars, and the break must read.
        } else if (at == 340) {
            gapFraction = 40f / Math.max(1, model.frameCount());
            hover(strip, gapFraction, 0.5f);
        } else if (at >= 341 && at <= 346) {
            wheel(strip, gapFraction, 0.5f, -1f);
        } else if (at == 347) {
            panel.strip().panBy(0.37d);
            model.selectFrame(41);
        } else if (at == 350) {
            log("zoomed on the gap: from " + strip.viewFrom() + " across " + strip.visible());
            shot("28-gap-zoomed");
        // HINTS: the tab, its rows, and the first row's link followed.
        } else if (at == 351) {
            // THE WHOLE RING, so every rule has its chance; one frame may simply be innocent.
            model.setFollowing(false);
            model.selectRange(0, model.frameCount() - 1);
        } else if (at == 353) {
            click(panel.hintsTab());
        } else if (at == 356) {
            log("hints: tab '" + panel.hintsTab().getText() + "', " + panel.hints().rows().size() + " rows: "
                    + model.hintsOfSelection().stream().map(row -> row.hint().code()).toList());
            shot("29-hints");
            hintLink = null;
            for (UIElement row : panel.hints().rows()) {
                for (UIElement each : row.composedSubtree()) {
                    if (each instanceof Button button && button.hasClass(HintsTab.LINK_CLASS)) {
                        hintLink = button;
                        break;
                    }
                }
                if (hintLink != null) break;
            }
            if (hintLink != null) click(hintLink);
        } else if (at == 359) {
            log("hint link '" + (hintLink == null ? "none" : hintLink.getText()) + "': zone " + model.selectedZone()
                    + ", tab " + (panel.tabs().getSelectedTab() == null ? "?" : panel.tabs().getSelectedTab().getText()));
        // COMPARE: the first twenty frames pinned as A, the last twenty as B, through the tab's buttons.
        } else if (at == 360) {
            click(panel.compareTab());
            model.setFollowing(false);
            model.selectRange(0, 19);
        } else if (at == 362) {
            click(panel.compare().pinAButton());
            model.selectRange(model.frameCount() - 20, model.frameCount() - 1);
        } else if (at == 364) {
            click(panel.compare().pinBButton());
        } else if (at == 367) {
            log("compare: A " + model.sideA() + ", B " + model.sideB() + ", " + model.compare().size()
                    + " zones; " + panel.compare().summaryText());
            shot("30-compare");
        // EXPORT, and the file read straight back as B.
        } else if (at == 368) {
            click(panel.exportButton());
            panel.compare().loadDropdown().select(0);
        } else if (at == 369) {
            log("export: " + panel.exportNote().getText());
            log("loaded as B: A " + model.sideA() + ", B " + model.sideB() + " (" + model.framesOf(model.sideB()).size()
                    + " frames, " + String.format("%.2f", model.meanFrameMillis(model.sideB())) + " ms), "
                    + model.compare().size() + " zones");
        // THE FOOTER, and the viewer's own work shown on request.
        } else if (at == 370) {
            log("footer: " + panel.footerText().getText());
            click(panel.viewerToggle());
        } else if (at == 373) {
            boolean own = model.zonesOfSelection().stream()
                    .anyMatch(zone -> ProfilerModel.VIEWER.name().equals(zone.channel()));
            log("viewer shown: " + model.isShowingViewer() + ", its zones in the selection " + own
                    + ", toggle now '" + panel.viewerToggle().getText() + "'");
            click(panel.viewerToggle());
        // CHAINS
        } else if (at == 375) {
            click(panel.chainsTab());
        } else if (at == 378) {
            List<ChainsTab.Step> chains = panel.chains().chains();
            log("chains: " + chains.size() + (chains.isEmpty() ? "" : ", newest " + chains.get(0).name()
                    + " " + chains.get(0).durationNanos() / 1000 + "us with " + chains.get(0).children().size()
                    + " steps"));
            shot("31-chains");
        // THE READOUT'S SPARKLINE opens the frame under the press.
        } else if (at == 380) {
            FrameStatsOverlay.toggleOn(document);
        } else if (at == 392) {
            FrameStatsOverlay readout = FrameStatsOverlay.of(document);
            sparkRow = null;
            if (readout != null) {
                for (UIText row : readout.rows()) {
                    if (row.hasState(FrameStatsOverlay.SPARK_STATE)) sparkRow = row;
                }
            }
            if (sparkRow != null) {
                float[] p = at(sparkRow, 0.5f, 0.5f);
                int columns = sparkRow.getText().length();
                int column = Math.max(0, Math.min(columns - 1, sparkRow.offsetAtScreen(p[0], p[1])));
                sparkExpected = readout.barFrame(column);
                click(sparkRow);
            }
        } else if (at == 395) {
            CgFrameRecord shown = model.selectedFrame();
            log("readout sparkline click: selected #" + (shown == null ? -1 : shown.index()) + ", the bar was #"
                    + sparkExpected + ", following " + model.isFollowing() + ", spark row " + (sparkRow != null));
            shot("32-from-readout");
            FrameStatsOverlay.toggleOn(document);
        // profiler.open toggles: run with the profiler in front it closes it; again, it comes back.
        } else if (at == 397) {
            desktop.windowManager().raise(profilerWindow);
        } else if (at == 399) {
            log("profiler.open with the profiler in front (active " + (desktop.windowManager().activeWindow() == profilerWindow) + ")");
            toggleProfiler();
        } else if (at == 420) {
            // A CLOSE ANIMATES before the window hides: read it well after the press.
            log("profiler.open: showing " + (profilerWindow.state() != WindowState.HIDDEN));
            toggleProfiler();
        } else if (at == 440) {
            log("profiler.open again: showing " + (profilerWindow.state() != WindowState.HIDDEN));
        } else if (at == 442) {
            // BACK TO THE DEFAULTS, through the store: the page is closed, so its button cannot be pressed.
            for (Setting<?> setting : ProfilerSettings.all()) {
                profilerSettings().store().reset(SettingsLayer.USER, setting);
            }
        } else if (at == 444) {
            log("defaults again: keeps first " + CgTrace.firstFrames() + " + newest " + CgTrace.newestFrames());
        // FRAME IMAGES (T8): tick the channel, let it photograph, hover the strip, open the Screen tab --
        // and the gate, read off the trace: what glend:image cost a frame, averaged.
        } else if (at == 446) {
            Set<String> channels = new HashSet<>(model.enabledChannels());
            channels.add(CgFrameImages.IMAGES.name());
            model.setEnabledChannels(channels);
            model.setFollowing(true);
            imagesFrom = CgTrace.currentFrameIndex();
        } else if (at == 646) {
            long frames = 0L;
            long nanos = 0L;
            long worst = 0L;
            StringBuilder captures = new StringBuilder();
            for (CgFrameRecord record : CgTrace.frames()) {
                if (record.index() <= imagesFrom) continue;
                frames++;
                long spent = 0L;
                for (CgTraceSnapshot.ZoneView zone : CgTrace.zonesIn(record)) {
                    if (zone.name().startsWith("glend:image")) {
                        spent += zone.durationNanos();
                        captures.append(String.format(" %s=%.3f", zone.name().substring(12), zone.durationNanos() / 1e6));
                    }
                }
                nanos += spent;
                worst = Math.max(worst, spent);
            }
            log("images: each frame's glend:image, ms:" + captures);
            log(String.format("images: %d held, %d frames since the channel went on; capture %.4f ms a frame "
                            + "averaged (gate < 0.2), worst frame %.3f ms", CgFrameImages.count(), frames,
                    frames == 0 ? 0d : nanos / 1e6 / frames, worst / 1e6));
            hover(panel.strip(), 0.85f, 0.5f);
        } else if (at == 650) {
            log("preview: showing " + panel.preview().isDisplayed() + ", caption \"" + panel.previewCaptionText() + "\"");
            shot("33-frame-preview");
        } else if (at == 652) {
            click(panel.screenTab());
        } else if (at == 658) {
            FrameImageView view = panel.screen().view();
            log("screen: \"" + panel.screen().captionText() + "\", image "
                    + (view.shown() == null ? "none" : view.shown().width() + "x" + view.shown().height()
                    + " of #" + view.shown().frameIndex()));
            shot("34-screen");
        // PAUSED PAST THE RING: the store drops a picture once the live ring has rolled past its frame,
        // and a paused window still shows that frame -- so its picture must come from the model.
        } else if (at == 1210) {
            model.setFollowing(false);
            CgFrameRecord held = model.selectedFrame();
            pausedOn = held == null ? -1L : held.index();
            CgFrameImages.Image image = held == null ? null : model.imageAtOrBefore(held.index());
            pausedImage = image == null ? -1L : image.frameIndex();
            log("paused on #" + pausedOn + " showing image of #" + pausedImage);
        } else if (at == 1400 || at == 1700) {
            CgFrameRecord now = model.selectedFrame();
            log("paused? following " + model.isFollowing() + ", selected #" + (now == null ? -1 : now.index())
                    + ", snapshot #" + model.snapshot().frames().get(0).index() + "..#"
                    + model.snapshot().frames().get(model.snapshot().frames().size() - 1).index());
        } else if (at == 1950) {
            CgFrameImages.Image store = CgFrameImages.atOrBefore(pausedOn);
            CgFrameImages.Image held = model.imageAtOrBefore(pausedOn);
            log("740 frames later: the store has #" + (store == null ? -1 : store.frameIndex())
                    + " for it, the window #" + (held == null ? -1 : held.frameIndex())
                    + " (must be #" + pausedImage + "), screen \"" + panel.screen().captionText() + "\"");
            hover(panel.strip(), 0.5f, 0.5f);
        } else if (at == 1954) {
            log("paused preview: showing " + panel.preview().isDisplayed() + ", caption \""
                    + panel.previewCaptionText() + "\"");
            shot("35-paused-images");
            profilerShotDone = true;
        }
    }
    // ── -Dcrystalgui.harness.desktop.profiler.animations=true: the profiler's Animations tab ──

    private static final boolean PROFILER_ANIMATIONS = Boolean.getBoolean("crystalgui.harness.desktop.profiler.animations");
    private UIElement beacon;
    /** The profiler's own document, and the tab in it: touched only through that document's execute. */
    private UIDocument profilerDocument;
    private AnimationsTab animationsTab;
    private boolean animationsDone;

    /**
     * A CSS animation and an interrupted spring transition on the desktop's own document, listed in the profiler's
     * Animations tab, one scrubbed, the document slowed to 25% and paused. The profiler runs in a document of its own,
     * so the tab is driven on that document's thread, by its buttons' own signals.
     */
    private void driveAnimationsTab(HarnessContext ctx, long frameNumber) {
        shotContext = ctx;
        int step = (int) (frameNumber - PROFILER_SHOT_AT);
        if (frameNumber == 50) {
            FrameStatsOverlay readout = FrameStatsOverlay.of(document);
            if (readout != null && readout.isShowing()) FrameStatsOverlay.toggleOn(document);
            profilerWindow = FrameProfiler.openOn(desktop).frame();
            profilerWindow.maximize();
            return;
        }
        if (step < 0) {
            if (profilerDocument == null && frameNumber > 50) {
                for (Application app : desktop.applications().running(FrameProfiler.KIND)) {
                    AppWindow main = DesktopApplicationHost.mainOf(app);
                    if (main != null) profilerDocument = main.applicationDocument();
                }
            }
            return;
        }
        if (profilerDocument == null) {
            log("animations: the profiler has no document of its own");
            animationsDone = true;
            return;
        }
        UIDocument shell = document;
        switch (step) {
            case 0 -> {
                shell.styles().addStylesheet(StyleSheet.parse(
                        "@keyframes harness-beacon { to { opacity: 0.3; } }"
                                + " .harness-beacon { position: absolute; left: 40px; top: 40px; width: 60px; height: 60px;"
                                + " margin-left: 0px; background-color: #4a90d9; animation: harness-beacon 8s linear;"
                                + " transition: margin-left 3s linear; }"
                                + " .harness-beacon.go { margin-left: 300px; }"
                                + " .harness-beacon.back { margin-left: 80px; transition: margin-left 3s spring(0.3); }",
                        "the animations tab probe"));
                beacon = new UIElement().addClass("harness-beacon");
                shell.append(beacon);
                onProfiler(() -> {
                    FrameProfilerPanel panel = null;
                    for (UIElement each : profilerDocument.composedSubtree()) {
                        if (each instanceof FrameProfilerPanel found) panel = found;
                    }
                    if (panel == null) return;
                    panel.tabs().selectTab(panel.animationsTab());
                    animationsTab = panel.animations();
                });
            }
            case 10 -> beacon.addClass("go");
            case 40 -> beacon.addClass("back");
            case 44 -> onProfiler(() -> {
                if (animationsTab == null) return;
                StringBuilder names = new StringBuilder();
                for (AnimationsTab.Target target : animationsTab.targets()) names.append(" [").append(target.label()).append(']');
                log("animations: targets" + names);
                animationsTab.choose(shell);
            });
            case 50 -> {
                onProfiler(() -> {
                    if (animationsTab == null) return;
                    for (AnimationsTab.Row row : animationsTab.rows()) {
                        log("animations: " + row.title() + " | " + row.details() + " | " + row.carries());
                    }
                });
                shot("animations-list");
            }
            case 52 -> onProfiler(() -> {
                AnimationsTab.Row row = beaconRow();
                if (row == null) return;
                row.slider().setValue(0.25f);
                log("scrub: " + row.title() + " to a quarter");
            });
            case 58 -> {
                for (Animation each : beacon.getAnimations()) {
                    log("on the desktop: " + each.origin() + " " + each.playState() + " at " + Math.round(each.currentTime()));
                }
                onProfiler(() -> {
                    AnimationsTab.Row row = beaconRow();
                    if (row != null) log("scrubbed: " + row.title() + " | " + row.details());
                });
                shot("animations-scrubbed");
            }
            case 60 -> onProfiler(() -> {
                if (animationsTab != null) animationsTab.speedButtons().get(1).onPressed.emit();
            });
            case 64 -> log("speed: document playback rate " + shell.timeline().playbackRate());
            case 66 -> onProfiler(() -> {
                if (animationsTab != null) animationsTab.pauseButton().onPressed.emit();
            });
            case 70 -> {
                log("pause: document paused " + shell.timeline().paused());
                shot("animations-paused");
            }
            case 72 -> onProfiler(() -> {
                if (animationsTab == null) return;
                animationsTab.pauseButton().onPressed.emit();
                animationsTab.speedButtons().get(0).onPressed.emit();
            });
            case 78 -> {
                log("restored: paused " + shell.timeline().paused() + ", rate " + shell.timeline().playbackRate());
                animationsDone = true;
            }
            default -> { }
        }
    }

    /** The beacon's transition's row: the one the probe scrubs, whatever else is animating. */
    @Nullable
    private AnimationsTab.Row beaconRow() {
        if (animationsTab == null) return null;
        for (AnimationsTab.Row row : animationsTab.rows()) {
            if (row.title().contains("margin-left") && row.title().contains("harness-beacon")) return row;
        }
        return null;
    }

    private void onProfiler(Runnable work) {
        profilerDocument.execute(work);
    }

    private int labelBefore;
    private long imagesFrom;
    private long pausedOn;
    private long pausedImage;
    private double countersSpan;
    private boolean twistyWasOpen;
    private int twistyRows;

    private static UIElement calleeRow(FrameProfilerPanel panel, int index) {
        return panel.callTree().calleeTree().realisedRows().get(index);
    }
    private long spanBefore;

    private static void logGc(ProfilerModel model) {
        StringBuilder line = new StringBuilder("gc: ");
        for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
            line.append(collector.getName()).append(" x").append(collector.getCollectionCount())
                    .append(' ').append(collector.getCollectionTime()).append("ms; ");
        }
        int frames = 0;
        long total = 0L;
        for (CgFrameRecord frame : model.frames()) {
            if (frame.gcMillis() > 0L) frames++;
            total += frame.gcMillis();
        }
        log(line + "ring: " + frames + " of " + model.frameCount() + " frames carry GC, " + total + "ms");
    }
    private float splitBefore;

    private static SplitView splitOf0(FrameProfilerPanel panel) {
        for (UIElement each : panel.composedSubtree()) {
            if (each instanceof SplitView split) return split;
        }
        return null;
    }

    private static float splitOf(FrameProfilerPanel panel) {
        SplitView split = splitOf0(panel);
        return split == null ? -1f : split.getPercentage();
    }

    private static UIElement splitDivider(FrameProfilerPanel panel) {
        SplitView split = splitOf0(panel);
        if (split == null) return null;
        for (UIElement each : split.composedChildren()) {
            if (each.hasClass(SplitView.DIVIDER_CLASS)) return each;
        }
        return null;
    }

    private static boolean channelsOpen(FrameProfilerPanel panel) {
        for (UIElement each : panel.composedSubtree()) {
            if (each instanceof MaskControl mask) return mask.panel().isOpen();
        }
        return false;
    }

    /** The checkbox for {@code channel} in the channel menu's popover, which lives in the top layer. */
    private UIElement channelBox(FrameProfilerPanel panel, String channel) {
        for (UIElement each : panel.composedSubtree()) {
            if (each instanceof MaskControl mask) {
                for (UIElement row : mask.panel().composedSubtree()) {
                    if (row instanceof Checkbox box && channel.equals(box.getLabel())) return box;
                }
            }
        }
        log("no checkbox for " + channel);
        return null;
    }

    private SpanTrack firstTrack(FrameProfilerPanel panel) {
        List<SpanTrack> tracks = panel.chart().tracks();
        return tracks.isEmpty() ? null : tracks.get(0);
    }

    private float trackHeight(FrameProfilerPanel panel) {
        SpanTrack track = firstTrack(panel);
        return track == null || track.box() == null ? 18f : Math.max(1f, track.box().height());
    }

    /**
     * A point on {@code element} as a fraction of its box, in SURFACE pixels -- what Input receives.
     *
     * <p>Through the box's own {@code localToWorld}, which carries its zoom: a point in its CSS pixels lands in
     * device pixels whatever the document's zoom.</p>
     */
    private float[] at(UIElement element, float fx, float fy) {
        Box box = element == null ? null : element.box();
        if (box == null) return new float[]{-1f, -1f};
        Vector2f surface = Transform2D.apply(box.localToWorld(), fx * box.width(), fy * box.height());
        return new float[]{surface.x, surface.y};
    }

    private void hover(UIElement element, float fx, float fy) {
        float[] p = at(element, fx, fy);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                (int) p[0], (int) p[1], 0, 0, CgMouseCodes.NONE, false, 0f, -1L));
    }

    private float barMid;
    private Button hintLink;
    private UIText sparkRow;
    private long sparkExpected;
    private float gapFraction;

    private void middle(UIElement element, float fx, float fy, boolean down) {
        float[] p = at(element, fx, fy);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                (int) p[0], (int) p[1], 0, 0, CgMouseCodes.MIDDLE_BUTTON, down, 0f, System.currentTimeMillis()));
    }

    private void press(UIElement element, float fx, float fy, boolean down) {
        float[] p = at(element, fx, fy);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                (int) p[0], (int) p[1], 0, 0, CgMouseCodes.LEFT_BUTTON, down, 0f, System.currentTimeMillis()));
    }

    private void wheel(UIElement element, float fx, float fy, float notches) {
        float[] p = at(element, fx, fy);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(
                (int) p[0], (int) p[1], 0, 0, CgMouseCodes.NONE, false, notches, -1L));
    }

    /** Hover, press and release in one call -- for buttons and tabs, where a same-frame click is fine. */
    private void click(UIElement element) {
        hover(element, 0.5f, 0.5f);
        press(element, 0.5f, 0.5f, true);
        press(element, 0.5f, 0.5f, false);
    }

    private int keyStart;

    /** One key down and up, through the real keyboard path. */
    private void key(int code) {
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, code, true, false, System.currentTimeMillis()));
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, code, false, false, System.currentTimeMillis()));
    }

    private void shot(String name) {
        shotContext.getArtifactService().requestCapture("profiler-" + name);
    }

    private static void log(String line) {
        System.out.println("[profiler-shot] " + line);
    }

    /**
     * Written before the paint so the numbers are this frame's, not last frame's — the same ordering
     * reason the dock scene defers its own dump until after a paint: input is consumed before layout
     * runs, so anything read on the way in describes boxes that have not been measured yet.
     */
    private void refreshReadout() {
        UIElement area = desktop.windowLayer();
        WindowFrame active = desktop.windowManager().activeWindow();
        Box areaBox = area == null ? null : area.box();
        StringBuilder text = new StringBuilder();
        text.append("work area  ")
                .append(areaBox == null ? 0 : Math.round(areaBox.width())).append(" x ")
                .append(areaBox == null ? 0 : Math.round(areaBox.height()))
                .append("      active: ").append(active == null ? "(none)" : active.getTitle())
                .append('\n');
        // THE REGISTRY, not the layer -- so hidden windows are listed too. A minimised window that
        // appears nowhere is a minimised window with no way back, which is the failure W4's taskbar
        // exists to prevent.
        for (WindowFrame window : desktop.windowManager().windows()) {
            boolean hidden = window.state() == WindowState.HIDDEN;
            Box box = window.box();
            text.append(window == active ? "> " : "  ")
                    .append(window.getTitle()).append("  ")
                    .append(hidden ? "hidden" : Math.round(window.left()) + ", " + Math.round(window.top()))
                    .append("   ")
                    .append(box == null ? 0 : Math.round(box.width())).append(" x ")
                    .append(box == null ? 0 : Math.round(box.height()))
                    // THE DEPTH, because raise is the one W2 operation with no visible effect of its
                    // own when the windows happen not to overlap.
                    .append("   z ").append(window.getStyle().getGeneralGroup().zIndex())
                    .append('\n');
        }
        readout.setText(text.toString());
    }

    /** Up, the keys the desktop left: the scene's windows, on the document. Render thread. */
    private boolean desktopKey(CgSystemInput.Keyboard.Event event) {
        if (!event.pressed() || event.repeat()) return false;
        int key = event.key();
        if (viewport == null || key != CgKeyCodes.KEY_F2 && key != CgKeyCodes.KEY_F3 && key != CgKeyCodes.KEY_F4) return false;
        viewport.execute(() -> windowKey(key));
        return true;
    }

    /** Down, in game mode: F2 to F4 still open their windows, so a pinned window can be watched beside a new one. */
    @Override
    public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
        if (ui.shown() || !event.pressed() || event.repeat()) return true;
        int key = event.key();
        if (key == CgKeyCodes.KEY_F2 || key == CgKeyCodes.KEY_F3 || key == CgKeyCodes.KEY_F4) viewport.execute(() -> windowKey(key));
        return true;
    }

    /** F2 opens a window, F3 floats the Project panel, F4 opens a window without taking focus. */
    private void windowKey(int key) {
        switch (key) {
            case CgKeyCodes.KEY_F2 -> spawnCascadedWindow();
            case CgKeyCodes.KEY_F3 -> toggleFloatingProjectPanel();
            case CgKeyCodes.KEY_F4 -> spawnBackgroundWindow();
            default -> { }
        }
    }

    /**
     * W12's no-steal rule and the three things a taskbar entry can say, in one keystroke.
     *
     * <p>What to look at, and most of it is what does <b>not</b> happen. The window appears and
     * <em>nothing else moves</em>: the window you were in keeps its caption lit, keeps the keyboard, and
     * is not covered — the new one goes in behind it. That is Win32's foreground lock, X11's urgency
     * hint and macOS's bouncing dock icon, all of which exist because the alternative is a server
     * pushing a UI that eats the next thing you type.</p>
     *
     * <p>Its taskbar entry is what says it arrived: highlighted until you click it, and never again
     * after — activation is the only thing that clears it, because a flash on a timer is a notification
     * you can miss by looking away. The entry also carries a <b>badge</b> and fills with
     * <b>progress</b>, which is the same entry answering three separate questions at once and the
     * reason they were built together.</p>
     */
    private void spawnBackgroundWindow() {
        WindowFrame frame = new WindowFrame("Server push " + (++backgroundWindows));
        frame.setBadge(String.valueOf(backgroundWindows));
        UIText note = new UIText("Opened without focus.\nThe editor kept the keyboard.");
        note.generalStyle(g -> g.color(0xFFB4B8BF));
        frame.content().append(note);
        frame.resizeTo(440f, 220f).moveTo(80f + backgroundWindows * 32f, 680f);
        // FALSE is the no-steal rule -- the second argument is whether to activate.
        desktop.addWindow(frame, false);
        // A REAL DURATION, ticked rather than set once: progress that is only ever written at the moment
        // the window opens draws a bar nobody sees move, which demonstrates the slot and not the feature.
        frame.setProgress(0f);
        new AnimatedValue(frame, new AnimatedValue.Listener() {
            @Override
            public void changed(AnimatedValue value) {
                frame.setProgress(value.value());
            }

            @Override
            public void ended(AnimatedValue value, boolean arrived) {
                if (!arrived) return;
                // Done: the fill goes away and the badge with it, which is the half that rots when nobody
                // writes it -- a badge only ever added says "3 errors" for the rest of the session.
                frame.setProgress(-1f);
                frame.setBadge(null);
            }
        }, 0f).animateTo(4.0, CgEasings.LINEAR, 1f);
    }

    /**
     * W8 in one keystroke: the Project panel out of its region and into an owned window, and back.
     *
     * <p>The gesture a user actually performs is dragging a rail button into the editor area — a drop
     * that resolves to no region, which is IntelliJ's own tear-out zone. That is hard to do
     * <em>reliably</em> from a scene, and impossible to do at all before the first frame, so the key is
     * here as well: it drives exactly the same two calls the drop does.</p>
     *
     * <p>What to look at, because most of W8 is only visible in what does <b>not</b> happen. The float
     * is a real {@code WindowFrame} — drag its caption, resize its edges — and it is <b>owned</b>: move
     * the editor window and the float travels with it, minimise the editor and the float goes too, and
     * it never appears in the taskbar, because it is not independently reachable. The panel keeps its
     * expansion and scroll across the trip, because the same container is moved rather than rebuilt. And
     * there is <b>one header</b>: the panel's own is adopted into the frame's caption.</p>
     */
    private void toggleFloatingProjectPanel() {
        if (editor == null) return;
        onEditor(() -> {
            ToolWindowManager manager = editor.workbench().toolWindowManager();
            if (manager.typeOf(Workbench.PROJECT_TYPE) == ToolWindowType.FLOATING) {
                manager.dockPanel(Workbench.PROJECT_TYPE);
                return;
            }
            // Offset from the editor window's own corner, which is the space a float's insets are measured
            // in -- it is in that window's document, so (0,0) is the editor's top-left.
            manager.floatPanel(Workbench.PROJECT_TYPE, 100f, 70f);
        });
    }

    /**
     * A window with <b>no position at all</b> — which is the case the cascade exists for, and the only
     * way to exercise it. Placement then happens on this frame's layout pass, once the caption and the
     * work area have been measured; there is nothing to place against before that.
     */
    private void spawnCascadedWindow() {
        spawned++;
        WindowFrame window = desktop.addWindow(new WindowFrame("Window " + spawned));
        window.setIcon("crystalgui:files/text");
        window.resizeTo(400, 240);
        window.content().append(new UIText("Cascaded, not placed."));
        window.content().append(focusRow("One", "Two"));
    }

    /** The desktop is the harness's, and taken down with it: the arrangement written, the editor quit. */
    @Override
    public void dispose() {
        ui.sceneKeys(null);
        ui.afterFrames(null);
        if (world != null) world.close();
    }

    @Override
    public boolean isRunning() {
        return (actions == null || !actions.done()) && !profilerShotDone && !traceCostDone && !graphCostDone && !hoverSweepDone && !emojiScrollDone && !fileScrollDone && (filePicture == null || !filePicture.done()) && !baselineDone && !themedDone && !launcherDone && !launchDone
                && !motionClipsDone && !animationsDone;
    }

    @Override
    public boolean uses3DCamera() {
        return true;
    }

    @Override
    public String hudLine() {
        return "F2 window  F3 float the Project panel  F4 background window  F5 designer  Esc game mode";
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return PROFILER_SHOT || TRACE_COST || BASELINE || THEMED || MOTION_CLIPS;
    }

    private ProfilerSettings profilerSettings() {
        return ProfilerSettings.of(desktop.runtime());
    }
}
