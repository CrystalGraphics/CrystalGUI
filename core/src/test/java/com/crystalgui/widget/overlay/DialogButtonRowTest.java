package com.crystalgui.widget.overlay;

import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.CgSystemSounds;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * A dialog's answers: which one holds focus when it opens, and Left/Right between them.
 */
public class DialogButtonRowTest extends UiDocumentTestBase {

    private UIElement from;

    @Before
    public void build() {
        from = new UIElement().layout(l -> l.width(400).height(300));
        document.append(from);
        frame();
        document.input().beginFrame();
        document.input().endFrame();
    }

    private void press(int key) {
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, key, true, false, 3L));
        frame();
    }

    private String focusedLabel() {
        assertTrue("a button holds focus", document.focus().focused() instanceof Button);
        return ((Button) document.focus().focused()).getText();
    }

    /** IntelliJ's arrangement: the dialog is the deliberate step, so Enter answers what was asked. */
    @Test
    public void aConfirmationOpensOnItsAction() {
        InputDialog.confirm(from, "Delete", "Delete 'a.java'?", "Delete", () -> { });
        frame();
        assertEquals("Delete", focusedLabel());
    }

    /** The document hosts a dialog, so it has to take the theme of what raised it. */
    @Test
    public void aConfirmationIsInTheThemeOfWhatRaisedIt() {
        from.setTheme("crystalgui:crystal-light");
        new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
        frame();
        assertEquals("crystalgui:crystal-light", document.querySelector("." + Confirmation.CLASS).themeId());
    }

    /** With no title bar, the card is the handle. */
    @Test
    public void aConfirmationIsDraggedByItsBody() {
        new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
        frame();
        frame();
        Box card = document.querySelector("." + Confirmation.CLASS).box();
        float left = card.worldX();
        int x = Math.round(card.worldX()) + 4, y = Math.round(card.worldY()) + 4;
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x - 30, y, 0, 0, -1, false, 0f, 2L));
        frame();
        assertEquals(left - 30f, document.querySelector("." + Confirmation.CLASS).box().worldX(), 1f);
    }

    @Test
    public void draggingAPromptKeepsTheCaretInItsField() {
        InputDialog.ask(from, "Go To Line", "[Line]", "", "Go", line -> { });
        frame();
        frame();
        UIElement typing = document.focus().focused();
        assertTrue(typing instanceof TextField);
        Box card = document.querySelector("." + Confirmation.CLASS).box();
        int x = Math.round(card.worldX()) + 4, y = Math.round(card.worldY()) + 4;
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x - 30, y, 0, 0, -1, false, 0f, 2L));
        frame();
        assertEquals(typing, document.focus().focused());
    }

    @Test
    public void theArrowsMoveBetweenTheAnswersAndWrap() {
        InputDialog.confirm(from, "Delete", "Delete 'a.java'?", "Delete", () -> { });
        frame();
        press(CgKeyCodes.KEY_RIGHT);
        assertEquals("Cancel", focusedLabel());
        press(CgKeyCodes.KEY_RIGHT);
        assertEquals("wraps past the last answer", "Delete", focusedLabel());
        press(CgKeyCodes.KEY_LEFT);
        assertEquals("wraps past the first", "Cancel", focusedLabel());
    }

    /** One ring, which travels from the button left to the one reached. */
    @Test
    public void theFocusRingSlidesFromTheButtonLeft() {
        UiThemeManager.getInstance().installInto(document.styles());
        new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
        frame();
        frame();
        passTime(1f);
        frame();
        float onDelete = ringLeft();
        press(CgKeyCodes.KEY_LEFT);
        passTime(0.05f);
        frame();
        float between = ringLeft();
        passTime(1f);
        frame();
        float onCancel = ringLeft();
        Box cancel = document.focus().focused().box();
        assertEquals("on the button reached", cancel.worldX(), onCancel, 1f);
        assertTrue("part way at " + between, between < onDelete - 1f && between > onCancel + 1f);
    }

    /** Opened by the mouse, nothing shows a ring: the first key still slides it from where the focus is. */
    @Test
    public void theFirstKeyAfterAClickSlidesToo() {
        UiThemeManager.getInstance().installInto(document.styles());
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(1, 1, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(1, 1, 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 2L));
        frame();
        new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
        frame();
        frame();
        passTime(1f);
        frame();
        float onDelete = document.focus().focused().box().worldX();
        press(CgKeyCodes.KEY_LEFT);
        passTime(0.05f);
        frame();
        float between = ringLeft();
        float onCancel = document.focus().focused().box().worldX();
        assertTrue("part way at " + between + " from " + onDelete + " to " + onCancel,
                between < onDelete - 1f && between > onCancel + 1f);
    }

    /** A typed line: Enter answers once, a blank one does not, and one Escape closes it. */
    @Test
    public void aFieldAnswersOnEnterAndCancelsOnEscape() {
        List<String> answers = new ArrayList<>();
        InputDialog.ask(from, "Rename File", "Name", "", "Rename", answers::add);
        frame();
        assertTrue("the field takes the keyboard", document.focus().focused() instanceof TextField);
        press(CgKeyCodes.KEY_RETURN);
        assertNotNull("blank: it stays open", document.querySelector("." + Confirmation.CLASS));
        TextField field = (TextField) document.focus().focused();
        field.setText("  a.java  ");
        press(CgKeyCodes.KEY_RETURN);
        frame();
        assertEquals(List.of("a.java"), answers);

        InputDialog.ask(from, "Rename File", "Name", "b.java", "Rename", answers::add);
        frame();
        ((TextField) document.focus().focused()).insertChar('x');
        press(CgKeyCodes.KEY_ESCAPE);
        passTime(1f);
        frame();
        assertNull(document.querySelector("." + Confirmation.CLASS));
        assertEquals(1, answers.size());
    }

    /** A refused click sounds the system's alert unless the sheet says otherwise. */
    @Test
    public void aBlockedDialogSoundsWhatItsSheetNames() {
        int[] alerts = {0};
        CgPlatform.provide(CgSystemSounds.HOST, () -> alerts[0]++);
        try {
            UiThemeManager.getInstance().installInto(document.styles());
            new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
            frame();
            Dialog dialog = (Dialog) document.querySelector("." + Confirmation.CLASS);
            dialog.pulse();
            assertEquals(1, alerts[0]);
            dialog.setVariable("--dialog-blocked-sound", "none");
            frame();
            dialog.pulse();
            assertEquals(1, alerts[0]);
        } finally {
            CgPlatform.provide(CgSystemSounds.HOST, CgSystemSounds.Host.NONE);
        }
    }

    /** A press outside a modal is the refused click, whatever hosts the dialog. */
    @Test
    public void aPressOutsideAModalPulsesItAndSounds() {
        int[] alerts = {0};
        CgPlatform.provide(CgSystemSounds.HOST, () -> alerts[0]++);
        try {
            UiThemeManager.getInstance().installInto(document.styles());
            new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
            frame();
            frame();
            document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(3, 3, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 1L));
            document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(3, 3, 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 2L));
            frame();
            assertEquals(1, alerts[0]);
            assertTrue(((Dialog) document.querySelector("." + Confirmation.CLASS)).hasState(Dialog.PULSE_STATE));
        } finally {
            CgPlatform.provide(CgSystemSounds.HOST, CgSystemSounds.Host.NONE);
        }
    }

    /** A refused click lights the ring and a glow, lets them fade, and does it again for the next one. */
    @Test
    public void aRefusedClickGlowsAndFades() {
        UiThemeManager.getInstance().installInto(document.styles());
        new Confirmation("Delete 'a.java'?").delete("Delete", () -> { }).open(from);
        frame();
        Dialog dialog = (Dialog) document.querySelector("." + Confirmation.CLASS);
        frame();
        Object resting = outline(dialog);
        Object shadow = shadow(dialog);
        for (int click = 0; click < 2; click++) {
            dialog.pulse();
            frame(); // starts its clock
            frame(0.216f);
            assertNotEquals(resting, outline(dialog));
            assertNotEquals(shadow, shadow(dialog));
            frame(1.5f);
            frame();
            assertEquals(resting, outline(dialog));
            assertEquals(shadow, shadow(dialog));
        }
    }

    private static Object outline(UIElement element) {
        return element.getStyle().getComputed(StylePropertyRegistry.OUTLINE_COLOR);
    }

    private static Object shadow(UIElement element) {
        return element.getStyle().getComputed(StylePropertyRegistry.BOX_SHADOW);
    }

    private float ringLeft() {
        return document.querySelector("." + Dialog.FOCUS_RING_CLASS).box().worldX();
    }
}
