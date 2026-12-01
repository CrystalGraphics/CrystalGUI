package com.crystalgui.headless;

import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.style.selector.SimpleSelector.Kind;
import com.crystalgui.style.selector.Specificity;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * What a selector reads as, what is refused, and how specific it is.
 *
 * <p>Many cases come from web-platform-tests (BSD-3-Clause): {@code css/selectors/parsing/parse-is.html} and
 * {@code parse-not.html}, {@code is-where-error-recovery.html}, {@code not-specificity.html}, and
 * {@code custom-elements/state/state-pseudo-class.html}.</p>
 */
public class SelectorParserTest {

    // ── What is read ────────────────────────────────────────────────────────────────────────────

    @Test
    public void everyKindIsReadInOrder() {
        CompoundSelector compound = only("text#main.title:hover:state(locked):not(.done)");
        Kind[] kinds = {Kind.TYPE, Kind.ID, Kind.CLASS, Kind.PSEUDO_CLASS, Kind.STATE, Kind.NOT};
        String[] names = {"text", "main", "title", "hover", "locked", "not"};
        assertEquals(kinds.length, compound.simple().size());
        for (int i = 0; i < kinds.length; i++) {
            assertEquals(kinds[i], compound.simple().get(i).kind());
            assertEquals(names[i], compound.simple().get(i).name());
        }
    }

    @Test
    public void spaceAndCommentsDoNotMatterAroundCombinatorsAndInBrackets() {
        String tidy = Selector.parse(".a > .b .c:is(.d > .e, .f)").toString();
        assertEquals(tidy, Selector.parse("  .a>.b\n\t.c:is(  .d>.e  ,.f )  ").toString());
        assertEquals(tidy, Selector.parse(".a/* x */ > /* y */.b .c:is(/* , */.d > .e, .f)").toString());
    }

    @Test
    public void functionNamesMayBeInCapitals() {
        assertEquals(Kind.NOT, only(":NOT(.a)").simple().get(0).kind());
        assertEquals(Kind.IS, only(":Is(.a)").simple().get(0).kind());
    }

    @Test
    public void whatFollowsAPartIsThePartsOwn() {
        Selector selector = Selector.parse("dropdown.wide::part(menu).lit:open:not(:hover, .done):state(busy)");
        CompoundSelector compound = selector.subject();
        assertTrue(selector.selectsShadowPart());
        assertEquals("menu", compound.pseudoElement().name());
        assertEquals(2, compound.simple().size());
        assertEquals(4, compound.after().size());
        assertTrue("with no host", Selector.parse("::part( label ).lit").subject().simple().isEmpty());
    }

    @Test
    public void aHighlightsNameMayHaveDots() {
        for (String name : new String[]{"keyword", "keyword.control", "comment.doc", "a-b.c_1"}) {
            SimpleSelector highlight = Selector.parse("text.code::highlight(" + name + ")").pseudoElement();
            assertEquals(Kind.HIGHLIGHT, highlight.kind());
            assertEquals(name, highlight.name());
        }
    }

    @Test
    public void listsCanHoldWholeSelectorsAndEachOther() {
        for (String valid : new String[]{
                ":is(:hover,:focus)", "text:is(:not(:hover))", ":is(#a)", ":is(text, button, .list) > .x",
                "*:not(foo)", ":not(:hover):not(:active)", ":not(*)", "foo:not(bar)", ":not(:not(foo))", ":not(.a .b)",
                ":not(text.a, button.b)", ":not(.a .b > c, .d .e)", ":state(foo)", ":state(--foo)", ":state( foo )",
                ":state(--)"}) {
            Selector.parse(valid);
        }
    }

    /** One that cannot be read never matches, and the others in its list still can. */
    @Test
    public void isAndWhereDropWhatTheyCannotRead() {
        for (String name : new String[]{"is", "where"}) {
            assertEquals(0, in(":" + name + "(:total-nonsense)"));
            assertEquals(0, in(":" + name + "()"));
            assertEquals(1, in(":" + name + "(.a,)"));
            assertEquals(1, in(":" + name + "(:total-nonsense, #test)"));
            assertEquals(1, in(":" + name + "(:total-nonsense and-more-stuff, #test)"));
            assertEquals(1, in(":" + name + "(weird-token || and-more-stuff, #test)"));
            assertEquals(1, in(":" + name + "(::part(x), #test)"));
            assertEquals("the one inside is in no list of this one's", 1, in(":" + name + "(:not(.a, :nonsense), #test)"));
            assertEquals(2, in(":" + name + "(:is(:nonsense, .a), #test)"));
        }
    }

    // ── What is refused ─────────────────────────────────────────────────────────────────────────

    @Test
    public void whatIsNotASelectorIsRefused() {
        for (String invalid : new String[]{
                "", " ", ">", "> .a", ".a >", ".a > > .b", ".a, .b", ".", ". a", ".3d", "#", ":", "::", ": hover", ".a)",
                ".a.", ".a*", ".a text.b:hover*", ".atext#b text*", "{", "a||b",
                ":not()", ":not(:not())", ":not(::part(x))", ":not(:unknown)", ":not(.a, :unknown)", ":not(:unknown, .a)",
                ":not(.a,)", ":not", ":is", ":where",
                ":state", ":state(", ":state()", ":state(=)", ":state(name=value)", ":state( foo bar)", ":state(16px)",
                ":state(:a)", ":--foo"}) {
            refused(invalid, "");
        }
    }

