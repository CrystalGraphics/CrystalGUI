package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.surface.EdgePan;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Dragging in the launcher, as Windows' Start and a phone's home screen do it: the icon comes off under the pointer, the
 * board makes room where it would go, and an application held over another shows the group the two would make.
 *
 * <ul>
 *   <li>From the board: moves it, or joins it to what it is dropped on.</li>
 *   <li>From the open group: moves it inside, or takes it out when it is dropped past the group's panel.</li>
 *   <li>From All apps: pins it where it is dropped, or moves it to the folder it is dropped on.</li>
 *   <li>Dropped anywhere else, or with Escape: it goes back.</li>
 * </ul>
 */
final class LauncherDrag {

    static final String GHOST_CLASS = "launcher-ghost";
    /** On the launcher while something is dragged. */
    static final String DRAGGING_STATE = "dragging";
    /** On the group's panel while its application is held outside it. */
    static final String LEAVING_STATE = "leaving";

    private final Launcher launcher;
    /** How far from an edge scrolling starts. */
    private static final float EDGE = 40f;

    /** In the top layer, so the group's panel is under it too. */
    private final Popover ghost = new Popover().setMode(Popover.Mode.MANUAL);
    private final LauncherTile carried = new LauncherTile(LauncherTile.TILE_CLASS);

    @Nullable
    private LauncherTile source;
    /** Whether {@link #source} is one of the open group's, and one of All apps'. */
    private boolean fromGroup, fromAllApps;
    private boolean live, swallow;
    /** Where on the ghost the pointer holds it, in the launcher's pixels. */
    private float grabX, grabY;
    @Nullable
    private LauncherBoard over;
    /** The folder of All apps it would move to. */
    @Nullable
    private LauncherFolder into;
    /** The ghost on its way to where it ends, which it stays at until the next drag. */
    @Nullable
    private Animation flight;
    /** The gesture, from the press on. */
    @Nullable
    private Drag gesture;
    /** The taskbar, while letting go would pin there. */
    @Nullable
    private Taskbar receiving;
    private final FrameScheduler.StoppingHook followHook = (delta, self) -> {
        if (live) {
            scrollAtEdges(delta);
            follow();
        } else self.disconnect();
    };

    LauncherDrag(Launcher launcher) {
        this.launcher = launcher;
        ghost.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        ghost.addClass(GHOST_CLASS);
        ghost.restoresFocus(false);
        ghost.setHitTest(false);
        ghost.append(carried);
        launcher.append(ghost);
    }

