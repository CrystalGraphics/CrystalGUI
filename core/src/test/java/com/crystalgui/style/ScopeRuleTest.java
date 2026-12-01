package com.crystalgui.style;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * {@code @scope} and {@code :scope}: which elements a scope's rules choose, which scope wins, and what a change to
 * where it starts or ends restyles.
 *
 * <p>Most cases are web-platform-tests' (BSD-3-Clause), from {@code css/css-cascade/}: {@code scope-evaluation.html},
 * {@code scope-proximity.html}, {@code scope-specificity.html}, {@code scope-implicit.html}, {@code scope-shadow.html},
 * {@code scope-deep.html}, {@code scope-invalidation.html} and {@code scope-style-sharing-001.html}; and
 * {@code css/css-shadow/scope-pseudo-in-shadow.html}. Their {@code span} is the class {@code s} here.</p>
 */
public class ScopeRuleTest extends UiDocumentTestBase {

    private static final int GREEN = 0xFF008000;

    /** What an element is called here when it has no id: two with different ids never share. */
    private static final Map<UINode, String> NAMES = new WeakHashMap<>();

    /**
     * Elements from {@code "a#1(b.c#2 #3) b@4"}: classes, then an id, then what is inside. {@code @} only names one
     * here, so it can share.
     */
    private static void build(String tree, UINode into) {
        UINode at = into;
        List<UINode> around = new ArrayList<>();
        for (String word : tree.replace("(", " ( ").replace(")", " ) ").trim().split("\\s+")) {
            if (word.equals("(")) {
                around.add(at);
                at = at.children().get(at.childCount() - 1);
            } else if (word.equals(")")) {
                at = around.remove(around.size() - 1);
            } else {
                UIElement made = new UIElement();
                String[] parts = word.split("[#@]", 2);
                if (!parts[0].isEmpty()) for (String cls : parts[0].split("\\.")) made.addClass(cls);
                if (word.contains("@")) NAMES.put(made, parts[1]);
                else if (parts.length > 1) made.setId(parts[1]);
                at.append(made);
            }
        }
    }

