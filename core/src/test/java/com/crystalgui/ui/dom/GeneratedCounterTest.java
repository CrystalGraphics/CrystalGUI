package com.crystalgui.ui.dom;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.text.CounterStyle;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;

/** CSS counters, quotes and pictures in {@code content}. */
public class GeneratedCounterTest extends UiDocumentTestBase {

    private UIElement list;

    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        list = new UIElement().addClass("list");
        document.append(list);
    }

    private UIText line(UIElement into, String text) {
        UIText made = new UIText(text);
        into.append(made);
        return made;
    }

    private void update() {
        frame();
        frame();
    }

    private static String shown(UIText text) {
        return text.displayedText();
    }

    @Test
    public void numbersFollowTheTreeAndRenumberWhenItMoves() {
        build(".list { counter-reset: quest; } .list > text::before { counter-increment: quest; content: counter(quest) \". \"; } .list > .gone { display: none; }");
        UIText first = line(list, "wolves");
        UIText second = line(list, "boars");
        update();
        assertEquals("1. wolves", shown(first));
        assertEquals("2. boars", shown(second));
        list.insertAt(0, new UIText("bats"));
        update();
        assertEquals("2. wolves", shown(first));
        assertEquals("3. boars", shown(second));
        first.addClass("gone");
        update();
        assertEquals("2. boars", shown(second));
    }

    @Test
    public void countersNestAndEndWithTheirParent() {
        build("panel { } .list { counter-reset: part; } .section { counter-increment: part; }"
                + " .items { counter-reset: part; } .item { counter-increment: part; }"
                + " .item::before { content: counters(part, \".\") \" \"; }"
                + " .section::after { content: counter(part, upper-roman); }");
        UIElement section = new UIElement().addClass("section");
        UIElement items = new UIElement().addClass("items");
        UIText one = new UIText("a");
        one.addClass("item");
        UIText two = new UIText("b");
        two.addClass("item");
        items.append(one);
        items.append(two);
        section.append(items);
        list.append(section);
        update();
        assertEquals("1.1 a", shown(one));
        assertEquals("1.2 b", shown(two));
        // The inner list's reset still holds for a later sibling of the list, as the section's ::after is
        assertEquals("II", ((UIText) section.composedChildren().get(section.composedChildren().size() - 1)).getText());
    }

    @Test
    public void quotesNestByDepth() {
        build(".list { quotes: \"<\" \">\" \"(\" \")\"; } .say::before { content: open-quote; }"
                + " .say::after { content: close-quote; }");
        UIElement outer = new UIElement().addClass("say");
        UIText inner = new UIText("x");
        inner.addClass("say");
        outer.append(inner);
        list.append(outer);
        update();
        assertEquals("(x)", shown(inner));
        assertEquals("<", ((UIText) outer.composedChildren().get(0)).getText());
    }

    @Test
    public void aUrlIsAPictureBoxAndAChangeOfKindRemakesIt() {
        build(".list::before { content: url(textures/gem.png); } .list.words::before { content: \"gem\"; }");
        update();
        assertTrue(list.composedChildren().get(0) instanceof UIImage);
        assertEquals("textures/gem.png", ((UIImage) list.composedChildren().get(0)).src().get());
        list.addClass("words");
        update();
        assertTrue(list.composedChildren().get(0) instanceof UIText);
        assertEquals(1, list.composedChildren().size());
    }

    @Test
    public void theFormsCssTakesAndRefuses() {
        assertEquals("a", GeneratedContent.parse("\"a\" / \"spoken\"").text(name -> null));
        assertEquals("none", GeneratedContent.parse("attr(rank, \"none\")").text(name -> null));
        assertEquals("none", GeneratedContent.parse("attr(rank, \"none\")").text(name -> ""));
        assertNull(GeneratedContent.parse("\"a\" / url(x.png)"));
        assertEquals(2, GeneratedContent.parse("url(x.png) \"a\"").runs().size());
        // a style no sheet names is decimal when it is used, as in CSS; one that is no identifier is refused
        assertEquals("1", GeneratedContent.parse("counter(a, runes)").text(name -> "",
                new GeneratedContent.Counting() {
                    @Override
                    public int[] counter(String name) {
                        return new int[] {1};
                    }

                    @Override
                    public String openQuote(boolean written) {
                        return "";
                    }

                    @Override
                    public String closeQuote(boolean written) {
                        return "";
                    }
                }));
        assertNull(GeneratedContent.parse("counter(a, 12)"));
        assertNull(GeneratedContent.parse("open"));
        assertEquals("counters(a, \".\", lower-roman) open-quote",
                GeneratedContent.parse("counters(a, '.', lower-roman) open-quote").toString());
        assertEquals("xiv", CounterStyle.LOWER_ROMAN.format(14));
        assertEquals("aa", CounterStyle.LOWER_ALPHA.format(27));
        assertEquals("07", CounterStyle.DECIMAL_LEADING_ZERO.format(7));
    }

    /** A {@code ::before} whose own animation drives its number, or its text. */
    @Test
    public void aPseudoElementsAnimationChangesItsOwnContent() {
        long[] now = {1_000_000_000L};
        document.timeline().virtualClock(() -> now[0]);
        build("@property --second { syntax: \"<integer>\"; inherits: false; initial-value: 10; }"
                + " .clock::before { counter-reset: second var(--second); content: \"88:\" counter(second); animation: clock 6s linear both; }"
                + " @keyframes clock { to { --second: 22; } }"
                + " .score::before { content: \"1 : 1\"; animation: score 6s step-end both; }"
                + " @keyframes score { 72% { content: \"2 : 1\"; } to { content: \"2 : 1\"; } }");
        UIElement clock = new UIElement().addClass("clock"), score = new UIElement().addClass("score");
        list.append(clock);
        list.append(score);
        update();
        assertEquals("88:10", ((UIText) clock.composedChildren().get(0)).getText());
        now[0] += 5_000_000_000L;
        update();
        assertEquals("88:20", ((UIText) clock.composedChildren().get(0)).getText());
        assertEquals("2 : 1", ((UIText) score.composedChildren().get(0)).getText());
    }
}
