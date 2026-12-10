package com.crystalgui.ui.box;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code visibility: hidden} and {@code pointer-events: none} let the pointer through, but not past a child that takes it. */
public class VisibilityTest {

    @Test
    public void thePointerPassesAHiddenOrNoneBoxAndStillFindsAChildThatTakesIt() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".under, .over { position: absolute; inset: 0; }"
                + " .over.gone { visibility: hidden; } .over.through { pointer-events: none; }"
                + " .kid { width: 20px; height: 20px; visibility: visible; pointer-events: auto; }"));
        UIElement under = new UIElement().addClass("under");
        UIElement over = new UIElement().addClass("over");
        UIElement kid = new UIElement().addClass("kid");
        over.append(kid);
        document.append(under);
        document.append(over);
        document.update(100f, 100f);
        assertSame(over.box(), document.boxes().hitTest(50f, 50f));
        for (String state : new String[] {"gone", "through"}) {
            over.addClass(state);
            document.update(100f, 100f);
            assertSame(state, under.box(), document.boxes().hitTest(50f, 50f));
            assertSame(state, kid.box(), document.boxes().hitTest(5f, 5f));
            assertEquals("its space is kept", 100f, over.box().width(), 0.5f);
            over.removeClass(state);
        }
    }
}
