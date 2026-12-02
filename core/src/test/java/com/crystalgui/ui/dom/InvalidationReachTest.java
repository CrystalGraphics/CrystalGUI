package com.crystalgui.ui.dom;

import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.invalidation.InvalidationReach;
import com.crystalgui.style.invalidation.InvalidationSet;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * What any change restyles is what restyling everything would, whatever the selectors are keyed on: a class, an id, a
 * state, some text, or an element coming, going or moving.
 *
 * <p>States change through the setters input uses: {@code forceState} restyles the whole subtree, which hides a
 * change that reaches too little.</p>
 *
 * <p>{@link #siblingsAreRestyledAsBrowsersDo} follows web-platform-tests' {@code css/selectors/invalidation/}:
 * {@code insert-sibling-001.html}, {@code insert-sibling-004.html}, {@code sibling.html},
 * {@code nth-child-of-class.html}, {@code nth-child-of-sibling.html} and {@code nth-child-containing-ancestor.html}
 * (BSD-3-Clause).</p>
 */
public class InvalidationReachTest {

    private static final String[] CLASSES = {"a", "b", "c"};
    private static final String[] STATES = {":hover", ":active", ":focus", ":focus-within", ":state(on)", ":disabled"};

    /** With a state of its own. */
    private static final class Stated extends UIElement {
        void toggle() {
            setState("on", !hasState("on"));
        }
    }

    @Test
    public void everyChangeRestylesWhatRestylingEverythingWould() {
        Random random = new Random(Long.getLong("crystalgui.test.seed", 11L));
        int changed = 0;
        for (int round = 0; round < Integer.getInteger("crystalgui.test.rounds", 3000); round++) {
            List<UIElement> elements = new ArrayList<>();
            UIDocument document = new UIDocument();
            document.append(tree(random, 3, elements));
            // Some changes take elements out, and these put them back
            UIElement spare = tree(random, 1, elements);
            List<UIElement> watched = new ArrayList<>(elements);
            for (UIElement each : elements) if (each instanceof Button) watched.add(part(each, "label"));
            StringBuilder css = new StringBuilder();
            for (int i = 0; i < 5; i++) css.append(rule(random, selector(random)));
            StringBuilder inner = new StringBuilder();
            for (int i = 0; i < 4; i++) inner.append(rule(random, shadowSelector(random)));
            StyleSheet shadowSheet = StyleSheet.parse(inner.toString());
            for (UIElement each : elements) {
                if (each.shadowRoot() != null && !(each instanceof Button)) {
                    document.styles().addStylesheet(shadowSheet, each.shadowRoot());
                }
            }
            // A real document has the built-in sheet. Half have only the round's, so that no rule of it can widen them
            if (round % 2 == 0) document.styles().addStylesheet(StyleSheet.DEFAULT);
            document.styles().addStylesheet(StyleSheet.parse(css.toString()));
            document.calculateStyle(0f);

            for (int step = 0; step < 12; step++) {
                List<Object> before = colours(watched);
                // Several at once, sometimes: changes between two passes share what they record
                StringBuilder what = new StringBuilder();
                for (int i = random.nextInt(3) == 0 ? 3 : 1; i > 0; i--) {
                    what.append(change(random, elements.get(random.nextInt(elements.size())), elements, spare)).append("; ");
                }
                document.calculateStyle(0f);
                List<Object> after = colours(watched);
                document.styles().invalidateAllMatches();
                document.calculateStyle(0f);
                assertEquals("round " + round + ", " + what + "\n" + css + "on shadow trees:\n" + inner, colours(watched), after);
                if (!before.equals(after)) changed++;
            }
        }
        assertTrue("too few changes restyled anything to prove much: " + changed, changed > 200);
    }

    /** One broad rule in the built-in sheet must not make every hover restyle its whole subtree. */
    @Test
    public void theBuiltInSheetStillNarrowsAStateChange() {
        for (PseudoClasses state : PseudoClasses.values()) {
            InvalidationReach reach = StyleSheet.DEFAULT.invalidation().ofState(state, new UIElement());
            assertTrue("a built-in rule such as ':hover *' reaches everything from any element",
                    reach == null || reach.below() != InvalidationSet.EVERYTHING);
        }

        UIDocument document = new UIDocument();
        UIElement panel = new UIElement().addClass("a");
        UIElement named = new UIElement().addClass("b");
        UIElement other = new UIElement().addClass("c");
        panel.append(named, other);
        document.append(panel);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(".a:hover .b { color: #ff0000; }"));
        document.calculateStyle(0f);
        document.styles().resetRematchCountForTesting();

        panel.setHovered(true);
        document.calculateStyle(0f);

        assertTrue(document.styles().rematchedForTesting().contains(named));
        assertFalse("nothing depends on this one", document.styles().rematchedForTesting().contains(other));
    }

    /** Focus on the element itself is also its {@code :focus-within}. */
    @Test
    public void focusReachesThroughFocusWithin() {
        UIDocument document = new UIDocument();
        UIElement panel = new UIElement().addClass("a");
        UIElement title = new UIElement().addClass("b");
        panel.append(title);
        document.append(panel);
        document.styles().addStylesheet(StyleSheet.parse(".a:focus-within .b { color: #ff0000; }"));
        document.calculateStyle(0f);

        panel.setFocused(true);
        document.calculateStyle(0f);
        assertEquals(0xFFFF0000, (int) title.getStyle().getComputed(StylePropertyRegistry.COLOR));
    }

    /** Only what depends on that state, and only below an element that could be the one the rule names. */
    @Test
    public void aStateReachesOnlyThroughRulesThatNameIt() {
        UIDocument document = new UIDocument();
        Stated panel = new Stated();
        panel.addClass("a");
        UIElement named = new UIElement().addClass("b");
        UIElement other = new UIElement().addClass("c");
        panel.append(named, other);
        document.append(panel);
        document.styles().addStylesheet(StyleSheet.parse(
                ".a:not(:state(on)) .b { color: #ff0000; } .a:hover .c, .z:state(on) .c { color: #00ff00; }"));
        document.calculateStyle(0f);
        assertEquals(0xFFFF0000, (int) named.getStyle().getComputed(StylePropertyRegistry.COLOR));
        document.styles().resetRematchCountForTesting();

        panel.toggle();
        document.calculateStyle(0f);

        assertNotEquals((Object) 0xFFFF0000, named.getStyle().getComputed(StylePropertyRegistry.COLOR));
        assertTrue(document.styles().rematchedForTesting().contains(named));
        assertFalse("one rule needs a hover, and the other needs .z", document.styles().rematchedForTesting().contains(other));
    }

    @Test
    public void siblingsAreRestyledAsBrowsersDo() {
        // insert-sibling-001: .a + * + .c
        UIDocument document = styled(".c { color: #0000ff; } .a + * + .c { color: #ff0000; }");
        UIElement parent = new UIElement();
        UIElement first = new UIElement().addClass("a");
        UIElement target = new UIElement().addClass("c");
        parent.append(first, new UIElement(), target);
        document.append(parent);
        assertRed(document, true, target);
        parent.remove(first);
        assertRed(document, false, target);
        parent.insertAt(0, first);
        assertRed(document, true, target);

        // insert-sibling-004: .a ~ .c > text
        document = styled(".a ~ .c > text { color: #ff0000; }");
        parent = new UIElement();
        first = new UIElement().addClass("a");
        UIElement holder = new UIElement().addClass("c");
        target = new UIText("text");
        holder.append(target);
        parent.append(first, new UIElement(), new UIElement(), holder);
        document.append(parent);
        assertRed(document, true, target);
        parent.remove(first);
        assertRed(document, false, target);
        parent.insertAt(0, first);
        assertRed(document, true, target);

        // nth-child-of-class, -of-sibling and -containing-ancestor: a class moves the others' positions
        document = styled("element:nth-child(even of .c) { color: #ff0000; }");
        parent = row(null, null, "c", "c", "c", "c", "c", null);
        document.append(parent);
        assertReds(document, parent, 3, 5);
        parent.children().get(3).removeClass("c");
        assertReds(document, parent, 4, 6);

        document = styled("element:nth-child(even of .a + .b) { color: #ff0000; }");
        parent = row(null, "a", "b", "a", "b", "a", "b", "a");
        document.append(parent);
        assertReds(document, parent, 4);
        parent.children().get(1).removeClass("a");
        assertReds(document, parent, 6);

        document = styled("element:nth-child(even of .z .b) { color: #ff0000; }");
        parent = row("b", "b", "b", "b");
        document.append(parent);
        assertReds(document, parent);
        parent.addClass("z");
        assertReds(document, parent, 1, 3);
    }

    /** sibling.html: each class reaches as far as its combinators, and no further. */
    @Test
    public void aClassReachesAsManySiblingsAsItsCombinators() {
        UIDocument document = styled(".t1 .s + *, .t2 .s ~ *, .t3 + .s + *, .t4 + .s, .t5 + *, .t6 ~ .s, .t7 + * + * .child"
                + " { color: #ff0000; }");
        UIElement first = row("s", null, null);
        UIElement second = row("s", null, null);
        UIElement third = row(null, "s", null, null);
        UIElement fourth = row(null, "s", "s");
        UIElement fifth = row(null, null, null);
        UIElement sixth = row(null, null, "s", null);
        UIElement seventh = new UIElement();
        for (int i = 0; i < 4; i++) seventh.append(row("child"));
        for (UIElement each : new UIElement[]{first, second, third, fourth, fifth, sixth, seventh}) document.append(each);
        document.calculateStyle(0f);

        first.addClass("t1");
        assertReds(document, first, 1);
        second.addClass("t2");
        assertReds(document, second, 1, 2);
        third.children().get(0).addClass("t3");
        assertReds(document, third, 2);
        fourth.children().get(0).addClass("t4");
        assertReds(document, fourth, 1);
        fifth.children().get(0).addClass("t5");
        assertReds(document, fifth, 1);
        sixth.children().get(0).addClass("t6");
        assertReds(document, sixth, 2);
        seventh.children().get(0).addClass("t7");
        for (int i = 0; i < 4; i++) assertRed(document, i == 2, seventh.children().get(i).children().get(0));
    }

    /** The title is below the sibling of the child whose position changed, and not below that child. */
    @Test
    public void aPositionReachesBelowTheSiblingOfTheChildThatHasIt() {
        UIDocument document = styled(".a:nth-last-child(3) + .b .title { color: #ff0000; }");
        UIElement parent = row("a", "b", null);
        UIElement title = new UIElement().addClass("title");
        parent.children().get(1).append(title);
        document.append(parent);
        assertRed(document, true, title);
        UIElement added = new UIElement();
        parent.append(added);
        assertRed(document, false, title);
        parent.remove(added);
        assertRed(document, true, title);
    }

    /** Both before the same pass: what the class reaches has moved by then. */
    @Test
    public void aSiblingThatMovesAfterAChangeIsStillReached() {
        UIDocument document = styled(".a ~ .b { color: #ff0000; }");
        UIElement parent = row(null, null, null, "x", "b");
        document.append(parent);
        document.calculateStyle(0f);
        parent.children().get(3).addClass("a");
        parent.remove(parent.children().get(0));
        parent.remove(parent.children().get(0));
        assertReds(document, parent, 2);

        // The second rule makes the class reach every sibling after it. The first is all that the b is for
        document = styled(".a + .b { color: #ff0000; } .a ~ .c { color: #0000ff; }");
        parent = row(null, null, null, "x", "b", null);
        document.append(parent);
        document.calculateStyle(0f);
        parent.children().get(3).addClass("a");
        parent.remove(parent.children().get(0));
        parent.remove(parent.children().get(0));
        assertReds(document, parent, 2);
    }

    /** The b is after all that moved, so it has the position it had, and starts to count for the list. */
    @Test
    public void aNewSiblingCanMakeTheNextOneCount() {
        UIDocument document = styled(":nth-last-child(1 of .a + .b) { color: #ff0000; }");
        UIElement parent = row(null, "b");
        document.append(parent);
        assertReds(document, parent);
        parent.insertAt(1, new UIElement().addClass("a"));
        assertReds(document, parent, 2);
        parent.remove(parent.children().get(1));
        assertReds(document, parent);
    }

    @Test
    public void aNewSiblingReachesBelowTheNextOne() {
        UIDocument document = styled(".a + .b .title { color: #ff0000; }");
        UIElement parent = row(null, "b");
        UIElement title = new UIElement().addClass("title");
        parent.children().get(1).append(title);
        document.append(parent);
        assertRed(document, false, title);
        parent.insertAt(1, new UIElement().addClass("a"));
        assertRed(document, true, title);
        parent.remove(parent.children().get(1));
        assertRed(document, false, title);
    }

    /** Dividers between rows: only the row after one that comes or goes can change. */
    @Test
    public void aMoveReachesOnlyAsManySiblingsAsItsCombinators() {
        UIDocument document = styled(".row + .row { color: #ff0000; } .x + * + .row .title { color: #0000ff; }");
        UIElement list = new UIElement();
        for (int i = 0; i < 50; i++) list.append(new UIElement().addClass("row"));
        document.append(list);
        document.calculateStyle(0f);
        document.styles().resetRematchCountForTesting();
        UIElement added = new UIElement().addClass("row");
        list.insertAt(0, added);
        assertRed(document, false, added);
        assertRed(document, true, list.children().get(1));
        assertEquals("the new one, and two more for the longer rule", 3, document.styles().rematchCountForTesting());

        document.styles().resetRematchCountForTesting();
        list.remove(added);
        assertRed(document, false, list.children().get(0));
        assertEquals(2, document.styles().rematchCountForTesting());
    }

    @Test
    public void aSiblingOfAFrozenElementIsRestyled() {
        UIDocument document = styled(".a + .b, .a ~ .c { color: #ff0000; }");
        UIElement parent = row("x", "b", "c");
        document.append(parent);
        document.calculateStyle(0f);
        document.lifecycle().freeze(parent.children().get(0));
        parent.children().get(0).addClass("a");
        assertReds(document, parent, 1, 2);
        document.lifecycle().thaw(parent.children().get(0));
        parent.children().get(0).removeClass("a");
        assertReds(document, parent);
    }

    /** As in browsers, where they are no elements at all. */
    @Test
    public void resizeHandlesAreNoChildrenToCss() {
        UIDocument document = styled(".panel:empty, .panel > :last-child, .panel > :nth-child(2), .panel > * + .b"
                + " { color: #ff0000; }");
        UIElement panel = new UIElement().addClass("panel");
        document.append(panel);
        UIElement handle = new UIElement().addClass("b");
        ResizeHandles.attach(panel, handle);
        assertRed(document, true, panel);
        assertRed(document, true, handle);      // it is in a family of its own, and so last

        UIElement title = new UIElement();
        panel.append(title);
        assertRed(document, false, panel);
        assertRed(document, true, title);
        UIElement body = new UIElement().addClass("b");
        panel.append(body);
        assertRed(document, false, title);
        assertRed(document, true, body);
        panel.remove(handle);
        assertRed(document, true, body);
        panel.removeAll();
        assertRed(document, true, panel);
    }

    /** Text counts as contents, and so do a button's words, which are in its shadow tree. */
    @Test
    public void wordsComingOrGoingChangeEmpty() {
        UIDocument document = styled(":empty + .b { color: #ff0000; } text:empty, button:empty { color: #ff0000; }");
        UIElement parent = new UIElement();
        UIText text = new UIText("Wolves");
        Button button = new Button("Accept");
        UIElement after = new UIElement().addClass("b");
        parent.append(text, button, after);
        document.append(parent);
        assertRed(document, false, text, button, after);
        text.setText("");
        assertRed(document, true, text);
        assertRed(document, false, after);
        button.setText("");
        assertRed(document, true, button, after);
        button.setText("Accept");
        assertRed(document, false, button, after);
    }

    /** Positions from the start cannot change before what was added, nor those from the end after it. */
    @Test
    public void onlyChildrenWhosePositionCanChangeAreMatchedAgain() {
        UIDocument document = styled(".row:nth-child(odd) { color: #ff0000; }");
        UIElement list = new UIElement();
        for (int i = 0; i < 50; i++) list.append(new UIElement().addClass("row"));
        document.append(list);
        document.calculateStyle(0f);

        document.styles().resetRematchCountForTesting();
        list.append(new UIElement().addClass("row"));
        document.calculateStyle(0f);
        assertEquals("only the new one", 1, document.styles().rematchCountForTesting());

        document.styles().resetRematchCountForTesting();
        list.insertAt(40, new UIElement().addClass("row"));
        list.insertAt(41, new UIElement());
        document.calculateStyle(0f);
        assertEquals("the new ones, and the rows after them", 2 + 11, document.styles().rematchCountForTesting());

        document = styled(".row:nth-last-child(odd) { color: #ff0000; }");
        list = new UIElement();
        for (int i = 0; i < 50; i++) list.append(new UIElement().addClass("row"));
        document.append(list);
        document.calculateStyle(0f);
        document.styles().resetRematchCountForTesting();
        list.insertAt(0, new UIElement().addClass("row"));
        document.calculateStyle(0f);
        assertEquals("only the new one", 1, document.styles().rematchCountForTesting());
    }

    /** A hover reaches the one sibling that {@code +} can be about, and nothing when the rule names another element. */
    @Test
    public void aStateReachesOnlyAsManySiblingsAsItsCombinators() {
        UIDocument document = styled(".a:hover + .b { color: #ff0000; }");
        UIElement parent = row("a", "b", "b", "b");
        document.append(parent);
        document.calculateStyle(0f);
        document.styles().resetRematchCountForTesting();
        parent.children().get(0).setHovered(true);
        assertReds(document, parent, 1);
        assertEquals(2, document.styles().rematchCountForTesting());

        document.styles().resetRematchCountForTesting();
        parent.children().get(1).setHovered(true);
        document.calculateStyle(0f);
        assertEquals(1, document.styles().rematchCountForTesting());
    }

    /** With no rule that reads them, nothing is kept for children that come and go. */
    @Test
    public void nothingIsKeptWhenNoRuleReadsPositions() {
        UIDocument document = styled(".a .b { color: #ff0000; }");
        UIElement parent = row("a", "b");
        document.append(parent);
        document.calculateStyle(0f);
        parent.children().get(0).moveTo(parent, 1);
        assertFalse(document.styles().hasPendingMatches());
        document.styles().addStylesheet(StyleSheet.parse(".b:first-child { color: #0000ff; }"));
        document.calculateStyle(0f);
        parent.children().get(0).moveTo(parent, 1);
        assertTrue("layout asks this before it runs", document.styles().hasPendingMatches());
    }

    private static UIDocument styled(String css) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse("* { color: #00ff00; } " + css));
        return document;
    }

    private static UIElement row(String... classes) {
        UIElement row = new UIElement();
        for (String each : classes) row.append(each == null ? new UIElement() : new UIElement().addClass(each));
        return row;
    }

    private static void assertRed(UIDocument document, boolean red, UIElement... elements) {
        document.calculateStyle(0f);
        for (UIElement each : elements) {
            assertEquals(red, each.getStyle().getComputed(StylePropertyRegistry.COLOR) == 0xFFFF0000);
        }
    }

    private static void assertReds(UIDocument document, UIElement parent, Integer... expected) {
        document.calculateStyle(0f);
        List<Integer> reds = new ArrayList<>();
        for (int i = 0; i < parent.childCount(); i++) {
            if (parent.children().get(i).getStyle().getComputed(StylePropertyRegistry.COLOR) == 0xFFFF0000) reds.add(i);
        }
        assertEquals(List.of(expected), reds);
    }

    /** A part rule with no host is keyed by nothing: the class after the part belongs to the part, not its host. */
    @Test
    public void aStateReachesAPartThatNamesNoHost() {
        UIDocument document = new UIDocument();
        UIElement panel = new UIElement().addClass("a");
        Button button = new Button("Accept");
        panel.append(button);
        document.append(panel);
        UIElement label = part(button, "label");
        label.addClass("lit");
        document.styles().addStylesheet(StyleSheet.parse(".a:hover ::part(label).lit { color: #ff0000; }"));
        document.calculateStyle(0f);

        panel.setHovered(true);
        document.calculateStyle(0f);
        assertEquals(0xFFFF0000, (int) label.getStyle().getComputed(StylePropertyRegistry.COLOR));
    }

    private static UIElement part(UIElement host, String name) {
        for (UIElement each : host.composedSubtree()) {
            if (name.equals(each.partName())) return each;
        }
        throw new AssertionError("no part called " + name);
    }

    private static UIElement tree(Random random, int depth, List<UIElement> all) {
        UIElement element;
        if (depth == 0 && random.nextBoolean()) element = new UIText("text");
        else if (depth == 0) element = new Button("button");
        else element = new Stated();
        all.add(element);
        if (depth > 0 && random.nextInt(4) == 0) {
            ShadowRoot shadow = element.attachShadow();
            UIElement frame = new Stated();
            UISlot slot = new UISlot();
            frame.append(slot);
            UISlot named = new UISlot("x");
            UIElement last = new UIText("text");
            shadow.append(frame, named, last);
            for (UIElement each : new UIElement[]{frame, slot, named, last}) {
                if (random.nextBoolean()) each.addClass(CLASSES[random.nextInt(CLASSES.length)]);
                all.add(each);
            }
        }
        if (random.nextInt(4) == 0) element.set(Attribute.SLOT, "x");
        for (String each : CLASSES) if (random.nextInt(3) == 0) element.addClass(each);
        if (random.nextInt(4) == 0) element.setId("id" + random.nextInt(3));
        if (depth > 0) {
            int children = 1 + random.nextInt(2);
            for (int i = 0; i < children; i++) element.append(tree(random, depth - 1, all));
        }
        return element;
    }

    /** A rule, in an {@code @scope} or two for some. */
    private static String rule(Random random, String selector) {
        StringBuilder out = new StringBuilder();
        int scopes = random.nextInt(3) > 0 ? 0 : 1 + random.nextInt(2);
        for (int i = 0; i < scopes; i++) {
            out.append("@scope ");
            if (random.nextInt(5) > 0) {
                String start = list(random);
                out.append('(').append(i > 0 && random.nextBoolean() ? ":scope " : "").append(start).append(") ");
            }
            if (random.nextBoolean()) {
                out.append("to (").append(random.nextBoolean() ? ":scope > " : "").append(list(random)).append(") ");
            }
            out.append("{ ");
        }
        if (scopes > 0) {
            selector = switch (random.nextInt(4)) {
                case 0 -> ":scope";
                case 1 -> "> " + selector;
                case 2 -> ":scope " + selector;
                default -> selector;
            };
        }
        return out + selector + " { color: #" + String.format("%06x", 1 + random.nextInt(0xFFFFFE))
                + (random.nextInt(6) == 0 ? " !important" : "") + "; }" + " }".repeat(scopes) + "\n";
    }

    private static String list(Random random) {
        String brackets = brackets(random, 1);
        return random.nextBoolean() ? "." + CLASSES[random.nextInt(CLASSES.length)] : brackets;
    }

    /** One for a sheet on a shadow tree: the host, what is in a slot, or anything in the tree. */
    private static String shadowSelector(Random random) {
        String host = random.nextBoolean() ? ":host(" + list(random) + ")" : ":host";
        return switch (random.nextInt(7)) {
            case 6 -> ":host" + has(random);
            case 0 -> host;
            case 1 -> host + " " + selector(random);
            case 2 -> host + " > ." + CLASSES[random.nextInt(CLASSES.length)];
            case 3 -> "::slotted(" + list(random) + ")";
            case 4 -> (random.nextBoolean() ? host : "." + CLASSES[random.nextInt(CLASSES.length)]
                    + STATES[random.nextInt(STATES.length)]) + " ::slotted(" + list(random) + ")";
            default -> selector(random);
        };
    }

    private static String selector(Random random) {
        StringBuilder out = new StringBuilder();
        int length = 2 + random.nextInt(2);
        for (int i = 0; i < length; i++) {
            if (i > 0) out.append(combinator(random));
            out.append(switch (random.nextInt(7)) {
                case 0 -> "text";
                case 1 -> "button";
                case 2 -> "element";
                case 3 -> "#id" + random.nextInt(3);
                case 4 -> "*";
                default -> "." + CLASSES[random.nextInt(CLASSES.length)];
            });
            if (random.nextInt(4) == 0) out.append('.').append(CLASSES[random.nextInt(CLASSES.length)]);
            if (random.nextInt(2) == 0) out.append(STATES[random.nextInt(STATES.length)]);
            if (random.nextInt(3) == 0) out.append(brackets(random, 2));
            if (random.nextInt(3) == 0) out.append(position(random, 2));
            if (random.nextInt(5) == 0) out.append(has(random));
        }
        if (random.nextInt(4) == 0) {
            out.append("::part(label)");
            if (random.nextInt(3) == 0) out.append(":not(:state(on), .a:not(.b))");
        }
        // With the '*' gone, a state can be all there is of it: ":hover .a"
        return out.toString().replace("*:", ":").replace("*.", ".");
    }

    /** A {@code :has()}, starting with any combinator, with states, positions and brackets in it. */
    private static String has(Random random) {
        StringBuilder out = new StringBuilder(":has(");
        int entries = 1 + random.nextInt(2);
        for (int i = 0; i < entries; i++) {
            if (i > 0) out.append(", ");
            out.append(new String[]{"", "", "> ", "+ ", "~ "}[random.nextInt(5)]);
            int compounds = 1 + random.nextInt(2);
            for (int j = 0; j < compounds; j++) {
                if (j > 0) out.append(combinator(random));
                out.append('.').append(CLASSES[random.nextInt(CLASSES.length)]);
                if (random.nextInt(3) == 0) out.append(STATES[random.nextInt(STATES.length)]);
                if (random.nextInt(4) == 0) out.append(brackets(random, 1));
                if (random.nextInt(4) == 0) out.append(position(random, 1));
            }
        }
        return out.append(')').toString();
    }

    private static String combinator(Random random) {
        return new String[]{" ", " > ", " ", " > ", " + ", " ~ "}[random.nextInt(6)];
    }

    private static String position(Random random, int nesting) {
        String formula = new String[]{"1", "2", "odd", "even", "-n+2", "n+2"}[random.nextInt(6)];
        String of = nesting == 0 || random.nextBoolean() ? "" : " of " + brackets(random, nesting - 1);
        return switch (random.nextInt(8)) {
            case 0 -> ":first-child";
            case 1 -> ":last-child";
            case 2 -> ":only-child";
            case 3 -> ":empty";
            case 4 -> ":nth-of-type(" + formula + ")";
            case 5 -> ":nth-last-of-type(" + formula + ")";
            case 6 -> ":nth-child(" + formula + of + ")";
            default -> ":nth-last-child(" + formula + of + ")";
        };
    }

    /** {@code :is()}, {@code :where()} or {@code :not()}, with whole selectors, states and more brackets in it. */
    private static String brackets(Random random, int nesting) {
        StringBuilder out = new StringBuilder(new String[]{":is(", ":where(", ":not(", ":not("}[random.nextInt(4)]);
        int entries = 1 + random.nextInt(2);
        for (int i = 0; i < entries; i++) {
            if (i > 0) out.append(", ");
            int compounds = 1 + random.nextInt(2);
            for (int j = 0; j < compounds; j++) {
                if (j > 0) out.append(combinator(random));
                boolean named = random.nextInt(3) > 0;
                if (named) out.append('.').append(CLASSES[random.nextInt(CLASSES.length)]);
                if (!named || random.nextInt(3) == 0) out.append(STATES[random.nextInt(STATES.length)]);
                if (nesting > 0 && random.nextInt(4) == 0) out.append(brackets(random, nesting - 1));
                if (random.nextInt(4) == 0) out.append(position(random, nesting));
            }
        }
        return out.append(')').toString();
    }

    private static String change(Random random, UIElement element, List<UIElement> all, UIElement spare) {
        String cls = CLASSES[random.nextInt(CLASSES.length)];
        String where = " on " + element.tagName() + element.getClasses();
        switch (random.nextInt(15)) {
            case 7, 8 -> {
                // To another place under the same parent, or under another
                UIElement into = random.nextBoolean() ? element.parentElement() : all.get(random.nextInt(all.size()));
                if (!canHold(into, element)) return "nothing";
                int index = random.nextInt(into.childCount() + 1);
                element.moveTo(into, index);
                return "moved to " + index + " of " + into.tagName() + into.getClasses() + where;
            }
            case 9 -> {
                if (!canHold(element.parentElement(), element)) return "nothing";
                element.removeSelf();
                return "removed" + where;
            }
            case 10 -> {
                if (!canHold(element, spare)) return "nothing";
                if (spare.parent() != null) spare.removeSelf();
                element.insertAt(random.nextInt(element.childCount() + 1), spare);
                return "spare added" + where;
            }
            case 11 -> {
                element.setId(random.nextInt(3) == 0 ? "" : "id" + random.nextInt(3));
                return "id " + element.getId() + where;
            }
            case 12 -> {
                if (element instanceof UIText text) text.setText(text.getText().isEmpty() ? "text" : "");
                else if (element instanceof Button button) button.setText(button.getText().isEmpty() ? "button" : "");
                return "text" + where;
            }
            case 14 -> {
                element.set(Attribute.SLOT, element.get(Attribute.SLOT).isEmpty() ? "x" : "");
                return "slot" + where;
            }
            case 13 -> {
                element.setEnabled(!element.isEnabled());
                return "enabled" + where;
            }
            case 0 -> {
                element.setHovered(!element.isHovered());
                return "hover" + where;
            }
            case 1 -> {
                element.setPressed(!element.isPressed());
                return "press" + where;
            }
            case 2 -> {
                element.setFocusWithin(!element.isFocusWithin());
                return "focus-within" + where;
            }
            case 3 -> {
                element.setFocused(!element.isFocused());
                return "focus" + where;
            }
            case 4 -> {
                if (element instanceof Stated stated) stated.toggle();
                return "state on" + where;
            }
            default -> {
                element.toggleClass(cls, !element.hasClass(cls));
                return "class " + cls + where;
            }
        }
    }

    /** Whether {@code child} can go in {@code parent}, which has to be in the tree, for it to be styled at all. */
    private static boolean canHold(UIElement parent, UIElement child) {
        // Nothing refuses to put a host in its own shadow tree, which contains() does not look in
        for (UIElement at = parent; at != null;) {
            if (child.contains(at)) return false;
            ShadowRoot root = at.containingShadowRoot();
            at = root == null ? null : root.host();
        }
        return parent != null && !(parent instanceof UIDocument) && parent.isConnected()
                && !(parent instanceof UIText) && !(parent instanceof Button);
    }

    private static List<Object> colours(List<UIElement> elements) {
        List<Object> out = new ArrayList<>();
        // One that is out of the tree keeps what it last had
        for (UIElement each : elements) {
            out.add(each.isConnected() ? each.getStyle().getComputed(StylePropertyRegistry.COLOR) : "out");
        }
        return out;
    }
}
