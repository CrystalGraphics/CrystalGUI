package com.crystalgui.app.uibuilder.inspect;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.app.uibuilder.attributes.StyleAttributes;
import com.crystalgui.serialization.style.InlineStyleCodec;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** An inline value that names a variable, through the builder's edits: it stays the text it was written as. */
public class InlineVariableEditsTest extends UiDocumentTestBase {

    private final UIElement node = new UIElement();

    @Before
    public void show() {
        document.styles().addStylesheet(StyleSheet.parse(":root { --gold: #C9A15A; --turn: rotate(45deg); }"));
        document.append(node);
        document.calculateStyle(0f);
    }

    private String written(String property) {
        return InlineStyleCodec.encode(CgJsonOps.INSTANCE, node).getAsJsonObject().get(property).getAsString();
    }

    @Test
    public void oneCanBeTyped() {
        assertTrue(LiveEdits.setInline(node, StylePropertyRegistry.COLOR, "var(--gold)"));
        assertEquals(0xFFC9A15A, (int) node.getStyle().getComputed(StylePropertyRegistry.COLOR));
        assertEquals("var(--gold)", written("color"));
        assertFalse("malformed", LiveEdits.setInline(node, StylePropertyRegistry.COLOR, "var(gold)"));
        assertEquals("and the last one stays", "var(--gold)", written("color"));
    }

    /** The sheet's value is the same now, and need not be after the variable changes. */
    @Test
    public void oneIsNeverDroppedOrSavedAsWhatItComesTo() {
        document.styles().addStylesheet(StyleSheet.parse("* { color: #C9A15A; }"));
        document.calculateStyle(0f);
        LiveEdits.setInline(node, StylePropertyRegistry.COLOR, "var(--gold)");
        assertFalse(LiveEdits.dropIfRedundant(node, StylePropertyRegistry.COLOR));
        assertEquals("var(--gold)", written("color"));
    }

    @Test
    public void copyingOneOffersItWhole() {
        LiveEdits.setInline(node, StylePropertyRegistry.TRANSFORM, "var(--turn)");
        UIElement other = new UIElement();
        document.append(other);
        document.calculateStyle(0f);
        new StyleAttributes(other).pasteAttributes(new StyleAttributes(node).copyAttributes());
        assertEquals("var(--turn)", InlineStyleCodec.encode(CgJsonOps.INSTANCE, other).getAsJsonObject()
                .get("transform").getAsString());
    }
}
