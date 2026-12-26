package com.crystalgui.headless;

import com.crystalgraphics.serialization.CgCodecException;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.serialization.style.InlineStyleCodec;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

/** Variables in a UI file's inline style, where nothing styles anything: they travel as they are written. */
public class InlineVariablesTest {

    private static final String STYLE = "{\"--edge\":\"var(--gold, #444444)\",\"--gold\":\"#C9A15A\","
            + "\"background-color\":\"var(--gold) /* , #FFFFFF */\",\"color\":\"var(--missing)\",\"opacity\":\"0.5\"}";

    private static UIElement read(String style) {
        UIElement element = new UIElement();
        InlineStyleCodec.CODEC.decode(CgJsonOps.INSTANCE, parse(style), element);
        return element;
    }

    private static JsonElement parse(String json) {
        return new JsonParser().parse(json);
    }

    @Test
    public void theyAreWrittenBackAsTheyWere() {
        assertEquals(parse(STYLE), InlineStyleCodec.encode(CgJsonOps.INSTANCE, read(STYLE)));
    }

    @Test
    public void aValueSetFromJavaReplacesOne() {
        UIElement element = read(STYLE);
        element.generalStyle(s -> s.color(0xFF123456));
        assertNull(element.getStyle().inlineDeferredText(StylePropertyRegistry.COLOR));
        JsonElement written = InlineStyleCodec.encode(CgJsonOps.INSTANCE, element);
        assertEquals("#123456", written.getAsJsonObject().get("color").getAsString());
        assertEquals("var(--gold) /* , #FFFFFF */", written.getAsJsonObject().get("background-color").getAsString());
    }

    @Test
    public void replacingAStyleLeavesNoneBehind() {
        UIElement element = read(STYLE);
        InlineStyleCodec.replace(CgJsonOps.INSTANCE, parse("{\"opacity\":\"0.25\"}"), element);
        assertEquals(parse("{\"opacity\":\"0.25\"}"), InlineStyleCodec.encode(CgJsonOps.INSTANCE, element));
    }

    @Test
    public void whatIsMalformedIsRefused() {
        assertThrows(CgCodecException.class, () -> read("{\"color\":\"var(gold)\"}"));
        assertThrows(CgCodecException.class, () -> read("{\"--x\":\"var(gold)\"}"));
        assertThrows(IllegalArgumentException.class, () -> new UIElement().setVariable("gold", "#C9A15A"));
    }

    @Test
    public void aShorthandIsItsLonghands() {
        UIElement element = read("{\"gap\":\"8px 4px\",\"column-gap\":\"2px\"}");
        assertEquals(parse("{\"column-gap\":\"2.0px\",\"row-gap\":\"8.0px\"}"),
                InlineStyleCodec.encode(CgJsonOps.INSTANCE, element));
        assertThrows(CgCodecException.class, () -> read("{\"gap\":\"wide\"}"));
    }

    @Test
    public void whatAShorthandSetReadsBack() {
        JsonElement written = InlineStyleCodec.encode(CgJsonOps.INSTANCE, read("{\"flex\":\"1\"}"));
        assertEquals(written, InlineStyleCodec.encode(CgJsonOps.INSTANCE, read(written.toString())));
    }

    @Test
    public void aShorthandsVariableIsWrittenBackAsTheShorthand() {
        String style = "{\"--space\":\"8px 4px\",\"gap\":\"var(--space)\"}";
        assertEquals(parse(style), InlineStyleCodec.encode(CgJsonOps.INSTANCE, read(style)));
    }

    @Test
    public void aThemeIsOnlyAnAttribute() {
        UIElement element = new UIElement().setTheme("mymod:midnight");
        assertEquals("mymod:midnight", element.get(Attribute.THEME));
    }
}
