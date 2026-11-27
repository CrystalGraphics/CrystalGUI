package com.crystalgui.app.frameprofiler;

import com.crystalgui.desktop.app.DesktopApplicationHost;

import com.crystalgui.desktop.app.AppWindows;

import com.crystalgui.core.storage.CrystalGuiStorage;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgui.core.trace.UiTrace;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.AppContext;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.application.Application;
import com.crystalgui.desktop.app.WindowSpec;
import com.crystalgui.fs.client.WorkspaceClient;
import java.util.Iterator;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.FrameStatsOverlay;

import javax.annotation.Nullable;

/**
 * <b>The frame profiler</b> — an application, and the manifest a desktop lists it from.
 *
 * <pre>{@code
 * desktop.applications().launch(FrameProfiler.KIND, workspace, storage);
 * // or, from anywhere with a document:
 * FrameProfiler.open(document);
 * }</pre>
 *
 * <h3>A window, not a dialog</h3>
 *
 * <p>It is resizable, long-lived, arranged into bands, and has to be usable <b>while the application it
 * measures keeps running</b> — you cannot profile something that is blocked on a modal. So a
 * window on the desktop. Closing it quits the profiler, its selection and snapshot with it; the ring it
 * reads is the engine's, so the next one opened sees every frame recorded meanwhile. Minimised, it keeps both.</p>
 *
 * <h3>One instance</h3>
 *
 * <p>Two windows on one ring would double the viewer's own cost — which lands in the ring they are
 * both reading — and disagree about the selection.</p>
 */
public final class FrameProfiler {

    public static final String ID = "crystalgui:frameprofiler";

    /** The window key, so a second open raises the first rather than stacking another. */
    public static final String WINDOW_KEY = "profiler:main";

    /** Opens the profiler, or closes it when it is already the window in front. */
    public static final String OPEN_COMMAND = "profiler.open";

    private static boolean registered;

    /**
     * The command, and the frame readout's door — idempotent, from the client's lifecycle, because the desktop
     * may not name an application and a server has no command to give it.
     *
     * <p>No key of its own: the launcher and the taskbar open it. F7 and F8 are the readout's.</p>
     */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        Commands.process().register(Command.of(OPEN_COMMAND, "Frame Profiler")
                .run(context -> {
                    UIElement source = UIElement.sourceOf(context);
                    Desktop desktop = source == null ? null : Desktop.ifPresent(source.document());
                    if (desktop == null) return;
                    Iterator<Application> running = desktop.applications().running(KIND).iterator();
                    AppWindow open = running.hasNext() ? DesktopApplicationHost.mainOf(running.next()) : null;
                    if (open != null && open.isActive()) open.close();
                    else openOn(desktop);
                })
                .enabledWhen(context -> {
                    UIElement source = UIElement.sourceOf(context);
                    return source != null && Desktop.ifPresent(source.document()) != null;
                }));
        // THE READOUT'S SPARKLINE opens the frame it shows. The readout is the thing people already look
        // at, so it should be the door.
        FrameStatsOverlay.onOpenFrame(FrameProfiler::openAt);
    }

    /**
     * Opens the profiler paused on the frame with {@code frameIndex}, or on the nearest one still held.
     *
     * <pre>{@code
     * FrameProfiler.openAt(document, 412);
     * }</pre>
     */
    @Nullable
    public static AppWindow openAt(@Nullable UIDocument document, long frameIndex) {
        AppWindow window = open(document);
        if (window == null) return null;
        // ITS PANEL IS IN ITS OWN DOCUMENT: touched there.
        window.execute(() -> {
            for (UIElement each : window.content().composedSubtree()) {
                if (each instanceof FrameProfilerPanel panel) {
                    panel.model().setFollowing(false);
                    panel.model().refresh();
                    panel.model().selectFrameIndex(frameIndex);
                    break;
                }
            }
        });
        return window;
    }

    /** Testing seam: {@code Commands.resetForTesting()} drops the command, not this flag. */
    public static synchronized void resetForTesting() {
        registered = false;
    }

    private FrameProfiler() {
    }

    public static final ApplicationKind KIND = ApplicationKind.of(ID, "Frame Profiler")
            .icon("crystalgui:frame-profiler")
            // WHAT SOMEBODY TYPES WHEN THEY DO NOT KNOW WHAT IT IS CALLED. Nobody looking for a
            // dropped frame searches for "frame profiler"; they search for "fps" or "lag".
            .keywords("fps", "performance", "profiler", "trace", "lag", "frame time", "jank")
            // IT OPENS NOTHING. A trace file will be a DocumentKind when export grows a reader; until
            // then declaring a handler for one would put the profiler in "open with" for a file it
            // cannot read, which is worse than not being listed.
            .singleInstance()
            // ITS OWN DOCUMENT: its model and panel are heavy, and nothing else on the desktop waits for them.
            .separateDocument()
            // IT NEEDS NO SERVER: it measures whatever this process is doing, a title screen included.
            .standalone()
            // BEFORE THE FIRST FRAME, whether or not the window is ever opened: the ring's size and
            // "record from launch" are only worth anything if they apply before anything is recorded.
            .autostart(context -> ProfilerSettings.of(context.runtime()).atLaunch())
            .launch(Instance::new);

    /**
     * Opens the profiler on {@code document}'s desktop, or raises the one already there.
     *
     * <p>The door the HUD and the command both use. A desktop is required — there is nowhere for a
     * window to go without one — and the absence answers null rather than throwing, because a surface
     * with no desktop is an ordinary configuration rather than a mistake.</p>
     */
    @Nullable
    public static AppWindow open(@Nullable UIDocument document) {
        if (document == null) return null;
        Desktop desktop = Desktop.ifPresent(document);
        return desktop == null ? null : openOn(desktop);
    }

    /** As {@link #open}, given the desktop already: launches the profiler, or brings the running one forward. */
    @Nullable
    public static AppWindow openOn(Desktop desktop) {
        Application running = desktop.applications().launch(KIND, (WorkspaceClient) null);
        return running == null ? null : DesktopApplicationHost.mainOf(running);
    }

    /** One running profiler. */
    private static final class Instance implements Application {

        private final AppWindow window;

        Instance(AppContext app) {
            long opening = CgTrace.stamp(UiTrace.FLOW);
            // THE SAME FILE A LAUNCH READS, for a window opened by key rather than through the registry.
            FrameProfilerPanel panel = new FrameProfilerPanel(ProfilerSettings.of(app.runtime()));
            window = AppWindows.of(app).open(WindowSpec.titled("Frame Profiler").key(WINDOW_KEY).content(panel));
            // THE GEAR, left of the pin: the settings are the window's own, so they are reached from its
            // caption rather than from a menu this window does not have.
            AppWindow.CaptionAction gear = window.addSettingsAction(panel::toggleSettings);
            panel.onSettingsToggled.connect(gear::lit);
            CgTrace.zoneDone(UiTrace.FLOW, "profiler:open", opening);
        }

        @Override
        public ApplicationKind kind() {
            return KIND;
        }

        @Override
        public AppWindow mainWindow() {
            return window;
        }

        @Override
        public boolean open(Resource resource) {
            return false;       // not mine -- see KIND's note on declaring no handler
        }

        @Override
        public void activate() {
            window.activate();
        }

        @Override
        public void dispose() {
            window.destroy();
        }
    }
}
