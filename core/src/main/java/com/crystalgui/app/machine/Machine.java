package com.crystalgui.app.machine;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;

/**
 * The machine the server owns: switched on or off, run at a throughput the player sets, working through cycles, with
 * an {@link Engine} and an inventory. It imports nothing of a UI, and nothing of a viewer: its codec is what crosses.
 *
 * <pre>{@code
 * Machine machine = new Machine();
 * CgEngineLifecycle.onServerTick(machine::tick);
 * }</pre>
 */
public final class Machine {

    static final float CYCLE_SPEED = 0.02f;
    private static final String[] ITEMS = {"Iron Ingot", "Copper Wire", "Redstone", "Quartz", "Glass Pane", "Coal", "Gear", "Piston"};

    public boolean running;
    /** 0..1, what the player asked for. */
    public float throughput = 0.5f;
    public String label = "Machine 01";
    /** 0..1 through the current cycle. */
    public float progress;
    public int cycles;
    public final Engine engine = new Engine();
    public final List<Slot> slots = new ArrayList<>();
    /** What it has done, oldest first: too long to send, so viewers see a window of it. */
    final transient List<Line> log = new ArrayList<>();
    transient long logVersion;

    // ITS ENGINE CROSSES AS THREE KEYS, not as a part: a part is sent once the server watches it for a viewer
    public static final CgObjectCodec<Machine> CODEC = CgCodecs.fieldsOf(Machine.class).skip("engine")
            .into("slots", CgCodecs.keyedListOf(Slot.CODEC, s -> s.index), m -> m.slots)
            .field("load", CgCodecs.FLOAT, CgObjectCodec.readsFloat(m -> m.engine.load), (m, v) -> m.engine.load = v)
            .field("temperature", CgCodecs.FLOAT, CgObjectCodec.readsFloat(m -> m.engine.temperature), (m, v) -> m.engine.temperature = v)
            .field("stalled", CgCodecs.BOOL, m -> m.engine.stalled, (m, v) -> m.engine.stalled = v)
            .range("throughput", 0, 1).range("load", 0, 1)
            .readOnly("label").readOnly("progress").readOnly("cycles").readOnly("slots").readOnly("temperature").readOnly("stalled")
            .build();

    public Machine() {
        for (int i = 0; i < 200; i++) slots.add(Slot.of(i, ITEMS[i % ITEMS.length], 1 + (i * 7) % 64));
        append("machine assembled");
    }

    /** Writes a line to its log. */
    public void append(String text) {
        log.add(Line.of(log.size(), text));
        logVersion++;
    }

    /** How many lines its log holds. */
    public int logSize() {
        return log.size();
    }

    /** Empties slot {@code index}, keeping its place; false when it is empty or nobody's. */
    public boolean take(int index) {
        if (index < 0 || index >= slots.size()) return false;
        Slot slot = slots.get(index);
        if (slot.count == 0) return false;
        slots.set(index, Slot.of(index, slot.item, 0));
        append("took " + slot.count + " x " + slot.item + " from slot " + index);
        return true;
    }

    /** Abandons the current cycle. */
    public void purge() {
        if (progress == 0f) return;
        progress = 0f;
        append("purged");
    }

    /** One world tick: its engine always, its cycle while running and the engine turns. */
    public void tick() {
        engine.tick(running);
        if (!running) return;
        if (engine.stalled) {
            running = false;
            append("the engine stalled; stopped");
            return;
        }
        progress += CYCLE_SPEED * (0.25f + throughput) * engine.output();
        if (progress >= 1f) {
            progress = 0f;
            cycles++;
            append("cycle " + cycles + " done");
        }
    }

    /** One inventory slot; its index is its identity and stays when it empties. */
    public static final class Slot {
        public int index;
        public String item = "";
        public int count;
        public static final CgObjectCodec<Slot> CODEC = CgCodecs.fieldsOf(Slot.class).build();

        static Slot of(int index, String item, int count) {
            Slot s = new Slot();
            s.index = index;
            s.item = item;
            s.count = count;
            return s;
        }
    }

    /** One line of its log, numbered from the first. */
    public static final class Line {
        public int index;
        public String text = "";
        public static final CgObjectCodec<Line> CODEC = CgCodecs.fieldsOf(Line.class).build();

        static Line of(int index, String text) {
            Line l = new Line();
            l.index = index;
            l.text = text;
            return l;
        }
    }
}
