package com.crystalgui.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.CgMenus;
import com.crystalgraphics.mc.item.CgItemStack;

import javax.annotation.Nullable;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/**
 * A container a mod builds: its slots in named groups and the rules for each, registered once and opened by the server
 * for a player as a real menu of the game, so the server decides every move and every mod that works with menus works
 * with it. What a slot means is the mod's; CrystalGUI only keeps the rules it is given.
 *
 * <pre>{@code
 * public static final ContainerType GRINDER = ContainerType.builder("mymod:grinder")
 *         .group("input", 1).accepts(stack -> Grinding.has(stack))
 *         .group("output", 1).accepts(ContainerType.NOTHING)
 *         .playerInventory()
 *         .data("progress")
 *         .screen("mymod:screens/grinder")
 *         .register();                                   // at mod construction, both sides
 *
 * // the server, when the player uses the block
 * GRINDER.open(serverPlayer)
 *         .storage("input", grinder.input()).storage("output", grinder.output())
 *         .data("progress", grinder::progress)
 *         .stillValid(() -> grinder.near(serverPlayer))
 *         .show("Grinder");
 * }</pre>
 *
 * A backpack: one group sized when it opens, and its own shift-click.
 *
 * <pre>{@code
 * ContainerType BACKPACK = ContainerType.builder("mymod:backpack")
 *         .group("pack", ContainerType.AT_OPEN)
 *         .playerInventory()
 *         .quickMove((layout, slot) -> layout.isIn(slot, "pack") ? layout.range("player", true) : layout.range("pack", false))
 *         .register();
 * BACKPACK.open(player).count("pack", bag.size()).storage("pack", bag.storage()).show("Backpack");
 * }</pre>
 *
 * <ul>
 *   <li>{@link Builder#register} at mod construction, in code both sides run: the game's registries close after it.</li>
 *   <li>The rules run on both sides: the client predicts with them as vanilla's client menus do. A rule only the server
 *       can answer is {@link ServerContainer#refuse}.</li>
 *   <li>The default shift-click: from any group but the player's, to the player's, filling from the end as vanilla's
 *       chest does; from the player's, to each other group in order. A group that {@link #NOTHING} is put in is never a
 *       target.</li>
 *   <li>A slot is found by name in a screen as {@code group:offset} ({@code input:0}).</li>
 * </ul>
 */
public final class ContainerType {

    /** A rule that takes nothing: an output slot. Never a shift-click's target. */
    public static final Predicate<CgItemStack> NOTHING = stack -> false;
    public static final Predicate<CgItemStack> ANYTHING = stack -> true;
    /** A group's count given when it opens ({@link ServerContainer#count}). One group of a type at most. */
    public static final int AT_OPEN = -1;
    /** The player's inventory group ({@link Builder#playerInventory}). */
    public static final String PLAYER = "player";

    private static final Map<String, ContainerType> REGISTERED = Collections.synchronizedMap(new LinkedHashMap<>());
    private static final List<Consumer<ContainerType>> WATCHERS = new CopyOnWriteArrayList<>();

    /** Where a shift-click sends a stack: {@code start, end, reverse} triples ({@link CgMenus.Logic#quickMove}). */
    @FunctionalInterface
    public interface QuickMove {
        int[] targets(Layout layout, int slot);
    }

    /** One group: its slots' rules. */
    public record Group(String name, int count, Predicate<CgItemStack> accepts, Predicate<CgItemStack> takes, int maxStack) {
    }

    private final String id;
    private final List<Group> groups;
    private final List<String> data;
    private final QuickMove quickMove;
    @Nullable
    private final String screen;

