package com.crystalgui.style.sheet.syntax;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.source.CssSourceModel;
import com.crystalgui.style.variable.VarText;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** How CSS text is read: what ends what, and what one mistake costs. */
public class CssSyntaxTest {

    private static String value(String css) {
        return CssSyntax.declarations(css).get(0).value();
    }

    private static String rules(String css) {
        StringBuilder out = new StringBuilder();
        for (CssSyntax.Rule rule : CssSyntax.rules(css)) {
            for (CssSyntax.Selector selector : rule.selectors()) out.append(selector.text()).append(' ');
            out.append(rule.atRule() == null ? "" : rule.atRule()).append('{');
            for (CssSyntax.Declaration each : rule.declarations()) {
                out.append(each.name()).append(':').append(each.value()).append(each.important() ? "!" : "").append(';');
            }
            out.append("} ");
        }
        return out.toString().trim();
    }

    @Test
    public void aStringAndAnUnquotedUrlHoldAnything() {
        assertEquals("\"a;b}c//d/*e*/\"", value("content: \"a;b}c//d/*e*/\"; color: red"));
        assertEquals("'it\\'s; fine'", value("content: 'it\\'s; fine'; color: red"));
        assertEquals("url(https://a.b/c;d)", value("background: url(https://a.b/c;d); color: red"));
        assertEquals("a {x:icon(\"a}b\");} b {y:1;}", rules("a { x: icon(\"a}b\"); } b { y: 1 }"));
    }

    @Test
    public void commentsAreSpacesAndLineCommentsStayOutOfParentheses() {
        assertEquals("1px   2px", value("margin: 1px /* ; } */ 2px // ; }\n; color: red"));
        assertEquals("asset(mod:a//b)", value("background: asset(mod:a//b); color: red"));
        assertEquals("a {x:1;} b {y:2;}", rules("/* http://x */ a { x: 1 } // b { z: 3 }\n b { y: 2 }"));
    }

    /** The cascade and the Builder both find a rule by its number, so it must not depend on what its scope says. */
    @Test
    public void rulesInAScopeAreNumberedWithTheRest() {
        String css = "a { x: 1 } @scope (.t) to (.u) { b { x: 1 } ; stray: 1; @scope (nonsense { c { x: 1 } }"
                + " @media y { d { x: 1 } } e {} f { x: 1 } last: 1 } g { x: 1 }";
        StringBuilder out = new StringBuilder();
        for (CssSyntax.Rule rule : CssSyntax.rules(css)) {
            if (rule.isStray()) out.append("stray ");
            else if (rule.atRule() != null) out.append(rule.atRule()).append(' ');
            else out.append(rule.selectors().get(0).text()).append(rule.order()).append(rule.scope() == null ? "" : "s").append(' ');
        }
        assertEquals("a0 b1s stray c2s d3s e-1s f4s stray g5", out.toString().trim());
        for (CssSourceModel.Rule rule : CssSourceModel.parse(css).rules()) {
            assertEquals(!List.of("a", "g").contains(rule.selectors().get(0).text()), rule.scoped());
        }
        CssSyntax.Scope scope = CssSyntax.rules("@scope ( .a:is(.b, .c) /* ) */ ) to (.d) { x { y: 1 } }").get(0).scope();
        assertEquals(".a:is(.b, .c)", scope.start().trim());
        assertEquals(".d", scope.limits());
        assertTrue(scope.valid());
    }

    @Test
    public void aMistakeCostsOnlyWhatItIsIn() {
        assertEquals("a {y:2;}", rules("a { nonsense; y: 2; x: ; : 3 }"));
        assertEquals("a {y:2;} a:hover {x:1;} b {z:3;}", rules("a { &:hover { x: 1; } y: 2 } } b { z: 3 }"));
        assertEquals("a {x:rgb(1;} b {y:2;}", rules("a { x: rgb(1 } b { y: 2 }"));
        assertEquals("a {--x:rgb(1;} b {y:2;}", rules("a { --x: rgb(1 } b { y: 2 }"));
        assertEquals("a {x:1;}", rules("a { x: 1"));
        assertEquals("a string left open ends at its line", "a {y:2;}", rules("a { x: \"open; \n z; y: 2 }")
                .replace("x:\"open; \n z;", ""));
    }

