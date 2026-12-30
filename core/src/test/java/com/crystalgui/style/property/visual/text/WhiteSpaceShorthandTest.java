package com.crystalgui.style.property.visual.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

public class WhiteSpaceShorthandTest {

    private static List<String> expand(String value) {
        List<StyleRule.Declaration> out = new ArrayList<>();
        if (!Shorthands.byName("white-space").expand(out, value, false)) return null;
        List<String> text = new ArrayList<>();
        for (StyleRule.Declaration d : out) text.add(d.value().rawValue);
        return text;
    }

    @Test
    public void aValueThatPreservesSaysBothHalves() {
        assertEquals(List.of("pre", "preserve"), expand("pre"));
        assertEquals(List.of("pre-wrap", "preserve"), expand("pre-wrap"));
        assertEquals(List.of("normal", "preserve-breaks"), expand("pre-line"));
        assertEquals(List.of("pre-wrap", "break-spaces"), expand("break-spaces"));
        assertEquals(List.of("pre", "preserve"), expand("nowrap preserve"));
        assertEquals(List.of("normal", "collapse"), expand("collapse"));
    }

    @Test
    public void aValueThatSaysNoModeCollapses() {
        assertEquals(List.of("normal", "collapse"), expand("normal"));
        assertEquals(List.of("nowrap", "collapse"), expand("nowrap"));
        assertEquals(List.of("normal", "collapse"), expand("wrap"));
        assertNull(expand("pre nowrap"));
        assertNull(expand("preserve collapse"));
        assertNull(expand("balance"));
    }

    @Test
    public void preAndNowrapWinOverAnInheritedMode() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                "#a { white-space-collapse: preserve; } #pre { white-space: pre; } #nowrap { white-space: nowrap; }"
                        + " #var { --w: pre-line; white-space: var(--w); }"));
        UIElement a = new UIElement(), pre = new UIElement(), nowrap = new UIElement(), var = new UIElement();
        a.setId("a");
        pre.setId("pre");
        nowrap.setId("nowrap");
        var.setId("var");
        a.append(pre);
        a.append(nowrap);
        a.append(var);
        document.append(a);
        document.update(100f, 100f);
        assertEquals("preserve", pre.computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE));
        assertEquals(WhiteSpace.PRE, pre.computedStyle().get(StylePropertyRegistry.WHITE_SPACE));
        assertEquals("collapse", nowrap.computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE));
        assertEquals("preserve-breaks", var.computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE));
    }
}