    private ContainerType(Builder b) {
        this.id = b.id;
        this.groups = Collections.unmodifiableList(new ArrayList<>(b.groups));
        this.data = Collections.unmodifiableList(new ArrayList<>(b.data));
        this.quickMove = b.quickMove != null ? b.quickMove : ContainerType::defaultQuickMove;
        this.screen = b.screen;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    /** The type registered as {@code id}; null for none. */
    @Nullable
    public static ContainerType get(String id) {
        return REGISTERED.get(id);
    }

    /**
     * Hands {@code watcher} every type registered so far, then each one registered after: how the client gives each type
     * with a {@link #screen} its screen, without this package naming one.
     */
    public static void watch(Consumer<ContainerType> watcher) {
        List<ContainerType> now;
        synchronized (REGISTERED) {
            WATCHERS.add(watcher);
            now = new ArrayList<>(REGISTERED.values());
        }
        for (ContainerType type : now) watcher.accept(type);
    }

    /** Every registered type, in registration order. */
    public static Collection<ContainerType> all() {
        synchronized (REGISTERED) {
            return Collections.unmodifiableList(new ArrayList<>(REGISTERED.values()));
        }
    }

    public String id() {
        return id;
    }

    public List<Group> groups() {
        return groups;
    }

    /** Its data slots' names, in order. */
    public List<String> data() {
        return data;
    }

    /** The screen document a client shows it with; null for the game's plain screen. */
    @Nullable
    public String screen() {
        return screen;
    }

    QuickMove quickMove() {
        return quickMove;
    }

    /** Begins opening it for {@code player} (the host's server player). Server thread. */
    public ServerContainer open(Object player) {
        return new ServerContainer(this, player);
    }

    /** Its layout for counts {@code counts}, one per group. */
    public Layout layout(int[] counts) {
        return new Layout(this, counts);
    }

    /**
     * Its layout in a menu of {@code size} slots: the group sized at open takes what the others leave. What a client
     * screen resolves slot names with. Null when {@code size} cannot be this type's.
     */
    @Nullable
    public Layout layout(int size) {
        int[] counts = new int[groups.size()];
        int fixed = 0, open = -1;
        for (int g = 0; g < groups.size(); g++) {
            int n = groups.get(g).count();
            if (n == AT_OPEN) open = g;
            else fixed += counts[g] = n;
        }
        if (open >= 0) {
            if (size < fixed) return null;
            counts[open] = size - fixed;
        } else if (size != fixed) {
            return null;
        }
        return new Layout(this, counts);
    }

    // From any group to the player's, from the end; from the player's to each other group, in order
    private static int[] defaultQuickMove(Layout layout, int slot) {
        Group from = layout.groupOf(slot);
        int player = layout.indexOf(PLAYER);
        List<int[]> out = new ArrayList<>();
        if (player >= 0 && from != layout.type.groups.get(player)) {
            out.add(new int[]{layout.start(player), layout.end(player), 1});
        } else {
            for (int g = 0; g < layout.type.groups.size(); g++) {
                Group to = layout.type.groups.get(g);
                if (to == from || to.accepts() == NOTHING || layout.count(g) == 0) continue;
                out.add(new int[]{layout.start(g), layout.end(g), 0});
            }
        }
        int[] flat = new int[out.size() * 3];
        for (int i = 0; i < out.size(); i++) System.arraycopy(out.get(i), 0, flat, i * 3, 3);
        return flat;
    }

    /** The counts an open carries to the client. */
    static byte[] encode(int[] counts) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(1);
            out.writeShort(counts.length);
            for (int n : counts) out.writeInt(n);
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    static int[] decode(byte[] spec) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(spec))) {
            int version = in.readByte();
            if (version != 1) throw new IllegalArgumentException("container spec version " + version);
            int[] counts = new int[in.readShort()];
            for (int i = 0; i < counts.length; i++) counts[i] = in.readInt();
            return counts;
        } catch (IOException truncated) {
            throw new IllegalArgumentException("truncated container spec", truncated);
        }
    }

    /** Where each group's slots are in a menu, for one set of counts. */
    public static final class Layout {

        final ContainerType type;
        private final int[] counts, starts;

        Layout(ContainerType type, int[] counts) {
            if (counts.length != type.groups.size()) throw new IllegalArgumentException(type.id + ": " + counts.length + " counts for " + type.groups.size() + " groups");
            this.type = type;
            this.counts = counts.clone();
            this.starts = new int[counts.length + 1];
            for (int g = 0; g < counts.length; g++) {
                if (counts[g] < 0) throw new IllegalArgumentException(type.id + ": group " + type.groups.get(g).name() + " has no count");
                starts[g + 1] = starts[g] + counts[g];
            }
        }

        public ContainerType type() {
            return type;
        }

        public int size() {
            return starts[counts.length];
        }

        /** Group {@code name}'s index; -1 for none. */
        public int indexOf(String name) {
            for (int g = 0; g < type.groups.size(); g++) if (type.groups.get(g).name().equals(name)) return g;
            return -1;
        }

        public int count(int group) {
            return counts[group];
        }

        public int start(int group) {
            return starts[group];
        }

        public int end(int group) {
            return starts[group + 1];
        }

        /** The group slot {@code slot} is in. */
        public Group groupOf(int slot) {
            return type.groups.get(groupIndexOf(slot));
        }

        int groupIndexOf(int slot) {
            if (slot < 0 || slot >= size()) throw new IndexOutOfBoundsException("slot " + slot + " of " + size());
            int g = 0;
            while (slot >= starts[g + 1]) g++;
            return g;
        }

        public boolean isIn(int slot, String group) {
            return groupOf(slot).name().equals(group);
        }

        /** The menu slot of {@code group:offset}; -1 for none. */
        public int slot(String group, int offset) {
            int g = indexOf(group);
            return g < 0 || offset < 0 || offset >= counts[g] ? -1 : starts[g] + offset;
        }

        /** Group {@code group}'s slots as one shift-click target. */
        public int[] range(String group, boolean reverse) {
            int g = indexOf(group);
            if (g < 0) throw new IllegalArgumentException("no group " + group + " in " + type.id);
            return new int[]{starts[g], starts[g + 1], reverse ? 1 : 0};
        }

        /** {@code slot}'s index in its group's storage: the player's are vanilla's order, main rows then hotbar. */
        int storageIndex(int slot) {
            int g = groupIndexOf(slot);
            int offset = slot - starts[g];
            if (!type.groups.get(g).name().equals(PLAYER)) return offset;
            return offset < 27 ? offset + 9 : offset - 27;
        }

        int[] counts() {
            return counts.clone();
        }
    }

    /** How a type is declared. */
    public static final class Builder {

        private final String id;
        private final List<Group> groups = new ArrayList<>();
        private final List<String> data = new ArrayList<>();
        @Nullable
        private QuickMove quickMove;
        @Nullable
        private String screen;

        private Builder(String id) {
            this.id = Objects.requireNonNull(id, "id");
        }

        /** A group of {@code count} slots ({@link #AT_OPEN} for a count given at open), taking anything. */
        public Builder group(String name, int count) {
            if (count < 0 && count != AT_OPEN) throw new IllegalArgumentException("count " + count);
            for (Group g : groups) if (g.name().equals(name)) throw new IllegalArgumentException(id + ": group " + name + " twice");
            if (count == AT_OPEN) for (Group g : groups) {
                if (g.count() == AT_OPEN) throw new IllegalArgumentException(id + ": two groups sized at open, " + g.name() + " and " + name);
            }
            groups.add(new Group(name, count, ANYTHING, ANYTHING, 64));
            return this;
        }

        /** What the last group's slots take. */
        public Builder accepts(Predicate<CgItemStack> rule) {
            return edit(g -> new Group(g.name(), g.count(), Objects.requireNonNull(rule), g.takes(), g.maxStack()));
        }

        /** What the player may take out of the last group's slots. */
        public Builder takes(Predicate<CgItemStack> rule) {
            return edit(g -> new Group(g.name(), g.count(), g.accepts(), Objects.requireNonNull(rule), g.maxStack()));
        }

        /** The most of one stack the last group's slots hold. */
        public Builder maxStack(int max) {
            if (max < 1) throw new IllegalArgumentException("maxStack " + max);
            return edit(g -> new Group(g.name(), g.count(), g.accepts(), g.takes(), max));
        }

        /** The player's 36 slots as group {@link #PLAYER}: its main rows, then its hotbar, as vanilla's menus have them. */
        public Builder playerInventory() {
            return group(PLAYER, 36);
        }

        /** An integer data slot, synced to the client as vanilla's are; its value is the server's ({@link ServerContainer#data}). */
        public Builder data(String name) {
            if (data.contains(name)) throw new IllegalArgumentException(id + ": data " + name + " twice");
            data.add(name);
            return this;
        }

        /** Its own shift-click, in place of the default. */
        public Builder quickMove(QuickMove rule) {
            this.quickMove = Objects.requireNonNull(rule);
            return this;
        }

        /** The document a client shows it with ({@code mymod:screens/grinder}). */
        public Builder screen(String document) {
            this.screen = document;
            return this;
        }

        /** Registers it: a menu type of the game's, made on every side that runs this. Mod construction. */
        public ContainerType register() {
            if (groups.isEmpty()) throw new IllegalStateException(id + " has no slots");
            ContainerType type = new ContainerType(this);
            synchronized (REGISTERED) {
                if (REGISTERED.putIfAbsent(id, type) != null) throw new IllegalStateException("container type registered twice: " + id);
            }
            CgMenus.declare(id, (spec, inventory) -> new ClientContainer(type.layout(decode(spec)), inventory));
            for (Consumer<ContainerType> watcher : WATCHERS) watcher.accept(type);
            return type;
        }

        private Builder edit(UnaryOperator<Group> change) {
            if (groups.isEmpty()) throw new IllegalStateException(id + ": a rule before any group");
            groups.set(groups.size() - 1, change.apply(groups.get(groups.size() - 1)));
            return this;
        }
    }

    /** A client's copy: the player's own inventory, plain storage for the rest, which the server's sync fills. */
    static final class ClientContainer extends ContainerLogic {

        private final int[] data;

        ClientContainer(Layout layout, CgItemStorage playerInventory) {
            super(layout, group -> group.name().equals(PLAYER) ? playerInventory : null);
            this.data = new int[layout.type.data.size()];
        }

        @Override
        public int data(int i) {
            return data[i];
        }

        @Override
        public void data(int i, int value) {
            data[i] = value;
        }
    }
}
