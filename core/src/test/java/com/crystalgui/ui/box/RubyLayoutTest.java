package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.testsupport.ColumnBoxes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** {@code display: ruby}: columns in the line, each annotation over its base. */
public class RubyLayoutTest {

    private static final String CSS = "text { display: inline; } .p { display: block; width: 300px; } .r { display: ruby; }"
            + " .rt { display: ruby-text; font-size: 6px; }";

    private static void lay(String css, UIElement root) {
        UIDocument document = new UIDocument();
        ColumnBoxes.install(document);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(CSS + css));
        document.append(root);
        document.update(400, 300);
    }

    @Test
    public void aWideAnnotationHangingOverItsNeighbourDoesNotWrapAFittingLine() {
        UIElement p = new UIElement().addClass("fit"), ruby = new UIElement().addClass("r");
        UIText base = new UIText("No"), note = new UIText("a much longer reading"), after = new UIText(" more words");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(ruby).append(after);
        UIElement column = new UIElement().addClass("col");
        column.append(p);
        lay(".col { display: flex; flex-direction: column; align-items: center; width: 800px; } .fit { display: block; }", column);
        assertEquals("one line, after its ruby", after.box().x() > 0f && after.box().x() >= ruby.box().width() / 2f, true);
        assertTrue("was " + p.box().height(), p.box().height() < ruby.box().height() * 1.5f);
    }

    @Test
    public void theAnnotationIsOverItsBaseAndCentredOnIt() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText before = new UIText("a "), base = new UIText("a long base"), note = new UIText("x");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(before).append(ruby);
        lay("", p);
        assertTrue(note.box().y() + note.box().height() <= base.box().y() + 0.5f);
        assertEquals(base.box().x() + base.box().width() / 2f, note.box().x() + note.box().width() / 2f, 1f);
        assertTrue(ruby.box().x() >= before.box().width() - 0.5f);
    }

    @Test
    public void aShorterBaseIsSpreadAcrossItsAnnotationUnlessItHasNowhereToStretch() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText base = new UIText("ab cd"), note = new UIText("a much longer annotation than that");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(ruby);
        lay("", p);
        assertEquals(note.box().width(), base.box().width(), 0.5f);
    }

    @Test
    public void rubyPositionUnderPutsItBelow() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText base = new UIText("base"), note = new UIText("note");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(ruby);
        lay(".r { ruby-position: under; }", p);
        assertTrue(note.box().y() >= base.box().y() + base.box().height() - 0.5f);
    }

    @Test
    public void aLineBreaksBetweenColumns() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText first = new UIText("first pair"), one = new UIText("1"), second = new UIText("second pair"),
                two = new UIText("2");
        one.addClass("rt");
        two.addClass("rt");
        ruby.append(first).append(one).append(second).append(two);
        p.append(ruby);
        lay(".p { width: 70px; }", p);
        assertTrue(second.box().y() >= first.box().y() + first.box().height() - 0.5f);
        assertTrue(two.box().y() + two.box().height() <= second.box().y() + 0.5f);
        assertEquals(first.box().x(), second.box().x(), 1f);
    }

    @Test
    public void aBaseTooLongForALineWrapsInItsColumn() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText base = new UIText("a base of many words that no line holds"), note = new UIText("x");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(ruby);
        lay(".p { width: 90px; }", p);
        assertTrue(base.box().width() <= 90.5f);
        assertTrue(base.box().height() > 2 * note.box().height());
        assertTrue(p.box().height() >= base.box().height() + note.box().height() - 0.5f);
    }

    @Test
    public void outsideALineTheColumnsAreARow() {
        UIElement flex = new UIElement().addClass("f"), ruby = new UIElement().addClass("r");
        UIText first = new UIText("one"), one = new UIText("1"), second = new UIText("two"), two = new UIText("2");
        one.addClass("rt");
        two.addClass("rt");
        ruby.append(first).append(one).append(second).append(two);
        flex.append(ruby);
        lay(".f { display: flex; flex-direction: row; width: 300px; }", flex);
        assertEquals(first.box().y(), second.box().y(), 0.5f);
        assertTrue(second.box().x() >= first.box().x() + first.box().width() - 0.5f);
        assertTrue(one.box().y() + one.box().height() <= first.box().y() + 0.5f);
    }

    @Test
    public void anAnnotationWithNoBaseStaysWithTheOthers() {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText base = new UIText("base"), one = new UIText("1"), two = new UIText("2");
        one.addClass("rt");
        two.addClass("rt");
        ruby.append(base).append(one).append(two);
        p.append(ruby);
        lay("", p);
        assertEquals(one.box().y(), two.box().y(), 1f);
        assertTrue(two.box().x() >= base.box().x() + base.box().width() - 0.5f);
    }

    @Test
    public void aLongAnnotationReachesOverTheTextBesideItUnlessToldNotTo() {
        assertEquals(widthOfTheLine(".r { ruby-overhang: none; }") - 6f, widthOfTheLine(""), 0.5f);
    }

    /** Where the text after a ruby starts, its annotation far wider than its base on both sides. */
    private static float widthOfTheLine(String css) {
        UIElement p = new UIElement().addClass("p"), ruby = new UIElement().addClass("r");
        UIText before = new UIText("before "), base = new UIText("i"), note = new UIText("a long annotation"),
                after = new UIText(" after");
        note.addClass("rt");
        ruby.append(base).append(note);
        p.append(before).append(ruby).append(after);
        lay(css, p);
        return after.box().x();
    }
}
