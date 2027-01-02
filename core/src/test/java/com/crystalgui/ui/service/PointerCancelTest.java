package com.crystalgui.ui.service;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.control.Button;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class PointerCancelTest {

    @Test
    public void aCancelledPressNeverClicks() {
        UIDocument document = new UIDocument();
        Button button = new Button("go");
        button.layout(layout -> layout.width(100).height(100));
        document.append(button);
        int[] clicks = {0};
        button.onPressed.connect(() -> clicks[0]++);
        document.update(200, 200);

        press(document, true);
        assertTrue(button.isPressed());
        document.input().cancelPointer();
        assertFalse(button.isPressed());
        press(document, false);
        assertEquals(0, clicks[0]);

        press(document, true);
        press(document, false);
        assertEquals("the next click is a click", 1, clicks[0]);
    }

    private static void press(UIDocument document, boolean down) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(20, 20, 0, 0, CgMouseCodes.LEFT_BUTTON, down,
                0f, System.currentTimeMillis()));
        document.frame(0.016f, 200, 200);
    }
}
