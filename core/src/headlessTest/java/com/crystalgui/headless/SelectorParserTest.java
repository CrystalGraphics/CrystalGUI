package com.crystalgui.headless;

import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.Nth;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorList;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.style.selector.SimpleSelector.Kind;
import com.crystalgui.style.selector.Specificity;
import com.crystalgui.ui.dom.UIElement;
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
 * {@code parse-not.html}, {@code parse-anplusb.html}, {@code nth-child-large-anplusb-clamp.html},
 * {@code is-where-error-recovery.html}, {@code not-specificity.html}, and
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
                "+ .a", ".a +", ".a ~", ".a + ~ .b", ".a + + .b", ":nth-child", ":nth-child()", ":nth-child(of .a)",
                ":nth-child(2 of)", ":nth-child(2 of .a, :unknown)", ":nth-child(2 of ::part(x))", ":nth-of-type(2 of .a)",
                ":nth-child(2 .a)", ":first-child(1)", ":empty()",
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
        refused("[rarity=]", "isn't an attribute selector");
        refused("[class=a]", "'.name'");
        refused("&.a", "'&'");
        refused("|text", "'|' isn't expected there");
        refused(":nth-col(2)", ":nth-col()");
        refused(":locked", ":state(locked)");
        refused("text::unheard-of", "::highlight");
        assertEquals("a:b", Selector.parse(".a\\:b").subject().simple().get(0).name());
    }

    @Test
    public void nothingIsChosenFromAPseudoElement() {
        refused("button::part(label) text", "pseudo-element");
        refused("button::part(label) > text", "pseudo-element");
        refused("button::part(label)::part(icon)", "one pseudo-element");
        refused("button::part()", "needs a name");
        refused("text::highlight(a b)", "one name");
        refused("text::highlight()", "one name");
        refused("text::highlight(kw):hover", "::highlight()");
        refused("button::part(label)text", "before");
        refused("button::part(label):not(text)", "type");
        refused("button::part(label):first-child", "private");
        refused("button::part(label):empty", "private");
        refused("button::part(label):nth-child(2)", "private");
        refused("button::part(label):not(:only-of-type)", "private");
        refused("button::part(label):not(.a + .b)", "only the part itself");
        refused("button::part(label) + text", "pseudo-element");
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

    // ── Scopes and shadow trees ─────────────────────────────────────────────────────────────────

    /** host-parsing.html and slotted-parsing.html, in web-platform-tests' css/css-shadow/. */
    @Test
    public void hostAndSlottedTakeOneCompound() {
        for (String valid : new String[]{":host", ":host(.a)", ":host(text.a)", ":HOST(:not(.a))", ":host > .a", ":scope",
                "::slotted(*)", "::slotted(text)", "::slotted(:not(.a))", "slot.a::slotted(.b:hover)"}) {
            Selector.parse(valid);
        }
        for (String invalid : new String[]{":host()", ":host(.a, .b)", ":host(.a + .b)", ":host(.a + .b, #c > #d)",
                ":host(.a .b)", ":host(::part(x))", "::slotted", "::slotted()", "::slotted(.a, .b)", "::slotted(.a .b)",
                "::slotted(*).class", "::slotted(*)#id", "::slotted(*):host", "::slotted(*):hover",
                "::slotted(*)::slotted(*)", "::slotted(*) text", "::slotted(*)::part(x)", "::part(x)::slotted(*)",
                "::part(x):host", "::part(x):scope", "::part(x):not(:host(.a))", "::part(x):is(.a):scope",
                ":is(::slotted(*)):not(::slotted(*))", ":scope(.a)"}) {
            refused(invalid, "");
        }
        specificity(":host", 0, 1, 0);
        specificity(":host(text.a)", 0, 2, 1);
        specificity(":scope", 0, 1, 0);
        specificity("::slotted(*)", 0, 0, 1);
        specificity("slot::slotted(text.a)", 0, 1, 3);
    }

    /** One with no {@code :scope} is read from the root, which adds nothing. */
    @Test
    public void aSelectorInAScopeIsReadFromItsRoot() {
        assertEquals(Selector.parse(":where(:scope) .a .b"), Selector.parseScoped(".a .b"));
        assertEquals(Selector.parse(":where(:scope) > .a"), Selector.parseScoped("> .a"));
        assertEquals(Selector.parse(":where(:scope) + .a"), Selector.parseScoped(" +.a"));
        assertEquals(Selector.parse(":where(:scope) > :scope"), Selector.parseScoped("> :scope"));
        assertEquals(Selector.parse(":is(:scope, .a) .b"), Selector.parseScoped(":is(:scope, .a) .b"));
        assertEquals(Selector.parse(".a:nth-child(2 of :scope > .b)"), Selector.parseScoped(".a:nth-child(2 of :scope > .b)"));
        assertEquals(Specificity.of(0, 1, 0), Selector.parseScoped("> .a").specificity());
        assertEquals(2, SelectorList.parse("> .a, .b", true).selectors().size());
        for (String invalid : new String[]{">", "> > .a", "> .a,"}) {
            try {
                Selector.parseScoped(invalid);
            } catch (IllegalArgumentException expected) {
                continue;
            }
            fail(invalid);
        }
    }

    /** {@code parse-has.html} and {@code has-specificity.html}, in web-platform-tests' css/selectors/. */
    @Test
    public void hasTakesRelativeSelectorsAndNoOtherHas() {
        for (String valid : new String[]{":has(text)", ":has(#a)", ":has(.a)", ":has(:hover)", "*:has(.a)", ".a:has(.b)",
                ".a:has(> .b)", ".a:has(~ .b)", ".a:has(+ .b)", ".a:has(.b) .c", ".a .b:has(.c)", ".a .b:has(.c .d)",
                ".a .b:has(.c .d) .e", ".a:has(.b:is(.c .d))", ".a:is(.b:has(.c) .d)", ".a:not(:has(.b))",
                ".a:has(:not(.b))", ".a:has(.b):has(.c)", ":has(*)", ":host:has(.a)", ":host(:has(.a))",
                ".a:has(> .b, + .c ~ .d)", ":has(:nth-child(2 of .a))"}) {
            Selector.parse(valid);
        }
        for (String invalid : new String[]{":has", ".a:has", ".a:has b", ":has()", ":has(123)", ":has(.a, 123)",
                ":has(:has(.a))", ":has(:not(:has(.a)))", ":has(:nth-child(1 of :has(.a)))",
                ":has(::part(x))", ":has(> > .a)", ":has(.a >)", "::part(x):has(.a)", "::slotted(:has(.a))"}) {
            refused(invalid, "");
        }
        refused(":has(.a, :has(.b))", "inside");
        // :is() is forgiving, so it drops the one inside, and matches nothing
        UIElement holder = new UIElement();
        holder.append(new UIElement().addClass("a"));
        assertFalse(Selector.parse(":has(:is(:has(.a)))").matches(holder));
        assertEquals("the anchor adds nothing", Specificity.of(0, 1, 0), Selector.parse(":has(> .a)").specificity());
        specificity(":has(#foo)", 1, 0, 0);
        specificity(":has(span#foo)", 1, 0, 1);
        specificity(":has(.bar, #foo)", 1, 0, 0);
        specificity(":has(span + span)", 0, 0, 2);
        specificity(".a:has(.b .c)", 0, 3, 0);
        assertEquals(Selector.parse(":has(.a)").specificity(), Selector.parse(":has(> .a)").specificity());
    }

    // ── Positions ───────────────────────────────────────────────────────────────────────────────

    @Test
    public void siblingsAndTheirSpaceAreRead() {
        Selector selector = Selector.parse(".a+.b ~ .c>.d .e");
        assertEquals("[NEXT_SIBLING, SUBSEQUENT_SIBLING, CHILD, DESCENDANT]", selector.combinators().toString());
        assertEquals(selector, Selector.parse(" .a  +\n.b~.c > .d .e "));
        specificity(".a + .b ~ text", 0, 2, 1);
    }

    @Test
    public void everyWayToWriteAPositionIsRead() {
        for (String name : new String[]{"nth-child", "nth-last-child", "nth-of-type", "nth-last-of-type"}) {
            nth(name, "1n+0", 1, 0);
            nth(name, "n+0", 1, 0);
            nth(name, "n", 1, 0);
            nth(name, "-n+0", -1, 0);
            nth(name, "-n", -1, 0);
            nth(name, "N", 1, 0);
            nth(name, "+n+3", 1, 3);
            nth(name, " +n + 7 ", 1, 7);
            nth(name, "  N- 123", 1, -123);
            nth(name, "n- 10", 1, -10);
            nth(name, "-n\n- 1", -1, -1);
            nth(name, " 23n\n\n+\n\n123 ", 23, 123);
            nth(name, "odd", 2, 1);
            nth(name, " EVEN ", 2, 0);
            nth(name, "-5", 0, -5);
            nth(name, "+5", 0, 5);
            nth(name, "99999999999999999999", 0, Integer.MAX_VALUE);
            nth(name, "99999999999999999999n", Integer.MAX_VALUE, 0);
            nth(name, "2n+99999999999999999999", 2, Integer.MAX_VALUE);
            for (String invalid : new String[]{"n- 1 2", "n-b1", "n-+1", "n-1n", "-n -b1", "-1n- b1", "-n-13b1", "-n-+1",
                    "-n+n", "+ 1n", "  n +12 3", "  12 n ", "+12n-0+1", "+12N -- 1", "+12 N ", "+ n + 7", "", " ", "1.5",
                    "2px", "odd even", "2n1"}) {
                refused(":" + name + "(" + invalid + ")", "");
            }
        }
    }

    @Test
    public void namedPositionsAreTheSameAsTheirNumbers() {
        for (String name : new String[]{"child", "of-type"}) {
            assertEquals(nthOf(":nth-" + name + "(1)"), nthOf(":first-" + name));
            assertEquals(nthOf(":nth-last-" + name + "(1)"), nthOf(":last-" + name));
            assertEquals(Nth.Side.BOTH, nthOf(":ONLY-" + name).side());
            assertEquals(name.equals("of-type"), nthOf(":only-" + name).ofType());
        }
        assertEquals(Kind.EMPTY, only(":empty").simple().get(0).kind());
    }

    @Test
    public void whatCountsCanBeNarrowed() {
        assertEquals(2, nthOf(":nth-child(even of .a, .b > text)").of().selectors().size());
        assertEquals(1, nthOf(":nth-last-child(-n + 3 OF :is(.a, .b))").of().selectors().size());
        assertEquals("and a list can have positions of its own", 1,
                nthOf(":nth-child(1 of :nth-child(odd of .a + .b))").of().selectors().size());
        specificity(":nth-child(2)", 0, 1, 0);
        specificity(":only-of-type", 0, 1, 0);
        specificity(":empty", 0, 1, 0);
        specificity(":nth-child(2 of text, #main.a)", 1, 2, 0);
        specificity(":where(:nth-child(2 of #main))", 0, 0, 0);
    }

    private static Nth nthOf(String text) {
        return only(text).simple().get(0).nth();
    }

    private static void nth(String name, String formula, int step, int offset) {
        Nth nth = nthOf(":" + name + "(" + formula + ")");
        assertEquals(formula, step, nth.step());
        assertEquals(formula, offset, nth.offset());
        assertEquals(name.contains("last") ? Nth.Side.END : Nth.Side.START, nth.side());
        assertEquals(name.endsWith("type"), nth.ofType());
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

    /** The built-in states parse after a type and after {@code ::part()}; the web's ones we can't have say why. */
    @Test
    public void builtInStatesParseAndTheOnesNoElementHasSayWhy() {
        for (String state : new String[]{"read-write", "read-only", "placeholder-shown", "indeterminate", "valid",
                "modal", "popover-open"}) {
            Selector.parse("textfield:" + state);
            Selector.parse("dropdown::part(menu):" + state);
        }
        refused("textfield:wolf", "':state(wolf)'");
    }

    /** Every selector Chromium accepts that has no counterpart here reads, as on a page with no such element. */
    @Test
    public void chromiumsSelectorsReadAndTheOnesWithNothingToMatchNeverMatch() {
        for (String state : new String[]{"visited", "target", "user-valid", "user-invalid", "in-range", "out-of-range",
                "autofill", "-webkit-autofill", "-webkit-drag", "fullscreen", "-webkit-full-screen", "picture-in-picture",
                "window-inactive", "playing", "paused", "muted", "volume-locked", "horizontal", "vertical", "start", "end",
                "decrement", "increment", "single-button", "double-button", "no-button", "corner-present", "xr-overlay",
                "current", "past", "future", "buffering", "seeking", "stalled", "active-option", "animated-image",
                "defined", "link", "any-link", "-webkit-any-link", "required", "optional", "default"}) {
            Selector.parse("textfield:" + state);
        }
        for (String call : new String[]{"dir(rtl)", "lang(en)", "host-context(.dark)", "-webkit-any(.a, .b)"}) {
            Selector.parse("textfield:" + call);
        }
        for (String element : new String[]{"first-letter", "first-line", "marker", "spelling-error", "grammar-error",
                "target-text", "search-text", "cue", "checkmark", "picker-icon", "details-content", "file-selector-button",
                "-webkit-scrollbar", "-webkit-scrollbar-thumb", "-webkit-scrollbar-track", "-webkit-scrollbar-button",
                "-webkit-scrollbar-corner", "-webkit-scrollbar-track-piece", "-webkit-resizer", "expand-icon"}) {
            Selector.parse("text::" + element);
        }
        for (String call : new String[]{"picker(select)", "view-transition-group-children(root)",
                "view-transition-image-pair(root)"}) {
            Selector.parse("select::" + call);
        }
    }

    /** {@code mymod|gauge} is the type mymod:gauge, a mod's own element. */
    @Test
    public void aNamespacedTypeIsItsQualifiedName() {
        SimpleSelector type = Selector.parse("mymod|gauge.big").compounds().get(0).simple().get(0);
        assertEquals(SimpleSelector.Kind.TYPE, type.kind());
        assertEquals("mymod:gauge", type.name());
        assertEquals(1, Specificity.types(Selector.parse("mymod|gauge").specificity()));
        refused("*|gauge", "'*|' takes '*' alone");
        refused("mymod|", "'|' needs a type straight after it");
        refused("mymod|.big", "'|' needs a type straight after it");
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
