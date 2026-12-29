package com.crystalgui.workbench.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.dock.layout.DockPanelRef;

/** A workbench tab over a server's state: opened through the server, kept across a reconnect, dropped when refused. */
public class ServerPanelsTest extends UiDocumentTestBase {

    public static class Furnace {
        public String name = "";
        public int fuel;
        public static final CgObjectCodec<Furnace> CODEC = CgCodecs.fieldsOf(Furnace.class).build();
    }

    static final CgNetType<Furnace> FURNACE = CgNetType.define("test:panels/furnace", Furnace.CODEC).build();
    static final StateKey<Furnace> STATE = StateKey.of(FURNACE);
    static final ApplicationKind KIND = ApplicationKind.define("test:panels").state(STATE).content(app -> new UIElement()).build();
    /** The server's furnaces, by key: a key not here is refused. */
    static final Map<String, Furnace> FURNACES = new ConcurrentHashMap<>();
    static final UIText[] SHOWN = new UIText[1];
    static final ServerPanel<Furnace> PANEL = ServerPanel.of(KIND, STATE, "Furnace", furnace -> {
        UIText text = new UIText("");
        text.bind(UIText.TEXT, furnace.value(f -> f.name + " " + f.fuel));
        SHOWN[0] = text;
        return text;
    });

    static {
        KIND.onAsk(ask -> {
            Furnace f = FURNACES.get(ask.route());
            if (f == null) ask.refuse("test.panels.gone");
            else ask.open().on(STATE, f).show();
        });
    }

    private AppTestRig rig;
    private Workbench workbench;
    private ServerPanels panels;

    @Before
    public void openWorkbench() {
        Furnace a = new Furnace();
        a.name = "north";
        a.fuel = 3;
        FURNACES.put("north", a);
        rig = AppTestRig.of(1, KIND);
        rig.tick(4);
        workbench = new Workbench(WorkspaceClient.of(rig.client(0).net().connection()).project("panels"));
        UIElement root = new UIElement().layout(l -> l.width(1200).height(800));
        root.append(workbench);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        frame();
        panels = workbench.serverPanels().runtime(rig.client(0).runtime());
        panels.register(PANEL);
    }

    @After
    public void closeRig() {
        rig.close();
        FURNACES.clear();
    }

    private void settle() {
        for (int i = 0; i < 6; i++) {
            rig.tick(1);
            frame();
        }
    }

    private boolean tabShown(String key) {
        for (DockPanelRef ref : workbench.dock().allPanels()) {
            if (ref.typeId().equals(PANEL.id()) && key.equals(ref.state(ServerPanels.KEY, ""))) return true;
        }
        return false;
    }

    @Test
    public void aTabIsFilledFromTheServer() {
        panels.open(PANEL, "north");
        assertFalse("loading until the server answers", panels.isLive(PANEL, "north"));
        settle();
        assertTrue(panels.isLive(PANEL, "north"));
        assertEquals("north 3", SHOWN[0].getText());
        FURNACES.get("north").fuel = 9;
        settle();
        assertEquals("its state follows the server's", "north 9", SHOWN[0].getText());
    }

    @Test
    public void aReconnectAsksForTheTabAgainByItsKey() {
        panels.open(PANEL, "north");
        settle();
        assertTrue(panels.isLive(PANEL, "north"));
        rig.client(0).net().disconnect();
        settle();
        assertTrue("kept across the loss", tabShown("north"));
        assertFalse("loading while there is no server", panels.isLive(PANEL, "north"));
        FURNACES.get("north").fuel = 5;
        rig.client(0).net().connect();
        settle();
        settle();
        assertTrue("asked again by its key", panels.isLive(PANEL, "north"));
        assertEquals("north 5", SHOWN[0].getText());
    }

    @Test
    public void aRefusalDropsTheTab() {
        panels.open(PANEL, "mined");
        settle();
        assertFalse("a tab that can never be filled goes", tabShown("mined"));
    }
}
