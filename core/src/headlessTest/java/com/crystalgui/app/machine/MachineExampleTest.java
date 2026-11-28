package com.crystalgui.app.machine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgui.app.machine.ui.EnginePage;
import com.crystalgui.app.machine.ui.MainPage;
import com.crystalgui.app.machine.ui.StreamsPage;
import com.crystalgui.application.Application;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** The machine example on two clients of one server: opened through the server, edited, asked each way, scrolled. */
public class MachineExampleTest {

    private AppTestRig rig;

    @Before
    public void setUp() {
        rig = AppTestRig.of(2, MachineExample.KIND);
    }

    @After
    public void tearDown() {
        rig.close();
    }

    private Application open(int client, String page) {
        rig.client(client).open(MachineExample.KIND, page);
        rig.tick(10);
        List<Application> running = rig.client(client).running(MachineExample.KIND);
        assertEquals("opened through the server", 1, running.size());
        return running.get(0);
    }

    @SuppressWarnings("unchecked")
    private <P extends UIElement> P page(int client, Application app, String cls) {
        UIDocument doc = rig.client(client).documentOf(app);
        List<UIElement> found = doc.getElementsByClassName(cls);
        assertFalse("no " + cls + " shown", found.isEmpty());
        return (P) found.get(0);
    }

    private static String text(UIText t) {
        return t.getText();
    }

    @Test
    public void itsLoadingViewGoesOnceItsStatesArrive() {
        Application app = open(0, "");
        rig.tick(10);
        assertFalse("the machine and its log window arrived", rig.client(0).loading(app));
    }

    @Test
    public void aLauncherLaunchAsksTheServer() {
        Application[] launched = {null};
        rig.client(0).runtime().applications().launchLater(MachineExample.KIND, null).then(app -> launched[0] = app);
        rig.tick(10);
        assertNotNull("the server opened it, and the launch heard", launched[0]);
        assertFalse("its states arrived", rig.client(0).loading(launched[0]));
    }

    @Test
    public void itsSettingsAreEditedWhereTheyAreShown() {
        Application app = open(0, "");
        MainPage main = page(0, app, "machine-main");
        assertTrue(text(main.status), text(main.status).startsWith(MachineExample.MACHINE.label));
        boolean was = MachineExample.MACHINE.running;
        rig.client(0).run(app, () -> main.power.setChecked(!was));
        rig.tick(6);
        assertEquals("the switch reached the server", !was, MachineExample.MACHINE.running);

        rig.client(0).run(app, () -> rig.client(0).context(app).nav().push("engine"));
        rig.tick(4);
        EnginePage engine = page(0, app, "machine-engine");
        rig.client(0).run(app, () -> engine.load.setValue(0.9f));
        rig.tick(6);
        assertEquals("the engine's load, key by key", 0.9f, MachineExample.MACHINE.engine.load, 1e-4);
    }

    @Test
    public void aSlotTakenIsSentAsThatSlot() {
        Application app = open(0, "");
        MainPage main = page(0, app, "machine-main");
        assertEquals(200, main.slotRows.size());
        int slot = 7;
        MachineExample.MACHINE.take(slot);
        MachineExample.TYPE.touch(MachineExample.MACHINE);
        rig.tick(6);
        assertEquals(0, main.slotRows.get(slot).count);
    }

    @Test
    public void itAsksTheServerEachWay() {
        Application a = open(0, "");
        Application b = open(1, "");
        MainPage ma = page(0, a, "machine-main");
        MainPage mb = page(1, b, "machine-main");

        rig.client(0).run(a, () -> ma.stats.onPressed.emit());
        rig.tick(6);
        assertTrue("a typed call answers", text(ma.result).startsWith("stats: "));

        rig.client(0).run(a, () -> ma.announce.onPressed.emit());
        rig.tick(6);
        assertEquals("an event reaches every viewer", "heard: hello from a viewer", text(mb.result));

        rig.client(1).run(b, () -> mb.summary.onPressed.emit());
        rig.tick(6);
        assertTrue("a call by name answers: " + text(mb.result), text(mb.result).startsWith("summary: "));

        rig.client(0).run(a, () -> ma.blank.onPressed.emit());
        rig.tick(6);
        assertEquals("a blank name is refused, with its reason", "refused: " + MachineExample.BLANK, text(ma.result));

        rig.client(0).run(a, () -> {
            ma.name.setText("Furnace 12");
            ma.rename.onPressed.emit();
        });
        rig.tick(8);
        assertEquals("renamed: Furnace 12", text(ma.result));
        assertTrue("every viewer's status follows", text(mb.status).startsWith("Furnace 12"));
    }

    @Test
    public void itsLogIsSeenAWindowAtATime() {
        for (int i = 0; i < 2_000; i++) MachineExample.MACHINE.append("line " + i);
        Application app = open(0, "streams");
        StreamsPage streams = page(0, app, "machine-streams");
        rig.client(0).run(app, () -> streams.rows.showing(1_500, 1_520));
        rig.tick(8);
        assertEquals(MachineExample.MACHINE.logSize(), streams.rows.total());
        assertNotNull(streams.rows.model().get(1_510));
        assertEquals("not asked for", null, streams.rows.model().get(100));
    }

    @Test
    public void theSwitchShowsTheServersValue() {
        Application app = open(0, "");
        MainPage main = page(0, app, "machine-main");
        MachineExample.MACHINE.running = !MachineExample.MACHINE.running;
        rig.tick(6);
        assertEquals(MachineExample.MACHINE.running, main.power.isChecked());
    }
}
