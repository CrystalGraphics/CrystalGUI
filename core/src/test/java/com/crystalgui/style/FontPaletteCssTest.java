package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.List;

import org.junit.Test;

import com.crystalgraphics.api.text.CgFontPalette;
import com.crystalgraphics.api.text.CgFontVariantEmoji;
import com.crystalgui.style.sheet.FontPalettes;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code @font-palette-values}, {@code font-palette} and {@code font-variant-emoji}. */
public class FontPaletteCssTest extends UiDocumentTestBase {

    private static final String SHEET = """
            @font-palette-values --brand {
                font-family: "Quest Emoji", Other;
                base-palette: dark;
                override-colors: 0 #ff0000, 2 #00ff0080;
            }
            @font-palette-values --nameless { base-palette: 1; }
            .a { font-palette: --brand; font-variant-emoji: emoji; }
            """;

    @Test
    public void aNamedPaletteResolvesForItsFamiliesAlone() {
        StyleSheet.parse(SHEET, "test:font-palettes");
        assertEquals(CgFontPalette.DARK.override(0, 0xFFFF0000).override(2, 0x8000FF00),
                FontPalettes.resolve("--brand", List.of("quest emoji")));
        assertEquals(CgFontPalette.NORMAL, FontPalettes.resolve("--brand", List.of("Someone Else")));
        assertEquals("a rule with no family is skipped", CgFontPalette.NORMAL,
                FontPalettes.resolve("--nameless", List.of("Quest Emoji")));
        assertEquals(CgFontPalette.LIGHT, FontPalettes.resolve("light", List.of()));
    }

    @Test
    public void bothPropertiesInherit() {
        document.styles().addStylesheet(StyleSheet.parse(SHEET));
        UIElement parent = new UIElement();
        parent.addClass("a");
        UIElement child = new UIElement();
        parent.append(child);
        document.append(parent);
        document.update(W, H);

        assertEquals("--brand", child.getStyle().getGeneralGroup().fontPalette());
        assertEquals(CgFontVariantEmoji.EMOJI, child.getStyle().getGeneralGroup().fontVariantEmoji());
    }
}
