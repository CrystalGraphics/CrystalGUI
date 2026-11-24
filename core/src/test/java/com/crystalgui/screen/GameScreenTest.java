package com.crystalgui.screen;

import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.mc.container.Action;
import com.crystalgraphics.mc.container.Capabilities;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.serialization.nbt.CgNbtCompound;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.widget.game.ContainerSlots;
import com.crystalgui.widget.game.ItemSlot;
import com.crystalgui.widget.game.ItemView;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgui.app.screens.ScreenExample;
import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * A game screen of ours over the game: its own document filling the window, one at a time, closed by Escape or its own
 * keys, dropped with its hooks run, and an error panel instead of a screen that faults. The host's part (the engine's
 * screen, the Escape it hands back) is {@code CgScreens}', so these call the owner's callbacks as the host does.
 */
public class GameScreenTest {

    @Before
    public void inline() {
        System.setProperty("crystalgui.ui.async", "false");
        CgUiScreen.install();
        CgUiScreen.shown();
        CgUiScreen.hidden();
    }

    @After
    public void tearDown() {
        CgUiScreen.dispose();
        System.clearProperty("crystalgui.ui.async");
    }

    private static GameScreen up(ScreenKind kind) {
        GameScreen screen = new GameScreen(kind);
        screen.owner().shown();
        return screen;
    }

    /** The kind's builder fills a root that is the window's size, and the mode is the screen's until it is hidden. */
    @Test
    public void aScreenFillsTheWindowAndTheModeFollowsIt() {
        AtomicInteger closed = new AtomicInteger();
        UIElement[] filled = new UIElement[1];
        GameScreen screen = up(ScreenKind.of("test:settings", context -> {
            filled[0] = new UIElement();
            context.root().append(filled[0]);
            context.onClosed(closed::incrementAndGet);
        }));

        assertEquals(CgUiScreen.Mode.GAME_SCREEN, CgUiScreen.mode());
        assertEquals("test:settings", CgUiScreen.screen().id());
        assertNotNull(filled[0]);
        screen.viewport().document().update(800f, 600f);
        UIElement root = screen.viewport().document().children().get(0);
        assertEquals(800f, root.box().width(), 0.5f);
        assertEquals(600f, root.box().height(), 0.5f);

        screen.owner().hidden();

        assertEquals("the kind's close hook ran on the way out", 1, closed.get());
        assertNull(CgUiScreen.screen());
        assertFalse(CgUiScreen.mode() == CgUiScreen.Mode.GAME_SCREEN);
    }

    /** The kind says whether the game stops under it, and the host reads it from the owner. */
    @Test
    public void theKindDecidesWhetherTheGamePauses() {
        ScreenKind kind = ScreenKind.of("test:pause", context -> { });
        GameScreen running = up(kind);
        assertFalse(running.owner().pausesGame());
        assertTrue("it dims, so it covers the HUD", running.owner().hidesHud());
        running.owner().hidden();

        GameScreen paused = up(kind.pausesGame(true).background(ScreenKind.Background.NONE));
        assertTrue(paused.owner().pausesGame());
        assertFalse(paused.owner().hidesHud());
        paused.owner().hidden();
    }

    /** Its keys close it while nothing is typed; a content that closes itself asks the same way, from any thread. */
    @Test
    public void closingKeysAndTheContextAskForAClose() {
        ScreenContext[] made = new ScreenContext[1];
        GameScreen screen = up(ScreenKind.of("test:keys", context -> made[0] = context).closedBy(CgKeyCodes.KEY_O));

        assertTrue(screen.kind().closesOn(CgKeyCodes.KEY_O));
        assertFalse(screen.kind().closesOn(CgKeyCodes.KEY_P));
        assertFalse(screen.takeCloseRequest());
        made[0].close();
        assertTrue(screen.takeCloseRequest());
        assertFalse("asked once, taken once", screen.takeCloseRequest());
        screen.owner().hidden();
    }