    /** Starts the gesture on a left press; one that never moves past the threshold stays a click. */
    void press(LauncherTile pressed, float surfaceX, float surfaceY) {
        swallow = false;
        if (live || pressed.box() == null) return;
        source = pressed;
        gesture = Drag.start(pressed, surfaceX, surfaceY, CgMouseCodes.LEFT_BUTTON, pressed, Drag.DEFAULT_THRESHOLD_PX, new Drag.Listener() {
            @Override
            public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                if (!live) begin(startX, startY);
            }

            @Override
            public void onDragEnd(float x, float y) {
                if (live) drop();
            }

            @Override
            public void onDragCancel() {
                if (live) goBack();
            }
        }).follows(ghost);
    }

    /** Puts back what is being dragged, as Escape does. */
    void cancel() {
        if (gesture != null) gesture.cancel();
        gesture = null;
    }

    /** True once, for the release of a press that became a drag. */
    boolean swallowClick() {
        boolean was = swallow;
        swallow = false;
        return was;
    }

    private void begin(float startX, float startY) {
        UIDocument document = launcher.document();
        if (document == null || source == null) return;
        live = true;
        swallow = true;
        fromGroup = launcher.groupPanel().contains(source);
        fromAllApps = launcher.isInAllApps(source);
        if (flight != null) flight.cancel();
        flight = null;
        ApplicationKind kind = source.kind();
        if (kind != null) carried.show(kind, false);
        else carried.show(source.group(), launcher.installed(source.group()));
        // A row is held by its icon, a tile where it was pressed
        boolean tile = source.hasClass(LauncherTile.TILE_CLASS);
        grabX = tile ? startX : Launcher.TILE_WIDTH / 2f;
        grabY = tile ? startY : Launcher.TILE_ICON_MIDDLE;
        launcher.setState(DRAGGING_STATE, true);
        Vector2f at = ghostAt();
        ghost.showAt(at.x, at.y, null);
        document.scheduler().everyIfAbsent(launcher, followHook);
        follow();
    }

    private void follow() {
        ReadOnlyVec2f pointer = pointer();
        if (pointer == null || source == null) return;
        Vector2f at = ghostAt();
        ghost.moveTo(at.x, at.y);
        LauncherGroupPanel panel = launcher.groupPanel();
        boolean inGroup = fromGroup && panel.isOpen() && panel.containsSurfacePoint(pointer.x(), pointer.y());
        if (fromGroup) panel.setState(LEAVING_STATE, !inGroup);
        // A folder's order is its own: let go over it, what was dragged goes back
        LauncherBoard now = inGroup ? panel.isFolder() ? null : panel.board()
                : launcher.pinnedArea().containsSurfacePoint(pointer.x(), pointer.y()) ? launcher.board() : null;
        if (now != over) {
            if (over != null) over.release();
            over = now;
            if (now != null) now.hold(source.key());
        }
        if (now != null) now.dragOver(pointer.x(), pointer.y(), source.group() != null);
        LauncherFolder folder = now != null || inGroup || !fromAllApps || source.kind() == null ? null
                : launcher.folderAt(pointer.x(), pointer.y());
        into(folder != null && folder.title().equals(launcher.folders().folderOf(source.kind())) ? null : folder);
        Taskbar taskbar = launcher.desktop() == null ? null : launcher.desktop().taskbar();
        ApplicationKind kind = source.kind();
        receive(now == null && !inGroup && taskbar != null && kind != null && kind.isPinnable()
                && !launcher.desktop().pins().isPinned(kind)
                && taskbar.containsSurfacePoint(pointer.x(), pointer.y()) ? taskbar : null);
    }

    private void into(@Nullable LauncherFolder folder) {
        if (into == folder) return;
        if (into != null) into.setState(LauncherTile.JOINING_STATE, false);
        into = folder;
        if (folder != null) folder.setState(LauncherTile.JOINING_STATE, true);
    }

    private void receive(@Nullable Taskbar taskbar) {
        if (receiving == taskbar) return;
        if (receiving != null) receiving.setState(Taskbar.RECEIVING_STATE, false);
        receiving = taskbar;
        if (taskbar != null) taskbar.setState(Taskbar.RECEIVING_STATE, true);
    }

    /** Held at the top or the bottom of what scrolls, or past it, it scrolls: Pinned may be out of sight. */
    private void scrollAtEdges(float delta) {
        ReadOnlyVec2f pointer = pointer();
        if (pointer == null) return;
        LauncherGroupPanel panel = launcher.groupPanel();
        boolean inGroup = fromGroup && panel.isOpen() && panel.containsSurfacePoint(pointer.x(), pointer.y());
        ScrollerView page = inGroup ? panel.page() : launcher.page();
        // Past the launcher's foot is the taskbar, which it may be on its way to
        if (page.box() == null || !inGroup && !launcher.containsSurfacePoint(pointer.x(), pointer.y())) return;
        float y = page.toLocal(pointer.x(), pointer.y()).y;
        float step = EdgePan.step(0f, y, 0f, page.box().height(), EDGE)[1] * delta * 30f;
        if (step == 0f) return;
        page.setScrollOffsets(page.scrollLeft(), Math.max(0f, Math.min(page.scrollTop() - step, page.box().maxScrollTop())));
    }

    private void drop() {
        follow();
        if (receiving != null && source != null) {
            ApplicationKind pinned = source.kind();
            ghost.hide();
            end();
            launcher.desktop().pins().pin(pinned);
            return;
        }
        if (into != null && source != null) {
            ApplicationKind moved = source.kind();
            String folder = into.title();
            if (fromGroup) launcher.groupPanel().hide();
            end();
            launcher.folders().move(moved, folder);
            landIn(folder, moved);
            return;
        }
        if (over == null || source == null) {
            goBack();
            return;
        }
        String key = source.key();
        LauncherTile target = over.joining();
        String before = over.heldBefore();
        LauncherBoard board = over;
        LauncherPins pins = launcher.pins();
        // Taken out of it: what matters now is where it went
        if (fromGroup && board == launcher.board()) launcher.groupPanel().hide();
        if (target != null) {
            String joined = target.key();
            end();
            pins.group(joined, key);
            sinkInto(pins.groupOf(key));
            return;
        }
        Box drawn = carried.box();
        if (drawn != null) board.land(key, drawn.worldX(), drawn.worldY());
        ghost.hide();
        end();
        if (board == launcher.board()) pins.place(key, before);
        else pins.placeInGroup(key, before);
        // Put back where it was, nothing was written and nothing redrawn
        launcher.refreshBoards();
    }

    /** Nothing changes: it goes back to where it came from. */
    private void goBack() {
        LauncherTile from = source;
        end();
        Box home = from == null ? null : from.face().box();
        if (home == null) ghost.hide();
        else flyTo(home, "1", "0.5");
    }

    /** It shrinks into the group it joined, once that is laid out: the board closed up where it came from. */
    private void sinkInto(@Nullable LauncherPins.Group group) {
        UIDocument document = launcher.document();
        if (document == null || group == null) {
            ghost.hide();
            return;
        }
        document.scheduler().afterLayout(launcher, (delta, self) -> {
            self.disconnect();
            LauncherTile tile = launcher.board().tile(group.key());
            if (tile == null || tile.face().box() == null) ghost.hide();
            else flyTo(tile.face().box(), "0.4", "0");
        });
    }

    /** It settles on its icon in the folder it moved to, or shrinks into the rest of it. */
    private void landIn(String folder, ApplicationKind moved) {
        UIDocument document = launcher.document();
        if (document == null) {
            ghost.hide();
            return;
        }
        document.scheduler().afterLayout(launcher, (delta, self) -> {
            self.disconnect();
            boolean shown = launcher.rowOf(moved) != null;
            LauncherTile tile = (LauncherTile) (shown ? launcher.rowOf(moved) : launcher.folder(folder));
            if (tile == null || tile.face().box() == null) ghost.hide();
            else flyTo(tile.face().box(), shown ? "1" : "0.4", shown ? "0.5" : "0");
        });
    }

    private void flyTo(Box place, String scale, String opacity) {
        Box icon = carried.face().box();
        Box root = launcher.document() == null ? null : launcher.document().box();
        if (icon == null || root == null) {
            ghost.hide();
            return;
        }
        Vector2f to = new Vector2f(Box.centreIn(place, root)), at = Box.centreIn(icon, root);
        // Held at its end: the compositor gets there before the document can hide it, and would draw it where it was let go
        flight = carried.animate(Arrays.asList(
                        Keyframe.at(0).set("translate", "0px 0px").set("scale", "1").set("opacity", "1"),
                        Keyframe.at(1).set("translate", (to.x - at.x) + "px " + (to.y - at.y) + "px").set("scale", scale)
                                .set("opacity", opacity)),
                EffectTiming.of(carried, "--motion-leave", "200ms ease-out").fill(EffectTiming.Fill.FORWARDS));
        flight.finished().thenRun(() -> {
            if (!live) ghost.hide();
        });
    }

    private void end() {
        live = false;
        gesture = null;
        receive(null);
        into(null);
        if (over != null) over.release();
        over = null;
        source = null;
        launcher.setState(DRAGGING_STATE, false);
        launcher.groupPanel().setState(LEAVING_STATE, false);
        launcher.focusSearch();
    }

    /** Where the ghost's corner goes, in the document's pixels. */
    private Vector2f ghostAt() {
        ReadOnlyVec2f pointer = pointer();
        UIDocument document = launcher.document();
        if (pointer == null || document == null) return new Vector2f();
        Vector2f at = new Vector2f(document.toLocal(pointer.x(), pointer.y()));
        return at.sub(grabX, grabY);
    }

    @Nullable
    private ReadOnlyVec2f pointer() {
        UIDocument document = launcher.document();
        return document == null ? null : document.input().pointer();
    }
}
