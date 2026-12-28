package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.manager.SessionRecord;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The launcher with a real pointer and keyboard: arranging, grouping, taking out, pinning, and what is saved of it. */
public class LauncherDragTest extends UiDocumentTestBase {

    private final CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
    private Desktop desktop;
    private Launcher launcher;
    private int opened;

    @Before
    public void aLauncherWithThreePinned() {
        Desktop.setAnimationsEnabled(false);
        viewport(1600f, 1200f);
        document.append(new UIElement().layout(l -> l.width(1600).height(1200)));
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        desktop = Desktop.of(document);
        desktop.persistTo(storage, "launcher");
        for (String name : new String[] {"Alpha", "Beta", "Gamma", "Delta"}) {
            desktop.applications().install(ApplicationKind.define("test:" + name.toLowerCase()).title(name).content(app -> {
                opened++;
                return new UIElement();
            }).build());
        }
        desktop.launcherPins().restore(List.of(new LauncherPins.App("test:alpha"), new LauncherPins.App("test:beta"),
                new LauncherPins.App("test:gamma")));
        settle();
        launcher = desktop.taskbar().start().launcher();
        desktop.taskbar().start().toggle();
        settle();
    }

    private void settle() {
        for (int i = 0; i < 8; i++) frame();
        passTime(0.6f);
        for (int i = 0; i < 3; i++) frame();
    }

    private String board() {
        List<String> out = new ArrayList<>();
        for (LauncherPins.Item item : desktop.launcherPins().items()) {
            out.add(item instanceof LauncherPins.Group group ? "(" + String.join(" ", group.apps()) + ")" : item.key());
        }
        return String.join(" ", out).replace("test:", "");
    }

    private int[] on(UIElement element, float fx, float fy) {
        Box box = element.box();
        assertNotNull("not laid out", box);
        return new int[] {Math.round(box.worldX() + box.width() * fx * uiScale()), Math.round(box.worldY() + box.height() * fy * uiScale())};
    }

    private UIElement tile(String name) {
        UIElement tile = launcher.tileOf("test:" + name);
        assertNotNull(name + " is not on the board", tile);
        return tile;
    }

    /** Presses {@code from}, moves over {@code to} in steps as a hand does, and stays there with the button down. */
    private void drag(UIElement from, UIElement to, float fx, float fy) {
        int[] a = on(from, 0.5f, 0.35f), b = on(to, fx, fy);
        move(a[0], a[1]);
        frame();
        press(a[0], a[1]);
        for (int i = 1; i <= 10; i++) {
            move(a[0] + (b[0] - a[0]) * i / 10f, a[1] + (b[1] - a[1]) * i / 10f);
            frame();
        }
        // Where it now is: the others may have made room
        for (int i = 0; i < 3; i++) frame();
    }

    private void drop(UIElement on, float fx, float fy) {
        int[] at = on(on, fx, fy);
        move(at[0], at[1]);
        frame();
        release(at[0], at[1]);
        settle();
    }

    @Test
    public void aClickOnStartLeavesTheKeyboardInTheSearchBox() {
        UIElement start = desktop.taskbar().start();
        for (boolean open : new boolean[] {false, true}) {
            int[] at = on(start, 0.5f, 0.5f);
            move(at[0], at[1]);
            frame();
            press(at[0], at[1]);
            frame();
            release(at[0], at[1]);
            settle();
            assertEquals(open, launcher.isOpen());
        }
        assertEquals(launcher.searchField().field(), document.focus().focused());
    }

    @Test
    public void draggingPastATileMovesIt() {
        UIElement gamma = tile("gamma");
        drag(tile("alpha"), gamma, 0.9f, 0.35f);
        int[] at = on(gamma, 0.9f, 0.35f);
        release(at[0], at[1]);
        settle();
        assertEquals("beta gamma alpha", board());
        assertEquals("the drop opened it", 0, opened);
        assertTrue("the drop closed the launcher", launcher.isOpen());
        assertTrue("the board was left with its order written on it", tile("beta").box().x() < tile("alpha").box().x());
    }

    @Test
    public void droppingOnATilesMiddleMakesAGroup() {
        drag(tile("alpha"), tile("gamma"), 0.5f, 0.35f);
        assertTrue("nothing says it would join", tile("gamma").hasState(LauncherTile.JOINING_STATE));
        drop(tile("gamma"), 0.5f, 0.35f);
        assertEquals("beta (gamma alpha)", board());
    }

