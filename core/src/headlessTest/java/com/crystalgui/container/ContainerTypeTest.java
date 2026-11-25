package com.crystalgui.container;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.CgMenus;
import com.crystalgraphics.mc.item.CgItemStack;

/** A type's declaration, layout, default shift-click and open spec, with no game: what both sides compute alike. */
public class ContainerTypeTest {

    private static final AtomicInteger IDS = new AtomicInteger();

    private static String id() {
        return "test:type_" + IDS.incrementAndGet();
    }

    private static ContainerType grinder() {
        return ContainerType.builder(id())
                .group("input", 1).accepts(stack -> !stack.item().equals("minecraft:stone"))
                .group("output", 1).accepts(ContainerType.NOTHING)
                .playerInventory()
                .register();
    }

    @Test
    public void groupsLieInDeclaredOrder() {
        ContainerType.Layout layout = grinder().layout(new int[]{1, 1, 36});
        assertEquals(38, layout.size());
        assertEquals(0, layout.slot("input", 0));
        assertEquals(1, layout.slot("output", 0));
        assertEquals(2, layout.slot(ContainerType.PLAYER, 0));
        assertEquals(37, layout.slot(ContainerType.PLAYER, 35));
        assertEquals(-1, layout.slot("output", 1));
        assertEquals(-1, layout.slot("nothing", 0));
        assertTrue(layout.isIn(1, "output"));
    }

    @Test
    public void thePlayersGroupIsVanillasOrderMainRowsThenHotbar() {
        ContainerType.Layout layout = grinder().layout(new int[]{1, 1, 36});
        assertEquals(9, layout.storageIndex(2));        // the first main slot is the inventory's 9
        assertEquals(35, layout.storageIndex(28));
        assertEquals(0, layout.storageIndex(29));       // the hotbar's first
        assertEquals(8, layout.storageIndex(37));
        assertEquals(0, layout.storageIndex(0));
    }

    @Test
    public void theGroupSizedAtOpenTakesWhatTheOthersLeave() {
        ContainerType pack = ContainerType.builder(id()).group("pack", ContainerType.AT_OPEN).playerInventory().register();
        ContainerType.Layout layout = pack.layout(36 + 18);
        assertEquals(18, layout.count(0));
        assertEquals(18, layout.slot(ContainerType.PLAYER, 0));
        assertNull(pack.layout(35));
        assertNull(grinder().layout(37));
    }

    @Test
    public void aSecondGroupSizedAtOpenOrTwiceNamedIsRefused() {
        try {
            ContainerType.builder(id()).group("a", ContainerType.AT_OPEN).group("b", ContainerType.AT_OPEN);
            fail("two groups sized at open");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("a and b"));
        }
        try {
            ContainerType.builder(id()).group("a", 1).group("a", 2);
            fail("a group twice");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("group a twice"));
        }
    }

    @Test
    public void registeringAnIdTwiceIsRefused() {
        String id = id();
        ContainerType.builder(id).group("a", 1).register();
        try {
            ContainerType.builder(id).group("a", 1).register();
            fail("registered twice");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains(id));
        }
    }

    @Test
    public void aContainersStackGoesToThePlayerFromTheEnd() {
        ContainerType.Layout layout = grinder().layout(new int[]{1, 1, 36});
        assertArrayEquals(new int[]{2, 38, 1}, layout.type().quickMove().targets(layout, 0));
        assertArrayEquals(new int[]{2, 38, 1}, layout.type().quickMove().targets(layout, 1));
    }

    @Test
    public void thePlayersStackGoesToEachGroupThatTakesAnythingInOrder() {
        ContainerType furnace = ContainerType.builder(id()).group("input", 1).group("fuel", 1).group("result", 1)
                .accepts(ContainerType.NOTHING).playerInventory().register();
        ContainerType.Layout layout = furnace.layout(new int[]{1, 1, 1, 36});
        assertArrayEquals(new int[]{0, 1, 0, 1, 2, 0}, furnace.quickMove().targets(layout, 10));
    }

    @Test
    public void withNoPlayersGroupAStackGoesToTheOthers() {
        ContainerType two = ContainerType.builder(id()).group("left", 2).group("right", 2).register();
        ContainerType.Layout layout = two.layout(new int[]{2, 2});
        assertArrayEquals(new int[]{2, 4, 0}, two.quickMove().targets(layout, 0));
    }

    @Test
    public void anAuthorsShiftClickReplacesTheDefault() {
        ContainerType own = ContainerType.builder(id()).group("a", 1).playerInventory()
                .quickMove((layout, slot) -> layout.range("a", false)).register();
        ContainerType.Layout layout = own.layout(new int[]{1, 36});
        assertArrayEquals(new int[]{0, 1, 0}, own.quickMove().targets(layout, 5));
    }

    @Test
    public void theOpenSpecRoundTrips() {
        int[] counts = {1, 54, 36};
        assertArrayEquals(counts, ContainerType.decode(ContainerType.encode(counts)));
        try {
            ContainerType.decode(new byte[]{2, 0, 0});
            fail("an unknown version");
        } catch (IllegalArgumentException expected) {
            assertTrue(expected.getMessage().contains("version 2"));
        }
    }

    @Test
    public void aClientBuildsTheSameSlotsFromTheSpec() {
        ContainerType type = grinder();
        CgMenus.Logic client = CgMenus.type(type.id()).client(ContainerType.encode(new int[]{1, 1, 36}), CgItemStorage.list(41));
        assertEquals(38, client.size());
        assertFalse(client.accepts(0, CgItemStack.of("minecraft:stone", 1)));
        assertTrue(client.accepts(0, CgItemStack.of("minecraft:iron_ore", 1)));
        assertFalse(client.accepts(1, CgItemStack.of("minecraft:iron_ore", 1)));
        assertEquals(9, client.index(2));
    }

    @Test
    public void aWatcherSeesTypesRegisteredBeforeAndAfter() {
        ContainerType before = grinder();
        List<ContainerType> seen = new ArrayList<>();
        ContainerType.watch(seen::add);
        assertTrue(seen.contains(before));
        ContainerType after = grinder();
        assertSame(after, seen.get(seen.size() - 1));
    }

    @Test
    public void aWindowPagesItsBackingStorage() {
        CgItemStorage archive = CgItemStorage.list(60);
        archive.set(27, CgItemStack.of("minecraft:diamond", 1));
        CgItemStorage.Window page = CgItemStorage.window(archive, 27);
        assertTrue(page.get(0).isEmpty());
        page.start(27);
        assertEquals("minecraft:diamond", page.get(0).item());
        page.start(54);
        assertTrue(page.get(10).isEmpty());          // past the backing's end: empty, takes nothing
        page.set(10, CgItemStack.of("minecraft:dirt", 1));
        assertEquals(60, archive.size());
        page.set(0, CgItemStack.of("minecraft:dirt", 1));
        assertEquals("minecraft:dirt", archive.get(54).item());
    }
}
