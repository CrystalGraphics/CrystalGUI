package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code transition}'s longhands lay over it, and a later shorthand takes them back. */
public class TransitionLonghandTest {

    private static List<TransitionSpec> resolved(String css) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement card = new UIElement().addClass("c");
        document.append(card);
        document.update(100f, 100f);
        ElementStyle style = card.getStyle();
        return TransitionSpec.overlay(style.getComputed(StylePropertyRegistry.TRANSITION),
                style.getComputed(StylePropertyRegistry.TRANSITION_PROPERTY),
                style.getComputed(StylePropertyRegistry.TRANSITION_DURATION),
                style.getComputed(StylePropertyRegistry.TRANSITION_TIMING_FUNCTION),
                style.getComputed(StylePropertyRegistry.TRANSITION_DELAY));
    }

    private static String written(String css) {
        return TransitionSpec.write(resolved(css));
    }

    @Test
    public void aLaterLonghandChangesOnlyItsPart() {
        assertEquals("opacity 1000ms 50ms linear",
                written(".c { transition: opacity 200ms linear; transition-duration: 1s; transition-delay: 50ms; }"));
    }

    @Test
    public void aLaterShorthandTakesThemBack() {
        assertEquals("opacity 200ms linear",
                written(".c { transition-duration: 1s; transition: opacity 200ms linear; }"));
    }

    @Test
    public void longhandsAloneMakeTransitions() {
        List<TransitionSpec> specs = resolved(".c { transition-property: opacity, color; transition-duration: 1s; }");
        assertEquals(2, specs.size());
        assertEquals("color", specs.get(1).propertyNameOrAll());
        assertEquals(1_000_000_000L, specs.get(1).durationNanos());
        assertEquals(0, resolved(".c { transition: opacity 1s; transition-property: none; }").size());
    }

    /** A value that is no time is dropped, and what was there stays. */
    @Test
    public void aBadValueIsRefused() {
        assertEquals(1_000_000_000L,
                resolved(".c { transition: opacity 1s; transition-duration: soon; }").get(0).durationNanos());
    }
}
