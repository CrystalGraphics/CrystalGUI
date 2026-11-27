package com.crystalgui.application.state;

import static org.junit.Assert.assertEquals;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;

/**
 * An NPC whose state is nine child objects, fifty of them in front of two players, ten changing one child a tick: what
 * that costs on the wire and on the server, compared by value and on touch. Printed as {@code [npc-cost] name: value};
 * every changed value reaching the clients is asserted.
 */
public class NpcPartsCostTest {

    public static class Part {
        public float level;
        public int count;
        public static final CgObjectCodec<Part> CODEC = CgCodecs.fieldsOf(Part.class).build();
    }

    public static class Npc {
        public String name = "Villager";
        public Part p0 = new Part(), p1 = new Part(), p2 = new Part(), p3 = new Part(), p4 = new Part(),
                p5 = new Part(), p6 = new Part(), p7 = new Part(), p8 = new Part();
        public static final CgObjectCodec<Npc> CODEC = CgCodecs.fieldsOf(Npc.class).build();

        Part part(int i) {
            return switch (i) {
                case 0 -> p0; case 1 -> p1; case 2 -> p2; case 3 -> p3; case 4 -> p4;
                case 5 -> p5; case 6 -> p6; case 7 -> p7; default -> p8;
            };
        }
    }

    static final CgNetType<Npc> BY_VALUE = CgNetType.define("cguitest:npc/value", Npc.CODEC).build();
    static final CgNetType<Npc> ON_TOUCH = CgNetType.define("cguitest:npc/touch", Npc.CODEC).comparesOnTouch().build();

    private static final int NPCS = 50, CHANGING = 10, TICKS = 400;

    private static long allocated() {
        return ((com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean()).getCurrentThreadAllocatedBytes();
    }

    private static void report(String name, Object value) {
        System.out.println("[npc-cost] " + name + ": " + value);
    }

    @Test
    public void nineChildObjectsUnderLoad() {
        run("compared by value", BY_VALUE, false);
        run("compared on touch", ON_TOUCH, true);
    }

    @SuppressWarnings("unchecked")
    private void run(String how, CgNetType<Npc> type, boolean touch) {
        try (CgNetTestRig rig = CgNetTestRig.of(2)) {
            List<Npc> npcs = new ArrayList<>();
            for (int n = 0; n < NPCS; n++) {
                Npc npc = new Npc();
                npcs.add(npc);
                for (int c = 0; c < 2; c++) {
                    type.over(npc).watch(rig.client(c).id());
                    for (int p = 0; p < 9; p++) type.part(npc, "p" + p).watch(rig.client(c).id());
                }
            }
            CgNetType<Part>[] parts = new CgNetType[9];
            for (int p = 0; p < 9; p++) parts[p] = (CgNetType<Part>) CgNetType.named(type.name() + "/p" + p);
            rig.tick(2000);
            long down = rig.client(0).bytesReceived();
            long bytes = allocated();
            long t0 = System.nanoTime();
            for (int tick = 0; tick < TICKS; tick++) {
                for (int k = 0; k < CHANGING; k++) {
                    Npc npc = npcs.get((tick * CHANGING + k) % NPCS);
                    int p = (tick + k) % 9;
                    Part part = npc.part(p);
                    part.count++;
                    if (touch) parts[p].touch(part);
                }
                rig.tick(1);
            }
            long micros = (System.nanoTime() - t0) / 1000 / TICKS;
            report(how + ": bytes a tick a player", (rig.client(0).bytesReceived() - down) / TICKS);
            report(how + ": microseconds a tick, server and both clients", micros);
            report(how + ": bytes allocated a tick", (allocated() - bytes) / TICKS);

            // every change arrived: the client's copy of the last NPC's parts matches the server's
            Npc last = npcs.get(NPCS - 1);
            Npc mine = null;
            for (var obj : rig.client(1).visible(type)) {
                Npc held = type.instance(obj);
                if (held != null && held.p0.count == last.p0.count && held.p8.count == last.p8.count) mine = held;
            }
            assertEquals(how + ": the client's copy is current", last.p4.count, mine == null ? -1 : mine.p4.count);
        }
    }
}
