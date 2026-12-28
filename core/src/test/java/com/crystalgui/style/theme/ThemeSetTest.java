package com.crystalgui.style.theme;

import com.crystalgui.core.async.Published;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.variable.VariableTable;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** The generations of themes: built once, off every document, and only what changed. */
public class ThemeSetTest {

    private static final UiTheme PARENT = TestThemes.theme("t:parent", "dark", "theme { --c: #111111; }");
    private static final UiTheme CHILD = TestThemes.theme("t:child", "dark\n * @extends t:parent",
            "theme { --d: var(--c); }\n.x { opacity: 0.5; }");
    private static final UiTheme OTHER = TestThemes.theme("t:other", "light", "theme { --c: #EEEEEE; }");

    private final UiThemeManager themes = UiThemeManager.getInstance();

    @Before
    public void clean() {
        UserSettings.update(p -> p.withAll(Map.of()));
        themes.resetForTesting();
    }

    @After
    public void leaveNothing() {
        UserSettings.update(p -> p.withAll(Map.of()));
        themes.resetForTesting();
    }

    private static long number() {
        return ThemeSet.PUBLISHED.generation().number();
    }

    @Test
    public void aChoiceMadeInADocumentIsBuiltOnceAndTheSheetsStayAsTheyAre() throws Exception {
        themes.followUserSettings();
        StyleSheet app = StyleSheet.parse("a { color: var(--accent, #123456); }");
        StyleEngine engine = new StyleEngine(List::of);
        themes.installInto(engine);
        engine.addStylesheet(app);
        long before = number();

        UiSequence asker = UiSequence.create("theme-asker");
        CountDownLatch asked = new CountDownLatch(1);
        asker.execute(() -> {
            UserSettings.update(p -> p.with(UserSettings.THEME, "crystalgui:crystal-light"));
            asked.countDown();
        });
        assertTrue(asked.await(5, TimeUnit.SECONDS));
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (number() == before && System.nanoTime() < deadline) Thread.sleep(5);
        UiSequence.services().runNow(() -> { });

        assertEquals("one generation for one switch", before + 1, number());
        assertEquals("crystalgui:crystal-light", ThemeSet.current().player().id());
        engine.calculateStyle(0f);
        assertEquals(List.of(StyleSheet.DEFAULT, ThemeSet.THEME, ThemeSet.SCHEME, app), engine.getSheets());
        asker.close();
    }

    @Test
    public void aFrameReadsOneGeneration() throws InterruptedException {
        TestThemes.publish(PARENT, OTHER);
        try (Published.Pin ignored = Published.pin()) {
            ResolvedTheme read = ThemeSet.current().player();
            Thread other = new Thread(() -> TestThemes.publish(OTHER, PARENT));
            other.start();
            other.join();
            assertSame(read, ThemeSet.current().player());
        }
        assertEquals("t:other", ThemeSet.current().player().id());
    }

    @Test
    public void onlyWhatChangedIsBuiltAgain() {
        TestThemes.publish(OTHER, PARENT, CHILD);
        ResolvedTheme child = ThemeSet.current().find("t:child");
        ResolvedTheme parent = ThemeSet.current().find("t:parent");
        assertEquals("#111111", child.variables().get("--d"));
        assertSame("asked again", child, ThemeSet.current().find("t:child"));

        long before = number();
        TestThemes.publish(OTHER, PARENT, CHILD);
        assertEquals("the same content is no generation", before, number());

        UiTheme unused = TestThemes.theme("t:unused", "dark", "theme { --c: #999999; }");
        TestThemes.publish(OTHER, PARENT, CHILD, unused);
        assertEquals(before + 1, number());
        assertSame(child, ThemeSet.current().find("t:child"));

        UiTheme saved = TestThemes.theme("t:parent", "dark", "theme { --c: #222222; }");
        TestThemes.publish(OTHER, saved, CHILD, unused);
        assertEquals("what extends a saved file", "#222222", ThemeSet.current().find("t:child").variables().get("--d"));
        assertNotSame(parent, ThemeSet.current().find("t:parent"));
    }

