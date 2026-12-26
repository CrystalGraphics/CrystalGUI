package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;

/** The {@code font} and {@code text-decoration} shorthands. */
public class FontShorthandTest {

    private static String read(String css) {
        StringBuilder out = new StringBuilder();
        for (StyleRule.Declaration each : DeclarationParser.parseBlock(css)) {
            out.append(each.property().name).append('=').append(each.value().rawValue).append(';');
        }
        return out.toString();
    }

    @Test
    public void fontSetsEachPartAndResetsWhatIsLeftOut() {
        assertEquals("font-style=italic;font-weight=bold;font-variant-caps=normal;font-width=normal;font-size=16px;line-height=1.5;font-family=\"Minecraft\", sans-serif;",
                read("font: italic bold 16px / 1.5 \"Minecraft\", sans-serif"));
        assertEquals("font-style=normal;font-weight=normal;font-variant-caps=normal;font-width=normal;font-size=12px;line-height=normal;font-family=Minecraft;",
                read("font: 12px Minecraft"));
        assertTrue(read("font: bold Minecraft").isEmpty());
        assertTrue(read("font: 12px").isEmpty());
    }

    @Test
    public void textDecorationTakesLinesAndAColour() {
        assertEquals("text-decoration-line=underline overline;text-decoration-color=red;text-decoration-thickness=auto;text-decoration-style=solid;",
                read("text-decoration: underline overline red"));
        // The lines are written together, as CSS has them
        assertTrue(read("text-decoration: underline red overline").isEmpty());
        assertEquals("text-decoration-line=none;text-decoration-color=currentcolor;text-decoration-thickness=auto;text-decoration-style=solid;",
                read("text-decoration: none"));
        assertTrue(read("text-decoration: underline wavy").endsWith("text-decoration-style=wavy;"));
        assertTrue(read("text-decoration: underline wavy dotted").isEmpty());
    }
}
