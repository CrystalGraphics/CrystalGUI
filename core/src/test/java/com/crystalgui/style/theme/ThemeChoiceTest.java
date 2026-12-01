package com.crystalgui.style.theme;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.settings.Preferences;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.style.StyleContext;
import com.crystalgui.widget.config.SettingsConfigurator;
import com.crystalgui.workbench.WorkbenchSettings;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The theme in force: what the player chose, whenever it is registered, as its file is now. No workbench is open. */
public class ThemeChoiceTest {

    private static final String DARK = UiThemeManager.DEFAULT_THEME;
    private static final String LIGHT = "crystalgui:crystal-light";
    private static final String MINE = "themetest:mine";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final UiThemeManager themes = UiThemeManager.getInstance();

    @Before
    public void clean() {
        Preferences.update(p -> p.withAll(Map.of()));
        themes.resetForTesting();
        ThemeRegistry.resetForTesting();
        CgIO.mount("themetest", folder.getRoot().toPath());
    }

    @After
    public void leaveNothing() {
        CgIO.unmount("themetest");
        Preferences.update(p -> p.withAll(Map.of()));
        themes.resetForTesting();
        ThemeRegistry.resetForTesting();
    }

    // ── The player's choice ─────────────────────────────────────────────────────────────────────

    @Test
    public void aSavedChoiceIsInForceAsSoonAsTheHostFollows() {
        choose(LIGHT);
        themes.followPreferences();
        assertEquals(LIGHT, themes.activeThemeId());
        assertEquals(UiThemeManager.DEFAULT_SCHEME, themes.activeSchemeId());
    }

    @Test
    public void choosingAgainSwitchesAndResettingReturnsTheDefault() {
        themes.followPreferences();
        assertEquals(DARK, themes.activeThemeId());
        choose(LIGHT);
        awaitTheme(LIGHT);
        choose(null);
        awaitTheme(DARK);
    }

    @Test
    public void aChoiceRegisteredLateIsShownThen() {
        choose(MINE);
        themes.followPreferences();
        assertEquals("the default meanwhile", DARK, themes.activeThemeId());
        assertTrue(ThemeRegistry.registerSource(theme("Mine", MINE, DARK, "#111111")));
        awaitTheme(MINE);
    }

    @Test
    public void aThemeSetFromCodeStandsUntilThePlayerChoosesAnother() {
        choose(DARK);
        themes.followPreferences();
        assertTrue(themes.setTheme(LIGHT));
        Preferences.update(p -> p.withZoom("test:app", 1.5f));
        themes.followPreferences();       // as each document a host builds does
        settle();
        assertEquals("a zoom chose no theme", LIGHT, themes.activeThemeId());

        themes.setTheme(null);
        Preferences.update(p -> p.withZoom("test:app", 1f));
        themes.followPreferences();
        settle();
        assertNull("nor does one after it was turned off", themes.activeThemeId());

        assertTrue(ThemeRegistry.registerSource(theme("Mine", MINE, DARK, "#111111")));
        choose(MINE);
        awaitTheme(MINE);
    }

    @Test
    public void thePlayersOwnValuesFollowAndStayThroughASwitch() {
        themes.followPreferences();
        Preferences.update(p -> p.withTokenOverride("accent", "#FF00AA"));
        awaitValue("--accent", "#FF00AA");
        choose(LIGHT);
        awaitTheme(LIGHT);
        assertEquals("#FF00AA", value("--accent"));
    }

    // ── The list ────────────────────────────────────────────────────────────────────────────────

    @Test
    public void everyThemeIsOfferedByNameAndKeptById() {
        Setting<String> setting = WorkbenchSettings.UI_THEME;
        ThemeRegistry.registerBuiltins();
        choose(MINE);
        assertEquals("not a choice yet", DARK, new Settings().get(setting));

        assertTrue(ThemeRegistry.registerSource(theme("Midnight", MINE, DARK, "#111111")));
        assertEquals("registered after the setting was declared", MINE, new Settings().get(setting));
        ConfigDescriptor row = SettingsConfigurator.describe(setting);
        assertEquals(MINE, row.options().get(row.optionLabels().indexOf("Midnight")));

        assertTrue(ThemeRegistry.registerSource(theme("Midnight", "other:midnight", DARK, "#222222")));
        row = SettingsConfigurator.describe(setting);
        assertFalse("two of one name", row.optionLabels().contains("Midnight"));
        assertEquals(MINE, row.options().get(row.optionLabels().indexOf("Midnight (" + MINE + ")")));
        assertEquals("other:midnight", row.options().get(row.optionLabels().indexOf("Midnight (other:midnight)")));
    }

    // ── Its file ────────────────────────────────────────────────────────────────────────────────

