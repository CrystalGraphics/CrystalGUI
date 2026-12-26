package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** {@code display: ruby}: one box in the line, its annotation over its base. */
public class RubyLayoutTest {

    private static final String CSS = ".p { display: block; width: 300px; } .r { display: ruby; }"
            + " .rt { display: ruby-text; font-size: 6px; }";

    private static void lay(String css, UIElement root) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(CSS + css));
        document.append(root);
        document.update(400, 300);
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
}
