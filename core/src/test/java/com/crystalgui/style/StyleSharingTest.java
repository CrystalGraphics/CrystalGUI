package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;

import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.widget.text.UIText;

/**
 * Elements whose ancestor chains agree share one match in a drain; any difference a selector can see keeps them
 * apart, however far up the chain it is.
 */
public class StyleSharingTest extends UiDocumentTestBase {

    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;

    private static int colourOf(UIElement node) {
        return node.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    /** {@code root.kind > div > div > leaf}: the leaf's style depends on the class three levels up. */
    private static UIElement branch(UIElement under, String kind) {
        UIElement top = new UIElement().addClass(kind);
        UIElement middle = new UIElement();
        UIElement inner = new UIElement();
        UIElement leaf = new UIElement().addClass("leaf");
        top.append(middle);
        middle.append(inner);
        inner.append(leaf);
        under.append(top);
        return leaf;
    }

    @After
    public void restore() {
        StyleEngine.setSharing(true);
        StyleEngine.setParallelMin(64);
    }

    /** What sharing has to ask besides an element's own fields: positions, siblings, states of its own and contents. */
    @Test
    public void sharedStylesAreTheOnesEachElementWouldHave() {
        Random random = new Random(Long.getLong("crystalgui.test.seed", 21L));
        int reds = 0;
        for (int round = 0; round < Integer.getInteger("crystalgui.test.rounds", 400); round++) {
            StringBuilder css = new StringBuilder();
            for (int i = 0; i < 4; i++) css.append(rule(random, selector(random, 2)));
            css.append("|");
            for (int i = 0; i < 4; i++) {
                String selector = selector(random, 1);
                css.append(rule(random, switch (random.nextInt(4)) {
                    case 0 -> random.nextBoolean() ? ":host(" + (random.nextBoolean() ? ".a" : ":first-child") + ")"
                            : ":host:has(" + selector(random, 0) + ")";
                    case 1 -> ":host(" + (random.nextBoolean() ? ".b" : ":nth-child(odd)") + ") " + selector;
                    case 2 -> (random.nextBoolean() ? ":host(.a) " : ".b ") + "::slotted(:nth-child(odd))";
                    default -> selector;
                }));
            }
            long seed = random.nextLong();
            StyleEngine.setSharing(false);
            List<Integer> alone = styled(css.toString(), seed, round % 8 == 0 ? 40 : 4);
            StyleEngine.setSharing(true);
            StyleEngine.setParallelMin(0);
            assertEquals("round " + round + "\n" + css, alone, styled(css.toString(), seed, round % 8 == 0 ? 40 : 4));
            StyleEngine.setParallelMin(1);
            assertEquals("on workers, round " + round + "\n" + css, alone,
                    styled(css.toString(), seed, round % 8 == 0 ? 40 : 4));
            if (new HashSet<>(alone).size() > 1) reds++;
        }
        assertTrue("too few rounds styled anything to prove much: " + reds, reds > 100);
    }

    private static String rule(Random random, String selector) {
        String declared = " { background-color: #" + String.format("%06x", 1 + random.nextInt(0xFFFFFE)) + "; }";
        return switch (random.nextInt(6)) {
            case 0 -> "@scope (" + selector(random, 1) + ") { " + selector + declared + " }\n";
            case 1 -> "@scope (.a) to (" + selector(random, 1) + ") { :scope > " + selector + declared + " }\n";
            case 2 -> "@scope (.b) { :scope > .a + " + selector + ", :nth-child(odd of :scope > *)" + declared + " }\n";
            default -> selector + declared + "\n";
        };
    }

    private static List<Integer> styled(String css, long seed, int most) {
        List<UIElement> all = new ArrayList<>();
        UIDocument document = new UIDocument();
        String[] sheets = css.split("\\|");
        document.styles().addStylesheet(StyleSheet.parse(sheets[0]));
        document.append(family(new Random(seed), most, 3, all));
        StyleSheet shadowSheet = StyleSheet.parse(sheets[1]);
        for (int i = 0; i < all.size(); i++) {
            // Not all of them: two hosts can be alike but for this
            if (all.get(i).shadowRoot() != null && i % 3 > 0) {
                document.styles().addStylesheet(shadowSheet, all.get(i).shadowRoot());
            }
        }
        document.calculateStyle(0f);
        List<Integer> out = new ArrayList<>();
        for (UIElement each : all) out.add(each.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        return out;
    }

    private static final class Stated extends UIElement {
        Stated(boolean on) {
            setState("on", on);
        }
    }

    /** Few classes, so that many of them are alike but for where they are. */
    private static UIElement family(Random random, int most, int depth, List<UIElement> all) {
        UIElement element = depth == 0 && random.nextBoolean() ? new UIText(random.nextBoolean() ? "" : "text")
                : new Stated(random.nextInt(4) == 0);
        if (random.nextInt(3) == 0) element.addClass("a");
        if (random.nextInt(3) == 0) element.addClass("b");
        all.add(element);
        if (depth == 1 && random.nextInt(3) == 0) {
            UISlot slot = new UISlot();
            UISlot named = new UISlot("x");
            if (random.nextBoolean()) named.addClass("b");
            element.attachShadow().append(slot, named);
            all.add(slot);
            all.add(named);
        }
        if (random.nextInt(4) == 0) element.set(Attribute.SLOT, "x");
        int children = depth == 0 ? 0 : depth == 2 ? most : 1 + random.nextInt(3);
        for (int i = 0; i < children; i++) element.append(family(random, most, depth - 1, all));
        return element;
    }

    private static String selector(Random random, int nesting) {
        StringBuilder out = new StringBuilder();
        int length = 1 + random.nextInt(3);
        for (int i = 0; i < length; i++) {
            if (i > 0) out.append(new String[]{" ", " > ", " + ", " ~ "}[random.nextInt(4)]);
            if (random.nextBoolean()) out.append(random.nextBoolean() ? ".a" : ".b");
            String list = nesting == 0 ? ".a" : selector(random, nesting - 1);
            out.append(switch (random.nextInt(nesting == 2 ? 11 : 9)) {
                case 9 -> ":has(" + new String[]{"", "> ", "+ ", "~ "}[random.nextInt(4)] + selector(random, 0) + ")";
                case 10 -> ":not(:has(" + selector(random, 0) + "))";
                case 0 -> ":first-child";
                case 1 -> ":nth-child(odd)";
                case 2 -> ":nth-last-of-type(2)";
                case 3 -> ":empty";
                case 4 -> ":state(on)";
                case 5 -> ":nth-child(even of " + list + ")";
                case 6 -> ":not(" + list + ")";
                case 7 -> ":is(" + list + ", .b)";
                default -> ":only-child";
            });
        }
        return out.toString();
    }

    @Test
    public void cousinsUnderDifferentAncestorsDoNotShare() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".red .leaf { background-color: #ff0000; } .blue .leaf { background-color: #0000ff; }"));
        UIElement root = new UIElement();
        UIElement red = branch(root, "red");
        UIElement blue = branch(root, "blue");
        UIElement red2 = branch(root, "red");
        document.append(root);
        document.update(W, H);

