package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code ::view-transition-*} after what is tested on the root. */
public class ViewTransitionSelectorTest extends UiDocumentTestBase {

    private List<String> groupDuration(String... types) {
        // The groups move by the user agent's animations: without its sheet a transition has nothing to play
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { view-transition-name: card; width: 40px; height: 20px; }"
                + " :root::view-transition-group(*) { animation-duration: 5s; }"
                + " :root:active-view-transition-type(forwards)::view-transition-group(*) { animation-duration: 9s; }"));
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        frame();
        document.startViewTransition(() -> {}, types);
        for (int i = 0; i < 4; i++) frame();
        UIElement group = find(document, "view-transition-group");
        return group.computedStyle().get(StylePropertyRegistry.ANIMATION_DURATION);
    }

    private UIElement find(UIElement from, String type) {
        if (from.name().toString().endsWith(type)) return from;
        for (Object child : from.composedChildren()) {
            if (child instanceof UIElement each) {
                UIElement found = find(each, type);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    public void aRuleForATypeTimesItsGroups() {
        assertEquals(List.of("9s"), groupDuration("forwards"));
    }

    @Test
    public void itLeavesOtherTransitionsAlone() {
        assertEquals(List.of("5s"), groupDuration("backwards"));
    }

    /** A `::before` is an element for the transition: it can be named and followed on its own. */
    @Test
    public void aGeneratedBoxCanHaveAName() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 60px; height: 20px; }"
                + " .card::before { content: 'x'; view-transition-name: lead; }"));
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        frame();
        document.startViewTransition(() -> {});
        for (int i = 0; i < 4; i++) frame();
        assertEquals(true, document.querySelector("view-transition-group._vt-lead") != null);
    }
}
