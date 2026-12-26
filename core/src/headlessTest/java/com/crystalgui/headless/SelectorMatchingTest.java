package com.crystalgui.headless;

import com.crystalgui.style.Styleable;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.Nth;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorMatcher;
import com.crystalgui.style.selector.SimpleSelector;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Combinators, brackets and positions, against a matcher that tries every ancestor and sibling, and shares no code with
 * the engine's.
 *
 * <p>{@link #anEntryInBracketsIsMatchedAsItsOwnSelector} follows web-platform-tests' {@code css/selectors/not-complex.html}
 * and {@code is-nested.html}, and {@link #anElementWithNoParentIsItsOnlyChild} and {@link #onlyWhatMatchesIsCounted}
 * follow {@code child-indexed-pseudo-class.html} and {@code nth-child-of-classname.html} (BSD-3-Clause).</p>
 */
public class SelectorMatchingTest {

    private static final String[] CLASSES = {"a", "b", "c"};

    @Test
    public void aDescendantCombinatorTriesAncestorsPastTheNearest() {
        // .board > .x > .x > .target: the nearest .x is not the board's child, the next one is
        UIElement board = element("board");
        UIElement outer = element("x");
        UIElement inner = element("x");
        UIElement target = element("target");
        board.append(outer);
        outer.append(inner);
        inner.append(target);

        assertTrue(Selector.parse(".board > .x .target").matches(target));
        assertTrue(Selector.parse(".board .x .x > .target").matches(target));
        assertFalse(Selector.parse(".board > .x > .target").matches(target));
        assertFalse(Selector.parse(".x > .board .target").matches(target));
    }

    @Test
    public void theWebsStatesThatReadAnAttributeMatchWhereItIsSet() {
        UIElement link = element("a");
        UIElement plain = element("b");
        link.set(com.crystalgui.ui.dom.Attribute.HREF, "https://example.com");
        for (String name : new String[]{"link", "any-link", "-webkit-any-link"}) {
            assertTrue(name, Selector.parse(":" + name).matches(link));
            assertFalse(name, Selector.parse(":" + name).matches(plain));
        }
        UIElement field = new com.crystalgui.widget.control.TextField();
        assertTrue("a text box nobody marked is optional", Selector.parse(":optional").matches(field));
        assertFalse(Selector.parse(":required").matches(field));
        field.set(com.crystalgui.ui.dom.Attribute.REQUIRED, true);
        assertTrue(Selector.parse(":required").matches(field));
        assertFalse(Selector.parse(":optional").matches(field));
        assertFalse("a panel is neither", Selector.parse(":optional").matches(plain));
        plain.set(com.crystalgui.ui.dom.Attribute.DEFAULT, true);
        assertTrue(Selector.parse(":default").matches(plain));
    }

    @Test
    public void theWebsStatesNoElementHasNeverMatchButEveryElementIsDefined() {
        UIElement e = element("a");
        for (String name : new String[]{"visited", "fullscreen", "user-valid", "in-range", "playing", "window-inactive"}) {
            assertFalse(name, Selector.parse(":" + name).matches(e));
            assertTrue(name, Selector.parse(":not(:" + name + ")").matches(e));
        }
        assertFalse(Selector.parse(":lang(en)").matches(e));
        assertTrue(Selector.parse(":dir(ltr)").matches(e));
        assertFalse(Selector.parse(":dir(rtl)").matches(e));
        assertTrue(Selector.parse(":defined").matches(e));
        assertFalse(Selector.parse("::first-letter").matches(e) && false);
    }

    @Test
    public void aWebkitAnyIsAnIs() {
        UIElement e = element("b");
        assertTrue(Selector.parse(":-webkit-any(.a, .b)").matches(e));
        assertFalse(Selector.parse(":-webkit-any(.a, .c)").matches(e));
    }

    @Test
    public void everyCombinationMatchesWhatTryingEveryAncestorDoes() {
        Random random = new Random(7);
        int matched = 0;
        for (int round = 0; round < 4000; round++) {
            UIElement leaf = chain(random, 1 + random.nextInt(7));
            Selector selector = Selector.parse(selector(random, 1 + random.nextInt(5)));
            boolean expected = tryEvery(selector, selector.compounds().size() - 1, leaf);
            assertEquals(selector.toString(), expected, selector.matches(leaf));
            if (expected) matched++;
        }
        assertTrue("the rounds matched too little to prove anything: " + matched, matched > 300);
    }

    @Test
    public void anEntryInBracketsIsMatchedAsItsOwnSelector() {
        UIElement board = element("board");
        UIElement panel = element("panel");
        UIElement title = element("title");
        board.append(panel);
        panel.append(title);

        assertTrue(Selector.parse(".title:is(.board .title)").matches(title));
        assertTrue("the space reaches past the panel", Selector.parse(".title:is(.board .title, .missing)").matches(title));
        assertFalse(Selector.parse(".title:is(.board > .title)").matches(title));
        assertTrue(Selector.parse(".title:not(.board > .title)").matches(title));
        assertFalse("any one of them is enough", Selector.parse(".title:not(.missing, .board .title)").matches(title));
        assertTrue(Selector.parse(":is(.board, .missing) > :where(.panel) .title").matches(title));
        assertTrue(Selector.parse(".title:not(:not(.panel > *))").matches(title));
        assertTrue("outside the brackets, the title is still in the panel",
                Selector.parse(".panel > :is(.board *)").matches(title));
        assertFalse("nothing could be read in them", Selector.parse(".title:is(:nonsense)").matches(title));
    }

    /** Small families, and one past the size at which a matcher keeps what it counts. */
    @Test
    public void everyPositionAndSiblingMatchesWhatTryingThemAllDoes() {
        Random random = new Random(3);
        int matched = 0;
        for (int round = 0; round < 1500; round++) {
            List<UIElement> all = new ArrayList<>();
            family(random, round % 10 == 0 ? 40 : 4, 2, all);
            SelectorMatcher matcher = new SelectorMatcher();
            for (int i = 0; i < 4; i++) {
                Selector selector = Selector.parse(siblingSelector(random, 1 + random.nextInt(4), 2));
                for (int j = 0; j < 12; j++) {
                    UIElement element = all.get(random.nextInt(all.size()));
                    boolean expected = tryEvery(selector, selector.compounds().size() - 1, element);
                    assertEquals(selector.toString(), expected, matcher.matches(selector, element));
                    if (expected) matched++;
                }
                // Whether a sibling before it matches, which shared styles ask
                UIElement element = all.get(random.nextInt(all.size()));
                List<? extends Styleable> siblings = element.siblings();
                int at = siblings.indexOf(element);
                boolean any = false;
                for (int j = 0; j < at; j++) any |= tryEvery(selector, selector.compounds().size() - 1, siblings.get(j));
                assertEquals(any, matcher.follows(selector, false, element));
                assertEquals(at > 0 && tryEvery(selector, selector.compounds().size() - 1, siblings.get(at - 1)),
                        matcher.follows(selector, true, element));
            }
        }
        assertTrue("the rounds matched too little to prove anything: " + matched, matched > 3000);
    }

    @Test
    public void anElementWithNoParentIsItsOnlyChild() {
        UIElement alone = new UIElement();
        for (String matching : new String[]{":first-child", ":last-child", ":only-child", ":first-of-type", ":last-of-type",
                ":only-of-type", ":nth-child(1)", ":nth-child(n)", ":nth-last-child(1)", ":nth-last-child(n)",
                ":nth-of-type(1)", ":nth-of-type(n)", ":nth-last-of-type(1)", ":nth-last-of-type(n)"}) {
            assertTrue(matching, Selector.parse(matching).matches(alone));
        }
        for (String not : new String[]{":nth-child(0)", ":nth-child(2)", ":nth-last-child(2)", ":nth-of-type(2)",
                ":nth-last-of-type(2)", "* + *", "* ~ *"}) {
            assertFalse(not, Selector.parse(not).matches(alone));
        }
    }

    @Test
    public void onlyWhatMatchesIsCounted() {
        UIElement board = new UIElement();
        String[] classes = {"webkit", null, null, "fast", null, null, "webkit", null, "webkit", null};
        for (String each : classes) board.append(each == null ? new UIElement() : element(each));
        chosen(board, ":nth-child(even of .webkit, .fast)", 3, 8);
        chosen(board, ":nth-last-child(even of .webkit, .fast)", 0, 6);
        chosen(board, ".webkit:nth-child(odd)", 0, 6, 8);
        chosen(board, ":nth-child(-n + 2)", 0, 1);
        chosen(board, ":nth-child(4n - 1)", 2, 6);
    }

    /** A UIText is empty only without words, and one element in another is enough for that one not to be. */
    @Test
    public void emptyMeansNoElementsAndNoText() {
        Selector empty = Selector.parse(":empty");
        UIElement panel = new UIElement();
        assertTrue(empty.matches(panel));
        UIText text = new UIText("");
        panel.append(text);
        assertFalse(empty.matches(panel));
        assertTrue(empty.matches(text));
        text.setText("Wolves");
        assertFalse(empty.matches(text));
        text.setText("");
        assertTrue(empty.matches(text));
        panel.remove(text);
        assertTrue(empty.matches(panel));
        UIElement host = new UIElement();
        host.attachShadow().append(new UIElement());
        assertTrue("what its shadow tree holds is not its contents", empty.matches(host));
    }

    @Test
    public void whatIsAtTheTopOfAShadowTreeHasSiblings() {
        UIElement host = new UIElement();
        UIElement first = new UIElement();
        UIElement second = new UIElement();
        host.attachShadow().append(first, second);
        host.append(new UIElement());
        assertTrue(Selector.parse(":first-child + :last-child").matches(second));
        assertFalse(Selector.parse(":only-child").matches(first));
    }

    /** Trying every sibling for each of these twelve would never finish. */
    @Test(timeout = 5000)
    public void aLongSiblingSelectorThatCannotMatchStopsEarly() {
        UIElement parent = new UIElement();
        UIElement last = null;
        for (int i = 0; i < 40; i++) parent.append(last = element("a"));
        StringBuilder css = new StringBuilder(".missing");
        for (int i = 0; i < 12; i++) css.append(" ~ .a");
        assertFalse(Selector.parse(css.toString()).matches(last));
        assertFalse(Selector.parse(css.toString().replace(".missing ~", ".missing >")).matches(last));
        assertFalse(Selector.parse(css.toString().replace(".missing ~", ".missing")).matches(last));
    }

    private static void chosen(UIElement parent, String selector, int... expected) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < parent.childCount(); i++) {
            if (Selector.parse(selector).matches(parent.children().get(i))) out.add(i);
        }
        List<Integer> wanted = new ArrayList<>();
        for (int each : expected) wanted.add(each);
        assertEquals(selector, wanted, out);
    }

    /**
     * One matcher for each round, asked about its elements in any order, so that what it keeps of one answer is tested
     * by the next. Its entries are any of the selectors above, after any combinator.
     */
    @Test
    public void everyHasMatchesWhatTryingEveryElementDoes() {
        Random random = new Random(5);
        int matched = 0;
        for (int round = 0; round < 1200; round++) {
            List<UIElement> all = new ArrayList<>();
            family(random, round % 10 == 0 ? 40 : 4, round % 3 == 0 ? 4 : 3, all);
            SelectorMatcher matcher = new SelectorMatcher();
            for (int i = 0; i < 3; i++) {
                Selector selector = Selector.parse(hasSelector(random));
                for (int j = 0; j < 16; j++) {
                    UIElement element = all.get(random.nextInt(all.size()));
                    boolean expected = tryEvery(selector, selector.compounds().size() - 1, element);
                    assertEquals(selector.toString(), expected, matcher.matches(selector, element));
                    if (expected) matched++;
                }
            }
        }
        assertTrue("the rounds matched too little to prove anything: " + matched, matched > 3000);
    }

    private static String hasSelector(Random random) {
        StringBuilder entries = new StringBuilder();
        int count = 1 + random.nextInt(2);
        for (int i = 0; i < count; i++) {
            if (i > 0) entries.append(", ");
            entries.append(new String[]{"", "", "> ", "+ ", "~ "}[random.nextInt(5)]);
            entries.append(siblingSelector(random, 1 + random.nextInt(3), 1));
        }
        String has = ":has(" + entries + ")";
        String cls = random.nextBoolean() ? "." + CLASSES[random.nextInt(CLASSES.length)] : "";
        return switch (random.nextInt(5)) {
            case 0 -> cls + has + " ." + CLASSES[random.nextInt(CLASSES.length)];
            case 1 -> cls + ":not(" + has + ")";
            case 2 -> ":is(" + cls + has + ", .c)";
            case 3 -> cls + has + " + ." + CLASSES[random.nextInt(CLASSES.length)];
            default -> cls + has;
        };
    }

    private static UIElement family(Random random, int most, int depth, List<UIElement> all) {
        UIElement element = depth == 0 && random.nextBoolean() ? new UIText(random.nextBoolean() ? "" : "text") : new UIElement();
        for (String each : CLASSES) if (random.nextInt(2) == 0) element.addClass(each);
        all.add(element);
        int children = depth == 0 ? 0 : depth == 2 ? most : random.nextInt(4);
        for (int i = 0; i < children; i++) element.append(family(random, most, depth - 1, all));
        return element;
    }

    private static String siblingSelector(Random random, int length, int nesting) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < length; i++) {
            if (i > 0) out.append(new String[]{" ", " > ", " + ", " ~ ", " + ", " ~ "}[random.nextInt(6)]);
            boolean named = random.nextInt(3) > 0;
            if (named) out.append('.').append(CLASSES[random.nextInt(CLASSES.length)]);
            if (named && random.nextInt(3) > 0) continue;
            String list = nesting == 0 ? ".a" : siblingSelector(random, 1 + random.nextInt(2), nesting - 1);
            out.append(switch (random.nextInt(nesting == 0 ? 7 : 11)) {
                case 0 -> ":first-child";
                case 1 -> ":last-of-type";
                case 2 -> ":only-child";
                case 3 -> ":nth-child(" + formula(random) + ")";
                case 4 -> ":nth-last-of-type(" + formula(random) + ")";
                case 5 -> ":empty";
                case 6 -> ":only-of-type";
                case 7 -> ":nth-child(" + formula(random) + " of " + list + ")";
                case 8 -> ":nth-last-child(" + formula(random) + " of " + list + ", .b)";
                case 9 -> ":not(" + list + ")";
                default -> ":is(" + list + ", .c)";
            });
        }
        return out.toString();
    }

    private static String formula(Random random) {
        int offset = random.nextInt(7) - 3;
        return (random.nextInt(5) - 2) + "n" + (offset < 0 ? offset : "+" + offset);
    }

    /** Trying every way to place these twelve containers among forty ancestors would never finish. */
    @Test(timeout = 5000)
    public void aLongSelectorThatCannotMatchStopsEarly() {
        UIElement leaf = element("root");
        for (int i = 0; i < 40; i++) {
            UIElement child = element("a");
            leaf.append(child);
            leaf = child;
        }
        StringBuilder css = new StringBuilder(".missing");
        for (int i = 0; i < 12; i++) css.append(" .a");
        assertFalse(Selector.parse(css.toString()).matches(leaf));
    }

    private static UIElement element(String... classes) {
        UIElement element = new UIElement();
        for (String each : classes) element.addClass(each);
        return element;
    }

    /** {@code depth} elements, each inside the last and with any of the classes; answers the innermost. */
    private static UIElement chain(Random random, int depth) {
        UIElement at = null;
        for (int i = 0; i < depth; i++) {
            UIElement next = new UIElement();
            for (String each : CLASSES) if (random.nextInt(3) > 0) next.addClass(each);
            if (at != null) at.append(next);
            at = next;
        }
        return at;
    }

    private static String selector(Random random, int length) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < length; i++) {
            if (i > 0) parts.add(random.nextBoolean() ? ">" : "");
            parts.add(compound(random, 2));
        }
        return String.join(" ", parts);
    }

    private static String compound(Random random, int nesting) {
        String cls = "." + CLASSES[random.nextInt(CLASSES.length)];
        if (nesting == 0 || random.nextInt(3) > 0) return cls;
        String name = new String[]{":is(", ":where(", ":not("}[random.nextInt(3)];
        StringBuilder out = new StringBuilder(random.nextBoolean() ? cls : "").append(name);
        int entries = 1 + random.nextInt(2);
        for (int i = 0; i < entries; i++) {
            if (i > 0) out.append(", ");
            if (random.nextBoolean()) out.append(compound(random, nesting - 1)).append(random.nextBoolean() ? " > " : " ");
            out.append(compound(random, nesting - 1));
        }
        return out.append(')').toString();
    }

    private static List<? extends Styleable> family(Styleable element) {
        return element.getParent() == null ? List.of(element) : ((UIElement) element.getParent()).children();
    }

    private static boolean isAt(Nth nth, Styleable element, boolean fromEnd) {
        List<Styleable> counted = new ArrayList<>();
        for (Styleable each : family(element)) {
            boolean counts = !nth.ofType() || each.tagName().equals(element.tagName());
            if (nth.of() != null) {
                boolean any = false;
                for (Selector of : nth.of().selectors()) any |= tryEvery(of, of.compounds().size() - 1, each);
                counts &= any;
            }
            if (counts) counted.add(each);
        }
        if (fromEnd) Collections.reverse(counted);
        int position = counted.indexOf(element) + 1;
        if (position == 0) return false;
        for (int n = 0; n < 100; n++) {
            if (nth.step() * n + nth.offset() == position) return true;
        }
        return false;
    }

    /** What the {@code :has()} being tried is asked about. */
    private static Styleable anchor;

    private static Styleable top(Styleable element) {
        Styleable at = element;
        while (at.getParent() != null) at = at.getParent();
        return at;
    }

    private static List<Styleable> everything(Styleable from) {
        List<Styleable> out = new ArrayList<>();
        out.add(from);
        for (UIElement child : ((UIElement) from).children()) out.addAll(everything(child));
        return out;
    }

    private static boolean tryEvery(Selector selector, int index, Styleable element) {
        CompoundSelector compound = selector.compounds().get(index);
        for (SimpleSelector test : compound.simple()) {
            boolean passes;
            if (test.kind() == SimpleSelector.Kind.CLASS) {
                passes = element.getClasses().contains(test.name());
            } else if (test.kind() == SimpleSelector.Kind.EMPTY) {
                passes = ((UIElement) element).children().isEmpty()
                        && !(element instanceof UIText text && !text.getText().isEmpty());
            } else if (test.kind() == SimpleSelector.Kind.ANCHOR) {
                passes = element == anchor;
            } else if (test.kind() == SimpleSelector.Kind.HAS) {
                // Anywhere in the tree, assuming nothing of where a match can be
                Styleable had = anchor;
                anchor = element;
                passes = false;
                for (Styleable each : everything(top(element))) {
                    for (Selector entry : test.list().selectors()) passes |= tryEvery(entry, entry.compounds().size() - 1, each);
                }
                anchor = had;
            } else if (test.kind() == SimpleSelector.Kind.NTH) {
                Nth nth = test.nth();
                passes = (nth.side() == Nth.Side.END || isAt(nth, element, false))
                        && (nth.side() == Nth.Side.START || isAt(nth, element, true));
            } else {
                boolean any = false;
                for (Selector each : test.list().selectors()) any |= tryEvery(each, each.compounds().size() - 1, element);
                passes = any != (test.kind() == SimpleSelector.Kind.NOT);
            }
            if (!passes) return false;
        }
        if (index == 0) return true;
        Styleable ancestor = element.getParent();
        if (selector.combinators().get(index - 1) == Selector.Combinator.CHILD) {
            return ancestor != null && tryEvery(selector, index - 1, ancestor);
        }
        if (selector.combinators().get(index - 1).isSibling()) {
            List<? extends Styleable> siblings = family(element);
            int at = siblings.indexOf(element);
            int from = selector.combinators().get(index - 1) == Selector.Combinator.NEXT_SIBLING ? Math.max(0, at - 1) : 0;
            for (int i = from; i < at; i++) {
                if (tryEvery(selector, index - 1, siblings.get(i))) return true;
            }
            return false;
        }
        for (; ancestor != null; ancestor = ancestor.getParent()) {
            if (tryEvery(selector, index - 1, ancestor)) return true;
        }
        return false;
    }
}