    @Test
    public void anAtRuleIsSkippedWithEverythingInIt() {
        assertEquals("@page{} a {x:1;} @import{}",
                rules("@page (.tip) { text { color: red } b { x: 2 } } a { x: 1 } @import 'x';"));
        assertEquals(1, StyleSheet.parse("@page (.tip) { text { z-index: 1; } } a { z-index: 2; }").getRules().size());
    }

    @Test
    public void importantIsTheLastWordOfAValue() {
        assertTrue(CssSyntax.declarations("color: red ! IMPORTANT ;").get(0).important());
        assertEquals("red", value("color: red /* so */ !important;"));
        assertEquals("a !important b", value("x: a !important b"));
    }

    @Test
    public void aCustomPropertyHoldsAnythingAndMayBeEmpty() {
        assertEquals("{ a: b; c: d }", value("--x: { a: b; c: d }; color: red"));
        assertEquals("", value("--x:; color: red"));
        assertEquals(2, CssSyntax.declarations("--x:; color: red").size());
    }

    /** The inspector finds a rule's text by the number the cascade gave it. */
    @Test
    public void bothReadersNumberRulesAlike() {
        String css = "* { --only: 1px; }\n@media x { y { z-index: 9; } }\n// off { z-index: 8; }\n"
                + "empty { }\n.a, .b { z-index: 1; }\n.c { z-index: 2; }";
        CssSourceModel model = CssSourceModel.parse(css);
        for (var rule : StyleSheet.parse(css).getRules()) {
            CssSourceModel.Rule written = model.ruleAt(rule.sourceOrder());
            assertNotNull(written);
            assertTrue(model.textOf(written.range()).startsWith(rule.place().selectors()));
        }
        assertEquals("a rule in @media is numbered too", ".c { z-index: 2; }", model.textOf(model.ruleAt(3).range()));
    }

    @Test
    public void aWarningCanNameTheLine() {
        StyleSheet sheet = StyleSheet.parse("\n\n.a { z-index: 1; }\n.b,\n.c { z-index: 2; }", "mymod:quests");
        assertEquals("mymod:quests:3 '.a { z-index }'", sheet.getRules().get(0).place().of("z-index"));
        assertEquals("mymod:quests:4 '.b, .c { z-index }'", sheet.getRules().get(2).place().of("z-index"));
        assertEquals("crystalgui:ui/styles/base/reset.css", StyleSheet.DEFAULT.getRules().get(0).place().sheet());
        assertTrue(StyleSheet.DEFAULT.getRules().get(0).place().line() > 1);
    }

    // ── var() ───────────────────────────────────────────────────────────────────────────────────

    private static String substitute(String text, Map<String, String> variables) {
        return VarText.parse(text).substitute(variables::get);
    }

    @Test
    public void aReferenceIsReplacedWithItsValueOrItsFallback() {
        Map<String, String> none = Map.of();
        assertEquals("9px", substitute("var(--w)", Map.of("--w", "9px")));
        assertEquals("1px solid #F00", substitute("1px solid VAR( --c , red )", Map.of("--c", "#F00")));
        assertEquals("8px", substitute("var(--a, var(--b, 8px))", none));
        assertEquals("a fallback keeps its commas", "a, b", substitute("var(--x, a, b)", none));
        assertEquals("x  y", substitute("x var(--e,) y", none));
        assertNull(substitute("var(--a, var(--b))", none));
        assertEquals("\"var(--w)\" 9px", substitute("\"var(--w)\" var(--w)", Map.of("--w", "9px")));
        assertEquals(List.of("--b", "--a"), VarText.parse("var(--a, var(--b))").names());
    }

    @Test
    public void whatIsSubstitutedNeverJoinsWhatIsBesideIt() {
        assertEquals("10 px", substitute("var(--n)px", Map.of("--n", "10")));
        assertEquals("a b", substitute("var(--a)var(--b)", Map.of("--a", "a", "--b", "b")));
        assertEquals("rgb(1,2,3)", substitute("rgb(var(--r),2,3)", Map.of("--r", "1")));
    }

    @Test
    public void aMalformedReferenceIsRefused() {
        assertNull(VarText.parse("var(w)"));
        assertNull(VarText.parse("var()"));
        assertNull(VarText.parse("var(--a 1px)"));
        assertNull(VarText.parse("var(--)"));
        assertNotNull("as at the end of any block", VarText.parse("var(--a"));
    }
}
