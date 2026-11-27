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

    @Test
    public void aBuilderBuildsOnce() {
        ApplicationKind.Builder builder = ApplicationKind.define("test:once");
        builder.build();
        assertThrows(IllegalStateException.class, builder::build);
        assertThrows(IllegalArgumentException.class, () -> ApplicationKind.define("unnamespaced"));
    }
}
