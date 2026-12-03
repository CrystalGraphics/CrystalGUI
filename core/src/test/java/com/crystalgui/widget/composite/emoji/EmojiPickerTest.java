package com.crystalgui.widget.composite.emoji;

import com.crystalgui.widget.control.TextField;
import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** The emoji picker: opened by {@code Mod+E}, the button or the menu's command, and typing what it picks into its field. */
public class EmojiPickerTest extends UiDocumentTestBase {

    private static final String SOB = new String(new int[] {0x1F62D}, 0, 1);

    private TextField field;
    private int modifiers;

    @Before
    public void setUp() {
        // declared by the fixture: other fixtures reset the global registry (EditorTestBase says why)
        EmojiCommands.register();
        modifiers = 0;
        TestPlatformService.install().devices(TestPlatformService.holding(() -> modifiers, button -> false));
        withDefaultStyles();
        field = new TextField();
        field.layout(l -> l.width(300).height(32));
        UIElement root = new UIElement().layout(l -> l.width(600).height(600));
        root.append(field);
        document.append(root);
        frame();
        document.focus().requestFocus(field);
        frame();
    }

    private void key(int keyCode) {
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', keyCode, true, false, 0L));
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', keyCode, false, false, 0L));
        frame();
    }

    private void type(String s) {
        for (char c : s.toCharArray()) {
            document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(c, CgKeyCodes.KEY_NONE, true, false, 0L));
            document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event(c, CgKeyCodes.KEY_NONE, false, false, 0L));
        }
        frame();
    }

    /** A left click at {@code (x, y)} in surface pixels, as {@code Box.worldX} reports them. */
    private void pressAt(float x, float y) {
        int px = Math.round(x), py = Math.round(y);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, 0L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, 0L));
        frame();
    }

    private void ctrlE() {
        modifiers = CgModifiers.CTRL;
        key(CgKeyCodes.KEY_E);
        modifiers = 0;
    }

    @Test
    public void modEOpensThePickerWithFocusInItsSearch() {
        ctrlE();
        EmojiPicker picker = field.emojiPicker();
        assertTrue("Mod+E opened it", picker.isOpen());
        assertTrue("focus in its search box", document.focus().focused() instanceof TextField f && f != field);
        assertEquals("every emoji, Discord's 1,940", 1940, picker.listed().size());
        assertEquals("in Discord's order", "grinning", picker.listed().get(0).name());
    }

    @Test
    public void searchAndEnterTypeTheFirstMatchAndGiveFocusBack() {
        type("so sad ");
        ctrlE();
        type("sob");
        assertEquals("ranked as the shortcodes are", "sob", field.emojiPicker().listed().get(0).name());
        key(CgKeyCodes.KEY_RETURN);
        assertEquals("so sad " + SOB, field.getText());
        assertFalse(field.emojiPicker().isOpen());
        assertSame("focus back in the field", field, document.focus().focused());
    }

    @Test
    public void aPressOnACellTypesItsEmoji() {
        ctrlE();
        UIElement cell = null;
        for (UIElement at : document.querySelectorAll(".__emoji-picker-cell__")) {
            if (at.box() != null && at instanceof com.crystalgui.widget.text.UIText text && !text.getText().isEmpty()) {
                cell = at;
                break;
            }
        }
        assertNotNull("a cell with an emoji is in view", cell);
        String emoji = ((com.crystalgui.widget.text.UIText) cell).getText();
        float[] centre = surfaceCentreOf(cell);
        pressAt(centre[0], centre[1]);
        assertEquals(emoji, field.getText());
        assertFalse(field.emojiPicker().isOpen());
    }

    @Test
    public void escapeClosesItAndGivesFocusBack() {
        ctrlE();
        key(CgKeyCodes.KEY_ESCAPE);
        assertFalse("Escape closed it", field.emojiPicker().isOpen());
        assertSame(field, document.focus().focused());
    }

    @Test
    public void escapeAfterASearchClosesIt() {
        ctrlE();
        type("so");
        key(CgKeyCodes.KEY_ESCAPE);
        assertFalse("one Escape closed it, search typed or not", field.emojiPicker().isOpen());
    }

    @Test
    public void aPressBackInTheFieldClosesIt() {
        ctrlE();
        float[] centre = surfaceCentreOf(field);
        pressAt(centre[0], centre[1]);
        assertFalse(field.emojiPicker().isOpen());
        assertSame(field, document.focus().focused());
    }

    @Test
    public void theButtonTogglesIt() {
        field.setEmojiButton(true);
        frame();
        var box = field.box();
        float scale = document.styles().layoutZoom();
        float x = box.worldX() + (box.width() - 6f) * scale, y = box.worldY() + box.height() / 2f * scale;
        pressAt(x, y);
        assertTrue(field.emojiPicker().isOpen());
        pressAt(x, y);
        assertFalse("a second press closed it", field.emojiPicker().isOpen());
    }

    @Test
    public void aPressOutsideClosesIt() {
        ctrlE();
        float scale = document.styles().layoutZoom();
        pressAt(590f * scale, 590f * scale);
        assertFalse("a press outside closed it", field.emojiPicker().isOpen());
    }

    @Test
    public void aRightClickFocusesTheFieldAndTheMenuHandsFocusBack() {
        TextField other = new TextField();
        other.layout(l -> l.width(100).height(32));
        field.parentElement().append(other);
        frame();
        document.focus().requestFocus(other);
        frame();
        float[] centre = surfaceCentreOf(field);
        int px = Math.round(centre[0]), py = Math.round(centre[1]);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 0L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 0L));
        frame();
        UIElement focused = document.focus().focused();
        key(CgKeyCodes.KEY_ESCAPE);
        assertSame("after the menu, the field: " + focused, field, document.focus().focused());
    }

    @Test
    public void aRightClickInItsSearchKeepsThePickerOpen() {
        ctrlE();
        TextField search = (TextField) document.focus().focused();
        float[] centre = surfaceCentreOf(search);
        int px = Math.round(centre[0]), py = Math.round(centre[1]);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 1L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(px, py, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 2L));
        frame();
        assertTrue("the picker stayed open under its search's menu", field.emojiPicker().isOpen());
    }

    @Test
    public void theButtonOpensThePicker() {
        field.setEmojiButton(true);
        frame();
        var box = field.box();
        float scale = document.styles().layoutZoom();
        pressAt(box.worldX() + (box.width() - 6f) * scale, box.worldY() + box.height() / 2f * scale);
        assertTrue("a press in the right padding opened it", field.emojiPicker().isOpen());
    }

    @Test
    public void onlyAFieldThatTakesEmojiOffersAPicker() {
        assertNotNull(field.getData(UiDataKeys.EMOJI_PICKER));
        field.setEmojiShortcodes(false);
        assertNull("emoji turned off: no picker, and Mod+E is greyed", field.getData(UiDataKeys.EMOJI_PICKER));
        ctrlE();
        assertFalse(field.emojiPicker().isOpen());
    }

    @Test
    public void aCategoryTabScrollsToItsHeading() {
        ctrlE();
        EmojiPicker picker = field.emojiPicker();
        picker.showCategory(CgEmojiShortcodes.categories().size() - 1);
        frame();
        boolean flagsInView = false;
        for (UIElement at : document.querySelectorAll(".__emoji-picker-heading__")) {
            if (at.box() != null && "Flags".equals(((com.crystalgui.widget.text.UIText) at).getText())) flagsInView = true;
        }
        StringBuilder seen = new StringBuilder();
        for (UIElement at : document.querySelectorAll(".__emoji-picker-heading__")) {
            seen.append('[').append(((com.crystalgui.widget.text.UIText) at).getText()).append(at.box() == null ? " nobox" : "").append(']');
        }
        UIElement grid = document.querySelector(".__emoji-picker-grid__");
        assertTrue("the Flags heading is in view; scrollTop " + grid.box().scrollTop() + " of " + grid.box().maxScrollTop()
                + " h " + grid.box().height() + " headings " + seen, flagsInView);
    }

    private static float[] surfaceCentreOf(UIElement element) {
        var box = element.box();
        float scale = element.document().styles().layoutZoom();
        return new float[] {box.worldX() + box.width() / 2f * scale, box.worldY() + box.height() / 2f * scale};
    }
}