    @Test
    public void whatIsNotSupportedSaysSo() {
        refused("[hidden]", "attribute selectors");
        refused(".a[rarity=\"epic\"]", ":state()");
        refused(".a + .b", "'+'");
        refused(".a ~ .b", "'~'");
        refused(".a:is(.b, .c) + .d", "'+'");
        refused(":not(.a ~ .b)", "'~'");
        refused("&.a", "'&'");
        refused("ns|text", "'|'");
        refused(":nth-child(2)", ":nth-child()");
        refused(":locked", ":state(locked)");
        refused("text::before", "::highlight");
        refused(".a\\:b", "\\");
    }

    @Test
    public void nothingIsChosenFromAPseudoElement() {
        refused("button::part(label) text", "pseudo-element");
        refused("button::part(label) > text", "pseudo-element");
        refused("button::part(label)::part(icon)", "one pseudo-element");
        refused("button::part(label icon)", "one name");
        refused("button::part()", "one name");
        refused("text::highlight(a b)", "one name");
        refused("text::highlight()", "one name");
        refused("text::highlight(kw):hover", "::highlight()");
        refused("button::part(label)text", "before");
        refused("button::part(label):not(text)", "type");
        refused("button::part(label):not(.a .b)", "only the part itself");
        refused("button::part(label):not(:not(.a > .b))", "only the part itself");
        assertEquals("and :is() drops it", 1,
                Selector.parse("button::part(label):is(.a .b, text, .c)").subject().after().get(0).list().selectors().size());
    }

    /** Refused, rather than a stack overflow that would take the whole sheet. */
    @Test
    public void bracketsNestedTooDeeplyAreRefused() {
        Selector.parse(nested(30));
        refused(nested(5_000), "too deeply");
    }

    private static String nested(int depth) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < depth; i++) out.append(":not(");
        out.append(".a");
        for (int i = 0; i < depth; i++) out.append(')');
        return out.toString();
    }

    // ── Specificity ─────────────────────────────────────────────────────────────────────────────

    @Test
    public void idsThenClassesAndStatesThenTypesAreCounted() {
        specificity("*", 0, 0, 0);
        specificity("text", 0, 0, 1);
        specificity(".a", 0, 1, 0);
        specificity(":hover", 0, 1, 0);
        specificity(":state(locked)", 0, 1, 0);
        specificity("#main", 1, 0, 0);
        specificity("text#main.a > button .b:hover", 1, 3, 2);
        specificity("text::highlight(kw)", 0, 0, 2);
        specificity("button::part(label).lit:hover", 0, 2, 2);
    }

    /** No number of one adds up to the one before it, and past 255 it stops and does not wrap. */
    @Test
    public void noNumberOfClassesBeatsAnId() {
        for (int classes : new int[]{10, 11, 255, 256, 600}) {
            StringBuilder many = new StringBuilder();
            for (int i = 0; i < classes; i++) many.append(".a");
            int specificity = Selector.parse(many.toString()).specificity();
            assertEquals(Math.min(classes, 255), Specificity.classes(specificity));
            assertTrue(classes + " classes", specificity < Selector.parse("#main").specificity());
            assertTrue(specificity > Selector.parse("text text text").specificity());
        }
    }

    @Test
    public void bracketsCountTheirMostSpecificSelector() {
        specificity(":where(#main .a text)", 0, 0, 0);
        specificity(":is(.a, text, #main)", 1, 0, 0);
        specificity(":is(text, .a.b > text)", 0, 2, 1);
        specificity(":is(:nonsense)", 0, 0, 0);
        specificity(":is(.a, #main:nonsense)", 0, 1, 0);
        // not-specificity.html: each first one has to beat the second
        assertBeats(":not(#foo)", ":not(.foo)");
        assertBeats(":not(div#foo)", ":not(#foo)");
        assertEquals(Selector.parse(":not(.bar, #foo)").specificity(), Selector.parse(":not(#foo, .bar)").specificity());
        assertBeats(":not(.bar, #foo)", ":not(.foo, .bar)");
        assertBeats(":not(span span)", ":not(span)");
        assertBeats(":not(span, li, #foo)", ":not(span, li, p)");
        assertBeats(":not(span, :not(:not(.a#foo)), p)", ":not(span, #foo, p)");
        assertBeats(":not(span, #foo, p)", ":not(span, :where(.a#foo), p)");
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────────────────────

    private static CompoundSelector only(String text) {
        Selector selector = Selector.parse(text);
        assertEquals(1, selector.compounds().size());
        assertNull(selector.pseudoElement());
        return selector.subject();
    }

    /** How many selectors the first brackets in {@code text} kept. */
    private static int in(String text) {
        return only(text).simple().get(0).list().selectors().size();
    }

    private static void refused(String text, String saying) {
        Selector read;
        try {
            read = Selector.parse(text);
        } catch (IllegalArgumentException expected) {
            assertTrue("'" + text + "': " + expected.getMessage(), expected.getMessage().contains(saying));
            assertFalse(expected.getMessage().isEmpty());
            return;
        }
        fail("'" + text + "' was read as " + read);
    }

    private static void specificity(String text, int ids, int classes, int types) {
        assertEquals(text, Specificity.of(ids, classes, types), Selector.parse(text).specificity());
    }

    private static void assertBeats(String more, String less) {
        assertTrue(more + " beats " + less, Selector.parse(more).specificity() > Selector.parse(less).specificity());
    }
}
