package com.crystalgui.desktop.app;

import com.crystalgui.ui.dom.UIElement;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Application;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIDocument;

/** What a session leaves: the applications that were running come back, each with the state it gave. */
public class SessionRestoreTest {

    private final List<String> restored = new ArrayList<>();
    private ApplicationKind kind;
    private boolean animationsWere;


    @Before
    public void define() {
        animationsWere = Desktop.animationsEnabled();
        Desktop.setAnimationsEnabled(false);
        kind = ApplicationKind.define("test:restored").title("Restored").multiInstance().launch(context -> new Application() {
            @Override
            public UIElement content() {
                return new UIElement();
            }

            @Override
            public void save(CgStateMap<?> out) {
                out.putString("opened", "opened-" + restored.size());
            }

            @Override
            public void restore(CgStateMap<?> in) {
                restored.add(in.getString("opened", ""));
            }
        }).build();
    }

    @After
    public void restore() {
        Desktop.setAnimationsEnabled(animationsWere);
    }

    private Desktop desktopOn(CgInMemoryConfigStorage storage) {
        Desktop desktop = Desktop.of(new UIDocument());
        desktop.applications().install(kind);
        desktop.persistTo(storage, "main");
        return desktop;
    }

    @Test
    public void anApplicationLeftRunningComesBackWithItsState() {
        CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
        Desktop first = desktopOn(storage);
        first.applications().launch(kind, (WorkspaceClient) null);
        first.savePersistedState();
        assertTrue("first run: nothing to restore", restored.isEmpty());

        Desktop second = desktopOn(storage);
        assertTrue("a record alone launches nothing", second.applications().running().isEmpty());
        second.applications().restoreSession(null);

        assertEquals(1, second.applications().running(kind).size());
        assertEquals("the state it left, handed back before its first frame", List.of("opened-0"), restored);
    }

    @Test
    public void anApplicationOpenedByHandStaysClosedAndKeepsItsState() {
        kind = ApplicationKind.define("test:by-hand").title("By hand").opensByHand()
                .launch(context -> new Application() {
                    @Override
                    public UIElement content() {
                        return new UIElement();
                    }

                    @Override
                    public void save(CgStateMap<?> out) {
                        out.putString("opened", "left");
                    }

                    @Override
                    public void restore(CgStateMap<?> in) {
                        restored.add(in.getString("opened", ""));
                    }
                }).build();
        CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
        Desktop first = desktopOn(storage);
        first.applications().launch(kind, (WorkspaceClient) null);
        first.savePersistedState();

        Desktop second = desktopOn(storage);
        second.applications().restoreSession(null);
        assertTrue(second.applications().running().isEmpty());

        second.applications().launch(kind, (WorkspaceClient) null);
        assertEquals(List.of("left"), restored);
    }

    @Test
    public void anApplicationThatQuitIsNotRestored() {
        CgInMemoryConfigStorage storage = new CgInMemoryConfigStorage();
        Desktop first = desktopOn(storage);
        Application app = first.applications().launch(kind, (WorkspaceClient) null);
        DesktopApplicationHost.mainOf(app).destroy();
        first.savePersistedState();

        Desktop second = desktopOn(storage);
        second.applications().restoreSession(null);
        assertFalse(second.applications().running(kind).size() > 0);
    }
}
