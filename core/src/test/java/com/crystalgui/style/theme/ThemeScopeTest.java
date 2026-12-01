package com.crystalgui.style.theme;

import com.crystalgui.style.StyleInspection;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** Which theme an element is in, what it has there, and what changing that restyles. */
public class ThemeScopeTest extends UiDocumentTestBase {

    private static final UiTheme DARK = TestThemes.theme("t:dark", "dark", "theme { --c: #111111; --made: var(--c); }");
    private static final UiTheme LIGHT = TestThemes.theme("t:light", "light", "theme { --c: #EEEEEE; --made: var(--c); }");
    /** No variables of its own but one, and rules: what makes a theme change a match. */
    private static final UiTheme RULES = TestThemes.theme("t:rules", "dark",
            "theme { --c: #222222; }\n.leaf { color: #00FF00; }\n.outer:hover .leaf, .inner:hover .leaf { color: #0000FF; }\n"
                    + ".lit .leaf { color: #FF00FF; }");

    private final UIElement outer = new UIElement().addClass("outer");
    private final UIElement inner = new UIElement().addClass("inner");
    private final UIElement leaf = new UIElement().addClass("leaf");

    @Before
    public void build() {
        TestThemes.publish(DARK, LIGHT, RULES);
        inner.append(leaf);
        outer.append(inner);
        document.append(outer);
        UiThemeManager.getInstance().installInto(document.styles());
        document.styles().addStylesheet(StyleSheet.parse(".outer, .inner, .part, .leaf { color: var(--made, #777777); }"));
        restyle();
    }

    @After
    public void reset() {
        UiThemeManager.getInstance().resetForTesting();
    }

