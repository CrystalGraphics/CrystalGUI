package com.crystalgui.widget.composite.emoji;

import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import com.crystalgui.testsupport.ColumnBoxes;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.Scroller;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.settings.UserSettingsStore;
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

    /** Discord's ten, listed under Frequently Used to a player who has used none. */
    private static final int STARTERS = 10;

    private TextField field;
    private int modifiers;

    @Before
    public void setUp() {
        // declared by the fixture: other fixtures reset the global registry (EditorTestBase says why)
        EmojiCommands.register();
        // An app test before this one leaves its store attached, and the memory would be read back from it
        UserSettingsStore.detachForTesting();
        EmojiMemory.forgetForTesting();
        modifiers = 0;
        TestPlatformService.install().devices(TestPlatformService.holding(() -> modifiers, button -> false));
        ColumnBoxes.remove(document);
        withDefaultStyles();
        field = new TextField();
        field.layout(l -> l.width(300).height(32));
        UIElement root = new UIElement().layout(l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN)
                .width(600).height(600));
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
        assertEquals("every emoji, Discord's 1,940", STARTERS + 1940, picker.listed().size());
        assertEquals("the starters first", "thumbsup", CgEmojiShortcodes.name(picker.listed().get(0).emoji()).replace("+1", "thumbsup"));
        assertEquals("then Discord's order", "grinning", picker.listed().get(STARTERS).name());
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
        for (UIElement at : document.querySelectorAll(".emoji-picker-cell")) {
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
        pressAt(700f * scale, 590f * scale);   // right of the picker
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
        picker.showCategory(CgEmojiShortcodes.categories().size());   // after Frequently Used
        frame();
        boolean flagsInView = false;
        for (UIElement at : document.querySelectorAll(".emoji-picker-heading")) {
            if (at.box() != null && "Flags".equals(((com.crystalgui.widget.text.UIText) at).getText())) flagsInView = true;
        }
        StringBuilder seen = new StringBuilder();
        for (UIElement at : document.querySelectorAll(".emoji-picker-heading")) {
            seen.append('[').append(((com.crystalgui.widget.text.UIText) at).getText()).append(at.box() == null ? " nobox" : "").append(']');
        }
        UIElement grid = document.querySelector(".emoji-picker-grid");
        assertTrue("the Flags heading is in view; scrollTop " + grid.box().scrollTop() + " of " + grid.box().maxScrollTop()
                + " h " + grid.box().height() + " headings " + seen, flagsInView);
    }

    @Test
    public void aFoldedCategoryKeepsOnlyItsHeading() {
        ctrlE();
        EmojiPicker picker = field.emojiPicker();
        int people = CgEmojiShortcodes.categories().get(0).emoji().size();
        picker.toggleCategory(1);
        frame();
        assertEquals(STARTERS + 1940 - people, picker.listed().size());
        picker.showCategory(1);
        frame();
        assertEquals("a jump to it unfolds it", STARTERS + 1940, picker.listed().size());
    }

    @Test
    public void theRailMarksTheCategoryInView() {
        ctrlE();
        frame();
        assertTrue(document.querySelector(".emoji-category-frequent:state(selected)") != null);
        field.emojiPicker().showCategory(4);
        frame();
        frame();
        assertTrue(document.querySelector(".emoji-picker-tab.emoji-category-activity:state(selected)") != null);
    }

    @Test
    public void aSqueezedRailScrollsToTheCategoryInView() {
        ctrlE();
        for (int i = 0; i < 3; i++) document.frame(0.016f, 800, 420);
        UIElement rail = document.querySelector(".emoji-picker-rail");
        UIElement flags = document.querySelector(".emoji-picker-tab.emoji-category-flags");
        assertTrue("too short for eight categories", flags.box().y() + flags.box().height() > rail.box().height());
        field.emojiPicker().showCategory(8);
        for (int i = 0; i < 20; i++) document.frame(0.1f, 800, 420);
        float bottom = flags.box().y() + flags.box().height() - rail.box().scrollTop();
        assertTrue("scrolled into the rail: " + bottom, bottom <= rail.box().height() + 0.5f);
    }

    @Test
    public void aSkinToneIsWhatTypes() {
        ctrlE();
        EmojiPicker picker = field.emojiPicker();
        try {
            picker.setTone(3);
            type("thumbsup");
            key(CgKeyCodes.KEY_RETURN);
            assertEquals(CgEmojiShortcodes.emoji("thumbsup_tone3"), field.getText());
        } finally {
            picker.setTone(0);
        }
    }

    @Test
    public void theToneAppliesToShortcodesAndATypedToneWins() {
        EmojiMemory.setSkinTone(3);
        try {
            type(":thumbsup:");
            assertEquals(CgEmojiShortcodes.emoji("thumbsup_tone3"), field.getText());
            field.setText("");
            type(":thumbsup_tone1:");
            assertEquals(CgEmojiShortcodes.emoji("thumbsup_tone1"), field.getText());
            field.setText("");
            type(":thumbsup::skin-tone-5:");
            assertEquals("one tone, the typed one", CgEmojiShortcodes.emoji("thumbsup_tone5"), field.getText());
            field.setText("");
            type(":wav");
            key(CgKeyCodes.KEY_RETURN);
            assertEquals("the list's too", CgEmojiShortcodes.emoji("wave_tone3"), field.getText());
        } finally {
            EmojiMemory.setSkinTone(0);
        }
    }

    @Test
    public void choosingAToneByHandKeepsThePickerOpen() {
        ctrlE();
        try {
            float[] button = surfaceCentreOf(document.querySelector(".emoji-picker-tone"));
            pressAt(button[0], button[1]);
            frame();
            var choices = document.querySelectorAll(".emoji-picker-tone-choice");
            assertEquals("the default hand and Discord's five tones", 6, choices.size());
            float[] dark = surfaceCentreOf(choices.get(5));
            pressAt(dark[0], dark[1]);
            assertTrue("the picker stayed open", field.emojiPicker().isOpen());
            UIText hand = (UIText) document.querySelector(".emoji-picker-tone");
            assertEquals(CgEmojiShortcodes.emoji("clap_tone5"), hand.getText());
        } finally {
            field.emojiPicker().setTone(0);
        }
    }

    @Test
    public void theAppsZoomLeavesItAndTheShortcodeListTheSameSize() {
        field.layout(l -> l.marginLeft(100).marginTop(20));
        document.styles().setZoom(1.25f, 1.5f);   // a 125 % screen, the app at 150 %
        frame();
        frame();
        ctrlE();
        frame();
        var picker = field.emojiPicker().box();
        assertEquals("the screen's scale only", 623f * 1.25f, picker.width() * picker.zoom(), 1f);
        assertEquals("still under its field", field.box().worldX(), picker.worldX(), 1f);
        assertEquals(field.box().worldY() + (field.box().height() + 1f) * field.box().zoom(), picker.worldY(), 2f);
        field.emojiPicker().hide();
        frame();
        document.focus().requestFocus(field);
        type(":so");
        frame();
        var list = document.querySelector(".emoji-shortcodes").box();
        assertEquals("as wide as the field on screen", field.box().width() * field.box().zoom(), list.width() * list.zoom(), 2f);
        assertEquals(1.25f, list.zoom(), 0.001f);
    }

    @Test
    public void aPressOnTheShortcodeListsScrollBarKeepsItOpen() {
        field.layout(l -> l.marginTop(560));
        frame();
        document.focus().requestFocus(field);
        type(":so");
        for (int i = 0; i < 20; i++) frame();
        UIElement list = document.querySelector(".emoji-shortcodes");
        ScrollerView scroller = (ScrollerView) list.querySelector(".suggestion-scroller");
        Scroller bar = scroller.verticalScroller();
        assertTrue("long enough to scroll", scroller.box().maxScrollTop() > 0f);
        float[] thumb = surfaceCentreOf(bar.thumb());
        pressAt(thumb[0], thumb[1]);
        for (int i = 0; i < 20; i++) frame();
        assertTrue("a press on the thumb", list.box() != null && ((com.crystalgui.widget.overlay.Popover) list).isOpen());
        assertSame(field, document.focus().focused());

        float[] track = surfaceCentreOf(bar.track());
        pressAt(track[0], track[1]);
        for (int i = 0; i < 20; i++) frame();
        assertTrue("a press on the track", ((com.crystalgui.widget.overlay.Popover) list).isOpen());
        assertSame(field, document.focus().focused());
    }

    @Test
    public void typingElsewhereInItGoesToTheSearch() {
        ctrlE();
        TextField search = (TextField) document.focus().focused();
        float[] footer = surfaceCentreOf(document.querySelector(".emoji-picker-preview"));
        pressAt(footer[0], footer[1]);
        assertSame("a press on its scenery keeps the caret", search, document.focus().focused());
        UIElement grid = document.querySelector(".emoji-picker-grid");
        document.focus().requestFocus(grid);
        assertSame(grid, document.focus().focused());
        type("sob");
        assertSame(search, document.focus().focused());
        assertEquals("sob", search.getText());
    }

    @Test
    public void itsScrollThumbKeepsAMinimumLengthAndEndsAtTheTracksEnd() {
        ctrlE();
        for (int i = 0; i < 3; i++) frame();
        ScrollerView grid = (ScrollerView) document.querySelector(".emoji-picker-grid");
        Scroller bar = grid.verticalScroller();
        assertEquals(50f, bar.thumb().box().height(), 0.5f);
        grid.box().setScroll(0f, grid.box().maxScrollTop());
        grid.setScroll(0f, grid.box().maxScrollTop());
        for (int i = 0; i < 5; i++) frame();
        assertEquals(bar.track().box().height(), bar.thumb().box().y() + bar.thumb().box().height(), 0.5f);
    }

    @Test
    public void favouritesComeFirstThenWhatWasUsedMost() {
        EmojiMemory.setFavourite(SOB, true);
        type(":sob:");
        type(":sob:");
        field.setText("");
        ctrlE();
        assertEquals("the favourite", SOB, field.emojiPicker().listed().get(0).emoji());
        assertEquals("then the most used", SOB, field.emojiPicker().listed().get(1).emoji());
        var tabs = document.querySelectorAll(".emoji-picker-tab");
        assertTrue(tabs.get(0).hasClass("emoji-category-favourites"));
        assertTrue(tabs.get(1).hasClass("emoji-category-frequent"));
        assertEquals("one line, before Discord's", 1, document.querySelectorAll(".emoji-picker-separator").size());
    }

    @Test
    public void whatIsUsedRisesInASearchAndInTheShortcodes() {
        ctrlE();
        type("so");
        String first = field.emojiPicker().listed().get(0).name();
        assertNotEquals("unused, others match better", "sob", first);
        key(CgKeyCodes.KEY_ESCAPE);

        for (int i = 0; i < 4; i++) EmojiMemory.used(SOB);
        ctrlE();
        type("so");
        assertEquals("sob", field.emojiPicker().listed().get(0).name());
        key(CgKeyCodes.KEY_ESCAPE);

        type(":so");
        key(CgKeyCodes.KEY_RETURN);
        assertEquals("first in the list too", SOB, field.getText());
    }

    @Test
    public void aRightPressOffersFavouriteWhichKeepsThePickerOpen() {
        ctrlE();
        field.emojiPicker().showCategory(1);
        frame();
        frame();
        UIText cell = null;
        for (UIElement at : document.querySelectorAll(".emoji-picker-cell")) {
            // one well inside the grid, clear of the pinned heading
            if (at.box() != null && at instanceof UIText text && !text.getText().isEmpty()
                    && at.box().worldY() > document.querySelector(".emoji-picker-pinned").box().worldY() + 100
                    && at.box().worldY() < document.querySelector(".emoji-picker-pinned").box().worldY() + 200) {
                cell = text;
                break;
            }
        }
        assertNotNull(cell);
        String emoji = cell.getText();
        float[] centre = surfaceCentreOf(cell);
        int x = Math.round(centre[0]), y = Math.round(centre[1]);
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 0L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 0L));
        for (int i = 0; i < 20; i++) document.frame(0.05f, 800, 800);
        var items = document.querySelectorAll(".emoji-picker-menu menuitem");
        assertEquals(2, items.size());
        assertTrue("the picker stayed", field.emojiPicker().isOpen());
        assertEquals("a right press types nothing", "", field.getText());

        UIElement grid = document.querySelector(".emoji-picker-grid");
        String before = document.querySelector(".emoji-picker-tab:state(selected)").classes().toString();
        float[] favourite = surfaceCentreOf(items.get(0));
        pressAt(favourite[0], favourite[1]);
        for (int i = 0; i < 20; i++) document.frame(0.05f, 800, 800);
        assertEquals(java.util.List.of(emoji), EmojiMemory.favourites());
        assertTrue("the picker stayed", field.emojiPicker().isOpen());
        assertNotNull("its category appeared", document.querySelector(".emoji-picker-tab.emoji-category-favourites"));
        assertEquals("the view stayed on its category", before,
                document.querySelector(".emoji-picker-tab:state(selected)").classes().toString());
        assertTrue("scrolled " + grid.box().scrollTop(), grid.box().scrollTop() > 0f);

        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, -1, false, 0f, 0L));
        frame();
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, true, 0f, 0L));
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.RIGHT_BUTTON, false, 0f, 0L));
        for (int i = 0; i < 20; i++) document.frame(0.05f, 800, 800);
        key(CgKeyCodes.KEY_ESCAPE);
        for (int i = 0; i < 20; i++) document.frame(0.05f, 800, 800);
        assertTrue("Escape closed the menu alone", field.emojiPicker().isOpen());
        type("sob");
        TextField search = (TextField) document.focus().focused();
        assertNotSame("typing is the search's again", field, search);
        assertEquals("sob", search.getText());
    }

    private static float[] surfaceCentreOf(UIElement element) {
        var box = element.box();
        float scale = element.document().styles().layoutZoom();
        return new float[] {box.worldX() + box.width() / 2f * scale, box.worldY() + box.height() / 2f * scale};
    }
}
