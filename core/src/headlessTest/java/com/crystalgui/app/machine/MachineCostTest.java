package com.crystalgui.app.machine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.BeforeClass;
import org.junit.Test;

import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgui.app.machine.ui.MainPage;
import com.crystalgui.application.Application;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.ui.dom.UIElement;

/**
 * What the machine example costs on the wire and on the heap: an open, a quiet tick, a busy tick, an edit, a page
 * change. Each figure is printed as {@code [machine-cost] name: value} for the record; the ones that are rules are
 * asserted.
 */
public class MachineCostTest {

    private AppTestRig rig;

    @BeforeClass
    public static void server() {
        MachineExample.registerServer();
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
    }

    private static void report(String name, Object value) {
        System.out.println("[machine-cost] " + name + ": " + value);
    }

    private CgNetTestRig.Client net(int client) {
        return rig.client(client).net();
    }

    private long down(int client) {
        return net(client).bytesReceived();
    }

    private long up(int client) {
        return net(client).bytesSent();
    }

    private Application open(int client) {
        rig.client(client).open(MachineExample.KIND, "");
        int rounds = 0;
        while (rig.client(client).running(MachineExample.KIND).isEmpty() && rounds < 40) {
            rig.tick(1);
            rounds++;
        }
        report("open, rounds until it runs", rounds);
        return rig.client(client).running(MachineExample.KIND).get(0);
    }

    private static long allocated() {
        return ((com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean()).getCurrentThreadAllocatedBytes();
    }

    @Test
    public void whatItCosts() {
        Machine m = MachineExample.machine();
        m.running = false;
        rig = AppTestRig.of(2, MachineExample.KIND);
        rig.tick(2000);
        long idle = allocated();
        for (int i = 0; i < 100; i++) rig.tick(1);
        // THE RIG'S OWN COST, taken away below: what else this JVM's tests left running ticks in it too
        long rigAlone = (allocated() - idle) / 100;
        report("the rig alone, nothing open: bytes allocated a tick", rigAlone);

        long d0 = down(0), u0 = up(0);
        Application a = open(0);
        rig.tick(10);
        report("open, a viewer: bytes down", down(0) - d0);
        report("open, a viewer: bytes up", up(0) - u0);
        Application b = open(1);
        rig.tick(10);

        // A QUIET TICK: nothing changed anywhere, measured once the JIT has compiled the tick
        for (int i = 0; i < 2000; i++) rig.tick(1);
        long qd = down(0) + down(1), qu = up(0) + up(1);
        long before = allocated();
        for (int i = 0; i < 100; i++) rig.tick(1);
        long perTick = (allocated() - before) / 100;
        long quietDown = down(0) + down(1) - qd, quietUp = up(0) + up(1) - qu;
        report("a quiet tick, both viewers: bytes down over 100 ticks", quietDown);
        report("a quiet tick, both viewers: bytes up over 100 ticks", quietUp);
        report("a quiet tick: bytes allocated a tick above the rig's own, server and both clients", perTick - rigAlone);
        // under an object: what is left of the measure's own noise, never a box or a copy a tick
        assertTrue("a quiet tick allocates nothing: " + (perTick - rigAlone) + " B a tick", perTick - rigAlone < 64);
        assertEquals("a quiet tick sends nothing down", 0, quietDown);
        assertEquals("a quiet tick sends nothing up", 0, quietUp);

        // A PAGE CHANGE: the pages are the client's
        MainPage main = (MainPage) find(rig.client(0).documentOf(a).getElementsByClassName("machine-main"));
        long pd = down(0), pu = up(0);
        rig.client(0).run(a, () -> rig.client(0).context(a).nav().push("engine"));
        rig.tick(10);
        report("a page change: bytes up", up(0) - pu);
        report("a page change: bytes down", down(0) - pd);
        assertEquals("a page change sends nothing", 0, up(0) - pu);
        assertEquals(0, down(0) - pd);
        rig.client(0).run(a, () -> rig.client(0).context(a).nav().back());
        rig.tick(4);

        // A BUSY TICK: the machine running, its progress moving each tick
        m.running = true;
        rig.tick(4);
        long bd = down(0);
        long t0 = System.nanoTime();
        for (int i = 0; i < 100; i++) {
            m.tick();
            rig.tick(1);
        }
        long busyNanos = (System.nanoTime() - t0) / 100;
        report("a busy tick: bytes a player", (down(0) - bd) / 100);
        report("a busy tick, 2 viewers: server and clients, microseconds", busyNanos / 1000);
        m.running = false;
        rig.tick(4);

        // AN ACTION: the power switch, edited on one client
        long ad = down(0), au = up(0);
        boolean was = m.running;
        rig.client(0).run(a, () -> main.power.setChecked(!was));
        int rounds = 0;
        while (m.running == was && rounds < 40) {
            rig.tick(1);
            rounds++;
        }
        rig.tick(4);
        report("an action (the power switch): rounds until the server has it", rounds);
        report("an action: bytes up", up(0) - au);
        report("an action: bytes down", down(0) - ad);
        assertTrue("the edit reached the server", m.running != was);
        m.running = false;

        // A WARM OPEN: hidden, then shown, current within a few ticks of the show
        rig.client(1).hide(b);
        rig.tick(10);
        m.label = "warm " + System.nanoTime() % 1000;
        MachineExample.TYPE.touch(m);
        rig.tick(4);
        rig.client(1).show(b);
        int warm = 0;
        MainPage other = (MainPage) find(rig.client(1).documentOf(b).getElementsByClassName("machine-main"));
        while (!other.status.getText().startsWith(m.label) && warm < 40) {
            rig.tick(1);
            warm++;
        }
        report("a warm open: ticks until its state is current", warm);
        assertTrue("shown again, it shows what changed while hidden", other.status.getText().startsWith(m.label));
    }

    @Test
    public void heapAnOpenUi() {
        int viewers = 12;
        rig = AppTestRig.of(viewers, MachineExample.KIND);
        rig.tick(10);
        MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
        settle(memory);
        long before = memory.getHeapMemoryUsage().getUsed();
        List<Application> open = new ArrayList<>();
        for (int i = 0; i < viewers; i++) {
            rig.client(i).open(MachineExample.KIND, "");
        }
        rig.tick(20);
        for (int i = 0; i < viewers; i++) open.addAll(rig.client(i).running(MachineExample.KIND));
        settle(memory);
        long after = memory.getHeapMemoryUsage().getUsed();
        assertEquals(viewers, open.size());
        report("heap an open UI, server and client together, KB", (after - before) / viewers / 1024);
    }

    private static void settle(MemoryMXBean memory) {
        for (int i = 0; i < 3; i++) {
            memory.gc();
            try {
                Thread.sleep(50);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static UIElement find(List<UIElement> found) {
        assertTrue(!found.isEmpty());
        return found.get(0);
    }
}
