package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.visual.text.CounterStyleRule;
import com.crystalgui.style.property.visual.text.CounterStyles;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;

/** {@code @counter-style}: the algorithms of CSS Counter Styles Level 3, and the sheets that declare them. */
public class CounterStyleRuleTest extends UiDocumentTestBase {

    private static CounterStyleRule rule(String name, String... descriptors) {
        List<String[]> list = new ArrayList<>();
        for (int i = 0; i < descriptors.length; i += 2) list.add(new String[] {descriptors[i], descriptors[i + 1]});
        return CounterStyleRule.parse(name, list);
    }

    @Test
    public void cyclicRepeatsTheSymbols() {
        CounterStyleRule stars = rule("stars", "system", "cyclic", "symbols", "\"a\" \"b\"");
        assertEquals("a", stars.format(1));
        assertEquals("b", stars.format(2));
        assertEquals("a", stars.format(3));
        assertEquals("b", stars.format(0));
    }

    @Test
    public void alphabeticCountsLikeASpreadsheetAndSendsZeroToTheFallback() {
        CounterStyleRule abc = rule("abc", "system", "alphabetic", "symbols", "a b c");
        assertEquals("c", abc.format(3));
        assertEquals("aa", abc.format(4));
        assertEquals("ca", abc.format(10));
        assertEquals("0", abc.format(0));
    }

    @Test
    public void numericWritesDigitsInTheBaseTheSymbolsMake() {
        CounterStyleRule binary = rule("bin", "system", "numeric", "symbols", "\"0\" \"1\"");
        assertEquals("101", binary.format(5));
        assertEquals("0", binary.format(0));
        assertEquals("-101", binary.format(-5));
    }

    @Test
    public void symbolicRepeatsASymbolAsOftenAsItWrapped() {
        CounterStyleRule marks = rule("marks", "system", "symbolic", "symbols", "\"*\" \"+\"");
        assertEquals("*", marks.format(1));
        assertEquals("+", marks.format(2));
        assertEquals("**", marks.format(3));
        assertEquals("++", marks.format(4));
        assertEquals("-3", marks.format(-3));
    }

    @Test
    public void additiveSpendsTheHeaviestWeightFirst() {
        CounterStyleRule tally = rule("tally", "system", "additive", "additive-symbols", "5 \"V\", 1 \"I\"");
        assertEquals("VII", tally.format(7));
        assertEquals("0", tally.format(0));
        CounterStyleRule withZero = rule("z", "system", "additive", "additive-symbols", "1 \"I\", 0 \"nil\"");
        assertEquals("nil", withZero.format(0));
    }

    @Test
    public void fixedStartsAtItsFirstNumberAndRunsOut() {
        CounterStyleRule fixed = rule("f", "system", "fixed 2", "symbols", "a b c");
        assertEquals("a", fixed.format(2));
        assertEquals("c", fixed.format(4));
        assertEquals("5", fixed.format(5));
        assertEquals("1", fixed.format(1));
    }

    @Test
    public void extendsTakesTheBaseAndPadsIt() {
        CounterStyleRule padded = rule("p", "system", "extends decimal", "pad", "3 \"0\"");
        assertEquals("007", padded.format(7));
        assertEquals("1234", padded.format(1234));
    }

    @Test
    public void extendsTakesItsOwnNegativeElseTheBases() {
        CounterStyleRule paren = rule("e", "system", "extends decimal", "negative", "\"(\" \")\"");
        assertEquals("(2)", paren.format(-2));
        assertEquals("2", paren.format(2));
        document.styles().addStylesheet(StyleSheet.parse(
                "@counter-style qa-debt { system: numeric; symbols: \"0\" \"1\" \"2\"; negative: \"owe \"; }"));
        frame();
        assertEquals("owe 2", rule("a", "system", "extends qa-debt").format(-2));
        assertEquals("<2>", rule("b", "system", "extends qa-debt", "negative", "\"<\" \">\"").format(-2));
    }

    @Test
    public void negativeRangeAndPadApply() {
        CounterStyleRule paren = rule("n", "system", "numeric", "symbols", "\"0\" \"1\" \"2\"", "negative", "\"(\" \")\"");
        assertEquals("(2)", paren.format(-2));
        CounterStyleRule limited = rule("r", "system", "cyclic", "symbols", "a b", "range", "1 3", "fallback", "upper-roman");
        assertEquals("a", limited.format(3));
        assertEquals("IV", limited.format(4));
    }

    @Test
    public void aRuleCssDropsIsDropped() {
        assertNull(rule("one", "system", "alphabetic", "symbols", "a"));
        assertNull(rule("none", "system", "cyclic", "symbols", "a"));
        assertNull(rule("bad", "system", "additive", "additive-symbols", "1 \"I\", 5 \"V\""));
        assertNull(rule("nosyms", "system", "cyclic"));
    }

    @Test
    public void aSheetDeclaresItsOwnAndReplacesItWhenParsedAgain() {
        document.styles().addStylesheet(StyleSheet.parse("@counter-style qa-stars { system: cyclic; symbols: \"x\" \"y\"; }"));
        frame();
        assertEquals("y", CounterStyles.format("qa-stars", 2));
        assertNotNull(CounterStyles.resolve("qa-stars"));
        assertEquals("7", CounterStyles.format("qa-nothing", 7));
        assertEquals("iv", CounterStyles.format("lower-roman", 4));
    }
}