    private static UIDocument styled(String css, String tree) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css.replace("GREEN", "{ background-color: #008000; }")));
        build(tree, document);
        return document;
    }

    private static void greens(UIDocument document, String... ids) {
        document.calculateStyle(0f);
        List<String> found = new ArrayList<>();
        collect(document, found);
        assertEquals(List.of(ids), found);
    }

    private static void collect(UINode at, List<String> into) {
        for (UIElement child : at.children()) {
            if (colour(child) == GREEN) into.add(NAMES.getOrDefault(child, child.getId()));
            collect(child, into);
        }
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    private static UIElement byId(UIDocument document, String id) {
        return document.getElementById(id);
    }

    // ── What a scope chooses ────────────────────────────────────────────────────────────────────

    @Test
    public void rulesChooseOnlyWhatIsInTheScope() {
        greens(styled("@scope (.a) { .s GREEN }", "a(s#1) b(s#2) s#3"), "1");
        greens(styled("@scope (.a) { .a GREEN }", "a#1(s#2)"));
        greens(styled("@scope (.a) { :scope GREEN }", "a#1(s#2)"), "1");
        greens(styled("@scope (.a) { :scope > .s GREEN }", "a(s#1 b(s#2))"), "1");
        greens(styled("@scope (.a) { > .s GREEN }", "a(s#1 b(s#2))"), "1");
        greens(styled("@scope (.a) { :scope > :scope GREEN }", "a#1(a#2)"));
        greens(styled("@scope (.a) { :scope + .c GREEN }", "a(a c#1)"));
        greens(styled("@scope (.a) { :is(:scope, .b) GREEN }", "a#1(b#2) b#3"), "1", "2");
    }

    @Test
    public void aScopeEndsAtItsLimits() {
        greens(styled("@scope (.a) to (.c) { .s GREEN }", "a(b(s#1) c(s#2))"), "1");
        greens(styled("@scope (.a) to (:scope > .b) { .s GREEN }", "a(b(s#1) c(b(s#2)))"), "2");
        greens(styled("@scope (.a) to (> .b) { .s GREEN }", "a(b(s#1) c(b(s#2)))"), "2");
        // Out of the inner scope, and in the outer one
        greens(styled("@scope (.a) to (:scope > .b) { .s GREEN }", "a(b(s#1) a(b(s#2)))"), "2");
        greens(styled("@scope (.a) to (:scope > .b) { .c GREEN }", "a(x(a(b(c#1))))"), "1");
        greens(styled("@scope (.a) to (.b) { .c GREEN }", "a(x(a(b(c#1))))"));
        greens(styled("@scope (.a) to (.b) { * GREEN }", "#above(a#root(#in(b#limit(#below))) #beside)"), "in");
        greens(styled("@scope (.a) to (.b > *) { * GREEN }", "#above(a#root(#in(b#b(#limit))) #beside)"), "in", "b");
        greens(styled("@scope (.a) to (:scope) { * GREEN }", "a#1(#2(b#3))"));
        greens(styled("@scope (.a) to (.b, .c) { * GREEN }", "a#1(#2 b#3(#4 c#5))"), "2");
    }

    @Test
    public void scopesCanBeInEachOther() {
        greens(styled("@scope (.a) { @scope (:scope > .b) { .s GREEN } }", "a(b(s#1) x(b(s#2)))"), "1");
        greens(styled("@scope (.a) { @scope (.b) { .s GREEN } }", "a(b(s#1) s#2) b(s#3)"), "1");
        greens(styled("@scope (.b) { @scope (.a) { .s GREEN } }", "a(b(s#1) s#2)"));
        greens(styled("@scope (.a) { @scope (.b) to (.c) { .s GREEN } }", "a(b(s#1) b(c(s#2)) s#3) b(s#4)"), "1");
        greens(styled("@scope (.a) { @scope (:scope) { .s GREEN } }", "a(s#1)"), "1");
        // Only .b is above, so the inner root would be outside the outer scope
        greens(styled("@scope (.a) { @scope (.b:not(:scope)) { .s GREEN } }", "b(a(s#1))"));
        greens(styled("@scope (.a) to (.x) { @scope (.b) { .s GREEN } }", "a(b(s#1 x(s#2)))"), "1");
        greens(styled("@scope (.a) { .p GREEN @scope (.b) { .s GREEN } .q GREEN }", "a(p#1 b(s#2) q#3)"), "1", "2", "3");
    }

    /** Trying each of these with every way to place the others would never finish. */
    @Test(timeout = 20000)
    public void manyScopesInEachOther() {
        int count = 90;
        StringBuilder css = new StringBuilder();
        StringBuilder tree = new StringBuilder();
        StringBuilder same = new StringBuilder();
        for (int i = 0; i < count; i++) {
            css.append("@scope (.s").append(i).append(") { ");
            tree.append("s").append(i).append("( ");
            same.append("@scope (.all) { ");
        }
        String close = " }".repeat(count);
        greens(styled(css + ".s GREEN" + close, tree + "s#1" + " )".repeat(count)), "1");
        greens(styled(same + ".s GREEN" + close, "all(".repeat(60) + "s#1" + ")".repeat(60)));
    }

    // ── Which scope wins ────────────────────────────────────────────────────────────────────────

    @Test
    public void theNearestScopeWinsAfterSpecificity() {
        String themes = "@scope (.light) { .s { background-color: #111111; } } @scope (.dark) { .s GREEN }";
        greens(styled(themes, "light(s#1(dark(s#2(light(s#3(dark(s#4)))))))"), "2", "4");
        greens(styled("@scope (.b) { .s GREEN } @scope (.a) { .s { background-color: #111111; } }", "a(b(s#1))"), "1");
        greens(styled("@scope (.a) { element.s GREEN } @scope (.b) { .s { background-color: #111111; } }", "a(b(s#1))"), "1");
        greens(styled("@scope (.foo) { .bar .s GREEN }", "foo(foo.bar(s#1))"), "1");
        greens(styled("@scope (.a) { .s GREEN } .s { background-color: #111111; }", "a(s#1)"), "1");
        greens(styled("@scope (.a) { .s { background-color: #111111; } } element.s GREEN", "a(s#1)"), "1");
        // A start adds nothing, and :scope itself counts as a class
        greens(styled("@scope (#x) { > .s { background-color: #111111; } } element.s GREEN", "#x(s#1)"), "1");
        greens(styled("@scope (.a) { :scope .s GREEN } .b .s { background-color: #111111; }", "a.b(s#1)"), "1");
    }

    // ── Without a start, and :scope outside @scope ──────────────────────────────────────────────

    @Test
    public void withNoStartItIsWhereJavaPutTheSheet() {
        UIDocument document = new UIDocument();
        build("#outer(x#1) #root(x#2(limit(x#3)))", document);
        document.styles().addStylesheet(StyleSheet.parse(
                "@scope to (.limit) { .x { background-color: #008000; } :scope { opacity: 0.5; } }"),
                byId(document, "root"));
        greens(document, "2");
        assertEquals(0.5f, byId(document, "root").computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
        assertEquals(1f, byId(document, "2").computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);

        greens(styled("@scope { > .x GREEN }", "x#1(x#2)"), "1");
    }

    @Test
    public void bothScopesHaveToHaveTheElement() {
        UIDocument document = new UIDocument();
        build("card(#java(s#1) s#2) #other(card(s#3))", document);
        document.styles().addStylesheet(StyleSheet.parse("@scope (.card) { .s { background-color: #008000; } }"),
                byId(document, "java"));
        greens(document, "1");
    }

    @Test
    public void scopeOutsideAScopeIsWhatTheSheetIsFor() {
        assertEquals(GREEN, colour(update(styled(":scope GREEN", "#1"))));
        greens(styled(":scope > .x GREEN", "x#1(x#2)"), "1");

        UIDocument document = new UIDocument();
        build("#root(x#1(x#2)) x#3", document);
        document.styles().addStylesheet(StyleSheet.parse(":scope > .x { background-color: #008000; }"),
                byId(document, "root"));
        greens(document, "1");

        ScopeGroup group = new ScopeGroup();
        document = new UIDocument();
        build("#one(x#1(x#2)) #two(x#3) x#4", document);
        group.add(byId(document, "one"));
        group.add(byId(document, "two"));
        document.styles().addStylesheet(StyleSheet.parse(":scope > .x { background-color: #008000; }"), group);
        greens(document, "1", "3");
    }

    private static UIElement update(UIDocument document) {
        document.calculateStyle(0f);
        return document;
    }

    /** Except as an {@code @scope}'s root: that is the host, with no start. */
    @Test
    public void onAShadowTreeScopeIsNothing() {
        UIDocument document = new UIDocument();
        UIElement host = new UIElement().addClass("host");
        document.append(host);
        ShadowRoot shadow = host.attachShadow();
        build("a#in", shadow);
        UIElement a = shadow.children().get(0);
        document.styles().addStylesheet(StyleSheet.parse(
                ":scope .a, :scope > .a, :is(:scope, .host) { background-color: #ff0000; }"), shadow);
        document.calculateStyle(0f);
        assertEquals(0, colour(a));
        assertEquals(0, colour(host));

        document.styles().addStylesheet(StyleSheet.parse(
                "@scope { :scope { opacity: 0.5; } :scope > .a { background-color: #008000; } }"), shadow);
        document.calculateStyle(0f);
        assertEquals(0.5f, host.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
        assertEquals(GREEN, colour(a));
    }

    @Test
    public void aHostCanStartAScope() {
        for (String start : new String[]{":host", ":host(.host)", ":host(element)"}) {
            UIDocument document = new UIDocument();
            UIElement host = new UIElement().addClass("host");
            document.append(host);
            ShadowRoot shadow = host.attachShadow();
            build("a", shadow);
            document.styles().addStylesheet(StyleSheet.parse("@scope (" + start + ") { :is(:scope, .a) { background-color:"
                    + " #008000; } } @scope (:host(.other)) { .a { background-color: #ff0000 !important; } }"), shadow);
            document.calculateStyle(0f);
            assertEquals(start, GREEN, colour(host));
            assertEquals(start, GREEN, colour(shadow.children().get(0)));
        }
    }

    /** As {@code querySelector()} in browsers. */
    @Test
    public void aSearchStartsAtScope() {
        UIDocument document = new UIDocument();
        build("a#1(b#2(b#3)) b#4", document);
        UIElement first = byId(document, "1");
        assertSame(byId(document, "2"), first.querySelector(":scope > .b"));
        assertEquals(1, first.querySelectorAll(":scope > .b").size());
        assertEquals(2, first.querySelectorAll(":scope .b").size());
        assertNull(byId(document, "3").querySelector(":scope"));
        assertSame(byId(document, "4"), document.querySelector(":scope > .b"));
    }

    // ── What it can't read ──────────────────────────────────────────────────────────────────────

    /** A scope with fewer limits than were written would reach further, so one bad selector drops the whole block. */
    @Test
    public void aBadScopeDropsItsRulesAndNoOthers() {
        for (String bad : new String[]{"()", "(.a, :nonsense)", "(.a) to ()", "(.a) to (.x, :nonsense)", "to", ".a",
                "(.a) from (.x)", "(.a::part(x))", "(.a", "(.a) to (.x) y", "(.a) to(.x)", "(> .a)"}) {
            greens(styled("@scope " + bad + " { .s GREEN @scope (.a) { .s GREEN } } .t GREEN", "a(s#1 t#2)"), "2");
        }
        greens(styled("@scope(.a)to (.x) { .s GREEN } @SCOPE ( /* ) */ .a ) { .t GREEN }", "a(s#1 t#2)"), "1", "2");
    }

    /** It must not be read as the start of the next rule's selector. */
    @Test
    public void aDeclarationInAScopeCostsOnlyItself() {
        greens(styled("@scope (.a) { color: red; .s GREEN opacity: 0.5 } .t GREEN", "a(s#1 t#2)"), "1", "2");
        greens(styled("@scope (.a) { color: red } .t GREEN", "a(s#1 t#2)"), "2");
        greens(styled("@scope (.a) { @media x { .s GREEN } .s GREEN } .t GREEN", "a(s#1 t#2)"), "1", "2");
        greens(styled("@scope (.a) { .s GREEN", "a(s#1)"), "1");
    }

    /** In one, {@code :root} is only a rule: a theme has one set of variables. */
    @Test
    public void aScopeNeverSetsAThemesVariables() {
        String css = ":root { --one: 1; } @scope (.a) { :root { --two: 2; } theme { --three: 3; } }";
        assertEquals("{--one=1}", StyleSheet.themeVariables(css).toString());
        assertEquals("{--one=1}", StyleSheet.parse(css).rootVariables().toString());
    }

    // ── What a change restyles ──────────────────────────────────────────────────────────────────

    @Test
    public void aChangeToWhereItStartsOrEndsRestylesWhatIsInside() {
        toggled("@scope (.x) { .s GREEN }", "#t(s#1)", false, "1");
        toggled("@scope (.x, .y) { :scope GREEN }", "b#t", false, "t");
        toggled("@scope (.a) to (.x) { .s GREEN }", "a(#t(s#1))", true, "1");
        toggled("@scope (.a) to (.x) { .s GREEN }", "a(b(s#t))", true, "t");
        toggled("@scope (.a) to (.x .c) { .s GREEN }", "a(#t(c(s#1)))", true, "1");
        toggled("@scope (.a) to (.x ~ .c) { .s GREEN }", "a(#t b b c(s#1))", true, "1");
        toggled("@scope (.a) { .x ~ :scope GREEN }", "b#t a#1", false, "1");
        toggled("@scope (.x ~ .b) { .s GREEN }", "c(#t b b(s#1))", false, "1");
        toggled("@scope (.x + .b) { :scope GREEN }", "c(#t b#1)", false, "1");
        toggled("@scope (.x .b) { @scope (.c .d, .e .f) { .s GREEN } }", "#t(b(e(f(s#1))))", false, "1");
        toggled("@scope (.x) { :not(:scope) > .s GREEN }", "#t(s#1 b(s#2))", false, "2");
        toggled("@scope (:nth-child(2n of .x)) { :scope GREEN }", "c(x #t b)", false, "t");
        toggled("@scope (.a) to (:nth-child(2n of .x)) { .s GREEN }", "a(x b(s#1) #t(s#2))", true, "1", "2");

        UIDocument document = styled("@scope (.a:empty) { :scope GREEN }", "a#1");
        greens(document, "1");
        UIElement child = new UIElement();
        byId(document, "1").append(child);
        greens(document);
        byId(document, "1").remove(child);
        greens(document, "1");
    }

    /** Puts the class x on #t and takes it off. {@code ids} are green without it, when {@code before}, or else with it. */
    private static void toggled(String css, String tree, boolean before, String... ids) {
        UIDocument document = styled(css, tree);
        UIElement target = byId(document, "t");
        for (int i = 0; i < 2; i++) {
            document.calculateStyle(0f);
            assertEquals(css, before, colour(byId(document, ids[ids.length - 1])) == GREEN);
            target.addClass("x");
            document.calculateStyle(0f);
            assertEquals(css, !before, colour(byId(document, ids[ids.length - 1])) == GREEN);
            if (!before) greens(document, ids);
            target.removeClass("x");
            if (before) greens(document, ids);
        }
    }

    /** The second element is like the first, but for a scope. */
    @Test
    public void elementsInDifferentScopesDoNotShare() {
        greens(styled("@scope (#first) { :scope GREEN }", "s#first s#second"), "first");
        greens(styled("@scope (#second) { :scope GREEN }", "s#first s#second"), "second");
        greens(styled("@scope (.root) { > element:nth-of-type(2) GREEN }", "root(@first @second)"), "second");
        greens(styled("@scope (:nth-child(2)) { .s GREEN }", "r(s@1) r(s@2)"), "2");
        greens(styled("@scope (:nth-child(2)) { @scope (.s) { :scope GREEN } }", "r(s@1) r(s@2)"), "2");
        greens(styled("@scope (.a) to (:empty + .b) { .s GREEN }", "a(c b(s@1) c(x) b(s@2))"), "2");
    }

    /** Which of the two is after the scope's own child depends on which scope it is. */
    @Test
    public void anAnswerThatDependsOnTheScopeIsKeptForEachScope() {
        greens(styled("@scope (.a) { :scope > .x + .s GREEN }", "a(x s@1) b(x s@2)"), "1");
        greens(styled("@scope (.a) { .s:nth-child(1 of :scope > .s) GREEN }", "a(s@1 s@2 b(s@3 s@4))"), "1");
        greens(styled("@scope (.a) { :scope > .x + .s GREEN }", "a(s@1 x s@2)"), "2");
        greens(styled("@scope (.a) { @scope (.b) { :scope > .x + .s GREEN } }", "a(x s@1 b(x s@2 c(x s@3)))"), "2");
    }

    /** Long enough for what is found in it to be kept. Both roots are tried, and only the outer one is right. */
    @Test
    public void whatIsKeptForALongListIsNotForAnotherScope() {
        StringBuilder counted = new StringBuilder();
        StringBuilder rows = new StringBuilder();
        String[] every = new String[40];
        String[] after = new String[20];
        for (int i = 0; i < 40; i++) {
            every[i] = String.valueOf(i);
            counted.append(i < 20 ? " s@" : " s.z@").append(i);
            rows.append(i == 20 ? " first s@" : " s@").append(i);
            if (i >= 20) after[i - 20] = String.valueOf(i);
        }
        // From the inner root, only each .z counts
        greens(styled("@scope (.x) { :nth-child(n + 21 of :scope > .p > .s, .z) GREEN }", "x(x.p(" + counted + "))"),
                after);
        // The other way around too, as either root's positions can be the ones that are kept
        greens(styled("@scope (.x) { :nth-child(-n + 20 of :scope > .p > .s, .z) GREEN }", "x(x.p(" + counted + "))"),
                every);
        // Sharing asks this of every row in each scope, from the outermost: what is kept first is a wrong one's
        for (String around : new String[]{"", "w(", "w(w(", "w(w(w("}) {
            greens(styled("@scope (.x) { :scope > .p > .first ~ .s GREEN }",
                    around + "x(x.p(" + rows + "))" + ")".repeat(around.length() / 2)), after);
        }
    }
}
