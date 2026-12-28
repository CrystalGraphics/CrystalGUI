package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.widget.overlay.Popover;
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
 *   <li>From the list of every application: pins it where it is dropped.</li>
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
    /** In the top layer, so the group's panel is under it too. */
    private final Popover ghost = new Popover().setMode(Popover.Mode.MANUAL);
    private final LauncherTile carried = new LauncherTile(LauncherTile.TILE_CLASS);

    @Nullable
    private LauncherTile source;
    /** Whether {@link #source} is one of the open group's. */
    private boolean fromGroup;
    private boolean live, swallow;
    /** Where on the ghost the pointer holds it, in the launcher's pixels. */
    private float grabX, grabY;
    @Nullable
    private LauncherBoard over;
    private final FrameScheduler.StoppingHook followHook = (delta, self) -> {
        if (live) follow();
        else self.disconnect();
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
        Drag.start(pressed, surfaceX, surfaceY, CgMouseCodes.LEFT_BUTTON, pressed, Drag.DEFAULT_THRESHOLD_PX, new Drag.Listener() {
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
        LauncherBoard now = inGroup ? panel.board()
                : launcher.pinnedArea().containsSurfacePoint(pointer.x(), pointer.y()) ? launcher.board() : null;
        if (now != over) {
            if (over != null) over.release();
            over = now;
            if (now != null) now.hold(source.key());
        }
        if (now != null) now.dragOver(pointer.x(), pointer.y(), source.group() != null);
    }

    private void drop() {
        follow();
        if (over == null || source == null) {
            goBack();
            return;
        }
        String key = source.key();
        LauncherTile target = over.joining();
        String before = over.heldBefore();
        LauncherBoard board = over;
        LauncherPins pins = launcher.pins();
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

    private void flyTo(Box place, String scale, String opacity) {
        Box icon = carried.face().box();
        Box root = launcher.document() == null ? null : launcher.document().box();
        if (icon == null || root == null) {
            ghost.hide();
            return;
        }
        Vector2f to = new Vector2f(Box.centreIn(place, root)), at = Box.centreIn(icon, root);
        carried.animate(Arrays.asList(
                        Keyframe.at(0).set("translate", "0px 0px").set("scale", "1").set("opacity", "1"),
                        Keyframe.at(1).set("translate", (to.x - at.x) + "px " + (to.y - at.y) + "px").set("scale", scale)
                                .set("opacity", opacity)),
                EffectTiming.of(carried, "--motion-leave", "200ms ease-out")).finished().thenRun(() -> {
            if (!live) ghost.hide();
        });
    }

    private void end() {
        live = false;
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
