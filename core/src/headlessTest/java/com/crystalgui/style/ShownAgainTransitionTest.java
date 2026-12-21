package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * An element shown again after {@code setDisplayed(false)} is as one after {@code display: none}: nothing transitions
 * from what it held while hidden, so a class it is shown with is its first style, and leaving that class transitions.
 */
public class ShownAgainTransitionTest {

    private long now = 1_000_000_000L;
    private UIDocument document;
    private UIElement panel;

    private float at(double seconds) {
        now += (long) (seconds * 1e9);
        document.update(200f, 200f);
        return panel.box().width();
    }

    @Test
    public void shownWithAClassItStartsThereAndTransitionsAway() {
        document = new UIDocument();
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.parse(
                ".panel { height: 10px; width: 100px; align-self: flex-start; transition: width 1s linear; } "
                        + ".panel.placing { width: 20px; }"));
        panel = new UIElement().addClass("panel");
        panel.setDisplayed(false);
        document.append(panel);
        document.update(200f, 200f);

        panel.setDisplayed(true);
        panel.addClass("placing");
        assertEquals("shown where its class puts it, with no transition from its hidden width", 20f, at(0), 0.5f);
        assertEquals(20f, at(0.5), 0.5f);
        panel.removeClass("placing");
        at(0);
        assertEquals("then transitions to rest", 60f, at(0.5), 1f);
    }
}
