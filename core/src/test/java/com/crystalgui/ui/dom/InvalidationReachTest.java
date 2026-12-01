package com.crystalgui.ui.dom;

import com.crystalgui.style.PseudoClasses;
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
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

/**
 * What a class or state change restyles is what restyling everything would, whatever the selectors are keyed on.
 *
 * <p>States change through the setters input uses: {@code forceState} restyles the whole subtree, which hides a
 * change that reaches too little.</p>
 */
public class InvalidationReachTest {

    private static final String[] CLASSES = {"a", "b", "c"};
    private static final String[] STATES = {":hover", ":active", ":focus", ":focus-within", ":state(on)"};

    /** With a state of its own. */
    private static final class Stated extends UIElement {
        void toggle() {
            setState("on", !hasState("on"));
        }
    }

    @Test
    public void everyChangeRestylesWhatRestylingEverythingWould() {
        Random random = new Random(11);
        int changed = 0;
        for (int round = 0; round < 1800; round++) {
            List<UIElement> elements = new ArrayList<>();
            UIDocument document = new UIDocument();
            document.append(tree(random, 3, elements));
            List<UIElement> watched = new ArrayList<>(elements);
            for (UIElement each : elements) if (each instanceof Button) watched.add(part(each, "label"));
            StringBuilder css = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                css.append(selector(random)).append(" { color: #").append(String.format("%06x", 1 + random.nextInt(0xFFFFFE))).append("; }\n");
            }
            // A real document has the built-in sheet. Half have only the round's, so that no rule of it can widen them
            if (round % 2 == 0) document.styles().addStylesheet(StyleSheet.DEFAULT);
            document.styles().addStylesheet(StyleSheet.parse(css.toString()));
            document.calculateStyle(0f);

            for (int step = 0; step < 12; step++) {
                List<Object> before = colours(watched);
                String what = change(random, elements.get(random.nextInt(elements.size())));
                document.calculateStyle(0f);
                List<Object> after = colours(watched);
                document.styles().invalidateAllMatches();
                document.calculateStyle(0f);
                assertEquals("round " + round + ", " + what + "\n" + css, colours(watched), after);
                if (!before.equals(after)) changed++;
            }
        }
        assertTrue("too few changes restyled anything to prove much: " + changed, changed > 200);
    }

    /** One broad rule in the built-in sheet must not make every hover restyle its whole subtree. */
    @Test
    public void theBuiltInSheetStillNarrowsAStateChange() {
        for (PseudoClasses state : PseudoClasses.values()) {
            assertNotSame("a built-in rule such as ':hover *' reaches everything from any element",
                    InvalidationSet.EVERYTHING, StyleSheet.DEFAULT.invalidation().belowState(state, new UIElement()));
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
        for (String each : CLASSES) if (random.nextInt(3) == 0) element.addClass(each);
        if (random.nextInt(4) == 0) element.setId("id" + random.nextInt(3));
        all.add(element);
        if (depth > 0) {
            int children = 1 + random.nextInt(2);
            for (int i = 0; i < children; i++) element.append(tree(random, depth - 1, all));
        }
        return element;
    }

    private static String selector(Random random) {
        StringBuilder out = new StringBuilder();
        int length = 2 + random.nextInt(2);
        for (int i = 0; i < length; i++) {
            if (i > 0) out.append(random.nextBoolean() ? " > " : " ");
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
        }
        if (random.nextInt(4) == 0) {
            out.append("::part(label)");
            if (random.nextInt(3) == 0) out.append(":not(:state(on), .a:not(.b))");
        }
        // With the '*' gone, a state can be all there is of it: ":hover .a"
        return out.toString().replace("*:", ":").replace("*.", ".");
    }

    /** {@code :is()}, {@code :where()} or {@code :not()}, with whole selectors, states and more brackets in it. */
    private static String brackets(Random random, int nesting) {
        StringBuilder out = new StringBuilder(new String[]{":is(", ":where(", ":not(", ":not("}[random.nextInt(4)]);
        int entries = 1 + random.nextInt(2);
        for (int i = 0; i < entries; i++) {
            if (i > 0) out.append(", ");
            int compounds = 1 + random.nextInt(2);
            for (int j = 0; j < compounds; j++) {
                if (j > 0) out.append(random.nextBoolean() ? " > " : " ");
                boolean named = random.nextInt(3) > 0;
                if (named) out.append('.').append(CLASSES[random.nextInt(CLASSES.length)]);
                if (!named || random.nextInt(3) == 0) out.append(STATES[random.nextInt(STATES.length)]);
                if (nesting > 0 && random.nextInt(4) == 0) out.append(brackets(random, nesting - 1));
            }
        }
        return out.append(')').toString();
    }

    private static String change(Random random, UIElement element) {
        String cls = CLASSES[random.nextInt(CLASSES.length)];
        String where = " on " + element.tagName() + element.getClasses();
        switch (random.nextInt(7)) {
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

    private static List<Object> colours(List<UIElement> elements) {
        List<Object> out = new ArrayList<>();
        for (UIElement each : elements) out.add(each.getStyle().getComputed(StylePropertyRegistry.COLOR));
        return out;
    }
}
