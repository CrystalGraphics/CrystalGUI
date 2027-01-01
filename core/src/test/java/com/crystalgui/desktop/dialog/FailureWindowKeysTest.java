package com.crystalgui.desktop.dialog;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

/** The failure box under the keyboard and the mouse: arrows along its buttons, and words that can be selected. */
public class FailureWindowKeysTest extends UiDocumentTestBase {

    private boolean animationsWere;
    private WindowFrame window;

    @Override
    protected boolean fixtureBoxes() {
        return false;
    }

    @Before
    public void arrange() throws IOException {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        withDefaultStyles();
        Desktop desktop = Desktop.of(document);
        desktop.runtime().useStorage(Files.createTempDirectory("failure"));
        window = FailureWindow.open(desktop, null, "Boom", "Boom has stopped working", "nope",
                List.of(FailureWindow.Action.opening("Details", () -> { }), new FailureWindow.Action("Close", () -> { })));
        for (int i = 0; i < 5; i++) frame();
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
    }

    private static UIElement find(UIElement root, String cls) {
        if (root.hasClass(cls)) return root;
        for (UIElement child : root.children()) {
            UIElement hit = find(child, cls);
            if (hit != null) return hit;
        }
        return null;
    }

    private String focused() {
        return ((Button) document.focus().focused()).getText();
    }

    @Test
    public void theArrowsMoveBetweenTheButtons() {
        assertEquals("Details", focused());
        chord(CgKeyCodes.KEY_RIGHT, 0);
        frame();
        assertEquals("Close", focused());
        chord(CgKeyCodes.KEY_RIGHT, 0);
        frame();
        assertEquals("Details", focused());
    }

    @Test
    public void theMessageIsSelectedByADragUnderATextPointer() {
        UIElement message = find(window, FailureWindow.MESSAGE_CLASS);
        assertEquals(Cursor.TEXT, message.computedStyle().get(StylePropertyRegistry.CURSOR));
        Box box = message.box();
        var at = Box.originIn(box, document.box());
        press(at.x + 1, at.y + 4);
        move(at.x + box.width() - 2, at.y + box.height() - 4);
        frame();
        release(at.x + box.width() - 2, at.y + box.height() - 4);
        assertEquals("Boom has stopped working", document.selection().text());
    }
}
