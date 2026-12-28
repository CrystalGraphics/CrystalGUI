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
import com.crystalgui.widget.overlay.MenuItem;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;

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
        choose("Move to folder", "New folder");
        assertEquals("New folder", desktop.launcherFolders().folderOf(kind("delta")));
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
        choose("Move to folder", "Put back");
        assertEquals("Other", desktop.launcherFolders().folderOf(kind("delta")));
        assertFalse("an empty folder stayed", launcher.folderNames().contains("Magic"));
    }

    @Test
    public void onlyThePlayersFoldersAreRenamed() {
        desktop.launcherFolders().move(kind("delta"), "Magic");
        settle();
        click(folderOf(launcher.rowOf(kind("delta"))), 0.5f, 0.98f, CgMouseCodes.RIGHT_BUTTON);
        assertNotNull(row("Open"));
        assertNotNull(row("Put everything back"));
        choose("Rename");
        assertTrue(document.focus().focused() instanceof TextField title && title.getText().equals("Magic"));
        launcher.refill();
        settle();
        click(folderOf(launcher.rowOf(kind("alpha"))), 0.5f, 0.98f, CgMouseCodes.RIGHT_BUTTON);
        assertNotNull(row("Open"));
        assertNull("an application's folder can be renamed", row("Rename"));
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
        choose("Move to folder");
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
