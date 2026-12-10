package com.crystalgui.style;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;

/** Math and {@code em} in the values that read their own numbers. */
public class CssMathLeftoversTest {

    private static boolean takes(String declaration) {
        StyleSheet sheet = StyleSheet.parse("a { " + declaration + "; }");
        if (sheet.getRules().isEmpty()) return false;
        for (StyleRule.Declaration each : sheet.getRules().get(0).declarations()) {
            if (each.value().compute() == null) return false;
        }
        return true;
    }

    @Test
    public void math() {
        for (String each : new String[] {"filter: blur(calc(2px * 3))", "filter: brightness(calc(1 + 0.5))",
                "filter: hue-rotate(calc(45deg * 2))", "font-weight: calc(100 * 7)",
                "background-image: linear-gradient(red calc(10% * 2), blue)",
                "background-image: conic-gradient(red calc(45deg * 2), blue)",
                "background-position: calc(1px + 2px) calc(10% * 2)", "background-position: calc(100% - 4px) 0",
                "transition: opacity calc(0.1s * 2)", "transform: translate(calc(1px * 4), 0)",
                "box-shadow: calc(1px * 2) 0 black", "letter-spacing: calc(1px + 1px)"}) {
            assertTrue(each, takes(each));
        }
    }

    @Test
    public void mixesWhereTheDocsSayTheyWork() {
        for (String each : new String[] {"width: calc(100% - 8px)", "flex-basis: calc(50% - 4px)",
                "padding: calc(1% + 2px) 4px", "margin: 0 calc(1% + 2px)", "left: calc(50% - 10px)",
                "gap: calc(1% + 2px)", "border-radius: calc(50% - 4px)", "transform-origin: calc(100% - 4px) 0",
                "transform: translate(calc(50% - 4px), 0)", "translate: calc(50% - 4px)",
                "top: calc(100% - 2em)"}) {
            assertTrue(each, takes(each));
        }
    }
}
