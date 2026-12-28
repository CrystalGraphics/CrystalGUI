package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.manager.SessionRecord;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.style.animation.CompositorAnimation;
import com.crystalgui.style.property.StylePropertyRegistry;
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

    /** The launcher hangs off Start, which a click on an empty part of it is not on. */
    @Test
    public void anEmptyPartClosesNothingItIsIn() {
        desktop.launcherPins().group("test:beta", "test:alpha");
        settle();
        click(launcher.pinnedArea(), 0.95f, 0.1f);
        assertTrue("a click beside the heading closed the launcher", launcher.isOpen());
        String key = desktop.launcherPins().groups().get(0).key();
        launcher.openGroup(key, false);
        settle();
        click(launcher.groupPanel(), 0.9f, 0.9f);
        assertTrue("a click on the group's empty part closed the launcher", launcher.isOpen());
        assertTrue("a click on the group's empty part closed it", launcher.groupPanel().isOpen());
        click(launcher.page(), 0.98f, 0.98f);
        assertFalse("a click beside the group left it open", launcher.groupPanel().isOpen());
        assertTrue("a click beside the group closed the launcher", launcher.isOpen());
    }

    private void click(UIElement on, float fx, float fy) {
        int[] at = on(on, fx, fy);
        move(at[0], at[1]);
        frame();
        press(at[0], at[1]);
        frame();
        release(at[0], at[1]);
        settle();
    }

    /** With a fifth application the folder's last place holds the rest: it opens all of them, and one can be pinned from there. */
    @Test
    public void aFolderOpensWhatDoesNotFit() {
        for (String name : new String[] {"Epsilon", "Zeta"}) {
            desktop.applications().install(ApplicationKind.define("test:" + name.toLowerCase()).title(name)
                    .content(app -> new UIElement()).build());
        }
        launcher.refill();
        settle();
        assertNotNull(launcher.rowOf(desktop.applications().byId("test:alpha")));
        assertEquals("the rest is drawn as well", null, launcher.rowOf(desktop.applications().byId("test:zeta")));
        int[] at = on(launcher.folder("Other"), 0.5f, 0.5f);
        move(at[0], at[1]);
        frame();
        press(at[0], at[1]);
        release(at[0], at[1]);
        settle();
        assertTrue("the folder did not open", launcher.groupPanel().isOpen());
        assertEquals(6, launcher.groupPanel().board().tiles().size());
        drag(launcher.groupPanel().board().tile("test:zeta"), launcher.pinnedArea(), 0.95f, 0.6f);
        drop(launcher.pinnedArea(), 0.95f, 0.6f);
        assertEquals("alpha beta gamma zeta", board());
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

    /**
     * What was dragged shrinks into the group, or flies home, and stays there until it is hidden: the compositor finishes
     * the flight before the document hears of it, and would draw it whole again where it was let go.
     */
    @Test
    public void theGhostStaysWhereItFlewTo() {
        boolean[] presented = {false};
        document.styleEngine().animations().compositor(() -> presented[0], () -> 1);
        for (boolean joins : new boolean[] {true, false}) {
            UIElement to = joins ? tile("gamma") : launcher.searchField();
            drag(tile(joins ? "alpha" : "beta"), to, 0.5f, 0.35f);
            UIElement carried = null;
            for (UIElement child : launcher.children()) if (child.hasClass(LauncherDrag.GHOST_CLASS)) carried = child.children().get(0);
            assertNotNull("nothing is under the pointer", carried);
            int[] at = on(to, 0.5f, 0.35f);
            presented[0] = true;
            release(at[0], at[1]);
            CompositorAnimation flight = null;
            for (int i = 0; i < 5 && flight == null; i++) {
                frame(0.016f);
                flight = document.styleEngine().animations().promoted(carried);
            }
            assertNotNull("it does not fly", flight);
            // Taken back, it starts now
            presented[0] = false;
            frame(0.016f);
            long over = flight.startNanos() + 10_000_000_000L;
            assertTrue(flight.isFinished(over));
            assertEquals("drawn again where it was let go", joins ? 0f : 0.5f, flight.opacityAt(over), 0.001f);
            settle();
            assertFalse("it is still there", carried.isDisplayed() && carried.box() != null);
        }
        assertEquals("beta (gamma alpha)", board());
        // The next one starts whole
        drag(tile("beta"), launcher.searchField(), 0.5f, 0.35f);
        for (UIElement child : launcher.children()) {
            if (child.hasClass(LauncherDrag.GHOST_CLASS)) {
                assertEquals(1f, child.children().get(0).computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
            }
        }
    }

    /** Letting go after Escape is no click on what was dragged, nor is a right click in the middle a menu. */
    @Test
    public void whatIsCancelledOpensNothing() {
        for (boolean escape : new boolean[] {true, false}) {
            UIElement alpha = tile("alpha");
            int[] home = on(alpha, 0.5f, 0.35f);
            drag(alpha, tile("gamma"), 0.9f, 0.35f);
            if (escape) keyPress(CgKeyCodes.KEY_ESCAPE);
            else press(home[0] + 60, home[1], CgMouseCodes.RIGHT_BUTTON);
            frame();
            assertFalse("it goes on", launcher.hasState(LauncherDrag.DRAGGING_STATE));
            move(home[0], home[1]);
            frame();
            if (!escape) release(home[0], home[1], CgMouseCodes.RIGHT_BUTTON);
            release(home[0], home[1]);
            settle();
            assertEquals("alpha beta gamma", board());
            assertEquals("letting go opened it", 0, opened);
            assertTrue(launcher.isOpen());
        }
    }

    @Test
    public void droppingOnTheTaskbarPinsThere() {
        drag(launcher.rowOf(desktop.applications().byId("test:delta")), desktop.taskbar(), 0.2f, 0.5f);
        assertTrue("the taskbar doesn't show it", desktop.taskbar().hasState(Taskbar.RECEIVING_STATE));
        drop(desktop.taskbar(), 0.2f, 0.5f);
        assertTrue(desktop.pins().ids().contains("test:delta"));
        assertFalse(desktop.taskbar().hasState(Taskbar.RECEIVING_STATE));
        assertEquals("alpha beta gamma", board());
    }

    @Test
    public void aSearchsResultCanBePinned() {
        launcher.search("delta");
        settle();
        drag(launcher.rowOf(desktop.applications().byId("test:delta")), launcher.searchField(), 0.5f, 0.5f);
        drag(launcher.pinnedArea(), 0.95f, 0.6f);
        drop(launcher.pinnedArea(), 0.95f, 0.6f);
        assertEquals("alpha beta gamma delta", board());
    }

    /** With Pinned scrolled out of sight, holding what is dragged at the top brings it back. */
    @Test
    public void theEdgesScroll() {
        for (int i = 0; i < 60; i++) {
            desktop.applications().install(ApplicationKind.define("test:more-" + i).title("More " + i).startFolder("F" + i)
                    .content(app -> new UIElement()).build());
        }
        launcher.refill();
        settle();
        launcher.page().setScroll(0f, 400f);
        settle();
        float from = launcher.page().scrollTop();
        assertTrue("nothing to scroll", from > 100f);
        UIElement seen = null;
        for (int i = 0; i < 60 && seen == null; i++) {
            UIElement each = launcher.rowOf(desktop.applications().byId("test:more-" + i));
            int[] at = on(each, 0.5f, 0.5f);
            if (launcher.page().containsSurfacePoint(at[0], at[1]) && launcher.page().toLocal(at[0], at[1]).y > 200f) seen = each;
        }
        drag(seen, launcher.page(), 0.5f, 0.01f);
        for (int i = 0; i < 200; i++) frame(0.016f);
        assertEquals("it did not scroll to the top", 0f, launcher.page().scrollTop(), 1f);
    }

    /** The launcher going, as when an application starts by itself, leaves nothing in the air. */
    @Test
    public void closingItEndsTheDrag() {
        drag(tile("alpha"), tile("gamma"), 0.9f, 0.35f);
        launcher.hide();
        settle();
        assertFalse(launcher.hasState(LauncherDrag.DRAGGING_STATE));
        assertEquals("alpha beta gamma", board());
    }

    private void drag(UIElement to, float fx, float fy) {
        int[] at = on(to, fx, fy);
        for (int i = 0; i < 4; i++) {
            move(at[0] + i % 2, at[1]);
            frame();
        }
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