        assertEquals(RED, colourOf(red));
        assertEquals(BLUE, colourOf(blue));
        assertEquals(RED, colourOf(red2));
    }

    @Test
    public void stateOnAnAncestorKeepsCousinsApart() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".leaf { background-color: #0000ff; } :disabled .leaf { background-color: #ff0000; }"));
        UIElement root = new UIElement();
        UIElement on = branch(root, "same");
        UIElement off = branch(root, "same");
        ((UIElement) off.parent().parent().parent()).setEnabled(false);
        document.append(root);
        document.update(W, H);

        assertEquals(BLUE, colourOf(on));
        assertEquals(RED, colourOf(off));
    }

    @Test
    public void siblingsInDifferentLanguagesDoNotShare() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".row:lang(en) { background-color: #ff0000; } .row:lang(fr) { background-color: #0000ff; }"));
        UIElement root = new UIElement();
        UIElement english = new UIElement().addClass("row");
        UIElement french = new UIElement().addClass("row");
        english.set(Attribute.LANG, "en");
        french.set(Attribute.LANG, "fr");
        root.append(english);
        root.append(french);
        document.append(root);
        document.update(W, H);

        assertEquals(RED, colourOf(english));
        assertEquals(BLUE, colourOf(french));
    }

    @Test
    public void languageFromAParentKeepsCousinsApart() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".row:lang(en) { background-color: #ff0000; } .row:lang(fr) { background-color: #0000ff; }"));
        UIElement root = new UIElement();
        UIElement[] rows = new UIElement[2];
        String[] languages = {"en", "fr"};
        for (int i = 0; i < rows.length; i++) {
            UIElement panel = new UIElement().addClass("panel");
            panel.set(Attribute.LANG, languages[i]);
            rows[i] = new UIElement().addClass("row");
            panel.append(rows[i]);
            root.append(panel);
        }
        document.append(root);
        document.update(W, H);

        assertEquals(RED, colourOf(rows[0]));
        assertEquals(BLUE, colourOf(rows[1]));
    }
}