    @Test
    public void aSavedFileShowsWhereverItsThemeIsExtended() throws IOException {
        write("ui/themes/parent.css", theme("Parent", "themetest:parent", DARK, "#111111"));
        write("ui/themes/mine.css", "/* @theme Mine\n * @id " + MINE + "\n * @kind dark\n * @extends themetest:parent */");
        assertTrue(ThemeRegistry.registerTheme("themetest:parent"));
        assertTrue(ThemeRegistry.registerTheme("themetest:mine"));
        choose(MINE);
        themes.followPreferences();
        assertEquals("#111111", value("--fg"));

        write("ui/themes/parent.css", theme("Parent", "themetest:parent", DARK, "#222222"));
        assertTrue(themes.reload("themetest:ui/themes/parent.css"));
        assertEquals("#222222", value("--fg"));

        write("ui/themes/parent.css", "no header");
        assertFalse(themes.reload("themetest:ui/themes/parent.css"));
        assertEquals("a broken file keeps the version before it", "#222222", value("--fg"));
        assertFalse("not a theme's file", themes.reload("themetest:ui/styles/panel.css"));
    }

    @Test
    public void aFileThatWasNeverRightIsRegisteredOnceItIsCorrected() throws IOException {
        write("ui/themes/mine.css", "/* @theme Mine\n * @id " + MINE + " */");
        choose(MINE);
        themes.followPreferences();
        assertFalse("it has no @kind", ThemeRegistry.registerTheme("themetest:mine"));

        write("ui/themes/mine.css", theme("Mine", MINE, DARK, "#333333"));
        assertTrue(themes.reload("themetest:ui/themes/mine.css"));
        assertEquals(MINE, themes.activeThemeId());
        assertEquals("#333333", value("--fg"));
    }

    @Test
    public void aThemeAndASchemeOfOnePathAreBothReadAgain() throws IOException {
        String scheme = "/* @scheme Mine\n * @id themetest:ink\n * @kind dark */\nscheme { --editor-caret: %s; }";
        write("ui/themes/mine.css", theme("Mine", MINE, DARK, "#111111"));
        write("ui/schemes/mine.css", String.format(scheme, "#444444"));
        assertTrue(ThemeRegistry.registerTheme("themetest:mine"));
        assertTrue(ThemeRegistry.registerScheme("themetest:mine"));
        assertTrue(themes.setTheme(MINE));
        assertTrue(themes.setScheme("themetest:ink"));

        write("ui/themes/mine.css", theme("Mine", MINE, DARK, "#222222"));
        write("ui/schemes/mine.css", String.format(scheme, "#555555"));
        assertEquals(2, themes.reloadFromDisk());
        assertEquals("#222222", value("--fg"));
        assertEquals("#555555", value("--editor-caret"));
    }

    @Test
    public void aFileWhoseIdChangedIsListedOnceUnderTheNewOne() throws IOException {
        write("ui/themes/mine.css", theme("Mine", MINE, DARK, "#111111"));
        assertTrue(ThemeRegistry.registerTheme("themetest:mine"));
        write("ui/themes/mine.css", theme("Mine", "themetest:renamed", DARK, "#111111"));
        assertTrue(themes.reload("themetest:ui/themes/mine.css"));
        assertNull(ThemeRegistry.get(MINE));
        assertNotNull(ThemeRegistry.get("themetest:renamed"));
        assertEquals(1, ThemeRegistry.themes().size());
    }

    @Test
    public void aReloadThatReachesNothingInForceBuildsNothing() throws IOException {
        write("ui/themes/mine.css", theme("Mine", MINE, DARK, "#111111"));
        assertTrue(ThemeRegistry.registerTheme("themetest:mine"));
        themes.followPreferences();
        settle();
        long before = StyleContext.number();
        assertTrue(themes.reload("themetest:ui/themes/mine.css"));
        Preferences.update(p -> p.withZoom("test:app", 1.5f));
        settle();
        assertEquals(before, StyleContext.number());
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────────────────────

    private static String theme(String name, String id, String parent, String fg) {
        return "/* @theme " + name + "\n * @id " + id + "\n * @kind dark\n * @extends " + parent + " */\n"
                + "theme { --fg: " + fg + "; }\n";
    }

    private void write(String path, String css) throws IOException {
        Path file = folder.getRoot().toPath().resolve(path);
        Files.createDirectories(file.getParent());
        Files.write(file, css.getBytes(StandardCharsets.UTF_8));
    }

    private static void choose(String id) {
        Preferences.update(p -> p.with(Preferences.THEME, id));
    }

    private static String value(String token) {
        return StyleContext.current().variables().get(token);
    }

    private void awaitTheme(String id) {
        await(id, themes::activeThemeId);
    }

    private static void awaitValue(String token, String wanted) {
        await(wanted, () -> value(token));
    }

    private static void await(String wanted, Supplier<String> now) {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!Objects.equals(wanted, now.get()) && System.nanoTime() < deadline) Thread.yield();
        assertEquals(wanted, now.get());
    }

    /** Returns once everything posted to the services sequence so far has run. */
    private static void settle() {
        UiSequence.services().runNow(() -> { });
    }
}
