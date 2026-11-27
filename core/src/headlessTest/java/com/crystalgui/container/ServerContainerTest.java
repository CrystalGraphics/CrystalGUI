package com.crystalgui.container;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.item.CgItemStack;

/** The server's half of an open container, with no game: what it requires to show, and every rule it answers. */
public class ServerContainerTest {

    private static final AtomicInteger IDS = new AtomicInteger();
    private static final Object PLAYER = new Object();

    private static ContainerType machine() {
        return ContainerType.define("test:machine_" + IDS.incrementAndGet())
                .group("input", 2).accepts(stack -> !stack.item().equals("minecraft:stone"))
                .group("output", 1).accepts(ContainerType.NOTHING)
                .build();
    }

    @Test
    public void everyGroupNeedsAStorageBigEnough() {
        ContainerType type = machine();
        try {
            type.open(PLAYER).storage("input", CgItemStorage.list(2)).show("Machine");
            fail("no storage for output");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("group output has no storage"));
        }
        try {
            type.open(PLAYER).storage("input", CgItemStorage.list(1)).storage("output", CgItemStorage.list(1)).show("Machine");
            fail("input's storage too small");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("2 slots over a storage of 1"));
        }
    }

    @Test
    public void theGroupSizedAtOpenNeedsItsCount() {
        ContainerType pack = ContainerType.define("test:pack_" + IDS.incrementAndGet()).group("pack", ContainerType.AT_OPEN).build();
        try {
            pack.open(PLAYER).storage("pack", CgItemStorage.list(9)).show("Pack");
            fail("no count");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("given no count"));
        }
        ServerContainer open = pack.open(PLAYER).storage("pack", CgItemStorage.list(9)).count("pack", 9);
        open.show("Pack");
        assertEquals(9, open.size());
    }

    @Test
    public void withNoHostItBindsButDoesNotOpen() {
        CgItemStorage input = CgItemStorage.list(2), output = CgItemStorage.list(1);
        ServerContainer open = machine().open(PLAYER).storage("input", input).storage("output", output);
        assertFalse(open.show("Machine"));
        assertFalse(open.isOpen());
        assertSame(input, open.storage(1));
        assertSame(output, open.storage(2));
        assertEquals(1, open.index(1));
        assertEquals(0, open.index(2));
        try {
            open.show("Machine");
            fail("shown twice");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("shown twice"));
        }
    }

    @Test
    public void theServersRefusalsComeOnTopOfTheTypes() {
        AtomicBoolean jammed = new AtomicBoolean();
        ServerContainer open = machine().open(PLAYER).storage("input", CgItemStorage.list(2)).storage("output", CgItemStorage.list(1))
                .refuse((slot, stack) -> jammed.get());
        open.show("Machine");
        CgItemStack ore = CgItemStack.of("minecraft:iron_ore", 1);
        assertTrue(open.accepts(0, ore));
        assertFalse(open.accepts(0, CgItemStack.of("minecraft:stone", 1)));
        assertFalse(open.accepts(2, ore));
        jammed.set(true);
        assertFalse(open.accepts(0, ore));
    }

    @Test
    public void clicksAreTheAuthorsValidityAndCloseTheSessions() {
        AtomicBoolean near = new AtomicBoolean(true), closed = new AtomicBoolean();
        ServerContainer open = machine().open(PLAYER).storage("input", CgItemStorage.list(2)).storage("output", CgItemStorage.list(1))
                .onClick((slot, button, kind) -> kind != ClickType.THROW);
        ContainerSessions.open(open, "Machine", near::get, () -> closed.set(true));
        assertFalse("buttons are commands now", open.button(3));
        assertEquals("no data slots: a field of the state", 0, open.dataCount());
        assertTrue(open.click(0, 0, ClickType.PICKUP));
        assertFalse(open.click(0, 0, ClickType.THROW));
        assertTrue(open.stillValid());
        near.set(false);
        assertFalse(open.stillValid());
        open.closed();
        assertTrue(closed.get());
    }
}
