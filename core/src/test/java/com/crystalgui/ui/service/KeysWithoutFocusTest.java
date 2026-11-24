package com.crystalgui.ui.service;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** A key with nothing focused goes to the document, as the DOM's goes to the body. */
public class KeysWithoutFocusTest extends UiDocumentTestBase {

    @Test
    public void aKeyWithNothingFocusedReachesTheDocument() {
        document.append(sized("panel", 100, 100));
        frame();
        List<Object> targets = new ArrayList<>();
        document.onKeyDown.subscribe((el, e) -> targets.add(e.getTarget()), false, true);
        document.onKeyUp.subscribe((el, e) -> targets.add(e.getTarget()), false, true);

        Input input = document.input();
        input.consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', CgKeyCodes.KEY_3, true, false, 1L));
        input.consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', CgKeyCodes.KEY_3, false, false, 2L));

        assertEquals("the press and the release", 2, targets.size());
        assertSame(document, targets.get(0));
        assertSame(document, targets.get(1));
    }

    @Test
    public void aFocusedElementStillTakesItsKeysFirst() {
        UIElement field = sized("field", 100, 20);
        field.setFocusPolicy(FocusPolicy.CLICK);
        document.append(field);
        frame();
        document.focus().requestFocus(field);
        frame();
        List<Object> targets = new ArrayList<>();
        document.onKeyDown.subscribe((el, e) -> targets.add(e.getTarget()), false, true);

        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', CgKeyCodes.KEY_3, true, false, 1L));

        assertEquals(1, targets.size());
        assertSame("bubbled from the focus", field, targets.get(0));
    }
}
