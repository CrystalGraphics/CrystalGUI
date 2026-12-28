package com.crystalgui.ui.service;

import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.testsupport.UiTestBase;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.CutEvent;
import com.crystalgui.ui.event.PasteEvent;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** What crosses to other programs by format, and who gets a say in a paste. */
public class ClipboardFormsTest extends UiTestBase {

    private final UIDocument document = new UIDocument();
    private final UiClipboard clipboard = UiClipboard.process();
    private final UIElement page = new UIElement();
    private final UIElement field = new UIElement();

    @Before
    public void tree() {
        TestPlatformService.install();
        clipboard.clear();
        page.append(field);
        document.append(page);
    }

    private static void copiedElsewhere(String format, String content) {
        Map<String, byte[]> forms = new LinkedHashMap<>();
        forms.put(format, content.getBytes(StandardCharsets.UTF_8));
        CgClipboard.write(forms);
    }

    @Test
    public void everyFormOfACopyReachesTheSystem() {
        clipboard.put(TransferData.of(new TransferHtml("<b>Five</b> fangs"), "Five fangs"));

        assertEquals("Five fangs", CgClipboard.get());
        assertEquals("<b>Five</b> fangs", new String(CgClipboard.read(CgClipboard.HTML), StandardCharsets.UTF_8));
    }

    @Test
    public void filesGoOutAndComeBackWithTheirCut() {
        Path file = Paths.get("a folder", "\u72FC.png").toAbsolutePath();
        clipboard.put(TransferData.of(new TransferFiles(List.of(file), true)));
        clipboard.clear();

        TransferFiles read = clipboard.read(TransferFiles.class).result();
        assertEquals(List.of(file), read.files());
        assertTrue(read.cut());
    }

    @Test
    public void anotherProgramsHtmlIsRead() {
        copiedElsewhere(CgClipboard.HTML, "<i>hi</i>");

        assertEquals("<i>hi</i>", clipboard.read(TransferHtml.class).result().html());
        assertNull(clipboard.read(String.class).result());
    }

    @Test
    public void aPasteGoesToTheWidgetsTextWhenNothingSteps() {
        copiedElsewhere(CgClipboard.TEXT, "one\r\ntwo");
        List<String> pasted = new ArrayList<>();

        clipboard.paste(field, pasted::add);

        assertEquals(List.of("one\ntwo"), pasted);
    }

    @Test
    public void theInnermostProviderTakesWhatItCan() {
        copiedElsewhere(CgClipboard.HTML, "<i>hi</i>");
        List<String> taken = new ArrayList<>();
        TransferProvider.of(TransferHtml.class, "Outer", html -> taken.add("outer")).on(page);
        TransferProvider.of(TransferFiles.class, "Files", files -> taken.add("files")).on(field);
        TransferProvider.of(TransferHtml.class, "Inner", html -> taken.add("inner " + html.html())).on(field);

        clipboard.paste(field, text -> taken.add("text"));

        assertEquals(List.of("inner <i>hi</i>"), taken);
    }

    @Test
    public void aProviderThatFindsNothingLeavesTheTextToBePasted() {
        Map<String, byte[]> forms = new LinkedHashMap<>();
        forms.put(CgClipboard.FILES, "https://example.com/".getBytes(StandardCharsets.UTF_8));
        forms.put(CgClipboard.TEXT, "https://example.com/".getBytes(StandardCharsets.UTF_8));
        CgClipboard.write(forms);
        List<String> done = new ArrayList<>();
        TransferProvider.of(TransferFiles.class, "Files", files -> done.add("files")).on(field);

        clipboard.paste(field, done::add);

        assertEquals("a link is no file", List.of("https://example.com/"), done);
    }

    @Test
    public void aFormPastTheLimitIsNotRead() {
        copiedElsewhere(CgClipboard.TEXT, "too long");
        int most = UiClipboard.most;
        UiClipboard.most = 4;
        try {
            assertNull(clipboard.read(String.class).result());
        } finally {
            UiClipboard.most = most;
        }
    }

    @Test
    public void filesPasteAsTheirPathsWhereOnlyTextGoes() {
        Path one = Paths.get("one.txt").toAbsolutePath(), two = Paths.get("two.txt").toAbsolutePath();
        clipboard.put(TransferData.of(TransferFiles.copied(one, two)));
        List<String> pasted = new ArrayList<>();

        clipboard.paste(field, pasted::add);

        assertEquals(List.of(one + "\n" + two), pasted);
    }

    @Test
    public void aListenerCanStopAPasteAndACut() {
        copiedElsewhere(CgClipboard.TEXT, "kept");
        page.events.getGroup(PasteEvent.class).connect(event -> event.preventDefault());
        page.events.getGroup(CutEvent.class).connect(event -> event.preventDefault());
        List<String> done = new ArrayList<>();

        clipboard.paste(field, done::add);
        clipboard.cut(field, "words", () -> done.add("removed"));

        assertTrue(done.isEmpty());
        assertEquals("kept", CgClipboard.get());
    }
}
