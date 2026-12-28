package com.crystalgui.widget.text;

import static org.junit.Assert.assertEquals;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.control.Button;
import com.crystalgui.style.property.StylePropertyRegistry;

/** {@code ::before} and {@code ::after} on text: drawn and measured around it, and never part of it. */
public class GeneratedContentTest extends UiDocumentTestBase {

    private static final Attribute<String> RARITY = Attribute.of("loot-rarity", String.class, "");

    @Test
    public void theyAreDrawnAroundTheTextAndLeaveItAlone() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; }"
                + " .price::before { content: \"$ \"; color: #ffd700; } .price:after { content: ' each'; }"));
        UIText text = new UIText("40");
        document.append(text);
        frame();
        float bare = width(text);
        text.addClass("price");
        frame();
        assertEquals("$ 40 each", drawn(text));
        assertEquals("40", text.getText());
        assertEquals(true, width(text) > bare + 40f);
        text.removeClass("price");
        frame();
        assertEquals("40", drawn(text));
        assertEquals(bare, width(text), 0.5f);
    }

    /** One with no colour of its own takes the text's as it is drawn: kept from when it was shaped, a new theme's missed it. */
    @Test
    public void itsColourIsTheTextsUnlessItHasOne() {
        document.styles().addStylesheet(StyleSheet.parse("text::before { content: \"View: \"; } .own::before { color: #ffd700; }"));
        UIText text = new UIText("Grid");
        document.append(text);
        frame();
        assertEquals(0, firstSpan(text).argbColor());
        text.addClass("own");
        frame();
        assertEquals(0xFFFFD700, firstSpan(text).argbColor());
    }

    private static CgStyleSpan firstSpan(UIText text) {
        try {
            Method styles = UIText.class.getDeclaredMethod("resolveHighlightStyles");
            styles.setAccessible(true);
            Method spans = UIText.class.getDeclaredMethod("toCgSpans", Map.class, int.class);
            spans.setAccessible(true);
            return (CgStyleSpan) ((List<?>) spans.invoke(text, styles.invoke(text), drawn(text).length())).get(0);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** A point on generated content is on no character; one on the text counts from the text's own start. */
    @Test
    public void offsetsAreIntoTheTextAlone() {
        document.styles().addStylesheet(StyleSheet.parse("text { font-size: 20px; } text::before { content: \"WWWW\"; }"));
        UIText text = new UIText("abc");
        document.append(text);
        frame();
        assertEquals(-1, text.offsetAt(4f, 8f));
        float all = width(text);
        assertEquals("the last character", 2, text.offsetAt(all - 2f, 8f));
    }

    /** The element's box follows, so what is beside it moves: a state that changes only the generated text. */
    @Test
    public void theBoxIsLaidOutAgain() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; }"
                + " text { font-size: 20px; white-space: nowrap; } text:disabled::after { content: \" (closed)\"; }"));
        UIElement row = new UIElement().addClass("row");
        UIText text = new UIText("Shop");
        row.append(text);
        document.append(row);
        frame();
        float open = text.box().width();
        text.setEnabled(false);
        frame();
        assertEquals(true, text.box().width() > open + 40f);
    }

    /** A widget's own text is a part, and a rule reaches its {@code ::after} through it. */
    @Test
    public void aPartsTextGeneratesToo() {
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                "button.next::part(label)::after { content: \" ->\"; } button.next::part(label) { color: #00ff00; }"));
        Button button = new Button("Next");
        document.append(button);
        frame();
        UIText label = label(button.shadowRoot());
        assertEquals("Next", drawn(label));
        button.addClass("next");
        frame();
        assertEquals("Next ->", drawn(label));
        // The rule without `::after` still styles the part itself
        assertEquals(0xFF00FF00, (int) label.computedStyle().get(StylePropertyRegistry.COLOR));
    }

    private static UIText label(UINode in) {
        for (UINode child : in.children()) {
            if (child instanceof UIText text) return text;
            UIText deeper = label(child);
            if (deeper != null) return deeper;
        }
        return null;
    }

    /** {@code attr()} reads the element's own attribute, and a change of it lays the text out again. */
    @Test
    public void attrFollowsTheAttribute() {
        document.styles().addStylesheet(StyleSheet.parse(".row { flex-direction: row; align-items: flex-start; }"
                + " text { font-size: 20px; white-space: nowrap; } text::after { content: \" (\" attr(loot-rarity) \")\"; }"));
        UIElement row = new UIElement().addClass("row");
        UIText text = new UIText("Fang");
        text.set(RARITY, "rare");
        row.append(text);
        document.append(row);
        frame();
        assertEquals("Fang (rare)", drawn(text));
        float rare = text.box().width();
        text.set(RARITY, "legendary");
        frame();
        assertEquals("Fang (legendary)", drawn(text));
        assertEquals(true, text.box().width() > rare + 20f);
    }

    private static String literal(String css) {
        return GeneratedContent.parse(css).text(name -> null);
    }

    @Test
    public void stringsAndEscapesRead() {
        assertEquals("a\"b", literal("\"a\\\"b\""));
        assertEquals("“x”", literal("'\\201C' 'x' \"\\201D\""));
        assertEquals("", literal("\"\""));
        assertEquals(null, literal("none"));
        assertEquals("a<x>", GeneratedContent.parse("\"a<\" attr(id) \">\"").text(name -> "x"));
        assertEquals("\"a\" attr(id)", GeneratedContent.parse("'a' attr( id )").toString());
        assertEquals(null, GeneratedContent.parse("attr(a b)"));
    }

    private static String drawn(UIText text) {
        try {
            Method content = UIText.class.getDeclaredMethod("content");
            content.setAccessible(true);
            return (String) content.invoke(text);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static float width(UIText text) {
        try {
            Method shaped = UIText.class.getDeclaredMethod("ensureShaped");
            shaped.setAccessible(true);
            Object paragraph = shaped.invoke(text);
            Method layout = paragraph.getClass().getMethod("layout", float.class, float.class);
            Object laid = layout.invoke(paragraph, 0f, 0f);
            return (float) laid.getClass().getMethod("totalWidth").invoke(laid);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }
}
