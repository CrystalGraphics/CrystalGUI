package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.motion.SlotSlides;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.FrameScheduler;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A grid of tiles the player arranges: the launcher's pins, or the applications of the open group.
 *
 * <p>While something is dragged over it the others make room, by CSS's {@code order}, so nothing is taken out of the tree
 * under the drag. What is written down is {@link LauncherPins}', at the drop.</p>
 */
final class LauncherBoard extends UIElement {

    static final String CLASS = "launcher-board";

    /** How much of a tile, from each side, is <em>beside it</em>. Between them a dragged application would join it. */
    private static final float EDGE = 0.25f;

    private final Consumer<LauncherTile> wire;
    private final boolean joins;
    private final Map<String, LauncherTile> tiles = new HashMap<>();
    private final SlotSlides slides = new SlotSlides();
    private final FrameScheduler.StoppingHook slideHook = this::slideIntoPlace;

    /** What is drawn, in the order it is drawn. */
    private final List<LauncherTile> order = new ArrayList<>();
    /** The dragged thing's place here, null while nothing is dragged over this. */
    @Nullable
    private LauncherTile held;
    /** Whether {@link #held} was made for the drag: the thing itself is somewhere else. */
    private boolean borrowed;
    @Nullable
    private LauncherTile joining;
    /** A drop, drawn from where it was let go: its key and that place on the surface. */
    @Nullable
    private String landing;
    private float landingX, landingY;

    /**
     * @param wire  gives each new tile its click, menu and drag
     * @param joins whether an application dropped on a tile makes a group with it
     */
    LauncherBoard(boolean joins, Consumer<LauncherTile> wire) {
        this.wire = wire;
        this.joins = joins;
        addClass(CLASS);
    }

    /** Shows {@code items}, leaving out what is not installed. A tile whose item is still here stays the same element. */
    void show(List<? extends LauncherPins.Item> items, ApplicationRegistry applications) {
        boolean seen = box() != null;
        if (seen) slides.follow(order, held);
        release();
        Map<String, LauncherTile> before = new HashMap<>(tiles);
        tiles.clear();
        order.clear();
        for (LauncherPins.Item item : items) {
            List<ApplicationKind> apps = new ArrayList<>();
            if (item instanceof LauncherPins.Group group) {
                for (String id : group.apps()) if (applications.byId(id) != null) apps.add(applications.byId(id));
            } else if (applications.byId(item.key()) != null) apps.add(applications.byId(item.key()));
            // Not installed. An empty group is the player's, waiting to be filled
            if (apps.isEmpty() && !(item instanceof LauncherPins.Group group && group.apps().isEmpty())) continue;
            LauncherTile tile = before.remove(item.key());
            if (tile == null) {
                tile = new LauncherTile(LauncherTile.TILE_CLASS);
                wire.accept(tile);
                // The one being dropped is already on screen, under the pointer
                if (seen && !item.key().equals(landing)) arrive(tile);
            }
            if (item instanceof LauncherPins.Group group) tile.show(group, apps);
            else tile.show(apps.get(0), !applications.running(apps.get(0)).isEmpty());
            tiles.put(item.key(), tile);
            order.add(tile);
        }
        for (LauncherTile gone : before.values()) gone.removeSelf();
        for (int i = 0; i < order.size(); i++) {
            if (i >= children().size() || children().get(i) != order.get(i)) order.get(i).moveTo(this, i);
        }
        if (seen) keepSliding();
    }

    /** Pinned or grouped while the launcher is open: it grows into its place. */
    static void arrive(UIElement tile) {
        tile.animate(Arrays.asList(Keyframe.at(0).set("scale", "0.6").set("opacity", "0"),
                Keyframe.at(1).set("scale", "1").set("opacity", "1")), EffectTiming.of(tile, "--motion-move", "300ms ease-out"));
    }

    /** What is drawn, in order. */
    List<LauncherTile> tiles() {
        return order;
    }

    @Nullable
    LauncherTile tile(String key) {
        return tiles.get(key);
    }

    // ── While something is dragged over it ──────────────────────────────────────────────────────────

