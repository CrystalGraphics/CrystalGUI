package com.crystalgui.language.grammar;

import static org.junit.Assert.assertEquals;

import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.text.Rope;
import com.crystalgui.widget.texteditor.part.ColorSwatches;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assume;
import org.junit.Test;

/** Every way CSS writes a colour, as its grammar reads it, has a swatch of that colour, and so has a markup attribute that holds one. */
public class GrammarColorSwatchesTest {

    private static final String[] COLORS = {
            "#f80", "#f80c", "#ff8800", "#ff8800cc", "gold", "GOLD", "transparent",
            "rgb(255 136 0)", "rgb(255, 136, 0)", "rgba(255, 136, 0, 0.5)", "rgb(255 136 0 / 50%)",
            "hsl(32 100% 50%)", "hsla(32, 100%, 50%, 0.5)", "hsl(0.5turn 100% 50%)", "hwb(32 0% 0%)",
            "lab(70% 40 70)", "lch(70% 80 60)", "oklab(75% 0.1 0.1)", "oklch(75% 0.18 60)", "oklch(75% 0.18 60deg / 0.5)",
            "color(display-p3 1 0.5 0)", "color(srgb 1 0.5 0 / 0.5)",
            "color-mix(in srgb, red, blue)", "color-mix(in oklch, gold 30%, #00f)", "oklch(from gold calc(l - 0.1) c h)",
    };

    @Test
    public void everyWayCssWritesAColor() {
        List<String> wrong = new ArrayList<>();
        for (String color : COLORS) {
            String line = "a { color: " + color + "; }";
            Integer wanted = ColorValue.parseCssColor(color);
            ColorSwatches.Swatch first = swatches(line).stream().findFirst().orElse(null);
            if (wanted == null || first == null || first.column() != line.indexOf(color) || first.argb() != wanted) {
                wrong.add(color + ": " + first + ", CgColor says " + (wanted == null ? "nothing" : Integer.toHexString(wanted)));
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    public void whatIsNoColorHasNone() {
        assertEquals(List.of(), swatches(".gold, red { transition: opacity 0.2s; width: calc(1px + 2px); color: currentcolor; }"));
    }

    @Test
    public void anAttributeThatHoldsAColorHasItsSwatch() {
        for (Grammar grammar : new Grammar[] {Grammar.XML, Grammar.HTML}) {
            String line = "<a fill='gold' id=\"red\" href=\"#add\" stop-color=\"#1d6076\" stroke=\"rgb(0 0 255)\" color=\"none\"/>";
            assertEquals(grammar + "", List.of(
                    new ColorSwatches.Swatch(line.indexOf("gold"), 0xFFFFD700),
                    new ColorSwatches.Swatch(line.indexOf("#1d6076"), 0xFF1D6076),
                    new ColorSwatches.Swatch(line.indexOf("rgb"), 0xFF0000FF)), swatches(grammar, line));
        }
        String unquoted = "<body bgcolor=#ff0000>";
        assertEquals(List.of(new ColorSwatches.Swatch(unquoted.indexOf('#'), 0xFFFF0000)), swatches(Grammar.HTML, unquoted));
    }

    private static List<ColorSwatches.Swatch> swatches(String line) {
        return swatches(Grammar.CSS, line);
    }

    private static List<ColorSwatches.Swatch> swatches(Grammar grammar, String line) {
        TreeSitterTokenizer tokenizer;
        try {
            tokenizer = grammar.newTokenizer(null);
        } catch (Throwable nativeUnavailable) {
            Assume.assumeNoException(nativeUnavailable);
            return List.of();
        }
        try {
            ColorSwatches swatches = new ColorSwatches();
            swatches.read(0, line, tokenizer.tokenize(Rope.of(line), 0, line.length()));
            return swatches.on(0);
        } finally {
            tokenizer.close();
        }
    }
}
