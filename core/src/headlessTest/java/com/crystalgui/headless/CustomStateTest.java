package com.crystalgui.headless;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.serialization.style.InlineStyleCodec;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** A state of an element's own, which its class sets and {@code :state()} reads: no document or sheet is needed. */
public class CustomStateTest {

    private static final class Slot extends UIElement {
        void set(String state, boolean on) {
            setState(state, on);
        }
    }

    private final Slot slot = new Slot();

    @Test
    public void aStateIsReadByItsName() {
        Selector locked = Selector.parse(":state(locked)");
        assertFalse(locked.matches(slot));
        slot.set("locked", true);
        assertTrue(slot.hasState("locked"));
        assertTrue(locked.matches(slot));
        assertFalse("only that name", Selector.parse(":state(lock)").matches(slot));
        assertFalse("names keep their capitals", Selector.parse(":state(Locked)").matches(slot));
        assertFalse(Selector.parse(":not(:state(locked))").matches(slot));
        slot.set("locked", false);
        assertFalse(slot.hasState("locked"));
        assertFalse(locked.matches(slot));
    }

    @Test
    public void severalAreOnAtOnce() {
        slot.set("locked", true);
        slot.set("--rare", true);
        assertTrue(Selector.parse(":state(locked):state(--rare)").matches(slot));
        slot.set("locked", false);
        assertTrue(slot.hasState("--rare"));
        assertFalse(slot.hasState("locked"));
    }

    /** A worker may be matching against the set it was given. */
    @Test
    public void aChangeReplacesTheSetAndLeavesTheOldOneAlone() {
        slot.set("locked", true);
        Set<String> before = slot.customStates();
        slot.set("rare", true);
        assertNotSame(before, slot.customStates());
        assertEquals(1, before.size());
        assertThrows(UnsupportedOperationException.class, () -> slot.customStates().add("other"));
    }

    @Test
    public void itHasNothingToDoWithABuiltInOne() {
        slot.set("hover", true);
        assertTrue(Selector.parse(":state(hover)").matches(slot));
        assertFalse(Selector.parse(":hover").matches(slot));
        assertFalse(slot.isHovered());
    }

    @Test
    public void aNameHasToBeOneCssCanRead() {
        for (String name : new String[]{"", " ", ":locked", "a b", "16px", "a=b", "a)", "-", "a\\b", " locked"}) {
            assertThrows("'" + name + "'", IllegalArgumentException.class, () -> slot.set(name, true));
        }
        for (String name : new String[]{"locked", "not-yet", "_a", "--a", "a1"}) {
            slot.set(name, true);
            assertTrue(name, Selector.parse(":state(" + name + ")").matches(slot));
        }
    }

    @Test
    public void itIsNotAClassAnAttributeOrAStyle() {
        slot.set("locked", true);
        assertTrue(slot.classes().isEmpty());
        assertTrue(slot.getId().isEmpty());
        assertEquals(InlineStyleCodec.encode(CgJsonOps.INSTANCE, new Slot()),
                InlineStyleCodec.encode(CgJsonOps.INSTANCE, slot));
    }
}