    private void restyle() {
        document.calculateStyle(0f);
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.COLOR);
    }

    private static ResolvedTheme themeOf(UIElement element) {
        return element.getStyle().environment().theme();
    }

    private static String variable(UIElement element, String name) {
        return element.getStyle().environment().get(name);
    }

    // ── Which theme ─────────────────────────────────────────────────────────────────────────────

    @Test
    public void aThemeReachesEverythingInsideAndNothingOutside() {
        ShadowRoot shadow = leaf.attachShadow();
        UIElement part = new UIElement().addClass("part").set(Attribute.PART, "x");
        shadow.append(part);
        inner.setTheme("t:light");
        restyle();
        assertEquals("t:dark", themeOf(outer).id());
        assertEquals(0xFF111111, colour(outer));
        assertEquals(0xFFEEEEEE, colour(inner));
        assertEquals(0xFFEEEEEE, colour(leaf));
        assertEquals("its shadow tree too", "t:light", themeOf(part).id());

        inner.setTheme(null);
        restyle();
        assertEquals(0xFF111111, colour(leaf));
        assertEquals("t:dark", themeOf(part).id());
    }

    @Test
    public void theNearestThemeWins() {
        outer.setTheme("t:light");
        leaf.setTheme("t:dark");
        restyle();
        assertEquals(0xFFEEEEEE, colour(inner));
        assertEquals(0xFF111111, colour(leaf));

        outer.setTheme("t:rules");
        restyle();
        assertEquals("a theme above it changed", "t:dark", themeOf(leaf).id());
        assertEquals("t:rules", themeOf(inner).id());
    }

    @Test
    public void aDocumentsThemeIsUnderThemesInside() {
        document.setTheme("t:light");
        leaf.setTheme("t:dark");
        restyle();
        assertEquals(0xFFEEEEEE, colour(outer));
        assertEquals(0xFF111111, colour(leaf));
    }

    @Test
    public void aThemeRegisteredLateShowsThen() {
        inner.setTheme("t:late");
        restyle();
        assertEquals("t:dark", themeOf(leaf).id());
        TestThemes.publish(DARK, LIGHT, TestThemes.theme("t:late", "dark", "theme { --made: #333333; }"));
        restyle();
        assertEquals(0xFF333333, colour(leaf));
        TestThemes.publish(DARK, LIGHT);
        restyle();
        assertEquals("and no longer once it is gone", 0xFF111111, colour(leaf));
    }

    @Test
    public void aMovedElementIsInTheThemeItMovedTo() {
        inner.setTheme("t:light");
        restyle();
        outer.append(leaf);
        restyle();
        assertEquals(0xFF111111, colour(leaf));
        inner.append(leaf);
        restyle();
        assertEquals(0xFFEEEEEE, colour(leaf));
        // Out of the document and back, its own theme with it
        outer.remove(inner);
        restyle();
        outer.append(inner);
        restyle();
        assertEquals(0xFFEEEEEE, colour(leaf));
        TestThemes.publish(DARK, TestThemes.theme("t:light", "light", "theme { --made: #DDDDDD; }"));
        restyle();
        assertEquals("it still hears of changes", 0xFFDDDDDD, colour(leaf));
    }

    @Test
    public void aHighContrastChoiceIsUsedEverywhere() {
        outer.setTheme("t:light");
        restyle();
        UiTheme contrast = TestThemes.theme("t:contrast", "high-contrast", "theme { --made: #FFFF00; }");
        TestThemes.publish(contrast, DARK, LIGHT);
        restyle();
        assertEquals(0xFFFFFF00, colour(leaf));
        inner.setTheme("t:dark");
        restyle();
        assertEquals("one set since, too", 0xFFFFFF00, colour(leaf));

        TestThemes.publish(DARK, contrast, LIGHT);
        restyle();
        assertEquals(0xFFEEEEEE, colour(outer));
        assertEquals(0xFF111111, colour(leaf));
        inner.setTheme("t:contrast");
        restyle();
        assertEquals("one the player did not choose is a theme like any other", 0xFFFFFF00, colour(leaf));
        assertEquals(0xFFEEEEEE, colour(outer));
    }

    // ── The variables there ─────────────────────────────────────────────────────────────────────

    @Test
    public void aThemeReplacesItsOwnNamesAndKeepsTheRest() {
        document.styles().addStylesheet(StyleSheet.parse(":root { --c: #FF0000; --mine: #ABCDEF; }"));
        inner.setTheme("t:light");
        restyle();
        assertEquals("made again at the top, from the app's own", 0xFFFF0000, colour(outer));
        assertEquals("the theme is nearer", 0xFFEEEEEE, colour(leaf));
        assertEquals("no theme has this one", "#ABCDEF", variable(leaf, "--mine"));
    }

    @Test
    public void aRuleForTheElementBeatsItsOwnTheme() {
        document.styles().addStylesheet(StyleSheet.parse(".inner { --c: #00FF00; }"));
        inner.setTheme("t:light");
        restyle();
        assertEquals("with what the theme makes from it", 0xFF00FF00, colour(inner));
        assertEquals(0xFF00FF00, colour(leaf));
    }

    /** The sheet of every widget makes variables from the theme's, so each theme has its own of them. */
    @Test
    public void theUserAgentVariablesAreMadeAgainInEachTheme() {
        String made = null;
        String from = null;
        for (Map.Entry<String, String> each : StyleSheet.DEFAULT.rootVariables().entrySet()) {
            String text = each.getValue();
            if (!text.startsWith("var(--") || StyleSheet.DEFAULT.rootVariables().containsKey(nameIn(text))) continue;
            made = each.getKey();
            from = nameIn(text);
        }
        assertTrue("no such variable is left to test", made != null);
        TestThemes.publish(TestThemes.theme("t:a", "dark", "theme { " + from + ": #111111; }"),
                TestThemes.theme("t:b", "dark", "theme { " + from + ": #222222; }"));
        inner.setTheme("t:b");
        restyle();
        assertEquals("#111111", variable(outer, made));
        assertEquals("#222222", variable(leaf, made));
    }

    @Test
    public void aThemeBeatsTheUserAgentVariablesAtTheTopOfADocument() {
        String name = StyleSheet.DEFAULT.rootVariables().keySet().iterator().next();
        UiTheme sets = TestThemes.theme("t:sets", "dark", "theme { " + name + ": #123456; }");
        TestThemes.publish(sets, DARK);
        restyle();
        assertEquals("the player's", "#123456", variable(leaf, name));

        TestThemes.publish(DARK, sets);
        document.setTheme("t:sets");
        restyle();
        assertEquals("the document's own", "#123456", variable(leaf, name));
    }

    private static String nameIn(String reference) {
        int end = 4;
        while (end < reference.length() && reference.charAt(end) != ',' && reference.charAt(end) != ')') end++;
        return reference.substring(4, end).trim();
    }

    @Test
    public void thePlayersOwnValuesAreOverEveryTheme() {
        inner.setTheme("t:light");
        TestThemes.publish(DARK, null, Map.of("--c", "#FF00AA"), LIGHT);
        restyle();
        assertEquals(0xFFFF00AA, colour(outer));
        assertEquals(0xFFFF00AA, colour(leaf));
    }

    @Test
    public void anElementsThemeBringsItsSchemeAndThePlayersDoesNot() {
        UiTheme ink = TestThemes.scheme("t:ink", "scheme { --caret: #0000FF; }");
        UiTheme chosen = TestThemes.scheme("t:chosen", "scheme { --caret: #FF0000; }");
        UiTheme parent = TestThemes.theme("t:parent", "light\n * @editor-scheme t:ink", "theme { --c: #EEEEEE; }");
        UiTheme child = TestThemes.theme("t:child", "light\n * @extends t:parent", "theme { --made: #DDDDDD; }");
        TestThemes.publish(parent, chosen, Map.of(), child, ink, DARK);
        restyle();
        assertEquals("#FF0000", variable(outer, "--caret"));

        inner.setTheme("t:child");
        restyle();
        assertEquals("from the theme it extends", "t:ink", themeOf(leaf).schemeId());
        assertEquals("#0000FF", variable(leaf, "--caret"));

        inner.setTheme("t:dark");
        restyle();
        assertEquals("one that names none", "t:chosen", themeOf(leaf).schemeId());
    }

    // ── A theme's rules ─────────────────────────────────────────────────────────────────────────

    @Test
    public void aThemesRulesReachOnlyTheElementsInIt() {
        UIElement other = new UIElement().addClass("leaf");
        outer.append(other);
        document.styles().addStylesheet(StyleSheet.parse(".nothing { color: #000000; }"));
        restyle();
        int before = colour(other);
        // Below the app's sheets, so only where they say nothing
        UIElement bare = new UIElement().addClass("bare");
        inner.append(bare);
        TestThemes.publish(DARK, LIGHT, TestThemes.theme("t:rules", "dark", ".bare, .inner { opacity: 0.5; }"));
        inner.setTheme("t:rules");
        restyle();
        assertEquals(0.5f, bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        assertEquals("its own element is in it", 0.5f, inner.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        assertEquals(before, colour(other));

        bare.setTheme("t:light");
        restyle();
        assertEquals("a theme inside keeps the outer one's rules out", 1f,
                bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        bare.setTheme(null);
        inner.setTheme(null);
        restyle();
        assertEquals(1f, bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void aStateOrAClassReachesThroughAThemesRules() {
        UIElement bare = new UIElement().addClass("bare");
        inner.append(bare);
        TestThemes.publish(DARK, LIGHT, TestThemes.theme("t:rules", "dark",
                ".inner:hover .bare { opacity: 0.5; } .lit .bare { opacity: 0.25; }"));
        inner.setTheme("t:rules");
        restyle();
        inner.setHovered(true);
        restyle();
        assertEquals(0.5f, bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        outer.addClass("lit");
        inner.setHovered(false);
        restyle();
        assertEquals(0.25f, bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
        outer.removeClass("lit");
        restyle();
        assertEquals(1f, bare.computedStyle().get(StylePropertyRegistry.OPACITY), 0f);
    }

    // ── What an inspector says ──────────────────────────────────────────────────────────────────

    private static String inspected(UIElement element, String name) {
        for (StyleInspection.Variable each : StyleInspection.variables(element)) {
            if (each.name().equals(name)) return each.source() + " " + each.value() + " " + each.element();
        }
        return "not used";
    }

    @Test
    public void anInspectorSaysWhereEachVariableWasSet() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".leaf { background-color: var(--r); border-top-color: var(--n, #000000); } .outer { --r: #010101; }"));
        restyle();
        assertEquals("THEME #111111 " + document, inspected(leaf, "--made"));
        assertEquals("RULE #010101 " + outer, inspected(leaf, "--r"));
        assertEquals("NOWHERE null null", inspected(leaf, "--n"));
        assertEquals("not used", inspected(leaf, "--c"));

        inner.setTheme("t:light");
        outer.setVariable("--r", "#020202");
        restyle();
        assertEquals("THEME #EEEEEE " + inner, inspected(leaf, "--made"));
        assertEquals("INLINE #020202 " + outer, inspected(leaf, "--r"));

        boolean found = false;
        for (StyleSlot<?> slot : leaf.getStyle().candidates.get(StylePropertyRegistry.BACKGROUND_COLOR)) {
            found |= "var(--r)".equals(StyleInspection.written(leaf, slot));
        }
        assertTrue("how the value is written", found);
    }

    // ── What it costs ───────────────────────────────────────────────────────────────────────────

    @Test
    public void aThemeWithNoRulesMatchesNothing() {
        document.styles().resetRematchCountForTesting();
        inner.setTheme("t:light");
        restyle();
        inner.setTheme(null);
        restyle();
        TestThemes.publish(LIGHT, DARK);
        restyle();
        assertEquals(0xFFEEEEEE, colour(leaf));
        assertEquals(0, document.styles().rematchCountForTesting());

        TestThemes.publish(LIGHT, DARK, RULES);
        inner.setTheme("t:rules");
        restyle();
        assertTrue(document.styles().rematchedForTesting().contains(leaf));
        assertFalse("not in it", document.styles().rematchedForTesting().contains(outer));
    }

    @Test
    public void aGenerationThatChangesNoThemeHereDoesNothing() {
        inner.setTheme("t:light");
        restyle();
        Object styled = leaf.getStyle().environment();
        TestThemes.publish(DARK, LIGHT, RULES, TestThemes.theme("t:another", "dark", "theme { --c: #999999; }"));
        restyle();
        assertSame(styled, leaf.getStyle().environment());
        assertSame("the same instance, so nothing compares its variables",
                ThemeSet.current().find("t:light"), themeOf(leaf));
    }

    @Test
    public void aThemeIsAnAttribute() {
        assertNull(inner.themeId());
        inner.setTheme("t:light");
        assertEquals("t:light", inner.get(Attribute.THEME));
        assertTrue(Attribute.THEME.isCarried());
        inner.setTheme(null);
        assertFalse(inner.has(Attribute.THEME));
    }
}
