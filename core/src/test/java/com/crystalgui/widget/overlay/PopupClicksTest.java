package com.crystalgui.widget.overlay;

import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** What a click on the empty part of a popup closes: nothing it is inside, and everything opened from there. */
public class PopupClicksTest extends UiDocumentTestBase {

    private final Button button = new Button("Open");
    private final Popover outer = new Popover(), inner = new Popover();
    private final Button deeper = new Button("Deeper");
    private int pressed;

    @Before
    public void aPopupOnItsButtonAndOneInsideIt() {
        withDefaultStyles();
        document.append(sized("root", 800, 600));
        button.attachListener(() -> {
            pressed++;
            if (outer.isOpen()) outer.hide();
            else outer.showFor(button, button);
        });
        document.append(button);
        outer.layout(l -> l.width(300).height(200));
        outer.append(deeper);
        button.append(outer);
        inner.layout(l -> l.width(120).height(100));
        outer.append(inner);
        frames();
        click(button, 0.5f, 0.5f);
        assertTrue(outer.isOpen());
        assertEquals(1, pressed);
    }

    private void frames() {
        for (int i = 0; i < 6; i++) frame();
    }

    private void click(UIElement on, float fx, float fy) {
        Box box = on.box();
        int x = Math.round(box.worldX() + box.width() * fx * uiScale()), y = Math.round(box.worldY() + box.height() * fy * uiScale());
        move(x, y);
        frame();
        press(x, y);
        frame();
        release(x, y);
        frames();
    }

    @Test
    public void itsEmptyPartIsNotItsButton() {
        click(outer, 0.9f, 0.9f);
        assertEquals("the click pressed the button the popup hangs off", 1, pressed);
        assertTrue(outer.isOpen());
        click(button, 0.5f, 0.5f);
        assertFalse("the button no longer closes it", outer.isOpen());
    }

    @Test
    public void onlyWhatWasOpenedFromThereCloses() {
        inner.showFor(deeper, deeper);
        frames();
        click(inner, 0.9f, 0.9f);
        assertTrue("a click inside it closed it", inner.isOpen());
        assertTrue("a click inside it closed what it is in", outer.isOpen());
        click(outer, 0.95f, 0.95f);
        assertFalse("a click beside it left it open", inner.isOpen());
        assertTrue("a click beside it closed both", outer.isOpen());
        inner.showFor(deeper, deeper);
        frames();
        move(790, 590);
        frame();
        press(790, 590);
        release(790, 590);
        frames();
        assertFalse(inner.isOpen());
        assertFalse("a click outside left it open", outer.isOpen());
    }

    @Test
    public void aMenusDisabledRowClosesNothing() {
        outer.hide();
        frames();
        Menu menu = new Menu();
        MenuItem paste = menu.addItem("Paste");
        paste.setEnabled(false);
        menu.addItem("Copy");
        button.append(menu);
        menu.showFor(button, button);
        frames();
        click(paste, 0.5f, 0.5f);
        assertTrue("a disabled row closed the menu", menu.isOpen());
        assertEquals(1, pressed);
    }
}
