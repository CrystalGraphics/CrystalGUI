package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.manager.SessionRecord;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.overlay.MenuItem;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The folders of the launcher: moved to, made, named and put back from their menus, and what is saved of it. */
public class LauncherFoldersTest extends UiDocumentTestBase {

    private final CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
    private Desktop desktop;
    private Launcher launcher;

    @Before
    public void fourApplicationsInTwoFolders() {
        Desktop.setAnimationsEnabled(false);
        viewport(1600f, 1200f);
        document.append(new UIElement().layout(l -> l.width(1600).height(1200)));
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        desktop = Desktop.of(document);
        desktop.persistTo(storage, "folders");
        for (String name : new String[] {"Alpha", "Beta", "Gamma", "Delta"}) {
            ApplicationKind.Builder kind = ApplicationKind.define("test:" + name.toLowerCase()).title(name).content(app -> new UIElement());
            desktop.applications().install(name.equals("Alpha") ? kind.startFolder("Tools").build() : kind.build());
        }
        desktop.launcherPins().restore(List.of(new LauncherPins.App("test:beta"),
                new LauncherPins.Group("", "Mine", List.of("test:alpha", "test:gamma"))));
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

    private ApplicationKind kind(String name) {
        return desktop.applications().byId("test:" + name);
    }

    private void click(UIElement on, float fx, float fy, int button) {
        Box box = on.box();
        assertNotNull("not laid out", box);
        float x = box.worldX() + box.width() * fx * uiScale(), y = box.worldY() + box.height() * fy * uiScale();
        move(x, y);
        frame();
        press(x, y, button);
        frame();
        release(x, y, button);
        settle();
    }

    private void menu(UIElement on) {
        click(on, 0.5f, 0.5f, CgMouseCodes.RIGHT_BUTTON);
    }

    private void choose(String... rows) {
        for (String row : rows) {
            MenuItem item = item(document, row);
            assertNotNull("no row " + row, item);
            click(item, 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
        }
    }

    private static MenuItem item(UIElement node, String text) {
        if (node instanceof MenuItem item && item.box() != null && item.getText().equals(text)) return item;
        for (UIElement child : node.children()) {
            MenuItem found = item(child, text);
            if (found != null) return found;
        }
        return null;
    }

    private MenuItem row(String text) {
        return item(document, text);
    }

    /** The element of a folder of All apps, through one of its applications. */
    private static UIElement folderOf(UIElement tile) {
        UIElement at = tile;
        while (!(at instanceof LauncherFolder)) at = at.composedParent();
        return at;
    }

    @Test
    public void anApplicationMovesToAFolderOfThePlayers() {
        menu(launcher.rowOf(kind("delta")));
        choose("Move to category", "New category");
        assertEquals("New category", desktop.launcherFolders().folderOf(kind("delta")));
        assertTrue("it did not open to be named", launcher.groupPanel().isOpen());
        TextField title = (TextField) document.focus().focused();
        title.setText("Magic");
        launcher.focusSearch();
        settle();
        assertEquals("Magic", desktop.launcherFolders().folderOf(kind("delta")));
        assertEquals(List.of("Create", "Tools", "Game", "Magic", "Examples", "Other"), launcher.folderNames());
        assertTrue("naming it closed it", launcher.groupPanel().isOpen());

        assertEquals("it was not saved", Map.of("test:delta", "Magic"), new SessionRecord(null, storage).readFolders("folders"));
        desktop.persistTo(storage, "folders");
        assertEquals("it was not read back", "Magic", desktop.launcherFolders().folderOf(kind("delta")));

        launcher.refill();
        settle();
        menu(launcher.rowOf(kind("delta")));
        choose("Move to category", "Put back");
        assertEquals("Other", desktop.launcherFolders().folderOf(kind("delta")));
        assertTrue("the player's folder went with its last application", launcher.folderNames().contains("Magic"));
    }

    @Test
    public void onlyThePlayersFoldersAreRenamed() {
        desktop.launcherFolders().move(kind("delta"), "Magic");
        settle();
        click(folderOf(launcher.rowOf(kind("delta"))), 0.5f, 0.98f, CgMouseCodes.RIGHT_BUTTON);
        assertNotNull(row("Open"));
        assertNotNull(row("Delete category"));
        choose("Rename");
        assertTrue(document.focus().focused() instanceof TextField title && title.getText().equals("Magic"));
        launcher.refill();
        settle();
        click(folderOf(launcher.rowOf(kind("alpha"))), 0.5f, 0.98f, CgMouseCodes.RIGHT_BUTTON);
        assertNotNull(row("Open"));
        assertNull("an application's folder can be renamed", row("Rename"));
        assertNull("an application's folder can be deleted", row("Delete category"));
    }

    /** Anywhere but on an icon opens the folder, and an icon opens its application. */
    @Test
    public void aFolderOpensWhereItHasNoIcon() {
        for (float[] at : new float[][] {{0.75f, 0.6f}, {0.5f, 0.97f}}) {
            click(folderOf(launcher.rowOf(kind("alpha"))), at[0], at[1], CgMouseCodes.LEFT_BUTTON);
            assertTrue("nothing opened at " + at[1], launcher.groupPanel().isOpen());
            assertNotNull("another folder opened", launcher.groupPanel().board().tile("test:alpha"));
            launcher.refill();
            settle();
        }
        click(launcher.rowOf(kind("alpha")), 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
        assertFalse(launcher.groupPanel().isOpen());
        assertEquals("the icon did not open its application", 1, desktop.applications().running(kind("alpha")).size());
    }

    /** From A to Z there are no folders, so nothing about them is offered, and an icon can still be pinned. */
    @Test
    public void allAppsCanBeFromAToZ() {
        Dropdown choice = (Dropdown) launcher.querySelector("." + Launcher.VIEW_CLASS);
        for (LauncherView view : new LauncherView[] {LauncherView.GRID, LauncherView.LIST}) {
            click(choice, 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
            click(choice.getMenu().getItems().get(view.ordinal()), 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
            assertEquals(view, desktop.launcherFolders().view());
            assertTrue("choosing a view closed the launcher", launcher.isOpen());
            assertEquals("the keyboard stayed on the choice", launcher.searchField().field(), document.focus().focused());
            UIElement alpha = launcher.rowOf(kind("alpha")), beta = launcher.rowOf(kind("beta")), gamma = launcher.rowOf(kind("gamma"));
            assertEquals(view == LauncherView.GRID, alpha.hasClass(Launcher.TILE_CLASS));
            float[] a = middle(alpha), b = middle(beta), g = middle(gamma);
            assertTrue("not from A to Z", a[1] < b[1] && b[1] < g[1]);
            assertEquals(view, new SessionRecord(null, storage).readLauncherView("folders"));

            menu(alpha);
            assertNotNull(row("Pin to taskbar"));
            assertNull("a folder nobody sees is offered", row("Move to category"));
            click(launcher.searchField(), 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
            launcher.search("alph");
            settle();
            assertNotNull(launcher.rowOf(kind("alpha")).box());
            assertNull("what is from A to Z is under what the search found", gamma.box());
            launcher.search("");
            settle();
            assertNotNull(launcher.rowOf(kind("gamma")).box());
        }
        desktop.persistTo(storage, "folders");
        settle();
        assertEquals("it was not read back", LauncherView.LIST, desktop.launcherFolders().view());
        click(launcher.querySelector("." + Launcher.LETTER_CLASS), 0.98f, 0.5f, CgMouseCodes.RIGHT_BUTTON);
        assertNull(row("New category"));
        choose("View", "Category");
        settle();
        assertNotNull("the folders did not come back", folderOf(launcher.rowOf(kind("alpha"))).box());
    }

    @Test
    public void anotherViewGlidesToItsHeight() {
        float from = launcher.page().box().height();
        desktop.launcherFolders().show(LauncherView.LIST);
        frame(0.001f);
        frame(0.001f);
        assertEquals("it jumped", from, launcher.page().box().height(), 8f);
        settle();
        assertTrue("it did not grow from " + from + ": " + launcher.page().box().height(), launcher.page().box().height() > from + 20f);
    }

    /** With a folder open, a press beside it closes it and does nothing else, whatever is there and whichever button. */
    @Test
    public void aPressBesideAnOpenFolderOnlyClosesIt() {
        String mine = desktop.launcherPins().groups().get(0).key();
        for (int button : new int[] {CgMouseCodes.LEFT_BUTTON, CgMouseCodes.RIGHT_BUTTON}) {
            for (int i = 0; i < 4; i++) {
                launcher.openFolder("Examples", false);
                settle();
                UIElement[] behind = {folderOf(launcher.rowOf(kind("alpha"))), launcher.tileOf(mine), launcher.tileOf("test:beta"),
                        launcher.pinnedArea()};
                String what = button + " on " + i;
                click(behind[i], i == 3 ? 0.95f : 0.1f, i == 0 ? 0.9f : 0.1f, button);
                assertFalse(what + " left a folder open", launcher.groupPanel().isOpen());
                assertTrue(what + " closed the launcher", launcher.isOpen());
                assertEquals(what + " opened an application", 0, desktop.applications().running().size());
                assertNull(what + " opened a menu", anyItem(document));
            }
        }
        click(launcher.tileOf(mine), 0.5f, 0.5f, CgMouseCodes.LEFT_BUTTON);
        assertTrue("what was behind it stayed dead", launcher.groupPanel().isOpen());
    }

    private static MenuItem anyItem(UIElement node) {
        if (node instanceof MenuItem item && item.box() != null) return item;
        for (UIElement child : node.children()) {
            MenuItem found = anyItem(child);
            if (found != null) return found;
        }
        return null;
    }

    /** Typing goes on searching after a press on nothing. */
    @Test
    public void aPressOnNothingLeavesTheKeyboardSearching() {
        click(launcher.page(), 0.98f, 0.98f, CgMouseCodes.LEFT_BUTTON);
        assertEquals(launcher.searchField().field(), document.focus().focused());
    }

    /** Beside the icons, or on the heading: a folder can be made there, empty, and is kept and saved so. */
    @Test
    public void bothHalvesHaveAMenuOfTheirOwn() {
        click(launcher.pinnedArea(), 0.95f, 0.1f, CgMouseCodes.RIGHT_BUTTON);
        choose("New folder");
        assertTrue("it did not open to be named", launcher.groupPanel().isOpen());
        ((TextField) document.focus().focused()).setText("Later");
        launcher.focusSearch();
        settle();
        LauncherPins.Group later = desktop.launcherPins().groups().get(1);
        assertEquals("Later", later.name());
        assertNotNull("an empty folder is not drawn", launcher.tileOf(later.key()).box());

        launcher.refill();
        settle();
        click(launcher.pinnedArea(), 0.95f, 0.1f, CgMouseCodes.RIGHT_BUTTON);
        choose("Sort by name");
        assertEquals(List.of("test:beta", later.key(), desktop.launcherPins().groups().get(1).key()),
                desktop.launcherPins().items().stream().map(LauncherPins.Item::key).toList());

        click(launcher.page(), 0.5f, 0.98f, CgMouseCodes.RIGHT_BUTTON);
        choose("New category");
        ((TextField) document.focus().focused()).setText("Magic");
        launcher.focusSearch();
        settle();
        assertTrue("an empty folder went when it was named", launcher.groupPanel().isOpen());
        assertTrue(launcher.folderNames().contains("Magic"));

        desktop.persistTo(storage, "folders");
        assertEquals("an empty pinned folder was not saved", "Later", desktop.launcherPins().groups().get(0).name());
        assertEquals("an empty folder was not saved", Set.of("Magic"), desktop.launcherFolders().made());
    }

    @Test
    public void anIconDroppedOnAFolderMovesThere() {
        desktop.launcherFolders().make("Magic");
        settle();
        UIElement delta = launcher.rowOf(kind("delta")), magic = launcher.folderNamed("Magic");
        drag(delta, magic);
        assertTrue("nothing says it would go in", magic.hasState(LauncherTile.JOINING_STATE));
        float[] at = middle(magic);
        release(at[0], at[1]);
        settle();
        assertEquals("Magic", desktop.launcherFolders().folderOf(kind("delta")));
        assertFalse(magic.hasState(LauncherTile.JOINING_STATE));
        assertFalse("letting go opened the folder", launcher.groupPanel().isOpen());
        assertFalse("it was pinned as well", desktop.launcherPins().isPinned("test:delta"));

        // One on the board is the board's
        UIElement beta = launcher.tileOf("test:beta");
        drag(beta, magic);
        at = middle(magic);
        release(at[0], at[1]);
        settle();
        assertEquals("Other", desktop.launcherFolders().folderOf(kind("beta")));

        click(magic, 0.5f, 0.97f, CgMouseCodes.RIGHT_BUTTON);
        choose("Delete category");
        assertFalse(launcher.folderNames().contains("Magic"));
        assertEquals("Other", desktop.launcherFolders().folderOf(kind("delta")));
    }

    private float[] middle(UIElement on) {
        Box box = on.box();
        return new float[] {box.worldX() + box.width() * 0.5f * uiScale(), box.worldY() + box.height() * 0.5f * uiScale()};
    }

    private void drag(UIElement from, UIElement to) {
        float[] a = middle(from), b = middle(to);
        move(a[0], a[1]);
        frame();
        press(a[0], a[1], CgMouseCodes.LEFT_BUTTON);
        for (int i = 1; i <= 10; i++) {
            move(a[0] + (b[0] - a[0]) * i / 10f, a[1] + (b[1] - a[1]) * i / 10f);
            frame();
        }
        frame();
    }

    @Test
    public void aPinnedFolderHasItsMenu() {
        UIElement mine = launcher.tileOf(desktop.launcherPins().groups().get(0).key());
        menu(mine);
        assertNotNull(row("Open"));
        assertNotNull(row("Rename"));
        assertNotNull(row("Unpin from Start"));
        choose("Take everything out");
        assertEquals(0, desktop.launcherPins().groups().size());
        assertTrue(desktop.launcherPins().isPinned("test:gamma"));
    }

    /** On the board it is the pinned folders that Move to folder means, and below it All apps'. */
    @Test
    public void moveToFolderMeansTheOnesBesideIt() {
        menu(launcher.tileOf("test:beta"));
        choose("Move to folder");
        assertNotNull(row("Mine"));
        assertNull(row("Tools"));
        choose("Mine");
        assertEquals("Mine", desktop.launcherPins().groupOf("test:beta").name());
        menu(launcher.rowOf(kind("beta")));
        choose("Move to category");
        assertNotNull(row("Tools"));
        assertNull(row("Mine"));
        assertNull("nothing to put back", row("Put back"));
    }

    @Test
    public void aFolderNamedAsAnotherBecomesIt() {
        LauncherFolders folders = desktop.launcherFolders();
        folders.move(kind("delta"), "Magic");
        folders.move(kind("beta"), "Spells");
        folders.rename("Spells", "Magic");
        assertEquals("Magic", folders.folderOf(kind("beta")));
        folders.rename("Magic", "  ");
        assertEquals("a folder lost its name", "Magic", folders.folderOf(kind("beta")));
        folders.move(kind("delta"), "Other");
        assertFalse("where it belongs is not moved", folders.isMoved(kind("delta")));
    }
}
