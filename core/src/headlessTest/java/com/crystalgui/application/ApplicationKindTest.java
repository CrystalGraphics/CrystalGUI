package com.crystalgui.application;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import org.junit.After;
import org.junit.Test;

import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.SettingsCategory;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/** A kind as an author declares it: its defaults, its text in the player's language, and its settings' page. */
public class ApplicationKindTest {

    private final Map<String, String> table = new HashMap<>();

    @After
    public void noLanguage() {
        CgPlatform.provide(CgI18n.HOST, CgI18n.Host.NONE);
    }

    @Test
    public void oneInstanceAndNoServerUnlessItSaysOtherwise() {
        ApplicationKind plain = ApplicationKind.define("test:plain").content(app -> new UIElement()).build();
        assertTrue("one instance a key by default", plain.isSingleInstance());
        assertFalse("no server unless it needs one", plain.requiresConnection());
        assertEquals("its id is its title until it names one", "test:plain", plain.displayName());

        ApplicationKind many = ApplicationKind.define("test:many").multiInstance().needs(WorkspaceClient.class)
                .content(app -> new UIElement()).build();
        assertFalse(many.isSingleInstance());
        assertTrue("a workspace client is a server's", many.requiresConnection());
    }

    @Test
    public void aKeyedTitleFollowsTheLanguage() {
        CgPlatform.provide(CgI18n.HOST, table::get);
        ApplicationKind kind = ApplicationKind.define("test:trader").title("@test.trader.title").build();
        assertEquals("no table holds it: the key", "test.trader.title", kind.displayName());
        table.put("test.trader.title", "Trader");
        assertEquals("Trader", kind.displayName());
        table.put("test.trader.title", "Händler");
        assertEquals("read again, not kept", "Händler", kind.displayName());
        assertEquals("plain text is as written", "Plain", ApplicationKind.text("Plain"));
    }

    @Test
    public void aSettingOutsideItsIdFailsAtBuildByName() {
        Setting<Boolean> stray = Setting.bool("other.hints", "Hints", true);
        IllegalStateException failed = assertThrows(IllegalStateException.class,
                () -> ApplicationKind.define("test:trader").settings(stray).build());
        assertTrue(failed.getMessage(), failed.getMessage().contains("other.hints")
                && failed.getMessage().contains("test.trader."));
    }

    @Test
    public void itsSettingsAreListedOnItsOwnPage() {
        Setting<Boolean> hints = Setting.bool("test.paged.hints", "Show hints", true);
        ApplicationKind kind = ApplicationKind.define("test:paged").title("Paged").settings(hints)
                .content(app -> new UIElement()).build();
        new ApplicationRuntime().applications().install(kind);
        assertTrue("a page under its id", SettingsCategory.isPage("test.paged"));
        assertEquals("Paged", SettingsCategory.titleOf("test.paged"));
        assertSame(hints, SettingsRegistry.get().get("test.paged.hints"));
        assertEquals(1, SettingsRegistry.get().section("test.paged").size());
    }

    @Test
    public void aSecondOpenOfOneKeyBringsTheFirstBackAndAMultiInstanceKindOpensTwo() throws IOException {
        ApplicationRuntime runtime = new ApplicationRuntime();
        runtime.useStorage(Files.createTempDirectory("kinds"));
        ApplicationKind one = ApplicationKind.define("test:one").content(app -> new UIElement()).build();
        ApplicationKind many = ApplicationKind.define("test:many-open").multiInstance().content(app -> new UIElement()).build();
        runtime.applications().install(one);
        runtime.applications().install(many);
        Application first = runtime.applications().launch(one, (WorkspaceClient) null);
        assertSame("the open one, again", first, runtime.applications().launch(one, (WorkspaceClient) null));
        runtime.applications().launch(many, (WorkspaceClient) null);
        runtime.applications().launch(many, (WorkspaceClient) null);
        assertEquals(2, runtime.applications().running(many).size());
    }

    @Test
    public void aKindOpenedAndNotListedFailsSayingWhereToListIt() {
        ApplicationKind stray = ApplicationKind.define("test:stray").content(app -> new UIElement()).build();
        IllegalStateException failed = assertThrows(IllegalStateException.class,
                () -> new ApplicationRuntime().applications().launch(stray, (WorkspaceClient) null));
        assertTrue(failed.getMessage(), failed.getMessage().contains("test:stray")
                && failed.getMessage().contains("CrystalGuiPlugin"));
    }

    /** Whatever the window, the page has at least the room it was written for, and more only where the shape differs. */
    @Test
    public void aScreenDesignedForASizeIsScaledToTheWindow() {
        ApplicationKind.Screen screen = ApplicationKind.define("test:menu").content(app -> new UIElement())
                .screen(s -> s.fills().designedFor(1920, 1080)).build().screen();
        assertRoom(screen, 1920, 1080, 1920, 1080);
        assertRoom(screen, 3840, 2160, 1920, 1080);
        assertRoom(screen, 1280, 720, 1920, 1080);
        assertRoom(screen, 2560, 1080, 2560, 1080);
        assertRoom(screen, 1024, 768, 1920, 1440);
    }

    private static void assertRoom(ApplicationKind.Screen screen, int windowWidth, int windowHeight, float width, float height) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(".menu { width: 100%; height: 100%; }"));
        UIElement menu = new UIElement().addClass("menu");
        document.append(menu);
        document.styles().setZoom(screen.designScale(windowWidth, windowHeight), 1f);
        document.update(windowWidth, windowHeight);
        assertEquals(windowWidth + " x " + windowHeight, width, menu.box().width(), 1f);
        assertEquals(windowWidth + " x " + windowHeight, height, menu.box().height(), 1f);
    }

    @Test
    public void theLastScaleAScreenNamesHolds() {
        ApplicationKind.Screen game = ApplicationKind.define("test:game").screen(s -> s.designedFor(1920, 1080).gameScale())
                .build().screen();
        assertTrue(game.followsGameScale());
        assertFalse(game.hasDesignSize());
        ApplicationKind.Screen designed = ApplicationKind.define("test:designed")
                .screen(s -> s.gameScale().designedFor(1920, 1080)).build().screen();
        assertFalse(designed.followsGameScale());
        assertTrue(designed.hasDesignSize());
    }

    @Test
    public void aBuilderBuildsOnce() {
        ApplicationKind.Builder builder = ApplicationKind.define("test:once");
        builder.build();
        assertThrows(IllegalStateException.class, builder::build);
        assertThrows(IllegalArgumentException.class, () -> ApplicationKind.define("unnamespaced"));
    }
}