    /** One at a time: the second takes the first's place, and the first is dropped with its hooks run. */
    @Test
    public void aSecondScreenReplacesTheFirst() {
        AtomicInteger closed = new AtomicInteger();
        GameScreen first = up(ScreenKind.of("test:first", context -> context.onClosed(closed::incrementAndGet)));
        GameScreen second = up(ScreenKind.of("test:second", context -> { }));
        // The host hides the one it replaces as the new one's init runs.
        first.owner().hidden();

        assertEquals(1, closed.get());
        assertSame("the replaced one's hide must not take the new one with it", second.kind(), CgUiScreen.screen());
        assertEquals(CgUiScreen.Mode.GAME_SCREEN, CgUiScreen.mode());
        second.owner().hidden();
    }

    /** A builder that throws leaves an error panel and the game running; the panel's Close asks to close. */
    @Test
    public void aScreenThatFaultsShowsOurErrorPanel() {
        GameScreen screen = up(ScreenKind.of("test:broken", context -> {
            context.root().append(new UIElement());
            throw new IllegalStateException("no inventory");
        }));

        assertNotNull(screen.fault());
        UIElement root = screen.viewport().document().children().get(0);
        assertEquals("the half-built content is gone, the panel is all there is", 1, root.childCount());
        assertTrue(root.children().get(0).children().get(0).hasClass(GameScreen.FAULT_CLASS));
        screen.viewport().document().update(800f, 600f);
        assertEquals("the screen carries on", CgUiScreen.Mode.GAME_SCREEN, CgUiScreen.mode());
        screen.owner().hidden();
    }

    /** What pins on the desktop stays pinned under the screen: it is the desktop's arm that draws over it. */
    @Test
    public void aPinnedWindowIsStillThereBehindAScreen() {
        CgUiScreen.desktop().addWindow(new WindowFrame("Pinned")).setPinned(true);
        GameScreen screen = up(ScreenKind.of("test:over", context -> { }));

        assertEquals(CgUiScreen.Mode.GAME_SCREEN, CgUiScreen.mode());
        assertTrue(CgUiScreen.desktop().windowManager().hasPinnedWindows());
        screen.owner().hidden();
    }

    /** The inventory has a slot for each of vanilla's 46 menu slots, by id, laid out in vanilla's units at the game's GUI scale. */
    @Test
    public void theInventoryHasEverySlotOfTheMenuAtTheGamesScale() {
        CgStageHost.frame(CgRenderStage.HUD).guiScale(3f);
        try {
            GameScreen screen = up(InventoryScreen.SCREEN);
            screen.hostFrame();

            assertNull(screen.fault());
            var document = screen.viewport().document();
            for (int i = 0; i < 46; i++) {
                assertTrue("slot " + i, document.getElementById(InventoryScreen.slotId(i)) instanceof ItemSlot);
            }
            assertNull(document.getElementById(InventoryScreen.slotId(46)));
            assertEquals("the game's GUI scale", 3f, document.styles().layoutZoom(), 0f);
            document.update(1280f * 3f, 720f * 3f);
            UIElement first = document.getElementById(InventoryScreen.slotId(9));
            assertEquals("16 units", 16f, first.box().width(), 0.5f);
            assertEquals("8 units in", 8f, first.box().x(), 0.5f);
            assertEquals("84 units down", 84f, first.box().y(), 0.5f);
            UIElement panel = (UIElement) first.parent();
            assertEquals(176f, panel.box().width(), 0.5f);
            assertEquals("three device pixels a unit", 3f, panel.box().zoom(), 0f);
            screen.owner().hidden();
        } finally {
            CgStageHost.frame(CgRenderStage.HUD).guiScale(1f);
        }
    }

