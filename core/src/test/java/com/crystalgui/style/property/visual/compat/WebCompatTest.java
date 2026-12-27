package com.crystalgui.style.property.visual.compat;

import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.style.property.layout.LayoutProperties;
import dev.vfyjxf.taffy.style.TaffyFloat;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** The properties that are read and kept and draw nothing: that they cascade, inherit and are refused as Chromium refuses. */
public class WebCompatTest {

    private static List<String> expand(String name, String value) {
        Shorthand shorthand = Shorthands.byName(name);
        List<StyleRule.Declaration> out = new ArrayList<>();
        if (!shorthand.expand(out, value, false)) return null;
        List<String> text = new ArrayList<>();
        for (StyleRule.Declaration d : out) text.add(d.property().name + "=" + d.value().rawValue);
        return text;
    }

    @Test
    public void listStyleSpreadsAndAddsWhatIsLeftOutAtItsInitialValue() {
        assertEquals(List.of("list-style-type=square", "list-style-position=inside", "list-style-image=none"),
                expand("list-style", "square inside"));
        assertEquals(List.of("list-style-type=none", "list-style-position=outside", "list-style-image=none"),
                expand("list-style", "none"));
        assertNull(expand("list-style", "disc circle"));
    }

    @Test
    public void containIntrinsicSizeTakesWidthThenHeight() {
        assertEquals(List.of("contain-intrinsic-width=auto 10px", "contain-intrinsic-height=20px"),
                expand("contain-intrinsic-size", "auto 10px 20px"));
        assertEquals(List.of("contain-intrinsic-width=30px", "contain-intrinsic-height=30px"),
                expand("contain-intrinsic-size", "30px"));
    }

    @Test
    public void aWebSheetsCompatDeclarationsCascadeAndInherit() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                "#a { writing-mode: vertical-rl; float: right; contain: layout paint; } #b { float: sideways; }"));
        UIElement a = new UIElement(), b = new UIElement();
        a.setId("a");
        b.setId("b");
        a.append(b);
        document.append(a);
        document.update(100f, 100f);
        assertEquals(WritingMode.VERTICAL_RL, a.computedStyle().get(LayoutProperties.WRITING_MODE));
        assertEquals(WritingMode.VERTICAL_RL, b.computedStyle().get(LayoutProperties.WRITING_MODE));
        assertEquals(TaffyFloat.RIGHT, a.computedStyle().get(LayoutProperties.FLOAT));
        assertEquals("float is not inherited", TaffyFloat.NONE, b.computedStyle().get(LayoutProperties.FLOAT));
        assertEquals("layout paint", a.computedStyle().get(WebCompat.CONTAIN));
    }

    @Test
    public void paintContainmentClipsLikeOverflowClip() {
        assertEquals(false, WebCompat.containsPaint("none"));
        assertEquals(false, WebCompat.containsPaint("layout style"));
        assertEquals(true, WebCompat.containsPaint("layout paint"));
        assertEquals(true, WebCompat.containsPaint("strict"));
        assertEquals(true, WebCompat.containsPaint("content"));
    }
}
