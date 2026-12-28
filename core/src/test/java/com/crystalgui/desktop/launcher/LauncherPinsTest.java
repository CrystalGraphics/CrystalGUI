package com.crystalgui.desktop.launcher;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** What is pinned in the launcher: each application in one place, groups that come and go with what is in them. */
public class LauncherPinsTest {

    private LauncherPins pins;
    private int changes;

    @Before
    public void aBoardApplicationsAskedFor() {
        pins = new LauncherPins(() -> List.of(new LauncherPins.App("a"), new LauncherPins.App("b"),
                new LauncherPins.Group("tools", "Tools", List.of("x", "y"))));
        pins.onDidChange.connect(() -> changes++);
    }

    /** {@code a b Tools(x y)}. */
    private String board() {
        List<String> out = new ArrayList<>();
        for (LauncherPins.Item item : pins.items()) {
            out.add(item instanceof LauncherPins.Group group ? group.name() + "(" + String.join(" ", group.apps()) + ")" : item.key());
        }
        return String.join(" ", out);
    }

    private String keyOfFirstGroup() {
        return pins.groups().get(0).key();
    }

    @Test
    public void itShowsWhatApplicationsAskForUntilThePlayerChangesSomething() {
        assertEquals("a b Tools(x y)", board());
        assertFalse(pins.isArranged());
        pins.unpin("a");
        assertTrue(pins.isArranged());
        assertEquals("b Tools(x y)", board());
    }

    @Test
    public void anEmptiedBoardStaysEmpty() {
        pins.restore(List.of());
        assertEquals("", board());
        pins.restore(null);
        assertEquals("a b Tools(x y)", board());
    }

    @Test
    public void placingMovesWhatIsThereAndPinsWhatIsNot() {
        pins.place("b", "a");
        assertEquals("b a Tools(x y)", board());
        pins.place("new", "a");
        assertEquals("b new a Tools(x y)", board());
        pins.place("b", null);
        assertEquals("new a Tools(x y) b", board());
        pins.place(keyOfFirstGroup(), "new");
        assertEquals("Tools(x y) new a b", board());
    }

    @Test
    public void anApplicationDroppedOnAnotherMakesAGroupInItsPlace() {
        pins.group("b", "a");
        assertEquals(LauncherPins.NEW_GROUP_NAME + "(b a) Tools(x y)", board());
        pins.group("tools", "z");
        assertEquals(LauncherPins.NEW_GROUP_NAME + "(b a) Tools(x y z)", board());
    }

    @Test
    public void aGroupLeftWithOneApplicationBecomesThatApplication() {
        pins.place("x", "a");
        assertEquals("x a b y", board());
    }

    @Test
    public void movingInsideAGroupStaysInside() {
        pins.placeInGroup("y", "x");
        assertEquals("a b Tools(y x)", board());
        pins.placeInGroup("y", null);
        assertEquals("a b Tools(x y)", board());
    }

    @Test
    public void groupsAreNamedAndTakenApart() {
        pins.rename("tools", "  Measuring ");
        assertEquals("a b Measuring(x y)", board());
        pins.rename("tools", " ");
        assertEquals("a b Measuring(x y)", board());
        pins.ungroup("tools");
        assertEquals("a b x y", board());
    }

    @Test
    public void aNewGroupTakesItsApplicationsPlace() {
        String key = pins.newGroup("a");
        assertEquals(LauncherPins.NEW_GROUP_NAME + "(a) b Tools(x y)", board());
        pins.unpinGroup(key);
        assertEquals("b Tools(x y)", board());
    }

    @Test
    public void nothingIsSaidWhenNothingChanges() {
        pins.pin("x");
        pins.unpin("nowhere");
        pins.place("a", "a");
        assertEquals(0, changes);
        assertFalse(pins.isArranged());
    }
}
