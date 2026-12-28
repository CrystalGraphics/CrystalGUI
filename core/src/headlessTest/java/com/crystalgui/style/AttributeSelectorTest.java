package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code [name]} and {@code [name=value]} over an element's attributes, restyling when they change. */
public class AttributeSelectorTest {

    private static final Attribute<String> RARITY = Attribute.of("rarity", String.class, "");

    @Test
    public void anAttributeSelectorMatchesAndFollowsTheValue() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 10px; height: 5px; }"
                + " .c[rarity] { width: 20px; } .c[rarity=epic] { width: 30px; } .c[rarity^='leg' i] { width: 40px; }"
                + " .c[rarity=epic] > .tip { height: 7px; } .tip { height: 1px; }"));
        UIElement card = new UIElement().addClass("c");
        UIElement tip = new UIElement().addClass("tip");
        card.append(tip);
        document.append(card);
        document.update(100f, 100f);
        assertEquals(10f, card.box().width(), 0.5f);

        card.set(RARITY, "rare");
        document.update(100f, 100f);
        assertEquals(20f, card.box().width(), 0.5f);

        card.set(RARITY, "epic");
        document.update(100f, 100f);
        assertEquals(30f, card.box().width(), 0.5f);
        assertEquals("a descendant restyles too", 7f, tip.box().height(), 0.5f);

        card.set(RARITY, "Legendary");
        document.update(100f, 100f);
        assertEquals(40f, card.box().width(), 0.5f);
        assertEquals(1f, tip.box().height(), 0.5f);
    }

    @Test
    public void elementsWithDifferentValuesDoNotShareAStyle() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 10px; height: 5px; } .c[rarity=epic] { width: 30px; }"));
        UIElement[] cards = new UIElement[200];
        for (int i = 0; i < cards.length; i++) {
            cards[i] = new UIElement().addClass("c");
            if (i % 2 == 0) cards[i].set(RARITY, "epic");
            document.append(cards[i]);
        }
        document.update(400f, 4000f);
        assertEquals(30f, cards[100].box().width(), 0.5f);
        assertEquals(10f, cards[101].box().width(), 0.5f);
    }

    @Test
    public void theIdIsAnAttributeToo() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c, .d { width: 10px; height: 5px; }"
                + " .c[id] { width: 20px; } .c[ID^=slot] { width: 30px; } .c[id=hud] + .d { width: 40px; }"));
        UIElement card = new UIElement().addClass("c"), beside = new UIElement().addClass("d");
        document.append(card).append(beside);
        document.update(100f, 100f);
        assertEquals(10f, card.box().width(), 0.5f);

        card.setId("hud");
        document.update(100f, 100f);
        assertEquals(20f, card.box().width(), 0.5f);
        assertEquals(40f, beside.box().width(), 0.5f);

        card.setId("slot-1");
        document.update(100f, 100f);
        assertEquals(30f, card.box().width(), 0.5f);
        assertEquals(10f, beside.box().width(), 0.5f);
    }

    @Test
    public void theClassAttributeIsTheClassesInTheOrderAdded() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c { width: 10px; height: 5px; }"
                + " [class='c example'] { width: 20px; } [class$='last'] { width: 30px; }"));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(100f, 100f);
        assertEquals(10f, card.box().width(), 0.5f);

        card.addClass("example");
        document.update(100f, 100f);
        assertEquals(20f, card.box().width(), 0.5f);

        card.addClass("last");
        document.update(100f, 100f);
        assertEquals(30f, card.box().width(), 0.5f);

        card.removeClass("last");
        document.update(100f, 100f);
        assertEquals(20f, card.box().width(), 0.5f);
    }

    @Test
    public void anAttributeReachesASiblingAndNothingItCannot() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".c, .d, .e { width: 10px; height: 5px; } .c[rarity=epic] + .d { width: 30px; }"));
        UIElement card = new UIElement().addClass("c"), beside = new UIElement().addClass("d"), far = new UIElement().addClass("e");
        document.append(card).append(beside).append(far);
        document.update(100f, 100f);
        document.styles().resetRematchCountForTesting();
        card.set(RARITY, "epic");
        document.update(100f, 100f);
        assertEquals(30f, beside.box().width(), 0.5f);
        assertFalse("only what the rule names", document.styles().rematchedForTesting().contains(far));
    }
}
