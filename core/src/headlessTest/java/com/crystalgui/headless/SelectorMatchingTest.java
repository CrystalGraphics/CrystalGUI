package com.crystalgui.headless;

import com.crystalgui.style.Styleable;
import com.crystalgui.style.selector.CompoundSelector;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Combinators: every ancestor a descendant combinator could mean is tried, as CSS does. */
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
            parts.add("." + CLASSES[random.nextInt(CLASSES.length)]);
        }
        return String.join(" ", parts);
    }

    private static boolean tryEvery(Selector selector, int index, Styleable element) {
        CompoundSelector compound = selector.compounds().get(index);
        if (!compound.matches(element)) return false;
        if (index == 0) return true;
        Styleable ancestor = element.getParent();
        if (selector.combinators().get(index - 1) == Selector.Combinator.CHILD) {
            return ancestor != null && tryEvery(selector, index - 1, ancestor);
        }
        for (; ancestor != null; ancestor = ancestor.getParent()) {
            if (tryEvery(selector, index - 1, ancestor)) return true;
        }
        return false;
    }
}
