package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.syntax.CssSyntax;

/** {@code @supports}: only the rules whose condition this engine meets are kept, and they are numbered alike. */
public class SupportsRuleTest {

    private static int kept(String condition) {
        return StyleSheet.parse("@supports " + condition + " { .a { width: 1px; } }").getRules().size();
    }

    @Test
    public void aDeclarationOrASelectorTheEngineTakes() {
        assertEquals(1, kept("(width: 10px)"));
        assertEquals(1, kept("(margin: 1px 2px)"));
        assertEquals(1, kept("selector(.a:hover > .b)"));
        assertEquals(1, kept("(width: 10px) and (height: 1px)"));
        assertEquals(1, kept("(nonsense: 1) or (width: 10px)"));
        assertEquals(1, kept("not (nonsense: 1)"));
        assertEquals(0, kept("(nonsense: 1)"));
        assertEquals(0, kept("(width: purple)"));
        assertEquals(0, kept("selector(::unheard-of)"));
        assertEquals("as Chromium answers", 1, kept("selector(::marker)"));
        assertEquals(0, kept("(width: 10px) and (nonsense: 1)"));
        assertEquals(0, kept("nonsense"));
    }

    @Test
    public void aLeftOutBlockStillNumbersItsRules() {
        String css = "@supports (nonsense: 1) { .a { width: 1px; } } .b { width: 2px; }";
        assertEquals(1, StyleSheet.parse(css).getRules().get(0).sourceOrder());
        assertEquals(2, CssSyntax.rules(css).size());
    }
}
