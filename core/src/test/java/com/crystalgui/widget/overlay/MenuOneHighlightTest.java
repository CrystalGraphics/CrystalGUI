package com.crystalgui.widget.overlay;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.core.data.ReadOnlyVec2f;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;

/**
 * <b>Exactly one row of a menu is highlighted at a time.</b>
 *
 * <p>There is one active row and the sheet draws it from {@code :focus} and {@code :hover} together —
 * they are one state arriving two ways. That only holds while the two cannot disagree, and this is the
 * case where they did.</p>
 */
public class MenuOneHighlightTest extends UiDocumentTestBase {

    private static final ReadOnlyVec2f ORIGIN = new ReadOnlyVec2f(new org.joml.Vector2f());

    /**
     * <b>Opening a submenu and then hovering an ordinary row leaves only the hovered one lit.</b>
     *
     * <p>A Popover hands focus back to whatever opened it, so closing the submenu refocuses the row it
     * came from. While focus was claimed BEFORE that close, the restore landed last and put focus back on
     * the parent: the pointer's row kept {@code :hover}, the parent regained {@code :focus}, and the menu
     * showed two highlighted rows.</p>
     */
    @Test
    public void openingASubmenuThenHoveringAnotherRowLeavesOneHighlight() {
        withDefaultStyles();
        UIElement root = sized("root", 400, 300);
        document.append(root);

        Menu menu = new Menu();
        Menu child = new Menu();
        child.addItem("Shader Graph");
        MenuItem parent = menu.addSubmenu("New", child);
        MenuItem plain = menu.addItem("Go to File...");
        document.addOverlay(menu, root);
        menu.showAt(10f, 10f, null);
        for (int i = 0; i < 4; i++) frame();

        // THE REAL ROUTE: hovering a row with a submenu schedules it, exactly as a sweep does.
        pointAt(parent);
        for (int i = 0; i < 240 && !child.isOpen(); i++) frame();
        assertTrue("the submenu is up", child.isOpen());

        pointAt(plain);
        for (int i = 0; i < 4; i++) frame();

        assertFalse("the submenu closed behind the pointer", child.isOpen());
        assertTrue("the hovered row is the focused one", plain.isFocused());
        assertFalse("and the row that opened the submenu is not", parent.isFocused());
    }

    /** A submenu starts where its parent menu ends, and its first row is level with the row that opened it. */
    @Test
    public void aSubmenuIsInLineWithItsRow() {
        withDefaultStyles();
        UIElement root = sized("root", 600, 300);
        document.append(root);

        Menu menu = new Menu();
        Menu child = new Menu();
        MenuItem first = child.addItem("Shader Graph");
        menu.addItem("Go to File...");
        MenuItem parent = menu.addSubmenu("New", child);
        document.addOverlay(menu, root);
        menu.showAt(10f, 40f, null);
        for (int i = 0; i < 4; i++) frame();
        child.showFor(parent, parent);
        for (int i = 0; i < 4; i++) frame();

        assertEquals("at the menu's edge", menu.box().worldX() + menu.box().width(), child.box().worldX(), 1f);
        assertEquals("level with its row", parent.box().worldY(), first.box().worldY(), 1f);
    }

    /** <b>Moving from an enabled row onto a disabled one leaves no row lit.</b> A disabled row refuses focus. */
    @Test
    public void hoveringADisabledRowTakesTheHighlightOffTheLastOne() {
        withDefaultStyles();
        UIElement root = sized("root", 400, 300);
        document.append(root);

        Menu menu = new Menu();
        MenuItem restore = menu.addItem("Restore");
        restore.setEnabled(false);
        MenuItem close = menu.addItem("Close");
        document.addOverlay(menu, root);
        menu.showAt(10f, 10f, null);
        for (int i = 0; i < 4; i++) frame();

        pointAt(close);
        frame();
        assertTrue("the enabled row took focus", close.isFocused());

        pointAt(restore);
        frame();
        assertFalse("the row the pointer left is no longer focused", close.isFocused());
        assertTrue("focus parked on the menu, as on open", menu.isFocused());
    }

    /** The pointer moves onto {@code row} and it hears the enter: a menu lights nothing under a pointer still since it opened. */
    private void pointAt(MenuItem row) {
        int[] at = centreOf(row);
        move(at[0], at[1]);
        document.input().send(row, new MouseEvent.Enter(row, ORIGIN));
    }
}
