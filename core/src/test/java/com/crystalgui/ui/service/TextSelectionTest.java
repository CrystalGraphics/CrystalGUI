package com.crystalgui.ui.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.joml.Vector2f;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.core.data.DataContext;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.text.PageWords;
import com.crystalgui.ui.box.SelectionPaint;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.service.SelectableText;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.desktop.notification.NotificationCard;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.html.element.HtmlHost;
import java.util.List;
import java.util.ArrayList;
import com.crystalgui.ui.event.CopyEvent;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.TextEditor;

/** One selection across {@code user-select: text} labels and an {@code svg}'s text, made by the pointer. */
public class TextSelectionTest {

    private final UIDocument document = new UIDocument();
    private final UIElement panel = new UIElement();
    private final UIText first = new UIText("alpha beta");
    private final UIText second = new UIText("gamma");
    private SvgElement svg;

    @Before
    public void open() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(".pick { user-select: text; flex-direction: column; width: 200px; }"
                + " .pick svg { width: 200px; height: 40px; }"));
        panel.addClass("pick");
        svg = SvgElement.parse("<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 40'><text x='0' y='20' font-size='16'>delta</text></svg>");
        panel.append(first);
        panel.append(second);
        panel.append(svg);
        document.append(panel);
        frame();
    }

    private void frame() {
        document.frame(0.016f, 400, 300);
    }

    private static Vector2f at(UIElement element, float x, float y) {
        return Transform2D.apply(element.box().localToWorld(), x, y);
    }

    private void mouse(Vector2f at, int button, boolean down) {
        document.input().consumeMouseEvent(new CgSystemInput.Mouse.Event(Math.round(at.x()), Math.round(at.y()), 0, 0,
                button, down, 0f, 1L));
        frame();
    }

    private void drag(Vector2f from, Vector2f to) {
        mouse(from, CgMouseCodes.LEFT_BUTTON, true);
        mouse(to, -1, false);
        mouse(to, CgMouseCodes.LEFT_BUTTON, false);
    }

    @Test
    public void aPressMayTakeAwayWhatItLandedOn() {
        first.onMouseDown.connect(event -> first.removeSelf());
        mouse(at(first, 2f, 2f), CgMouseCodes.LEFT_BUTTON, true);
        mouse(at(second, 2f, 2f), CgMouseCodes.LEFT_BUTTON, false);
    }

    @Test
    public void itsColourIsTheThemesAndGreyWhereTheWindowIsBehind() {
        assertEquals(colour("--text-selection-bg"), SelectionPaint.background(first));
        document.setState("window-behind", true);
        frame();
        assertEquals(colour("--selection-inactive-bg"), SelectionPaint.background(first));
    }

    @Test
    public void itIsGreyOnceTheFocusGoesElsewhere() {
        UIElement view = new UIElement();
        UIElement projects = new UIElement();
        view.setFocusPolicy(FocusPolicy.CLICK);
        projects.setFocusPolicy(FocusPolicy.CLICK);
        document.append(view);
        document.append(projects);
        view.append(panel);
        frame();
        drag(at(first, 1, 5), at(first, 30, 5));
        assertEquals(colour("--text-selection-bg"), SelectionPaint.background(first));
        frame();
        long drawn = first.box().innerRevision();
        document.focus().requestFocus(projects);
        frame();
        frame();
        // Its paint is kept from frame to frame, so the colour alone changes nothing on screen
        assertNotEquals(drawn, first.box().innerRevision());
        assertEquals(colour("--selection-inactive-bg"), SelectionPaint.background(first));
        document.focus().requestFocus(view);
        assertEquals(colour("--text-selection-bg"), SelectionPaint.background(first));
    }

    @Test
    public void aCodeEditorsSelectionIsGreyOnceTheFocusGoesElsewhere() {
        TextEditor editor = new TextEditor("alpha");
        editor.layout(l -> l.width(200).height(100));
        UIElement projects = new UIElement();
        projects.setFocusPolicy(FocusPolicy.CLICK);
        document.append(editor);
        document.append(projects);
        frame();
        document.focus().requestFocus(editor);
        chord(CgKeyCodes.KEY_A, CgModifiers.CTRL);
        frame();
        assertEquals(colour("--editor-selection-bg"), selectionBand(editor));
        document.focus().requestFocus(projects);
        frame();
        assertEquals(colour("--selection-inactive-bg"), selectionBand(editor));
    }

    private int selectionBand(TextEditor editor) {
        for (UIElement each : editor.composedSubtree()) {
            if (each.hasClass(TextEditor.SELECTION_CLASS)) {
                return each.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
            }
        }
        throw new AssertionError("no selection band");
    }

    @Test
    public void aRuleGivingOnlyTheLettersAColourHasNoBackground() {
        document.styles().addStylesheet(StyleSheet.parse(".pick::selection { color: #ff0000; }"));
        frame();
        assertEquals(0, SelectionPaint.background(first));
        assertEquals(0xFFFF0000, SelectionPaint.color(first));
    }

    @Test
    public void aDragOverANotificationCardTakesItsWords() {
        document.removeAll();
        NotificationCard card = new NotificationCard(Notification.warning("Could not reload orrery.css"));
        document.append(card);
        frame();
        mouse(at(card, 39, 14), -1, false);
        assertEquals(Cursor.TEXT, document.input().currentCursor());
        // Past the words, inside the box that holds them
        mouse(at(card, card.box().width() - 40, card.box().height() - 8), -1, false);
        assertEquals(Cursor.DEFAULT, document.input().currentCursor());
        drag(at(card, 39, 14), at(card, card.box().width() - 6, card.box().height() - 6));
        assertEquals("Could not reload orrery.css", document.selection().text());
    }

    @Test
    public void thePointerIsAnIBeamOverAQuestionsWords() {
        InputDialog.confirm(panel, "Delete", "Delete orrery.css?", "Yes", () -> {});
        frame();
        frame();
        for (UIElement each : document.composedSubtree()) {
            if (each instanceof UIText text && text.getText().startsWith("Delete orrery")) {
                mouse(at(text, 8f, text.box().height() / 2f), -1, false);
                assertEquals(Cursor.TEXT, document.input().currentCursor());
                return;
            }
        }
        throw new AssertionError("no caption");
    }

    private HtmlView page(String html) {
        document.removeAll();
        HtmlView view = new HtmlView(HtmlHost.NONE);
        view.show(HtmlParser.document(html));
        document.append(view);
        frame();
        return view;
    }

    private UIElement byId(HtmlView view, String id) {
        for (UIElement each : view.composedSubtree()) {
            if (id.equals(each.id())) return each;
        }
        throw new AssertionError("no #" + id);
    }

    private String draggedAcross(UIElement element) {
        document.selection().clear();
        float middle = element.box().height() / 2;
        drag(at(element, 2, middle), at(element, element.box().width() - 2, middle));
        return document.selection().text();
    }

    // web-platform-tests css-ui/user-select-button.html
    @Test
    public void aButtonsWordsAreSelectedFromOutsideItAndNeverFromInside() {
        HtmlView view = page("<style>.ust { user-select: text } .usn { user-select: none } div { width: 90px }</style>"
                + "<div id=auto>A<button id=b1>button</button></div>"
                + "<div id=text class=ust>A<button id=b2>button</button></div>"
                + "<div id=none class=usn>A<button id=b3>button</button></div>");
        assertEquals("", draggedAcross(byId(view, "b1")));
        assertEquals("Abutton", draggedAcross(byId(view, "auto")));
        assertEquals("", draggedAcross(byId(view, "b2")));
        assertEquals("Abutton", draggedAcross(byId(view, "text")));
        assertEquals("", draggedAcross(byId(view, "b3")));
        assertEquals("", draggedAcross(byId(view, "none")));
    }

    // web-platform-tests css-ui/user-select-001.html
    @Test
    public void aWordInTextInsideAnUnselectableRootIsSelectedByTwoPresses() {
        HtmlView view = page("<style>:root { user-select: none }</style>"
                + "<span style='user-select: text'><div>Let's select this <b id=target>word</b></div></span>");
        UIElement target = byId(view, "target");
        Vector2f middle = at(target, target.box().width() / 2, target.box().height() / 2);
        for (int i = 0; i < 2; i++) {
            mouse(middle, CgMouseCodes.LEFT_BUTTON, true);
            mouse(middle, CgMouseCodes.LEFT_BUTTON, false);
        }
        assertEquals("word", document.selection().text());
    }

    private int colour(String token) {
        return ColorValue.parseCssColor(first.variable(token));
    }

    @Test
    public void aDragRunsFromALabelIntoAnSvg() {
        drag(at(first, 0.5f, first.box().height() / 2f), at(svg, 190f, 16f));
        assertEquals("alpha beta\ngamma\ndelta", document.selection().text());
    }

    @Test
    public void aDragRunsBackFromAnSvgToALabel() {
        drag(at(svg, 30f, 16f), at(second, 0.5f, second.box().height() / 2f));
        assertTrue(document.selection().text(), document.selection().text().startsWith("gamma\nde"));
    }

    @Test
    public void aSecondPressTakesTheWordAndAPressElsewhereDropsIt() {
        Vector2f word = at(first, 4f, first.box().height() / 2f);
        mouse(word, CgMouseCodes.LEFT_BUTTON, true);
        mouse(word, CgMouseCodes.LEFT_BUTTON, false);
        mouse(word, CgMouseCodes.LEFT_BUTTON, true);
        mouse(word, CgMouseCodes.LEFT_BUTTON, false);
        // On Windows a double press takes the space after the word, as in Chrome
        assertEquals("alpha beta".substring(0, PageWords.wordAt("alpha beta", 0)[1]), document.selection().text());
        Vector2f away = new Vector2f(390f, 290f);
        mouse(away, CgMouseCodes.LEFT_BUTTON, true);
        mouse(away, CgMouseCodes.LEFT_BUTTON, false);
        assertTrue(document.selection().isEmpty());
    }

    @Test
    public void shiftWithArrowsMovesTheFarEndAndCtrlATakesThePage() {
        panel.addClass("page");
        document.styles().addStylesheet(StyleSheet.parse(".page { user-select: contain; }"));
        frame();
        drag(at(first, 0.5f, first.box().height() / 2f), at(second, 0.5f, second.box().height() / 2f));
        assertEquals("alpha beta\n", document.selection().text());
        chord(CgKeyCodes.KEY_RIGHT, CgModifiers.SHIFT);
        assertEquals("alpha beta\ng", document.selection().text());
        assertEquals("alpha beta\ng", document.selection().text());
        chord(CgKeyCodes.KEY_END, CgModifiers.SHIFT);
        assertEquals("alpha beta\ngamma", document.selection().text());
        chord(CgKeyCodes.KEY_HOME, CgModifiers.SHIFT | CgModifiers.CTRL);
        assertEquals("a shrunk selection is a caret, which keys leave be", "", document.selection().text());
        chord(CgKeyCodes.KEY_A, CgModifiers.CTRL);
        assertEquals("alpha beta\ngamma\ndelta", document.selection().text());
    }

    private void chord(int key, int held) {
        TestPlatformService.install();
        TestPlatformService.holdModifiers(held);
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, key, true, false, 1L));
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, key, false, false, 1L));
        TestPlatformService.holdModifiers(0);
        frame();
    }

    @Test
    public void thePointerIsAnIBeamOverSelectableTextAlone() {
        mouse(at(first, 4f, first.box().height() / 2f), -1, false);
        assertEquals(Cursor.TEXT, document.input().currentCursor());
        panel.removeClass("pick");
        frame();
        mouse(at(first, 6f, first.box().height() / 2f), -1, false);
        assertEquals(Cursor.DEFAULT, document.input().currentCursor());
    }

    @Test
    public void aRightPressOffersSelectAllForWhatIsUnderIt() {
        Vector2f word = at(first, 4f, first.box().height() / 2f);
        mouse(word, CgMouseCodes.RIGHT_BUTTON, true);
        mouse(word, CgMouseCodes.RIGHT_BUTTON, false);
        ClipboardActions actions = DataContext.from(first).get(UiDataKeys.CLIPBOARD);
        assertTrue(actions.canSelectPage());
        assertTrue("nothing is selected yet", !actions.canCopy());
        actions.selectPage();
        assertEquals("alpha beta\ngamma\ndelta", document.selection().text().trim());
    }

    @Test
    public void aDragHeldBelowWhatScrollsBringsTheRestInAndTakesIt() {
        document.styles().addStylesheet(StyleSheet.parse(".list { user-select: text; flex-direction: column;"
                + " width: 200px; height: 60px; overflow: auto; }"));
        UIElement list = new UIElement();
        list.addClass("list");
        for (int i = 0; i < 30; i++) list.append(new UIText("line " + i));
        document.remove(panel);
        document.append(list);
        frame();
        UIElement top = list.composedChildren().get(0);
        mouse(at(top, 1f, top.box().height() / 2f), CgMouseCodes.LEFT_BUTTON, true);
        Vector2f below = at(list, 100f, list.box().height() + 40f);
        mouse(below, -1, false);
        for (int i = 0; i < 120; i++) frame();
        mouse(below, CgMouseCodes.LEFT_BUTTON, false);
        assertEquals(list.box().maxScrollTop(), list.box().scrollTop(), 1f);
        assertTrue(document.selection().text(), document.selection().text().trim().endsWith("line 29"));
    }

    @Test
    public void aRightPressOnALinkInAPreviewIsAboutTheLink() {
        HtmlView view = new HtmlView(HtmlHost.NONE).show(HtmlParser.document("<p><a href='https://example.com/'>the link</a></p>"));
        view.addClass("page");
        document.styles().addStylesheet(StyleSheet.parse(".page { user-select: contain; width: 200px; height: 120px; }"));
        document.remove(panel);
        document.append(view);
        frame();
        frame();
        UIElement link = null;
        for (UIElement each : view.composedSubtree()) if (each instanceof HtmlTag tag && tag.html().tag().equals("a")) link = each;
        Vector2f on = at(link, link.box().width() / 2f, link.box().height() / 2f);
        mouse(on, CgMouseCodes.RIGHT_BUTTON, true);
        mouse(on, CgMouseCodes.RIGHT_BUTTON, false);
        assertEquals("https://example.com/", DataContext.from(view).get(UiDataKeys.LINK).address());
    }

    @Test
    public void aPressBesideALinkBlockSelects() {
        HtmlView view = page("<p id='one'>one two</p><a href='https://example.com/' style='display:block'>card</a>"
                + "<div id='gap' style='height:60px'></div>");
        UIElement gap = byId(view, "gap");
        drag(at(gap, 150f, 30f), at(byId(view, "one"), 0f, 5f));
        assertEquals("one two\n\ncard", document.selection().text().trim());
    }

    @Test
    public void itStaysOnItsWordsWhileThePageIsTypedInto() {
        HtmlView view = new HtmlView(HtmlHost.NONE).show(HtmlParser.document("<p>one two three</p><p>four</p>"));
        view.addClass("page");
        document.styles().addStylesheet(StyleSheet.parse(".page { user-select: contain; width: 200px; height: 200px; }"));
        document.remove(panel);
        document.append(view);
        frame();
        UIElement words = null;
        for (UIElement each : view.composedSubtree()) {
            if (each instanceof UIText text && text.readText().startsWith("one") && words == null) words = text;
        }
        document.selection().set(TextPlace.of(words, 4), TextPlace.of(words, 7));
        assertEquals("two", document.selection().text());
        view.update(HtmlParser.document("<p>and one two three</p><p>four</p>"));
        frame();
        assertEquals("two", document.selection().text());
        view.update(HtmlParser.document("<p>new</p><p>and one two three</p><p>four</p>"));
        frame();
        assertEquals("two", document.selection().text());
        view.update(HtmlParser.document("<p>new</p><p>and one tXwo three</p><p>four</p>"));
        frame();
        assertEquals("tXwo", document.selection().text());
        view.update(HtmlParser.document("<p>new</p><p>four</p>"));
        frame();
        assertTrue(document.selection().text(), document.selection().isEmpty());
    }

    @Test
    public void blocksLeftOutForBeingFarAwayAreStillCopied() {
        document.styles().addStylesheet(StyleSheet.parse(".list { user-select: contain; flex-direction: column;"
                + " width: 200px; height: 60px; overflow: auto; }"
                + " .far { content-visibility: auto; contain-intrinsic-size: auto 20px; height: 20px; }"));
        UIElement list = new UIElement();
        list.addClass("list");
        for (int i = 0; i < 30; i++) {
            UIElement row = new UIElement();
            row.addClass("far");
            row.append(new UIText("line " + i));
            list.append(row);
        }
        document.remove(panel);
        document.append(list);
        frame();
        frame();
        document.selection().selectAll(list);
        assertTrue(document.selection().text(), document.selection().text().trim().endsWith("line 29"));
    }

    @Test
    public void movingEitherEndAboutMarksEveryTextAsItNowIs() {
        List<UIText> lines = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            UIText line = new UIText("abcdef");
            lines.add(line);
            panel.append(line);
        }
        frame();
        TextPlace still = TextPlace.of(lines.get(3), 2);
        // Forwards, back, across the still end and out again; then the same moving the start
        int[][] moves = {{5, 3}, {7, 1}, {7, 4}, {4, 6}, {3, 5}, {1, 2}, {0, 0}, {2, 4}, {3, 0}, {6, 6}};
        for (int[] move : moves) {
            document.selection().set(still, TextPlace.of(lines.get(move[0]), move[1]));
            int anchor = 3 * 10 + 2, focus = move[0] * 10 + move[1];
            for (int i = 0; i < lines.size(); i++) {
                int from = Math.max(0, Math.min(6, Math.min(anchor, focus) - i * 10));
                int to = Math.max(0, Math.min(6, Math.max(anchor, focus) - i * 10));
                String where = "to " + move[0] + ":" + move[1] + ", line " + i;
                assertEquals(where, to > from, document.selection().isIn(lines.get(i)));
                if (to > from) {
                    assertEquals(where, from, lines.get(i).selectionStart());
                    assertEquals(where, to, lines.get(i).selectionEnd());
                }
            }
        }
    }

    @Test
    public void aPageIsHighlightedAsABrowserDoesItUnlessItSaysOtherwise() {
        HtmlView view = new HtmlView(HtmlHost.NONE);
        view.show(HtmlParser.document("<style>.own::selection { color: red }</style><p>page</p><p class=own>own</p>"));
        document.append(view);
        frame();
        int checked = 0;
        for (UIElement each : view.composedSubtree()) {
            if (!(each instanceof SelectableText)) continue;
            boolean own = each.composedParent().hasClass("own");
            if (!own) assertEquals(0xCC0041C6, SelectionPaint.background(each));
            else assertEquals(0, SelectionPaint.background(each));
            checked++;
        }
        assertEquals(2, checked);
    }

    @Test
    public void aPictureOfAPageTheSelectionRunsOverIsTinted() {
        HtmlView view = new HtmlView(HtmlHost.NONE);
        view.show(HtmlParser.document("<div>a<img src='missing.png' width='20' height='20'>b</div>"));
        document.append(view);
        frame();
        document.selection().selectAll(view);
        boolean tinted = false;
        for (UIElement each : view.composedSubtree()) tinted |= document.selection().tints(each);
        assertTrue(tinted);
    }

    @Test
    public void aPageHearsTheCopyAndCanChangeIt() {
        int[] changes = {0};
        document.selection().onChanged.connect(() -> changes[0]++);
        document.selection().selectAll(panel);
        document.selection().selectAll(panel);
        assertEquals(1, changes[0]);
        String[] heard = {null};
        panel.events.getGroup(CopyEvent.class).connect(event -> {
            heard[0] = event.text();
            event.preventDefault();
        });
        DataContext.from(first).get(UiDataKeys.CLIPBOARD).copy();
        assertEquals(document.selection().text(), heard[0]);
    }

    @Test
    public void anAppsLabelThatDoesNotSayIsNotSelected() {
        panel.removeClass("pick");
        frame();
        drag(at(first, 0.5f, 4f), at(second, 40f, 4f));
        assertTrue(document.selection().isEmpty());
    }
}
