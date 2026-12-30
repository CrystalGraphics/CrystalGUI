package com.crystalgui.widget.control;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.command.ClipboardCommands;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.emoji.EmojiCommands;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.Popover;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** A text field's right-click menu: it opens and stays, and a popover the field is in stays open under it. */
public class TextFieldMenuTest extends UiDocumentTestBase {

    @Override
    protected boolean fixtureBoxes() {
        return false;
    }

    private TextField field;

    @Before
    public void setUp() {
        ClipboardCommands.register();
        EmojiCommands.register();
        TestPlatformService.install();
        withDefaultStyles();
        field = new TextField();
        field.layout(l -> l.width(200).height(32));
    }

    private void rightClick(UIElement on) {
        var box = on.box();
        float scale = document.styles().layoutZoom();
        int x = Math.round(box.worldX() + 20 * scale), y = Math.round(box.worldY() + box.height() / 2f * scale);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 1L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 2L));
        frame();
        frame();
    }

    private void escape() {
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', com.crystalgraphics.platform.input.CgKeyCodes.KEY_ESCAPE, true, false, 0L));
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', com.crystalgraphics.platform.input.CgKeyCodes.KEY_ESCAPE, false, false, 0L));
        frame();
    }

    private Menu openMenu() {
        for (UIElement at : document.querySelectorAll("menu")) {
            if (at instanceof Menu menu && menu.isOpen()) return menu;
        }
        return null;
    }

    @Test
    public void aRightClickOpensTheMenuAndItStays() {
        UIElement root = new UIElement().layout(l -> l.width(600).height(600));
        root.append(field);
        document.append(root);
        frame();
        document.focus().requestFocus(field);
        frame();
        boolean ringed = field.isFocusVisible();
        rightClick(field);
        assertNotNull("the menu is open after the release", openMenu());
        assertNotSame("the menu holds the real focus", field, document.focus().focused());
        assertTrue("the field still looks focused under its menu", field.isFocused());
        assertEquals("and keeps its ring as it was", ringed, field.isFocusVisible());
        escape();
        assertSame("focused for real once the menu closes", field, document.focus().focused());
        assertTrue(field.isFocused());
    }

    @Test
    public void typingWithTheMenuOpenTypesIntoTheField() {
        UIElement root = new UIElement().layout(l -> l.width(600).height(600));
        root.append(field);
        document.append(root);
        frame();
        document.focus().requestFocus(field);
        frame();
        rightClick(field);
        assertNotNull(openMenu());
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('c', com.crystalgraphics.platform.input.CgKeyCodes.KEY_C, true, false, 0L));
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('c', com.crystalgraphics.platform.input.CgKeyCodes.KEY_C, false, false, 0L));
        frame();
        frame();
        assertNull("typing closed the menu", openMenu());
        assertEquals("and typed into the field, not choosing Copy", "c", field.getText());
        assertSame(field, document.focus().focused());
    }

    @Test
    public void aRightClickInsideAPopoverKeepsThePopoverOpen() {
        UIElement root = new UIElement().layout(l -> l.width(600).height(600));
        UIElement button = new UIElement().layout(l -> l.width(50).height(20));
        root.append(button);
        document.append(root);
        Popover popover = new Popover();
        popover.append(field);
        root.append(popover);
        frame();
        popover.showFor(button, button);
        frame();
        frame();
        document.focus().requestFocus(field);
        frame();
        rightClick(field);
        assertNotNull("the menu is open", openMenu());
        assertTrue("the popover the field is in stayed open", popover.isOpen());
    }

    private com.crystalgui.desktop.Desktop desktop() {
        com.crystalgui.desktop.Desktop.setAnimationsEnabled(false);
        UIElement root = new UIElement().layout(l -> l.width(800).height(600));
        document.append(root);
        com.crystalgui.desktop.Desktop desktop = com.crystalgui.desktop.Desktop.of(document);
        for (int i = 0; i < 3; i++) frame();
        return desktop;
    }

    @Test
    public void aRightClickInAWindowOpensTheMenuAndKeepsTheField() {
        com.crystalgui.desktop.window.WindowFrame window =
                desktop().addWindow(new com.crystalgui.desktop.window.WindowFrame("Items"));
        window.resizeTo(400, 300).moveTo(40, 40);
        UIElement page = new UIElement().layout(l -> l.width(380).height(260));   // an app's own page, as the field's parent
        page.append(field);
        window.content().append(page);
        for (int i = 0; i < 3; i++) frame();
        document.focus().requestFocus(field);
        frame();
        rightClick(field);
        assertNotNull("the menu is open after the release", openMenu());
    }

    @Test
    public void aRightClickInTheLaunchersSearchKeepsTheLauncherOpen() {
        com.crystalgui.desktop.Desktop desktop = desktop();
        desktop.taskbar().start().toggle();
        for (int i = 0; i < 3; i++) frame();
        var launcher = desktop.taskbar().start().launcher();
        assertTrue(launcher.isOpen());
        TextField search = launcher.searchField().field();
        document.focus().requestFocus(search);
        frame();
        Object ringOn = launcher.searchField().computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_COLOR);
        com.crystalgui.widget.composite.SearchField idle = new com.crystalgui.widget.composite.SearchField();
        document.children().get(0).append(idle);
        frame();
        assertNotEquals("focused, its outline is the focus colour", idle.computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_COLOR), ringOn);
        rightClick(search);
        assertNotNull("the menu is open", openMenu());
        assertTrue("the launcher stayed open", launcher.isOpen());
        assertTrue("the search box keeps its ring under the menu", launcher.searchField().isFocusWithin());
        assertEquals("its outline is still the focus colour", ringOn,
                launcher.searchField().computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.OUTLINE_COLOR));
        escape();
        assertNull("Escape closed the menu", openMenu());
        assertTrue("and only the menu", launcher.isOpen());
        assertSame("focus back in the search", search, document.focus().focused());
    }
}
