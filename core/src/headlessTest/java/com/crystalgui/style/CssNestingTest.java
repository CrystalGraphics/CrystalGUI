package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.stream.Collectors;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** CSS Nesting, written out against the parent selector. */
public class CssNestingTest {

    private static List<String> read(String css) {
        return CssSyntax.rules(css).stream().filter(rule -> rule.order() >= 0)
                .map(rule -> rule.order() + " " + rule.selectors().stream().map(CssSyntax.Selector::text)
                        .collect(Collectors.joining(", "))).toList();
    }

    @Test
    public void aNestedRuleIsWrittenAgainstItsParentAndNumberedAfterIt() {
        assertEquals(List.of("0 .card", "1 .card:hover", "2 .card .title", "3 .card > .tip", "4 .open .card"),
                read(".card { color: red; &:hover { color: blue; } .title { color: red; } > .tip { color: red; }"
                        + " .open & { color: red; } }"));
    }

    @Test
    public void aParentWithACombinatorOrAListGoesInIs() {
        assertEquals(List.of("0 .a .b .c"), read(".a .b { .c { color: red; } }"));
        assertEquals(List.of("0 .x :is(.a .b)"), read(".a .b { .x & { color: red; } }"));
        assertEquals(List.of("0 :is(.a, .b):hover"), read(".a, .b { &:hover { color: red; } }"));
        assertEquals(List.of("0 .x:is(button)"), read("button { .x& { color: red; } }"));
    }

    @Test
    public void nestingGoesDeepAndDeclarationsKeepTheirRule() {
        assertEquals(List.of("0 .a", "1 .a .b", "2 .a .b:hover", "3 .z"),
                read(".a { color: red; .b { width: 1px; &:hover { width: 2px; } } height: 3px; } .z { color: red; }"));
        assertEquals(2, CssSyntax.rules(".a { color: red; .b { width: 1px; } height: 3px; }").get(0).declarations().size());
    }

    @Test
    public void otherNestedAtRulesAndAnInlineBlockAreSkipped() {
        assertEquals(List.of("0 .a"), read(".a { @supports (color: red) { .b { color: red; } } color: red; }"));
        assertEquals(1, CssSyntax.declarations("a:hover { color: red; } width: 1px").size());
    }

    @Test
    public void aNestedRuleStylesWhatItNames() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 100px; .title { width: 40px; height: 5px; } &.open .title { width: 60px; } }"));
        UIElement card = new UIElement().addClass("card");
        UIElement title = new UIElement().addClass("title");
        card.append(title);
        document.append(card);
        document.update(400f, 400f);
        assertEquals(40f, title.box().width(), 0.5f);
        card.addClass("open");
        document.update(400f, 400f);
        assertEquals(60f, title.box().width(), 0.5f);
    }
}