    /** Makes a place for {@code key}: its own tile's when it is on this board, else a new one at the end. */
    void hold(String key) {
        if (held != null) return;
        slides.follow(order, null);
        LauncherTile own = tiles.get(key);
        borrowed = own == null;
        held = own != null ? own : new LauncherTile(LauncherTile.TILE_CLASS);
        if (borrowed) {
            order.add(held);
            append(held);
        }
        held.setState(LauncherTile.HELD_STATE, true);
        keepSliding();
    }

    /** Puts everything back as {@link #show} left it. */
    void release() {
        if (held == null) return;
        join(null);
        held.setState(LauncherTile.HELD_STATE, false);
        order.remove(held);
        if (borrowed) held.removeSelf();
        held = null;
        order.clear();
        for (UIElement child : children()) order.add((LauncherTile) child);
        writeOrder(false);
    }

    /** Moves the place, or picks what would be joined, for a pointer at a point on the surface. */
    void dragOver(float surfaceX, float surfaceY, boolean group) {
        if (held == null) return;
        LauncherTile over = null;
        float along = 0f;
        for (LauncherTile tile : order) {
            Box box = tile.box();
            if (tile == held || box == null || !tile.containsSurfacePoint(surfaceX, surfaceY)) continue;
            over = tile;
            along = tile.toLocal(surfaceX, surfaceY).x / box.width();
        }
        if (over == null) {
            join(null);
            if (isPastTheLast(surfaceX, surfaceY)) placeHeld(order.size() - 1);
            return;
        }
        if (joins && !group && along > EDGE && along < 1f - EDGE) {
            join(over);
            return;
        }
        join(null);
        int at = order.indexOf(over), from = order.indexOf(held);
        // Beside it on the near side is where the place already is, or one step from it
        int to = along <= EDGE ? at : at + 1;
        placeHeld(from < to ? to - 1 : to);
    }

    /** What the dragged application would join, or null. */
    @Nullable
    LauncherTile joining() {
        return joining;
    }

    /** What follows the place, or null at the end: where a drop goes. */
    @Nullable
    String heldBefore() {
        int next = order.indexOf(held) + 1;
        return next <= 0 || next >= order.size() ? null : order.get(next).key();
    }

    /** Draws {@code key}'s tile from a point on the surface to its place, once it has one. Before {@link #show}. */
    void land(String key, float surfaceX, float surfaceY) {
        landing = key;
        landingX = surfaceX;
        landingY = surfaceY;
        keepSliding();
    }

    private boolean isPastTheLast(float surfaceX, float surfaceY) {
        Box last = null;
        for (LauncherTile tile : order) if (tile != held && tile.box() != null) last = tile.box();
        if (last == null) return true;
        Vector2f at = toLocal(surfaceX, surfaceY);
        return at.y > last.y() + last.height() || at.y > last.y() && at.x > last.x() + last.width();
    }

    private void placeHeld(int index) {
        int from = order.indexOf(held);
        if (from == index) return;
        order.remove(from);
        order.add(index, held);
        writeOrder(true);
        keepSliding();
    }

    private void join(@Nullable LauncherTile target) {
        if (joining == target) return;
        if (joining != null) joining.setState(LauncherTile.JOINING_STATE, false);
        joining = target;
        if (target != null) target.setState(LauncherTile.JOINING_STATE, true);
    }

    private void writeOrder(boolean write) {
        for (int i = 0; i < order.size(); i++) {
            order.get(i).getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.ORDER, write ? i : null);
        }
    }

    // ── Sliding ─────────────────────────────────────────────────────────────────────────────────────

    private void keepSliding() {
        UIDocument document = document();
        if (document != null) document.scheduler().afterLayoutIfAbsent(this, slideHook);
    }

    private int stillFrames;

    private void slideIntoPlace(float delta, Connection self) {
        LauncherTile landed = landing == null ? null : tiles.get(landing);
        slides.follow(order, landed);
        if (landed != null && landed.box() != null) {
            Vector2f at = landed.toLocal(landingX, landingY);
            landed.box().setZIndex(1);
            slides.slide(landed, at.x, at.y);
        }
        landing = null;
        stillFrames = held != null || slides.isPlaying() ? 0 : stillFrames + 1;
        // Where things are has to be known a frame before the first change
        if (stillFrames < 2) return;
        stillFrames = 0;
        slides.forget();
        self.disconnect();
    }
}
