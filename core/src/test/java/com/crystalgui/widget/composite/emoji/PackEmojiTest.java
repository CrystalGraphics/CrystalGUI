package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.api.emoji.CgEmojiPack;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.asset.load.CgAssetRef;
import com.crystalgraphics.asset.load.CgVfxAssets;
import com.crystalgraphics.asset.registry.CgAssetRegistry;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.settings.UserSettingsStore;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A pack emoji's token is one character in a text field, and what the shortcode list and the picker write. */
public class PackEmojiTest extends UiDocumentTestBase {

    private static final String KEK = "<alpha:kek>", POG = "<alpha:pog>";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private CgVfxAssets assets;
    private TextField field;
    private int modifiers;

    @Before
    public void setUp() throws Exception {
        assets = new CgVfxAssets(new CgAssetRegistry());
        CgVfxAssets.install(assets);
        pack("alpha", "kek", "pog");
        pack("beta", "kek");
        EmojiCommands.register();
        // An app test before this one leaves its store attached, and the memory would be read back from it
        UserSettingsStore.detachForTesting();
        EmojiMemory.forgetForTesting();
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

    @After
    public void forgetPacks() {
        CgVfxAssets.install(new CgVfxAssets(new CgAssetRegistry()));
    }

    @Test
    public void theCaretCrossesAndDeletesATokenWhole() {
        field.setText("a" + KEK + "b");
        key(CgKeyCodes.KEY_END);
        key(CgKeyCodes.KEY_LEFT);
        key(CgKeyCodes.KEY_LEFT);
        assertEquals("before the token", 1, field.getCaret());
        key(CgKeyCodes.KEY_RIGHT);
        assertEquals(1 + KEK.length(), field.getCaret());
        key(CgKeyCodes.KEY_BACK);
        assertEquals("ab", field.getText());

        field.setText("a" + KEK + "b");
        key(CgKeyCodes.KEY_HOME);
        key(CgKeyCodes.KEY_RIGHT);
        key(CgKeyCodes.KEY_DELETE);
        assertEquals("ab", field.getText());
    }

    @Test
    public void aSelectionTakesATokenWholeAndCopiesItWritten() {
        field.setText("hi " + KEK);
        key(CgKeyCodes.KEY_END);
        modifiers = CgModifiers.SHIFT;
        key(CgKeyCodes.KEY_LEFT);
        modifiers = 0;
        assertEquals("what copy takes", KEK, field.getSelectedText());

        modifiers = CgModifiers.CTRL;
        key(CgKeyCodes.KEY_END);
        key(CgKeyCodes.KEY_LEFT);
        modifiers = 0;
        assertEquals("a word of its own", 3, field.getCaret());
    }

    @Test
    public void aClickNeverLandsInside() {
        field.setText(KEK);
        frame();
        for (int x = 0; x < 120; x++) {
            int at = field.indexAt(x);
            assertTrue("x " + x + " -> " + at, at == 0 || at == KEK.length());
        }
    }

    @Test
    public void typingAWholeNameWritesItsToken() {
        type(":pog:");
        assertEquals(POG, field.getText());
        field.setText("");
        type(":kek~1:");
        assertEquals("the second pack's kek", "<beta:kek>", field.getText());
        field.setText("");
        type(":sob:");
        assertEquals("Discord's still convert", new String(Character.toChars(0x1F62D)), field.getText());
    }

    @Test
    public void theListRanksPackEmojiAmongDiscords() {
        type(":ke");
        List<String> rows = new ArrayList<>();
        for (UIElement row : document.querySelectorAll(".emoji-shortcode")) {
            if (row.box() != null) rows.add(((UIText) row.children().get(1)).getText());
        }
        // ke is a whole word of Kenya's flag, which Discord ranks above a name merely starting with it
        assertEquals(rows.toString(), List.of(":flag_ke:", ":kek:", ":kek~1:", ":key:"), rows.subList(0, 4));
        key(CgKeyCodes.KEY_DOWN);
        key(CgKeyCodes.KEY_RETURN);
        assertEquals(KEK, field.getText());
    }

    @Test
    public void thePickerHasASectionForEachPackAndFollowsOnes() throws Exception {
        EmojiMemory.setFavourite(KEK, true);
        EmojiPicker picker = field.emojiPicker();
        picker.openPicker();
        frame();
        // The favourite, then Frequently Used's ten starters, then the packs
        assertEquals("a pack's emoji kept as a favourite", KEK, picker.listed().get(0).emoji());
        assertEquals("alpha's first", KEK, picker.listed().get(11).emoji());
        assertEquals("then beta's", "<beta:kek>", picker.listed().get(13).emoji());
        assertEquals("then Discord's", "grinning", picker.listed().get(14).name());
        assertEquals(1954, picker.listed().size());

        pack("gamma", "yep");
        frame();
        frame();
        assertEquals("dropped in while open", 1955, picker.listed().size());

        List<String> names = new ArrayList<>();
        for (UIElement tip : document.querySelectorAll("." + EmojiPicker.TIP_CLASS)) {
            names.add(((Tooltip) tip).getLabel().getText());
        }
        assertEquals("a name beside each rail button", 13, names.size());
        assertTrue(names.toString(), names.containsAll(List.of("alpha", "beta", "gamma", "People", "Flags")));

        UIElement line = (UIElement) document.querySelector("." + EmojiPicker.SEPARATOR_CLASS);
        int at = line.parentElement().children().indexOf(line);
        assertEquals("after the player's two and the three packs' buttons, once", 5, at);
        assertEquals(1, document.querySelectorAll("." + EmojiPicker.SEPARATOR_CLASS).size());

        // The picture fills its rounded box: the box is square at the font's size, the text centred on it
        UIElement frame = (UIElement) document.querySelector("." + EmojiPicker.TAB_CLASS + " ." + EmojiPicker.PACK_FRAME_CLASS);
        UIElement drawn = frame.children().get(0);
        assertEquals(32f, frame.box().width(), 0.5f);
        assertEquals(32f, frame.box().height(), 0.5f);
        assertEquals(32f, drawn.box().width(), 0.5f);
        assertEquals(frame.box().worldY() + 16, drawn.box().worldY() + drawn.box().height() / 2f, 0.75f);
        // Opening names the first emoji, alpha's: the footer says whose it is and shows its pack's icon at the right
        assertEquals("alpha", ((UIText) document.querySelector("." + EmojiPicker.PREVIEW_PACK_CLASS)).getText());
        UIElement footer = (UIElement) document.querySelector("." + EmojiPicker.PREVIEW_CLASS);
        UIElement server = (UIElement) footer.querySelector("." + EmojiPicker.PACK_FRAME_CLASS);
        assertEquals(40f, server.box().width(), 0.5f);
        assertEquals(footer.box().worldX() + footer.box().width() - 14, server.box().worldX() + 40, 1f);
        UIElement from = (UIElement) footer.querySelector("." + EmojiPicker.PREVIEW_FROM_CLASS);
        UIElement word = from.children().get(0), pack = from.children().get(1);
        assertEquals("smaller than the name above it", 15f, word.getStyle().getGeneralGroup().fontSize(), 0.01f);
        assertEquals(15f, pack.getStyle().getGeneralGroup().fontSize(), 0.01f);
        assertEquals("a gap after 'from'", word.box().worldX() + word.box().width() + 5, pack.box().worldX(), 1f);

        picker.pick(picker.listed().get(0));
        assertEquals(KEK, field.getText());
    }

    @Test
    public void theEditorTreatsATokenAsOneCharacterToo() {
        TextEditor editor = new TextEditor();
        editor.layout(l -> l.width(400).height(200));
        field.parentElement().append(editor);
        frame();
        document.focus().requestFocus(editor);
        editor.setText("a" + KEK + "b\nsecond line");
        int end = 1 + KEK.length();

        editor.setCaret(1);
        key(CgKeyCodes.KEY_RIGHT);
        assertEquals("crossed whole", end, editor.getCaret());
        key(CgKeyCodes.KEY_LEFT);
        assertEquals(1, editor.getCaret());
        editor.setCaret(4);
        assertEquals("never inside", end, editor.getCaret());
        modifiers = CgModifiers.SHIFT;
        key(CgKeyCodes.KEY_LEFT);
        modifiers = 0;
        assertEquals(KEK, editor.getText().substring(editor.selections().primary().start(),
                editor.selections().primary().end()));

        editor.setCaret(end);
        key(CgKeyCodes.KEY_BACK);
        assertEquals("ab\nsecond line", editor.getText());
        editor.setText("a" + KEK + "b");
        editor.setCaret(1);
        key(CgKeyCodes.KEY_DELETE);
        assertEquals("ab", editor.getText());

        editor.setEmojiPictures(false);
        editor.setText("a" + KEK + "b");
        editor.setCaret(4);
        assertEquals("off, it is its characters", 4, editor.getCaret());
    }

    @Test
    public void aSoftWrappedEditorRewrapsWhenAPackArrives() throws Exception {
        TextEditor editor = new TextEditor();
        editor.layout(l -> l.width(160).height(200));
        field.parentElement().append(editor);
        editor.setSoftWrap(true);
        editor.setText("<gamma:aa> <gamma:aa> <gamma:aa> <gamma:aa> <gamma:aa> <gamma:aa>");
        frame();
        frame();
        int written = editor.viewLineCount();
        assertTrue("wrapped as written: " + written, written > 1);

        pack("gamma", "aa");
        frame();
        assertTrue("six pictures take fewer lines than " + written, editor.viewLineCount() < written);
    }

    private void pack(String namespace, String... names) throws Exception {
        Path pack = folder.newFolder(namespace).toPath();
        for (String name : names) {
            ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB), "png",
                    Files.createFile(pack.resolve(name + ".png")).toFile());
        }
        CgAssetRef<CgEmojiPack> ref = CgEmojiPacks.mount(pack);
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (ref.loaded() == null) {
            assets.drain();
            assertTrue("did not load: " + ref.failure(), System.nanoTime() < deadline);
            Thread.sleep(1);
        }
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
}