    /** The player's menu as the game would answer it: 46 slots, a stack of stone in the first of the hotbar, coal carried. */
    private static CgContainers.Host menuHost(int windowId, String type, List<int[]> clicks) {
        return new CgContainers.Host() {
            @Override public boolean present() { return true; }
            @Override public int id() { return windowId; }
            @Override public String type() { return type; }
            @Override public String title() { return ""; }
            @Override public int size() { return 46; }
            @Override public CgContainers.Layout layout(int slot) {
                return new CgContainers.Layout(0, slot, 0, 0, SlotKind.CONTAINER, 64, null);
            }
            @Override public int stamp(int slot) { return stack(slot).hashCode(); }
            @Override public CgItemStack stack(int slot) {
                return slot == 36 ? CgItemStack.of("minecraft:stone", 16) : CgItemStack.EMPTY;
            }
            @Override public boolean canTake(int slot) { return true; }
            @Override public int carriedStamp() { return carried().hashCode(); }
            @Override public CgItemStack carried() { return CgItemStack.of("minecraft:coal", 2); }
            @Override public boolean mayPlace(int slot, CgItemStack stack) { return true; }
            @Override public CgNbtCompound state() { return new CgNbtCompound(); }
            @Override public boolean act(int id, Action action) {
                Action.Click click = (Action.Click) action;
                clicks.add(new int[]{id, click.slot(), click.button(), click.type().ordinal()});
                return true;
            }
            @Override public Capabilities capabilities() { return Capabilities.NONE; }
        };
    }

    /** What the game holds shows in the slots, and a press on one is clicked into the game against the menu shown. */
    @Test
    public void theInventoryShowsTheMenuAndClicksIntoIt() {
        List<int[]> clicks = new ArrayList<>();
        CgPlatform.provide(CgContainers.HOST, menuHost(0, CgContainers.Menu.PLAYER, clicks));
        try {
            GameScreen screen = up(InventoryScreen.SCREEN);
            screen.hostFrame();
            var document = screen.viewport().document();

            ItemSlot stone = (ItemSlot) document.getElementById(InventoryScreen.slotId(36));
            assertEquals(CgItemStack.of("minecraft:stone", 16), stone.shown());
            assertTrue(((ItemSlot) document.getElementById(InventoryScreen.slotId(37))).isBlank());
            ItemView carried = (ItemView) document.querySelector("." + ContainerSlots.CARRIED_CLASS);
            assertEquals("the pointer carries coal", CgItemStack.of("minecraft:coal", 2), carried.shown());

            ReadOnlyVec2f at = new ReadOnlyVec2f(new Vector2f());
            document.input().send(stone, new MouseEvent.Down(stone, at, 0, 1));
            assertEquals("the cursor carries coal: a press only starts a drag", 0, clicks.size());
            document.input().send(stone, new MouseEvent.Up(stone, at, 0, 1, true));

            assertEquals(1, clicks.size());
            assertArrayEquals(new int[]{0, 36, 0, ClickType.PICKUP.ordinal()}, clicks.get(0));
            screen.owner().hidden();
        } finally {
            CgPlatform.provide(CgContainers.HOST, null);
        }
    }

    /** A container the server opens is another screen's: the inventory asks to close. */
    @Test
    public void theInventoryClosesWhenAContainerOpensOverIt() {
        CgPlatform.provide(CgContainers.HOST, menuHost(7, "minecraft:furnace", new ArrayList<>()));
        try {
            GameScreen screen = up(InventoryScreen.SCREEN);
            screen.hostFrame();
            assertTrue(screen.takeCloseRequest());
            screen.owner().hidden();
        } finally {
            CgPlatform.provide(CgContainers.HOST, null);
        }
    }

    /** The worked example builds a panel and its Close button asks the screen to close. */
    @Test
    public void theExampleScreenBuildsAndItsCloseButtonCloses() {
        GameScreen screen = up(ScreenExample.SCREEN);

        assertNull(screen.fault());
        UIElement root = screen.viewport().document().children().get(0);
        UIElement panel = root.children().get(0);
        Button close = (Button) panel.children().get(2);
        close.onPressed.emit();
        assertTrue(screen.takeCloseRequest());
        screen.owner().hidden();
    }
}
