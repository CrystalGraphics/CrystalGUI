package com.crystalgui.gauntlet;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * Vanilla's gestures played on the game screen up, one after another, each checked against what the server answers:
 * the shared runner of the container gauntlets.
 *
 * <pre>{@code
 * GestureScript script = new GestureScript("furnace.", m -> m.type().equals("minecraft:furnace"), this::check);
 * script.add("quickmove", m -> m.slot(0).stack().count() == 8, "8 iron ore in the input",
 *         d -> key(d, CgKeyCodes.KEY_LSHIFT, true), d -> click(d, 30, 0), d -> key(d, CgKeyCodes.KEY_LSHIFT, false));
 * if (script.tick(clock)) next(Phase.DONE);              // each client tick, until every gesture has answered
 * }</pre>
 *
 * <ul>
 *   <li>Each step runs in a frame of its own on the screen's document: a frame's moves reach it as one.</li>
 *   <li>Gestures are {@link #PACE} apart: two presses on one slot within vanilla's 250 ms are a double click.</li>
 *   <li>A gesture the server has not answered in {@link #ANSWER} seconds fails, and the rest are dropped.</li>
 * </ul>
 */
final class GestureScript {

    /** A verdict, as the gauntlet's {@code check}. */
    interface Verdicts {
        void check(String name, boolean ok, String detail);
    }

    private static final double PACE = 0.4, ANSWER = 4;

    /** One gesture: its steps, a frame each, then what the server must answer. */
    private record Gesture(String name, List<Consumer<UIDocument>> steps, Predicate<CgContainers.Menu> done,
                           String expect) {
    }

    private final String prefix;
    private final Predicate<CgContainers.Menu> menu;
    private final Verdicts verdicts;
    private final Deque<Gesture> gestures = new ArrayDeque<>();
    @Nullable
    private Gesture running;
    private String last = "none";
    private int step;
    private long stepShown;
    private double since;
    /** What the pointer was over when the running gesture's key went down; null for a gesture with none. */
    @Nullable
    private volatile String keyedOver;

    /** Checks named {@code prefix + gesture}, each answered by a menu {@code menu} accepts. */
    GestureScript(String prefix, Predicate<CgContainers.Menu> menu, Verdicts verdicts) {
        this.prefix = prefix;
        this.menu = menu;
        this.verdicts = verdicts;
    }

    @SafeVarargs
    final GestureScript add(String name, Predicate<CgContainers.Menu> done, String expect, Consumer<UIDocument>... steps) {
        gestures.add(new Gesture(name, List.of(steps), done, expect));
        return this;
    }

    /** A key over a slot, noting what the pointer was over: a key that did nothing tells a missed hover from a missed key. */
    void keyOver(UIDocument d, int slot, int key) {
        UIElement e = d.getElementById(InventoryScreen.slotId(slot));
        keyedOver = "hovering " + d.input().hoverTarget() + ", slot " + slot + (e != null && e.isHovered() ? "" : " not") + " hovered";
        SlotGestures.tap(d, key);
    }

    /** One client tick at {@code clock} seconds: whether every gesture has answered or failed. */
    boolean tick(double clock) {
        if (running == null) {
            if (clock - since < PACE) return false;
            running = gestures.poll();
            step = 0;
            keyedOver = null;
            if (running == null) return true;
        }
        Gesture g = running;
        if (step < g.steps().size()) {
            // Each step a frame of its own: dispatched in one, shown by the next
            long shown = CgUiScreen.presentedFrames();
            if (step > 0 && shown < stepShown + 2) return false;
            if (!CgUiScreen.runOnScreen(g.steps().get(step))) {
                // Closed, or another screen took its place: a host screen still up tells them apart
                CgContainers.Menu now = CgContainers.menu();
                verdicts.check(prefix + g.name(), false, "our screen is not up after " + last + "; "
                        + (CgScreens.anyOpen() ? "a host screen is up in its place" : "no host screen is up")
                        + ", the menu " + (now == null ? "none" : now.type()));
                gestures.clear();
                running = null;
                return true;
            }
            stepShown = shown;
            step++;
            since = clock;
            return false;
        }
        CgContainers.Menu now = CgContainers.menu();
        if (now != null && menu.test(now) && g.done().test(now)) {
            verdicts.check(prefix + g.name(), true, g.expect());
            last = g.name();
            running = null;
            since = clock;
        } else if (clock - since > ANSWER) {
            verdicts.check(prefix + g.name(), false, "expected " + g.expect() + "; the menu shows "
                    + (now == null ? "none" : SlotGestures.describe(now)) + (keyedOver == null ? "" : "; the key came " + keyedOver));
            gestures.clear();
            running = null;
            return true;
        }
        return false;
    }
}
