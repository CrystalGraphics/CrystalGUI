package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code cqw} and its kin, against the nearest container's size, following it when it changes. */
public class ContainerUnitTest extends UiDocumentTestBase {

    private UIElement card() {
        UIElement card = new UIElement().addClass("card");
        UIElement bar = new UIElement().addClass("bar");
        card.append(bar);
        document.append(card);
        return card;
    }

    private void update() {
        frame();
        frame();
        frame();
    }

    @Test
    public void eachElementMeasuresItsOwnContainer() {
        document.styles().addStylesheet(StyleSheet.parse(".card { container-type: size; width: 200px; height: 100px; }"
                + " .card.wide { width: 300px; } .bar { width: 50cqw; height: calc(10cqh + 2px); }"));
        UIElement first = card();
        UIElement second = card().addClass("wide");
        update();
        assertEquals(100f, first.children().get(0).box().width(), 0.5f);
        assertEquals(150f, second.children().get(0).box().width(), 0.5f);
        assertEquals(12f, first.children().get(0).box().height(), 0.5f);
        first.addClass("wide");
        update();
        assertEquals(150f, first.children().get(0).box().width(), 0.5f);
    }

    /** Written with a variable, a shorthand waits for its container as a longhand does, and follows it. */
    @Test
    public void aShorthandsVariablesMeasureTheContainerToo() {
        document.styles().addStylesheet(StyleSheet.parse(".card { container-type: size; width: 200px; height: 100px;"
                + " --unit: calc(100cqw / 100); } .card.wide { width: 300px; }"
                + " .bar { --size: 10; width: 20px; height: 20px;"
                + " margin: calc(var(--size) * var(--unit)) 0 0 calc(var(--size) / -2 * var(--unit)); }"));
        UIElement card = card();
        update();
        assertEquals(-10f, card.children().get(0).box().x(), 0.5f);
        assertEquals(20f, card.children().get(0).box().y(), 0.5f);
        card.addClass("wide");
        update();
        assertEquals(-15f, card.children().get(0).box().x(), 0.5f);
        assertEquals(30f, card.children().get(0).box().y(), 0.5f);
    }
}