    @Test
    public void escapePutsItBack() {
        drag(tile("alpha"), tile("gamma"), 0.9f, 0.35f);
        keyPress(CgKeyCodes.KEY_ESCAPE);
        settle();
        assertEquals("alpha beta gamma", board());
        assertTrue("Escape closed the launcher as well", launcher.isOpen());
        assertFalse(launcher.hasState(LauncherDrag.DRAGGING_STATE));
    }

    @Test
    public void anApplicationFromTheListIsPinnedWhereItIsDropped() {
        drag(launcher.rowOf(desktop.applications().byId("test:delta")), tile("alpha"), 0.1f, 0.35f);
        int[] at = on(tile("beta"), 0.1f, 0.35f);
        move(at[0], at[1]);
        frame();
        release(at[0], at[1]);
        settle();
        assertTrue("it is not on the board: " + board(), desktop.launcherPins().isPinned("test:delta"));
        assertEquals(4, desktop.launcherPins().items().size());
    }

    @Test
    public void anApplicationDraggedOutOfAGroupIsBackOnTheBoard() {
        desktop.launcherPins().group("test:gamma", "test:alpha");
        desktop.launcherPins().group(desktop.launcherPins().groups().get(0).key(), "test:delta");
        settle();
        assertEquals("beta (gamma alpha delta)", board());
        launcher.openGroup(desktop.launcherPins().groups().get(0).key(), false);
        settle();
        assertTrue(launcher.groupPanel().isOpen());
        UIElement inside = launcher.groupPanel().board().tile("test:alpha");
        // Past the panel, on the board's empty end
        drag(inside, launcher.pinnedArea(), 0.95f, 0.6f);
        drop(launcher.pinnedArea(), 0.95f, 0.6f);
        assertEquals("beta (gamma delta) alpha", board());
    }

    @Test
    public void aPressOnAGroupOpensItAndEscapeClosesOnlyIt() {
        desktop.launcherPins().group("test:gamma", "test:alpha");
        settle();
        UIElement group = launcher.tileOf(desktop.launcherPins().groups().get(0).key());
        int[] at = on(group, 0.5f, 0.35f);
        click(at[0], at[1]);
        settle();
        assertTrue("a press on the group did not open it", launcher.groupPanel().isOpen());
        keyPress(CgKeyCodes.KEY_ESCAPE);
        settle();
        assertFalse(launcher.groupPanel().isOpen());
        assertTrue("Escape closed the launcher with its group", launcher.isOpen());
    }

    @Test
    public void theArrowsAndEnterOpenAnApplication() {
        assertTrue("the search box has no keyboard", launcher.searchField().field().isFocused());
        keyPress(CgKeyCodes.KEY_DOWN);
        keyPress(CgKeyCodes.KEY_RIGHT);
        frame();
        assertTrue(tile("beta").hasState(LauncherTile.CURRENT_STATE));
        keyPress(CgKeyCodes.KEY_RETURN);
        settle();
        assertEquals(1, opened);
        assertFalse(launcher.isOpen());
    }

    @Test
    public void theArrangementComesBackWithTheDesktop() {
        desktop.launcherPins().group("test:gamma", "test:alpha");
        desktop.launcherPins().rename(desktop.launcherPins().groups().get(0).key(), "Letters");
        String saved = storage.read(SessionRecord.fileNameFor("launcher"));
        desktop.launcherPins().restore(List.of());
        storage.write(SessionRecord.fileNameFor("launcher"), saved);
        desktop.persistTo(storage, "launcher");
        assertEquals("beta (gamma alpha)", board());
        assertEquals("Letters", desktop.launcherPins().groups().get(0).name());
    }

    @Test
    public void anEmptiedBoardAndOneNeverTouchedAreSavedApart() {
        desktop.launcherPins().restore(List.of());
        desktop.persistTo(storage, "launcher");
        assertTrue("an emptied board came back as one never touched", desktop.launcherPins().isArranged());
        desktop.launcherPins().restore(null);
        desktop.persistTo(storage, "launcher");
        assertFalse("a board never touched came back as the player's", desktop.launcherPins().isArranged());
    }
}