    /** A document that has not adopted the next generation may ask the last one for a theme it never had. */
    @Test
    public void twoGenerationsAnswerWithTheSameInstance() {
        TestThemes.publish(OTHER, PARENT);
        ThemeSet last = ThemeSet.current();
        TestThemes.publish(PARENT, OTHER);
        assertSame(ThemeSet.current().player(), last.find("t:parent"));
        assertSame(last.find("t:other"), ThemeSet.current().find("t:other"));
    }

    @Test
    public void aThemeBuiltAgainForItsVariablesKeepsItsRules() {
        TestThemes.publish(OTHER, PARENT, CHILD);
        ResolvedTheme child = ThemeSet.current().find("t:child");
        assertEquals(1, child.rules().getRules().size());
        assertNull("no rules is no sheet", ThemeSet.current().find("t:parent").rules());

        TestThemes.publish(OTHER, null, Map.of("--c", "#333333"), PARENT, CHILD);
        ResolvedTheme again = ThemeSet.current().find("t:child");
        assertNotSame(child, again);
        assertEquals("#333333", again.variables().get("--d"));
        assertSame(child.rules(), again.rules());
    }

    @Test
    public void whatIsNoThemeSetsNothing() {
        TestThemes.publish(OTHER, TestThemes.scheme("t:ink", "scheme { --caret: #0000FF; }"));
        assertNull(ThemeSet.current().find(null));
        assertNull(ThemeSet.current().find("t:missing"));
        assertNull("a scheme is not a theme", ThemeSet.current().find("t:ink"));
    }

    @Test
    public void aThemeIsHereAsSoonAsItIsRegistered() {
        assertTrue(ThemeRegistry.registerSource("/* @theme Now\n * @id t:now\n * @kind light */\ntheme { --c: #EEEEEE; }"));
        assertEquals("with nothing following the player", "#EEEEEE",
                ThemeSet.current().find("t:now").variables().get("--c"));
        assertNull("no theme is the player's", ThemeSet.current().player().id());
        ThemeRegistry.resetForTesting();
        assertNull(ThemeSet.current().find("t:now"));
    }

    @Test
    public void aThemeThatSetsOneColourStartsFromCrystal() {
        ThemeRegistry.registerBuiltins();
        ThemeRegistry.registerSource("/* @theme A\n * @id t:dawn\n * @kind light */\ntheme { --accent: #FF8800; }");
        VariableTable dawn = ThemeSet.current().find("t:dawn").variables();
        VariableTable light = ThemeSet.current().find("crystalgui:crystal-light").variables();
        assertEquals("#FF8800", dawn.get("--accent"));
        assertEquals("what is made from it follows", "#FF8800", dawn.get("--progress-fill-bg"));
        assertEquals("the light one's", light.get("--surface-panel"), dawn.get("--surface-panel"));
        assertEquals("the light side of light-dark()", light.get("--tooltip-bg"), dawn.get("--tooltip-bg"));
        ThemeRegistry.resetForTesting();
    }

    @Test
    public void lightDarkInAThemeTakesTheThemesOwnSide() {
        UiTheme dark = TestThemes.theme("t:night", "dark", "theme { --c: light-dark(#EEEEEE, #111111); }");
        UiTheme light = TestThemes.theme("t:day", "light", "theme { --c: light-dark(#EEEEEE, #111111); }");
        TestThemes.publish(dark, light);
        assertEquals("#111111", ThemeSet.current().player().variables().get("--c"));
        assertEquals("#EEEEEE", ThemeSet.current().find("t:day").variables().get("--c"));
    }

    /** Only a theme's main colours are lent to others: a scheme's own exceptions aren't. */
    @Test
    public void aSchemeTakesNoneOfIslandsExceptions() {
        ThemeRegistry.registerBuiltins();
        ThemeRegistry.registerSource("/* @scheme I\n * @id t:ink\n * @kind dark */\nscheme { --editor-bg: #123456; }");
        ThemeRegistry.registerSource("/* @theme D\n * @id t:dusk\n * @kind dark\n * @editor-scheme t:ink */\ntheme { }");
        VariableTable ink = ThemeSet.current().find("t:dusk").variables();
        assertEquals("a main colour", "#CED0D6", ink.get("--editor-caret"));
        assertEquals("the gutter follows the page, not Islands' own", "#123456", ink.get("--editor-gutter-bg"));
        assertEquals("nor its italics", "normal", ink.get("--syntax-comment-style"));
        ThemeRegistry.resetForTesting();
    }
}
