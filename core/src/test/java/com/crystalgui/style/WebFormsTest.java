package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import java.util.List;

/** CSS as the web writes it: its initial values, and nothing it refuses. */
public class WebFormsTest extends UiDocumentTestBase {

    private int made;

    /** An element under {@code css} alone: each has an id of its own, since sheets stay in the document. */
    private UIElement styled(String css) {
        document.removeAll();
        String id = "a" + ++made;
        document.styles().addStylesheet(StyleSheet.parse("#" + id + " { width: 100px; height: 40px; " + css + " }"));
        UIElement element = new UIElement();
        element.setId(id);
        document.append(element);
        frame();
        return element;
    }

    @Test
    public void aBorderDrawsOnlyWithAStyleAndIsMediumWithoutAWidth() {
        assertEquals("a width alone", 0f, styled("border-width: 2px;").box().border().left, 0f);
        assertEquals("a style alone is 3px", 3f, styled("border-style: solid;").box().border().left, 0f);
        assertEquals(2f, styled("border: 2px solid red;").box().border().left, 0f);
        assertEquals("a shorthand with no style", 0f, styled("border: 2px red;").box().border().left, 0f);
    }

    @Test
    public void anOutlineNeedsAStyleToo() {
        assertEquals(0f, styled("outline: 4px red;").box().inkX0(), 0.01f);
        assertEquals(-4f, styled("outline: 4px solid red;").box().inkX0(), 0.01f);
        assertEquals(-3f, styled("outline-style: solid;").box().inkX0(), 0.01f);
    }

    /** A decoration is not inherited, but the text below draws it and cannot remove it. */
    @Test
    public void aDecorationIsNotInherited() {
        document.styles().addStylesheet(StyleSheet.parse(".row { text-decoration-line: underline; }"));
        UIElement row = new UIElement().addClass("row");
        UIElement child = new UIElement();
        row.append(child);
        document.append(row);
        frame();
        assertTrue(child.computedStyle().get(com.crystalgui.style.property.StylePropertyRegistry.TEXT_DECORATION_LINE)
                .isEmpty());
    }

    @Test
    public void theWebsSpellingsAreTheOnlyOnes() {
        taken("flex-wrap: nowrap", "align-items: normal", "justify-content: normal", "align-self: auto",
                "grid-auto-flow: row dense", "grid-auto-flow: dense", "gap: normal", "row-gap: normal",
                "max-width: none", "cycle-period: 500ms", "mask: url(a.png) center / contain no-repeat");
        refused("flex-wrap: no-wrap", "align-items: flex_start", "align-items: auto", "justify-content: auto",
                "grid-auto-flow: row-dense", "overlay-size: fill", "text-decoration-line: line_through");
    }

    @Test
    public void whatTheWebRefusesIsRefused() {
        refused("width: -1px", "padding: -2px", "padding: auto", "max-width: auto", "gap: -4px", "border-radius: -1px",
                "flex-grow: -1", "color: -1", "cycle-period: 2", "tooltip-delay: -1s", "outline: url(a.png)",
                "backdrop-filter: blur(8)", "transition: opacity -1s");
        taken("margin: -2px", "left: -4px", "transition: opacity 1s -0.5s", "backdrop-filter: blur(0)");
    }

    @Test
    public void aValueThatMeansNothingIsRefused() {
        refused("border-width: auto", "grid-column: inherit", "grid-column: 1 2 3", "grid-column: 0",
                "grid-auto-rows: banana", "grid-template-areas: banana", "backdrop-filter: luminosity(0.2) blur(4px)");
        taken("grid-column: 2 header / -1", "grid-column: span 2 / 4", "grid-row: header", "grid-auto-rows: 20px auto",
                "grid-template-areas: none");
    }

    @Test
    public void notInsideHostTakesNoCombinator() {
        assertTrue(StyleSheet.parse(":host(:not(.a .b)) { width: 1px; }").getRules().isEmpty());
        assertEquals(1, StyleSheet.parse(":host(:not(.a, .b)) { width: 1px; }").getRules().size());
    }

    private static void taken(String... declarations) {
        for (String each : declarations) assertNotNull(each + " should be taken", parsed(each));
    }

    private static void refused(String... declarations) {
        for (String each : declarations) assertNull(each + " should be refused", parsed(each));
    }

    /** The declarations, or null when any part of them was not taken. */
    private static List<StyleRule.Declaration> parsed(String declaration) {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock(declaration);
        if (out.isEmpty()) return null;
        for (StyleRule.Declaration each : out) {
            if (each.value().compute() == null) return null;
        }
        return out;
    }
}
