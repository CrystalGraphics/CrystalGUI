package com.crystalgui.harness.scene;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.SnapZones;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.box.Box;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/**
 * {@code -Dcrystalgui.harness.desktop.motionClips=true}: every desktop motion played once, each frame of each captured
 * as {@code <motion>-<nnn>}, in one run. Run with {@code fixedDelta} so a clip is the same every time.
 * {@code .motionClips.window=<title>} plays them on that open window instead of a new one.
 *
 * <p>In order: a window opening (its taskbar entry with it), minimising, restoring, maximising, restoring, the snap
 * preview showing and hiding, its taskbar preview rising on a hover and going, another window's preview after it, the window closing (its entry leaving), the loading mark rising, then
 * handing over to a window, then the taskbar leaving and entering with the desktop. Then the run ends.</p>
 */
final class MotionClipsProbe {

    /** Frames captured after each motion starts: the longest desktop motion is under half a second. */
    private static final int CLIP = 45;
    /** Frames between one clip's end and the next motion, so each starts from rest. */
    private static final int REST = 15;

    private enum Motion { OPEN, MINIMISE, RESTORE, MAXIMISE, UNMAXIMISE, SNAP_SHOW, SNAP_HIDE, PREVIEW_HOVER, PREVIEW_HIDE,
        PREVIEW_NEXT, PREVIEW_NEXT_HIDE, CLOSE, LOADING, LOADING_LEAVE, TASKBAR_LEAVE, TASKBAR_ENTER }

    private final Desktop desktop;
    private final CgUiViewport viewport;
    private final Runnable hideDesktop;
    private final Runnable showDesktop;
    private WindowFrame window;
    private int frame;

    MotionClipsProbe(Desktop desktop, CgUiViewport viewport, Runnable hideDesktop, Runnable showDesktop) {
        this.desktop = desktop;
        this.viewport = viewport;
        this.hideDesktop = hideDesktop;
        this.showDesktop = showDesktop;
    }

    /** One host frame, on the render thread: starts a motion when one is due. Returns the capture for it, or null. */
    @Nullable
    String frame() {
        int step = frame / (CLIP + REST);
        int at = frame % (CLIP + REST);
        frame++;
        if (step >= Motion.values().length) return null;
        Motion motion = Motion.values()[step];
        if (at == 0) start(motion);
        return at < CLIP ? motion.name().toLowerCase().replace('_', '-') + String.format("-%03d", at) : null;
    }

    boolean done() {
        return frame >= Motion.values().length * (CLIP + REST);
    }

    private void start(Motion motion) {
        switch (motion) {
            case TASKBAR_LEAVE -> hideDesktop.run();
            case TASKBAR_ENTER -> showDesktop.run();
            default -> viewport.run(() -> startInDocument(motion));
        }
    }

    /** The pointer to {@code (x, y)} in the document's space, in the pixels the input layer speaks. */
    private void point(float x, float y) {
        float zoom = desktop.document().styles().layoutZoom();
        desktop.document().input().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(x * zoom), Math.round(y * zoom),
                0, 0, -1, false, 0f, -1L));
    }

    private void startInDocument(Motion motion) {
        switch (motion) {
            case OPEN -> {
                // .motionClips.window=<title> flies a window already open instead, from its minimise on
                String title = System.getProperty("crystalgui.harness.desktop.motionClips.window");
                if (title != null) {
                    for (WindowFrame other : desktop.windowManager().registry().windows()) {
                        if (title.equals(other.getTitle())) window = other;
                    }
                    if (window == null) throw new IllegalStateException("no window titled " + title);
                    return;
                }
                window = new WindowFrame("Motion");
                // Something to see move: an empty window is one dark rectangle
                for (String line : new String[] {"The motion baseline", "Every desktop motion, played once",
                        "Opened, minimised, restored, maximised, snapped and closed"}) {
                    window.content().append(new UIText(line));
                }
                window.resizeTo(640, 420);
                window.moveTo(360, 220);
                desktop.addWindow(window);
            }
            case MINIMISE -> window.minimize();
            case RESTORE -> window.show(true);
            // As a launch ends: its window takes the starter's place, and the mark leaves over it
            case LOADING_LEAVE -> desktop.endLoadingWindow(GameGallery.KIND, desktop.addWindow(new WindowFrame("Game Gallery")));
            case MAXIMISE -> window.maximize();
            case UNMAXIMISE -> window.restore();
            case SNAP_SHOW -> desktop.snapPreview().show(SnapZones.Zone.LEFT, window);
            case SNAP_HIDE -> desktop.snapPreview().hide();
            // The pointer rests on the window's taskbar button: its preview rises after the hover's wait
            case PREVIEW_HOVER -> {
                Box entry = desktop.taskbar() == null ? null : desktop.taskbar().entryFor(window).box();
                if (entry != null) point(entry.worldX() + entry.width() / 2f, entry.worldY() + entry.height() / 2f);
            }
            // And leaves it for the corner: the preview goes after its grace
            case PREVIEW_HIDE, PREVIEW_NEXT_HIDE -> point(4f, 4f);
            // Then another window's button: its preview rises over that button, not where the last one was
            case PREVIEW_NEXT -> {
                Box entry = null;
                for (WindowFrame other : desktop.windowManager().registry().windows()) {
                    if (other != window && desktop.taskbar() != null && desktop.taskbar().entryFor(other) != null) {
                        entry = desktop.taskbar().entryFor(other).box();
                        if (entry != null) break;
                    }
                }
                if (entry != null) point(entry.worldX() + entry.width() / 2f, entry.worldY() + entry.height() / 2f);
            }
            case CLOSE -> window.requestClose();
            case LOADING -> desktop.openLoadingWindow(GameGallery.KIND);
            default -> { }
        }
    }
}
