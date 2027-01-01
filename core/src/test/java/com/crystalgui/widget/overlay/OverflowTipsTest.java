package com.crystalgui.widget.overlay;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import org.junit.Test;

import javax.annotation.Nullable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** A cut-off text is shown whole while the pointer rests on it, unless something else has that to say. */
public class OverflowTipsTest extends UiDocumentTestBase {

    private static final String LONG = "a name much too long for the little room it has been given here";

    private UIText cutOff() {
        withDefaultStyles();
        UIText text = new UIText(LONG);
        text.addClass("cut");
        document.styles().addStylesheet(StyleSheet.parse(
                ".cut { width: 80px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }"));
        document.append(text);
        frame();
        text.displayedText();
        return text;
    }

    @Nullable
    private Tooltip shownTip() {
        for (UIElement child : document.children()) {
            if (child instanceof Tooltip tip && tip.isShown()) return tip;
        }
        return null;
    }

    private void rest() {
        // From somewhere else: the pointer starts on the text
        move(600f, 500f);
        frame();
        move(10f, 5f);
        for (int i = 0; i < 4; i++) frame(0.2f);
    }

    @Test
    public void restingOnACutOffTextShowsItWhole() {
        cutOff();
        rest();
        assertNotNull(shownTip());
        assertEquals(LONG, shownTip().getText());

        move(600f, 500f);
        frame();
        assertNull("gone with the pointer", shownTip());
    }

    @Test
    public void aTooltipOfItsOwnSpeaksInstead() {
        Tooltip.attach(cutOff(), "something else");
        rest();
        assertEquals("something else", shownTip().getText());
    }
}
