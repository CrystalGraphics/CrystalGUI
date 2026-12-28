package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.api.text.CgBakedGlyphs;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A sentence composed from elements in a {@code display: block} container. */
public class InlineLayoutTest {

    private static UIDocument styled(String css, UIElement root) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.append(root);
        document.update(400, 300);
        return document;
    }

    @Test
    public void textElementsShareALine() {
        UIElement p = new UIElement().addClass("p");
        UIText a = new UIText("Hello "), b = new UIText("brave"), c = new UIText(" world");
        b.addClass("b");
        p.append(a).append(b).append(c);
        styled(".p { display: block; width: 300px; } .b { font-weight: bold; font-size: 24px; }", p);
        assertTrue(b.box().x() >= a.box().x() + a.box().width() - 0.5f);
        assertTrue(c.box().x() > b.box().x());
        // One line, as tall as its tallest word
        assertTrue(p.box().height() >= b.box().height() - 0.5f);
        assertTrue(p.box().height() < 2f * b.box().height());
    }

    @Test
    public void aSentenceWrapsAcrossItsElements() {
        UIElement p = new UIElement().addClass("p");
        p.append(new UIText("one two three ")).append(new UIText("four five six seven eight nine ten"));
        UIText lone = new UIText("x");
        UIElement q = new UIElement();
        q.append(lone);
        UIElement root = new UIElement();
        root.append(p).append(q);
        styled(".p { display: block; width: 90px; }", root);
        assertTrue(p.box().height() >= 3f * lone.box().height());
    }

    @Test
    public void inlineBlocksSitSideBySideAndCentre() {
        UIElement row = new UIElement().addClass("row");
        UIElement[] buttons = new UIElement[3];
        for (int i = 0; i < 3; i++) row.append(buttons[i] = new UIElement().addClass("btn"));
        styled(".row { display: block; width: 300px; text-align: center; }"
                + " .btn { display: inline-block; width: 40px; height: 20px; }", row);
        assertEquals(90f, buttons[0].box().x(), 1f);
        assertEquals(130f, buttons[1].box().x(), 1f);
        assertEquals(buttons[0].box().y(), buttons[2].box().y(), 0.5f);
    }

    @Test
    public void aRelativeInlineBlockMovesAndItsNeighboursDoNot() {
        UIElement row = new UIElement().addClass("row");
        UIElement moved = new UIElement().addClass("btn").addClass("moved"), next = new UIElement().addClass("btn");
        row.append(moved).append(next);
        styled(".row { display: block; width: 300px; } .btn { display: inline-block; width: 40px; height: 20px; }"
                + " .moved { position: relative; left: 10px; bottom: 5px; }", row);
        assertEquals(10f, moved.box().x(), 0.5f);
        assertEquals(40f, next.box().x(), 0.5f);
        assertEquals(next.box().y() - 5f, moved.box().y(), 0.5f);
    }

    @Test
    public void aRelativeInlineElementMovesWithItsWordsAndTheLineStaysAsItWas() {
        UIElement p = new UIElement().addClass("p"), span = new UIElement().addClass("s");
        UIText a = new UIText("one "), b = new UIText("two"), c = new UIText(" three");
        span.append(b);
        p.append(a).append(span).append(c);
        UIDocument document = styled(".p { display: block; width: 300px; } .s { display: inline; }"
                + " .moved { position: relative; left: 10px; top: 5px; }", p);
        float x = span.box().x(), y = span.box().y(), next = c.box().x(), height = p.box().height();
        span.addClass("moved");
        document.update(400, 300);
        assertEquals(x + 10f, span.box().x(), 0.5f);
        assertEquals(y + 5f, span.box().y(), 0.5f);
        assertEquals(next, c.box().x(), 0.5f);
        assertEquals(height, p.box().height(), 0.5f);
        CgBakedGlyphs words = p.box().tree.inline.drawn(p.box().tree.taffy, p.box().inlineRuns.get(0)).layout().baked();
        // The "t" of "two", after "one "
        assertEquals(words.penX()[0] + x + 10f, words.penX()[4], 1f);
        assertEquals(words.penY()[0] + 5f, words.penY()[4], 0.5f);
    }

    @Test
    public void anInlineElementsWordsWrapWithTheSentence() {
        UIElement p = new UIElement().addClass("p"), strong = new UIElement().addClass("s");
        UIText lead = new UIText("see "), bold = new UIText("this much longer emphasis"), tail = new UIText(" now");
        strong.append(bold);
        p.append(lead).append(strong).append(tail);
        styled(".p { display: block; width: 110px; } .s { display: inline; font-weight: bold; padding: 0 4px; }", p);
        // The element begins on the first line, beside the word before it, and runs onto more
        assertTrue(strong.box().height() > 1.5f * lead.box().height());
        assertEquals(0f, lead.box().y(), 0.5f);
        assertEquals(0f, strong.box().y(), 0.5f);
        assertTrue(p.box().height() >= strong.box().height() - 0.5f);
    }

    @Test
    public void aPositionedSiblingDoesNotBreakTheLine() {
        UIElement p = new UIElement().addClass("p"), badge = new UIElement().addClass("badge");
        UIText a = new UIText("one "), b = new UIText("two");
        p.append(a).append(badge).append(b);
        styled(".p { display: block; width: 200px; } .badge { position: absolute; width: 5px; height: 5px; }", p);
        assertEquals(a.box().y(), b.box().y(), 0.5f);
    }

    @Test
    public void aPercentageInlineBlockTakesItsContainersWidth() {
        UIElement p = new UIElement().addClass("p"), half = new UIElement().addClass("half");
        p.append(half);
        styled(".p { display: block; width: 200px; } .half { display: inline-block; width: 50%; height: 10px; }", p);
        assertEquals(100f, half.box().width(), 0.5f);
    }

    @Test
    public void anInlineElementOverTwoLinesIsHitOnItsLinesOnly() {
        UIElement p = new UIElement().addClass("p"), link = new UIElement().addClass("a");
        link.append(new UIText("alpha beta gamma delta"));
        p.append(new UIText("see the ")).append(link).append(new UIText(" end"));
        UIDocument document = styled(".p { display: block; width: 150px; } .a { display: inline; }", p);
        Box box = link.box();
        // Begins mid-line and runs onto more
        assertTrue(box.height() > 40f);
        // The rectangle's top left is beside the words before the link, not part of it
        float x = Box.originIn(box, document.box()).x, y = Box.originIn(box, document.box()).y;
        Box hit = document.box().hitTest(x + 2f, y + 2f);
        assertTrue(hit == null || hit.node() != link && hit.node().composedParent() != link);
    }

    @Test
    public void aBlockCutsItsTextShort() {
        UIElement clamp = new UIElement().addClass("c"), one = new UIElement().addClass("o");
        clamp.append(new UIText("one two three four five six seven eight nine ten"));
        one.append(new UIText("one two three four five six seven eight nine ten"));
        UIText lone = new UIText("x");
        UIElement root = new UIElement();
        root.append(clamp).append(one).append(lone);
        styled(".c { display: block; width: 90px; line-clamp: 2; overflow: hidden; }"
                + " .o { display: block; width: 90px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }", root);
        float line = lone.box().height();
        assertEquals(2f * line, clamp.box().height(), 1f);
        assertEquals(line, one.box().height(), 1f);
    }

    @Test
    public void listItemsAreNumberedBeforeTheirText() {
        UIElement list = new UIElement().addClass("list"), first = new UIElement().addClass("item"),
                second = new UIElement().addClass("item");
        first.append(new UIText("a"));
        second.append(new UIText("b"));
        list.append(first).append(second);
        UIDocument document = styled(".list { padding-left: 30px; width: 200px; }"
                + " .item { display: list-item; list-style-type: decimal; }", list);
        document.update(400, 300);
        UIText marker = markerOf(second);
        assertEquals("2.\u00A0", marker.getText());
        assertTrue(Box.originIn(marker.box(), document.box()).x < Box.originIn(second.box(), document.box()).x);
    }

    @Test
    public void aSymbolsMarkerIsItsSymbolAndASpace() {
        UIElement item = new UIElement().addClass("item");
        item.append(new UIText("a"));
        UIDocument document = styled(".item { display: list-item; list-style-type: symbols(cyclic '*' '+'); }", item);
        document.update(400, 300);
        assertEquals("*\u00A0", markerOf(item).getText());
    }

    @Test
    public void anInsideMarkerIsTheFirstWord() {
        UIElement item = new UIElement().addClass("item");
        UIText words = new UIText("words");
        item.append(words);
        UIDocument document = styled(".item { display: list-item; list-style-position: inside; width: 200px; }", item);
        document.update(400, 300);
        UIText marker = markerOf(item);
        assertEquals(marker.box().y(), words.box().y(), 0.5f);
        assertTrue(words.box().x() > marker.box().x());
    }

    private static UIText markerOf(UIElement item) {
        for (UIElement child : item.composedChildren()) {
            if (child instanceof UIText text && text.isPseudo("::marker")) return text;
        }
        throw new AssertionError("no marker");
    }

    @Test
    public void textFlowsRoundAFloat() {
        UIElement p = new UIElement().addClass("p"), pic = new UIElement().addClass("pic");
        UIText words = new UIText("one two three four five six seven eight nine ten eleven twelve");
        p.append(pic).append(words);
        styled(".p { display: block; width: 200px; } .pic { float: left; width: 60px; height: 40px; }", p);
        assertEquals(0f, pic.box().x(), 0.5f);
        assertEquals(0f, pic.box().y(), 0.5f);
        // The words run beside it and then under it, so their rectangle starts at the left edge
        assertEquals(0f, words.box().x(), 0.5f);
        assertTrue(words.box().height() > 40f);
    }

    @Test
    public void aNestedInlineBlockIsAsWideAsItsBoxes() {
        UIElement row = new UIElement().addClass("row"), outer = new UIElement().addClass("o"),
                a = new UIElement().addClass("c"), b = new UIElement().addClass("c");
        row.append(outer.append(a).append(b));
        styled("* { font-size: 10px; } .row { display: block; width: 300px; line-height: 2; } .o { display: inline-block; }"
                + " .c { display: inline-block; width: 40px; height: 10px; }", row);
        assertEquals(80f, outer.box().width(), 0.5f);
        // A line of boxes is held open by line-height, and the outer one sits on its baseline: one line, not two
        assertEquals(20f, row.box().height(), 1.5f);
    }

    @Test
    public void verticalAlignTopPutsABoxAtTheLinesTop() {
        UIElement row = new UIElement().addClass("row"), tall = new UIElement().addClass("a"),
                top = new UIElement().addClass("b");
        row.append(tall).append(top);
        styled(".row { display: block; width: 300px; } .a { display: inline-block; width: 40px; height: 50px; }"
                + " .b { display: inline-block; width: 40px; height: 20px; vertical-align: top; }", row);
        assertEquals(0f, top.box().y(), 0.5f);
    }

    @Test
    public void floatsSitAtTheirSides() {
        UIElement row = new UIElement().addClass("row"), left = new UIElement().addClass("l"),
                right = new UIElement().addClass("r"), next = new UIElement().addClass("l");
        row.append(left).append(right).append(next);
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        styled(".row { display: flow-root; width: 100px; } .l { float: left; width: 40px; height: 10px; }"
                + " .r { float: right; width: 30px; height: 10px; }", row);
        assertEquals(70f, right.box().x(), 0.5f);
        // No room beside the two: below them, at the left
        assertEquals(0f, next.box().x(), 0.5f);
        assertEquals(10f, next.box().y(), 0.5f);
        assertEquals(20f, row.box().height(), 0.5f);
    }

    @Test
    public void percentageFloatsShareARow() {
        UIElement row = new UIElement().addClass("row");
        UIElement[] cells = new UIElement[4];
        for (int i = 0; i < 4; i++) row.append(cells[i] = new UIElement().addClass("c"));
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIDocument document = styled(".row { display: block; width: 200px; } .c { float: left; width: 30%; height: 10px; margin-right: 4px; }", row);
        document.update(400, 300);
        assertEquals(64f, cells[1].box().x(), 0.5f);
        assertEquals(10f, cells[3].box().y(), 0.5f);
    }

    @Test
    public void aParagraphIsSplitAcrossColumns() {
        UIElement one = new UIElement().addClass("o"), two = new UIElement().addClass("t");
        String words = "one two three four five six seven eight nine ten eleven twelve thirteen fourteen";
        one.append(new UIText(words));
        two.append(new UIText(words));
        UIElement root = new UIElement();
        root.append(one).append(two);
        styled(".o { display: block; width: 90px; } .t { display: block; width: 200px; column-count: 2; column-gap: 20px; }", root);
        assertEquals(one.box().height() / 2f, two.box().height(), one.box().height() / 6f);
    }

    @Test
    public void anUnknownListStyleAndAFloatedTextDraw() {
        UIElement item = new UIElement().addClass("item"), p = new UIElement().addClass("p");
        item.append(new UIText("a"));
        UIText floated = new UIText("side");
        floated.addClass("f");
        p.append(floated);
        UIElement root = new UIElement();
        root.append(item).append(p);
        UIDocument document = styled(".item { display: list-item; list-style-type: no-such-style; width: 100px; }"
                + " .p { display: block; width: 100px; } .f { float: left; }", root);
        document.update(400, 300);
        assertEquals("1.\u00A0", markerOf(item).getText());
        assertTrue(floated.box().width() > 0f);
    }

    @Test
    public void aFlexContainerIsUnchanged() {
        UIElement column = new UIElement().addClass("c");
        UIText a = new UIText("first"), b = new UIText("second");
        column.append(a).append(b);
        styled(".c { width: 200px; }", column);
        assertTrue(b.box().y() > a.box().y());
    }

    @Test
    public void aChangedWordIsLaidOutAgain() {
        UIElement p = new UIElement().addClass("p");
        UIText a = new UIText("a "), b = new UIText("b");
        p.append(a).append(b);
        UIDocument document = styled(".p { display: block; width: 300px; }", p);
        float before = b.box().x();
        a.setText("a much longer start ");
        document.update(400, 300);
        assertTrue(b.box().x() > before);
    }

    /** Two paragraphs of one run each both start at offset 0, so the second is not told apart by going backwards. */
    @Test
    public void whatFollowsANewlineInAnElementIsNotCreditedToIt() {
        UIElement p = new UIElement().addClass("p");
        UIElement a = new UIElement().addClass("s"), b = new UIElement().addClass("s");
        a.append(new UIText("one\n"));
        b.append(new UIText("two"));
        p.append(a).append(b);
        styled(".p { display: block; width: 300px; white-space: pre; } .s { display: inline; }", p);
        assertTrue(b.box().y() > a.box().y());
        assertTrue(b.box().width() > 0f);
    }

    @Test
    public void onTheWebsDefaultsAPseudoElementStartsInline() {
        UIElement p = new UIElement().addClass("p");
        p.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement i = new UIElement().addClass("i");
        i.append(new UIText("b"));
        p.append(i);
        styled(".p { width: 300px; font-size: 20px; } .i, .i text { display: inline; } .i::before { content: \"a\"; }", p);
        assertTrue(p.box().height() < 40f);
    }

    /** A sync of the whole tree visits the outer inline element too, and must leave its line's marks alone. */
    @Test
    public void theTextOfNestedInlineElementsIsTheLinesToDraw() {
        UIElement p = new UIElement().addClass("p");
        UIElement outer = new UIElement().addClass("in"), inner = new UIElement().addClass("in");
        UIText text = new UIText("words");
        text.addClass("in");
        inner.append(text);
        outer.append(inner);
        p.append(outer);
        styled(".p { display: block; width: 300px; } .in { display: inline; }", p);
        assertTrue(inner.box().isInline());
        assertTrue(text.box().isInline());
    }

    /** A browser's normal line takes the font's ascent, descent and gap each in whole pixels, as Chrome's does. */
    @Test
    public void aBrowsersNormalLineIsInWholePixels() {
        UIElement p = new UIElement().addClass("p");
        UIText words = new UIText("words");
        p.append(words);
        UIDocument document = new UIDocument();
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        document.styles().addStylesheet(StyleSheet.parse(".p { display: block; width: 300px; font-size: 16px; }"));
        document.append(p);
        document.update(400, 300);
        assertEquals(Math.round(p.box().height()), p.box().height(), 0.001f);
    }

    @Test
    public void onTheWebsDefaultsPreservedSpacesAtTheStartOfALineStay() {
        UIElement p = new UIElement().addClass("p"), q = new UIElement().addClass("p");
        p.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        q.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIText afterBare = new UIText("y"), afterIndented = new UIText("y");
        p.append(new UIText("x")).append(afterBare);
        q.append(new UIText("    x")).append(afterIndented);
        UIElement root = new UIElement();
        root.append(p).append(q);
        styled(".p { width: 300px; white-space: pre; } .p text { display: inline; }", root);
        assertTrue(afterIndented.box().x() > afterBare.box().x() + 4f);
    }
}
