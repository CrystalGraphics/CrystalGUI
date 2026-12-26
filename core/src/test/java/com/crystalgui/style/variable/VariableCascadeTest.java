package com.crystalgui.style.variable;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.serialization.style.InlineStyleCodec;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.theme.TestThemes;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.theme.UiTheme;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.widget.control.Button;
import com.google.gson.JsonParser;
import org.junit.After;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** CSS variables on elements: where each is set, who inherits it, and what is restyled when one changes. */
public class VariableCascadeTest extends UiDocumentTestBase {

    private static final int RED = 0xFFFF0000;
    private static final int GREEN = 0xFF00FF00;
    private static final int BLUE = 0xFF0000FF;

    private final UIElement outer = new UIElement().addClass("outer");
    private final UIElement inner = new UIElement().addClass("inner");
    private final UIElement leaf = new UIElement().addClass("leaf");

    @After
    public void resetTheme() {
        UiThemeManager.getInstance().resetForTesting();
    }

    private void build(String css) {
        inner.append(leaf);
        outer.append(inner);
        document.append(outer);
        document.styles().addStylesheet(ThemeSet.THEME);
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.calculateStyle(0f);
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    private static void theme(Map<String, String> variables) {
        TestThemes.publish(TestThemes.theme("t:player", "dark", written(variables)));
    }

    private static String written(Map<String, String> variables) {
        StringBuilder css = new StringBuilder("theme {");
        variables.forEach((name, value) -> css.append(' ').append(name).append(": ").append(value).append(';'));
        return css.append(" }\n").toString();
    }

    // ── Where a variable is set, and who has it ─────────────────────────────────────────────────

    @Test
    public void theNearestDefinitionAboveWins() {
        build(":root { --c: #FF0000; } .inner { --c: #00FF00; } .outer, .leaf { color: var(--c); }");
        assertEquals(RED, colour(outer));
        assertEquals(GREEN, colour(leaf));
    }

    @Test
    public void aVariableReachesEverySheetAndNothingOutsideItsElement() {
        build(".inner { --c: #00FF00; }");
        document.styles().addStylesheet(StyleSheet.parse(".outer, .leaf { color: var(--c, #0000FF); }"));
        document.calculateStyle(0f);
        assertEquals(BLUE, colour(outer));
        assertEquals(GREEN, colour(leaf));
    }

    @Test
    public void definitionsCascadeAsAnyDeclarationDoes() {
        build(".leaf.leaf { --c: #00FF00; } .leaf { --c: #FF0000; } .leaf { color: var(--c); }");
        assertEquals("the more specific rule", GREEN, colour(leaf));
        document.styles().addStylesheet(StyleSheet.parse(".leaf { --c: #0000FF !important; }"));
        document.calculateStyle(0f);
        assertEquals("!important", BLUE, colour(leaf));
    }

    @Test
    public void aDefinitionIsWorkedOutWhereItIsWritten() {
        build(".outer { --b: #FF0000; --a: var(--b); } .inner { --b: #00FF00; } .leaf { color: var(--a); }");
        assertEquals("what is inherited is --a's value", RED, colour(leaf));
    }

    @Test
    public void inheritUnsetAndInitialAreWords() {
        build(".outer { --c: #FF0000; } .inner { --c: inherit; } .leaf { color: var(--c, #0000FF); }");
        assertEquals(RED, colour(leaf));
        document.styles().addStylesheet(StyleSheet.parse(".inner { --c: initial; }"));
        document.calculateStyle(0f);
        assertEquals("no value at all, so the fallback", BLUE, colour(leaf));
    }

    // ── Values that come to nothing ─────────────────────────────────────────────────────────────

    @Test
    public void anInvalidValueStillWinsAndUnsetsItsProperty() {
        build(".outer { color: #00FF00; } .leaf { color: #FF0000; } .leaf.leaf { color: var(--nothing); }");
        assertEquals("inherited, not the weaker rule's", GREEN, colour(leaf));
        assertEquals(GREEN, (int) leaf.getStyle().getSettled(StylePropertyRegistry.COLOR));

        document.styles().addStylesheet(StyleSheet.parse(".leaf { --w: wide; width: 5px; } .leaf.leaf { width: var(--w); }"));
        document.calculateStyle(0f);
        assertEquals("text the property does not take, and nothing to inherit", LayoutProperties.WIDTH.initialValue,
                leaf.computedStyle().get(LayoutProperties.WIDTH));
    }

    @Test
    public void everyNameInACycleIsInvalidAndOneThatRefersToItIsNot() {
        build(".leaf { --a: var(--b, #FF0000); --b: var(--a, #FF0000); --c: var(--a, #00FF00); color: var(--c); }");
        assertNull("a fallback does not save a name in the cycle", leaf.getStyle().environment().get("--a"));
        assertNull(leaf.getStyle().environment().get("--b"));
        assertEquals(GREEN, colour(leaf));

        add(".leaf { --self: var(--self); --unused: var(--x, 1px); --x: var(--ok, var(--x)); --ok: 2px; }");
        assertEquals("an unused fallback is never looked at", "2px", leaf.getStyle().environment().get("--x"));
        assertNull(leaf.getStyle().environment().get("--self"));
    }

    private void add(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
        document.calculateStyle(0f);
    }

    @Test
    public void aValueThatDoublesAtEveryStepIsCutOff() {
        StringBuilder css = new StringBuilder(".leaf { --x0: 0123456789;");
        for (int i = 1; i < 60; i++) {
            css.append(" --x").append(i).append(": var(--x").append(i - 1).append(") var(--x").append(i - 1).append(");");
        }
        build(css.append(" }").toString());
        assertNull(leaf.getStyle().environment().get("--x59"));
        assertEquals("0123456789 0123456789", leaf.getStyle().environment().get("--x1"));
    }

    // ── Every kind of value ─────────────────────────────────────────────────────────────────────

    @Test
    public void aShorthandIsExpandedForEachElement() {
        build(".outer { --pad: 4px 8px; } .inner { --pad: 1px; } .outer, .leaf { padding: var(--pad); }"
                + " .leaf { padding-left: 3px; }");
        assertEquals("4", px(outer, LayoutProperties.PADDING_TOP));
        assertEquals("8", px(outer, LayoutProperties.PADDING_LEFT));
        assertEquals("1", px(leaf, LayoutProperties.PADDING_TOP));
        assertEquals("a later longhand still beats it", "3", px(leaf, LayoutProperties.PADDING_LEFT));
    }

    private static String px(UIElement element, StyleProperty<?> property) {
        return String.valueOf(write(element, property)).replace(".0", "").replace("px", "");
    }

    private static <T> String write(UIElement element, StyleProperty<T> property) {
        return property.write(element.computedStyle().get(property));
    }

    @Test
    public void anEmInAVariableIsTheElementsThatUsesIt() {
        build(".outer { --gap: 2em; font-size: 30px; } .leaf { font-size: 10px; width: var(--gap); }");
        assertEquals("20", px(leaf, LayoutProperties.WIDTH));
        leaf.generalStyle(s -> s.fontSize(15f));
        document.styles().resetRematchCountForTesting();
        document.calculateStyle(0f);
        assertEquals("30", px(leaf, LayoutProperties.WIDTH));
        assertEquals("no rule was matched again", 0, document.styles().rematchCountForTesting());
    }

    @Test
    public void partsAndHighlightsUseTheirElementsVariables() {
        Button button = new Button("Go");
        outer.append(button);
        build(".outer { --c: #FF0000; } .inner { --c: #00FF00; } button::part(label) { color: var(--c); }"
                + " .leaf::highlight(found) { color: var(--c); background-color: var(--none); }");
        UIElement label = part(button, "label");
        assertEquals("a part inherits from its host", RED, colour(label));
        HighlightStyle found = document.styles().highlightStyle(leaf, "found");
        assertEquals(GREEN, found.color(0));
        assertEquals("invalid, so not set", 0, found.backgroundColor());

        outer.addClass("swap");
        add(".swap { --c: #0000FF; }");
        assertEquals(BLUE, colour(label));
    }

    @Test
    public void theSameInputsGiveTheSameDrawable() {
        build(":root { --c: #FF0000; } .outer, .leaf { background-image: linear-gradient(var(--c), #000000); }"
                + " .inner { --unrelated: 1px; }");
        Object above = outer.computedStyle().get(StylePropertyRegistry.BACKGROUND_IMAGE);
        assertSame(above, leaf.computedStyle().get(StylePropertyRegistry.BACKGROUND_IMAGE));
    }

    // ── Themes ──────────────────────────────────────────────────────────────────────────────────

    @Test
    public void aThemeSwitchResolvesAgainAndMatchesNothing() {
        theme(Map.of("--fg", "#FF0000", "--button", "var(--fg)"));
        build(".leaf { color: var(--button); }");
        assertEquals(RED, colour(leaf));
        StyleEnvironment before = leaf.getStyle().environment();
        assertSame("an element that sets none has its parent's", before, outer.getStyle().environment());

        document.styles().resetRematchCountForTesting();
        theme(Map.of("--fg", "#00FF00", "--button", "var(--fg)"));
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));
        assertEquals(0, document.styles().rematchCountForTesting());
    }

    @Test
    public void aRootRuleMovesTheThemesDefinitionsMadeFromIt() {
        theme(Map.of("--raised", "#FF0000", "--button", "var(--raised)"));
        build(":root { --raised: #00FF00; } .leaf { color: var(--button); }");
        assertEquals("the theme starts here, so both are its definitions", GREEN, colour(leaf));

        add(".inner { --raised: #0000FF; }");
        assertEquals("below it, --button is inherited", GREEN, colour(leaf));
    }

    @Test
    public void aThemeIsUnderAuthorRulesAndOverTheUserAgents() {
        theme(Map.of("--config-label-width", "#FF0000", "--mine", "#FF0000"));
        build("");
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        add(":root { --mine: #00FF00; }");
        assertEquals("#FF0000", leaf.getStyle().environment().get("--config-label-width"));
        assertEquals("#00FF00", leaf.getStyle().environment().get("--mine"));
    }

    // ── What changes when the tree does ─────────────────────────────────────────────────────────

    @Test
    public void aMovedOrSlottedElementInheritsFromItsNewPlace() {
        UIElement other = new UIElement().addClass("other");
        document.append(other);
        build(".inner { --c: #FF0000; } .other { --c: #00FF00; } .leaf { color: var(--c); }");
        assertEquals(RED, colour(leaf));
        other.append(leaf);
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));

        UIElement host = new UIElement();
        ShadowRoot shadow = host.attachShadow();
        UIElement first = new UIElement(), second = new UIElement();
        UISlot left = new UISlot(), right = new UISlot();
        left.setSlotName("left");
        right.setSlotName("right");
        first.append(left);
        second.append(right);
        shadow.append(first, second);
        document.styles().addStylesheet(StyleSheet.parse("element { --c: #0000FF; }"), shadow);
        host.append(leaf.set(Attribute.SLOT, "left"));
        document.append(host);
        document.calculateStyle(0f);
        assertEquals(BLUE, colour(leaf));

        inner.append(leaf);
        assertNull("only a host's children are in its slots", leaf.assignedSlot());
        document.calculateStyle(0f);
        assertEquals(RED, colour(leaf));
    }

    @Test
    public void onlyWhatUsesAChangedVariableIsTouched() {
        build(".outer { --c: #FF0000; } .swap { --c: #00FF00; } .leaf { color: var(--c); }");
        Object untouched = inner.getStyle().computed();
        outer.addClass("swap");
        document.styles().resetRematchCountForTesting();
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));
        assertFalse(document.styles().rematchedForTesting().contains(leaf));
        assertSame("its variables moved, and nothing it uses did", untouched, inner.getStyle().computed());
    }

    // ── On the element itself ───────────────────────────────────────────────────────────────────

    private static void inline(UIElement element, String style) {
        InlineStyleCodec.CODEC.decode(CgJsonOps.INSTANCE, new JsonParser().parse(style), element);
    }

    @Test
    public void aVariableSetFromJavaBeatsARulesButNotAnImportantOne() {
        build(".inner { --c: #FF0000; } .outer { --i: #FF0000 !important; } .leaf { color: var(--c); }");
        document.styles().resetRematchCountForTesting();
        inner.setVariable("--c", "#00FF00");
        outer.setVariable("--i", "#00FF00");
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));
        assertEquals("#00FF00", leaf.variable("--c"));
        assertEquals("#FF0000", outer.variable("--i"));
        assertEquals("no rule is matched", 0, document.styles().rematchCountForTesting());

        inner.setVariable("--c", null);
        document.calculateStyle(0f);
        assertEquals(RED, colour(leaf));
    }

    @Test
    public void anInlineValueFollowsItsVariablesUntilAnotherReplacesIt() {
        build(".outer { --c: #FF0000; } .green { --c: #00FF00; }");
        inline(leaf, "{\"color\": \"var(--c)\"}");
        assertEquals("at once, on an element that is styled", RED, colour(leaf));
        outer.addClass("green");
        outer.removeClass("outer");
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));

        leaf.generalStyle(s -> s.color(0xFF123456));
        outer.addClass("outer");
        outer.removeClass("green");
        document.calculateStyle(0f);
        assertEquals(0xFF123456, colour(leaf));
    }

    @Test
    public void anInvalidInlineValueUnsetsItsProperty() {
        build(".outer { color: #FF0000; } .leaf { color: #00FF00; }");
        theme(Map.of("--other", "#000000"));
        inline(leaf, "{\"color\": \"var(--nothing)\"}");
        document.calculateStyle(0f);
        assertEquals("inherited, and not the rule's", RED, colour(leaf));
    }

    @Test
    public void aValueMayUseAVariableWrittenAfterItInTheSameStyle() {
        build(".leaf { opacity: 1; }");
        theme(Map.of("--other", "#000000"));
        inline(leaf, "{\"color\": \"var(--later)\", \"--later\": \"#00FF00\"}");
        assertEquals("at once", GREEN, colour(leaf));
        document.calculateStyle(0f);
        assertEquals(GREEN, colour(leaf));
    }

    /** Going straight from one value to the next is what lets a transition see both. */
    @Test
    public void anInlineValueOnAStyledElementIsNeverUnsetInBetween() {
        build(":root { --o: 0.5; } .leaf { opacity: 1; transition: opacity 1s linear; }");
        inline(leaf, "{\"opacity\": \"var(--o)\"}");
        assertEquals("what it is heading for", 0.5f, leaf.getStyle().getSettled(StylePropertyRegistry.OPACITY), 0f);
        inline(leaf, "{\"opacity\": \"var(--o, 1)\"}");
        assertEquals(0.5f, leaf.getStyle().getSettled(StylePropertyRegistry.OPACITY), 0f);
    }

    /** Whatever changes, restyling what it reaches comes to what restyling everything does. */
    @Test
    public void everyChangeComesToWhatRestylingEverythingWould() {
        Random random = new Random(7);
        int changed = 0;
        for (int round = 0; round < 300; round++) {
            UIDocument made = new UIDocument();
            List<UIElement> elements = new ArrayList<>();
            grow(random, made, 4, elements);
            elements.add(made);
            made.styles().addStylesheet(ThemeSet.THEME);
            made.styles().addStylesheet(StyleSheet.parse(sheet(random)));
            made.calculateStyle(0f);
            for (int step = 0; step < 14; step++) {
                List<Object> before = values(elements);
                String what = change(random, elements);
                made.calculateStyle(0f);
                List<Object> after = values(elements);
                made.styles().invalidateAllMatches();
                made.calculateStyle(0f);
                assertEquals("round " + round + ", step " + step + ": " + what, values(elements), after);
                if (!before.equals(after)) changed++;
            }
            made.removeAll();
        }
        assertTrue("too few changes restyled anything to prove much: " + changed, changed > 500);
    }

    private static final String[] NAMES = {"--a", "--b", "--c"};
    private static final String[] CLASSES = {"p", "q", "r", "s"};

    private static void grow(Random random, UIElement into, int depth, List<UIElement> out) {
        for (int i = 0; i < 2 + random.nextInt(2); i++) {
            UIElement child = new UIElement();
            for (String name : CLASSES) if (random.nextInt(3) == 0) child.addClass(name);
            out.add(child);
            into.append(child);
            if (depth > 0 && random.nextBoolean()) grow(random, child, depth - 1, out);
            if (random.nextInt(5) == 0) {
                ShadowRoot shadow = child.attachShadow();
                UIElement part = new UIElement().set(Attribute.PART, "x");
                part.append(new UISlot());
                shadow.append(part);
                out.add(part);
            }
        }
    }

    private static String sheet(Random random) {
        StringBuilder css = new StringBuilder();
        for (int i = 0; i < 9; i++) {
            css.append(random.nextInt(6) == 0 ? ":root" : "." + CLASSES[random.nextInt(CLASSES.length)]);
            if (random.nextInt(5) == 0) css.append("::part(x)");
            css.append(" { ");
            String name = NAMES[random.nextInt(NAMES.length)];
            String other = NAMES[random.nextInt(NAMES.length)];
            switch (random.nextInt(6)) {
                case 0 -> css.append(name).append(": var(").append(other).append(", ").append(hex(random)).append(")");
                case 1, 2 -> css.append(name).append(": ").append(hex(random));
                case 3 -> css.append("color: var(").append(name).append(")");
                case 4 -> css.append("border: 1px solid var(").append(name).append(", #123456)");
                default -> css.append("font-size: ").append(10 + random.nextInt(9)).append("px; width: 2em");
            }
            css.append("; }\n");
        }
        return css.toString();
    }

    private static String hex(Random random) {
        return String.format("#%06X", random.nextInt(0x1000000));
    }

    /** The last is never registered. */
    private static final String[] THEMES = {"t:a", "t:b", "t:c", "t:missing"};

    /** Some of the variables, and for some themes rules. */
    private static UiTheme theme(Random random, String id) {
        Map<String, String> variables = new HashMap<>();
        for (String name : NAMES) if (random.nextBoolean()) variables.put(name, hex(random));
        if (random.nextBoolean()) variables.put(NAMES[0], "var(" + NAMES[1] + ", " + hex(random) + ")");
        String css = written(variables);
        for (int i = random.nextInt(3); i > 0; i--) {
            css += "." + CLASSES[random.nextInt(CLASSES.length)] + " ." + CLASSES[random.nextInt(CLASSES.length)]
                    + (random.nextBoolean() ? " { opacity: 0." + (1 + random.nextInt(8)) : " { --b: " + hex(random)) + "; }\n";
        }
        return TestThemes.theme(id, "dark", css);
    }

    private static String change(Random random, List<UIElement> elements) {
        UIElement at = elements.get(random.nextInt(elements.size()));
        switch (random.nextInt(11)) {
            case 8:
            case 9:
                String variable = NAMES[random.nextInt(NAMES.length)];
                String to = random.nextInt(3) == 0 ? null
                        : random.nextInt(3) == 0 ? "var(" + NAMES[random.nextInt(NAMES.length)] + ", " + hex(random) + ")"
                        : hex(random);
                at.setVariable(variable, to);
                return "variable " + variable + ": " + to;
            case 10:
                inline(at, "{\"color\": \"var(" + NAMES[random.nextInt(NAMES.length)] + ")\"}");
                return "inline colour";
            case 0:
                UiTheme[] themes = new UiTheme[THEMES.length - 1];
                for (int i = 0; i < themes.length; i++) themes[i] = theme(random, THEMES[i]);
                TestThemes.publish(random.nextInt(4) == 0 ? null : themes[random.nextInt(themes.length)], themes);
                return "the themes";
            case 3:
            case 4:
                String id = random.nextBoolean() ? null : THEMES[random.nextInt(THEMES.length)];
                at.setTheme(id);
                return "theme " + id;
            case 1:
                float size = 10 + random.nextInt(9);
                at.generalStyle(s -> s.fontSize(size));
                return "font size";
            case 2:
                UIElement into = elements.get(random.nextInt(elements.size()));
                // Into itself, through its shadow tree or not, is no tree
                for (UIElement up = into; up != null; up = up.parentElement() != null ? up.parentElement() : (UIElement) up.shadowHost()) {
                    if (up == at) return "nothing";
                }
                if (at.parentElement() == null) return "nothing";
                into.append(at);
                return "moved";
            default:
                String name = CLASSES[random.nextInt(CLASSES.length)];
                if (at.hasClass(name)) at.removeClass(name);
                else at.addClass(name);
                return "class " + name;
        }
    }

    private static List<Object> values(List<UIElement> elements) {
        List<Object> out = new ArrayList<>();
        for (UIElement element : elements) {
            if (element.document() == null) continue;
            out.add(element.computedStyle().get(StylePropertyRegistry.COLOR));
            out.add(element.computedStyle().get(LayoutProperties.BORDER_TOP));
            out.add(element.computedStyle().get(StylePropertyRegistry.BORDER_TOP_COLOR));
            out.add(write(element, LayoutProperties.WIDTH));
            out.add(element.computedStyle().get(StylePropertyRegistry.OPACITY));
            out.add(element.getStyle().environment().theme());
            for (String name : NAMES) out.add(element.getStyle().environment().get(name));
        }
        return out;
    }
}
