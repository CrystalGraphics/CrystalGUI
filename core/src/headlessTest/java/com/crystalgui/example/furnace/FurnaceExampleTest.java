package com.crystalgui.example.furnace;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.UUID;

import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import com.crystalgui.application.Application;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.ui.dom.UIDocument;

/** The guide's furnace, as the guide says it runs: asked for by a client, edited, called, refused, remembered. */
public class FurnaceExampleTest {

    private AppTestRig rig;

    @BeforeClass
    public static void server() {
        FurnaceApp.registerServer();
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
        FurnaceApp.FURNACES.clear();
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) {
            FurnaceApp.tick();
            rig.tick(1);
        }
    }

    @Test
    public void theGuidesFurnaceRunsAsItSays() {
        rig = AppTestRig.of(1, FurnaceApp.KIND);
        rig.tick(10);
        UUID player = rig.client(0).id();

        rig.client(0).open(FurnaceApp.KIND, "");                  // the client asks; onAsk opens it
        ticks(8);
        Application app = rig.client(0).running(FurnaceApp.KIND).get(0);
        UIDocument doc = rig.client(0).documentOf(app);
        FurnacePage page = (FurnacePage) doc.getElementsByClassName("furnace").get(0);
        Furnace furnace = FurnaceApp.furnaceOf(player);

        rig.client(0).run(app, () -> page.lit.setChecked(true)); // an edit the server takes
        ticks(30);
        assertTrue(furnace.lit);
        assertTrue("a full burn smelted one", furnace.smelted >= 1);
        assertEquals("Furnace: " + furnace.smelted + " smelted", page.summary.getText());

        rig.client(0).run(app, () -> {
            page.name.setText("  ");
            page.rename.onPressed.emit();
        });
        ticks(6);
        assertEquals("Refused: cguiexample.furnace.blank", page.status.getText());
        assertTrue("enabled again at the answer", page.rename.isEnabled());

        rig.client(0).run(app, () -> {
            page.name.setText("Kiln");
            page.rename.onPressed.emit();
        });
        ticks(6);
        assertEquals("Renamed Kiln", page.status.getText());
        assertEquals("the server remembers the player's last name", "Kiln",
                FurnaceApp.MEMORY.of(player).get(FurnaceApp.LAST_LABEL));

        rig.client(0).run(app, () -> page.purge.onPressed.emit());
        ticks(6);
        assertFalse(furnace.lit);
        assertEquals(0f, furnace.burn, 0f);
    }
}
