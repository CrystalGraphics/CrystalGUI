package com.crystalgui.style.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.Styleable;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A {@link KeyframeEffect} on an element's {@code ::after}: the web's {@code pseudoElement} option. */
public class PseudoElementEffectTest extends UiDocumentTestBase {

    private UIElement card;

    private void lay(String css) {
        timeByFrames();
        document.styles().addStylesheet(StyleSheet.parse(".card { width: 40px; height: 20px; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        frame();
    }

    private static List<Keyframe> fade() {
        return List.of(Keyframe.at(0).set("opacity", "1"), Keyframe.at(1).set("opacity", "0"));
    }

    @Test
    public void itAnimatesThePseudoElementNotItsHost() {
        lay(".card::after { content: \"!\"; }");
        KeyframeEffect effect = new KeyframeEffect(card, "::after", fade(), EffectTiming.of(1000));
        Styleable after = effect.effectTarget();
        assertNotSame(card, after);
        assertEquals("::after", after.generatedName());
        Animation animation = card.animate(effect);
        assertSame(after, animation.target());
        // Its start is the next frame's, as the web's pending start
        frame();
        frame(0.5f);
        assertEquals(0.5f, ((UIElement) after).computedStyle().get(StylePropertyRegistry.OPACITY), 0.05f);
        assertEquals("the host is left alone", 1f, card.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void aSingleColonIsTheSameName() {
        assertEquals("::before", new KeyframeEffect(null, ":before", fade(), EffectTiming.of(1)).pseudoElement());
    }

    @Test
    public void anotherNameIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new KeyframeEffect(null, "::part(x)", fade(), EffectTiming.of(1)));
    }

    @Test
    public void onePseudoElementNeverMadeIsNamedWhenItPlays() {
        lay("");
        KeyframeEffect effect = new KeyframeEffect(card, "::before", fade(), EffectTiming.of(1000));
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () -> card.animate(effect));
        assertEquals(true, thrown.getMessage().contains("::before"));
    }

    @Test
    public void aPlusOneRisesFromItsAfter() {
        lay(".players { flex-direction: row; } .players::after { content: \"+1\"; opacity: 0; }");
        UIElement players = new UIElement().addClass("players");
        players.append(new UIText("8 of 10 players"));
        document.append(players);
        frame();
        KeyframeEffect effect = new KeyframeEffect(players, "::after",
                Keyframe.indexed().values("opacity", "1", "0").values("transform", "translateY(0px)", "translateY(-14px)").build(),
                EffectTiming.of(1000));
        players.animate(effect);
        frame();
        frame(0.25f);
        UIElement after = (UIElement) effect.effectTarget();
        assertEquals(0.75f, after.computedStyle().get(StylePropertyRegistry.OPACITY), 0.05f);
    }
}
