package com.crystalgui.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.CgMenus;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.item.CgItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * One container open for one player, on the server: its storages, and the rules only the server answers. Given to the
 * open's {@code container(c -> ...)}; the session opens it with its application and closes it with it.
 *
 * <pre>{@code
 * Grinder.APP.open(player).on(Grinder.STATE, grinder.state)
 *         .container(c -> c.storage("input", grinder.input()).storage("output", grinder.output())
 *                 .refuse((slot, stack) -> grinder.jammed()))         // the server's say, past the type's rules
 *         .show();
 * }</pre>
 *
 * <ul>
 *   <li>Every group but the player's needs a storage; the player's is the player's own inventory. A group sized
 *       {@link ContainerType#AT_OPEN} needs {@link #count} too.</li>
 *   <li>A paged group is a {@link CgItemStorage#window}: move its start and the game sends the page.</li>
 *   <li>What a screen used to read from data slots is a field of the application's state; its buttons are
 *       commands. Whether it stays open is the open's {@code stillValid}, its close the session's {@code onClosed}.</li>
 *   <li>Server thread. The carried stack goes back to the player however it closes.</li>
 * </ul>
 */
public final class ServerContainer extends ContainerLogic {

    /** A server-only refusal: true refuses {@code stack} in menu slot {@code slot}. */
    @FunctionalInterface
    public interface Refusal {
        boolean refuses(int slot, CgItemStack stack);
    }

    /** A click before the game runs it; false refuses it. */
    @FunctionalInterface
    public interface ClickFilter {
        boolean allows(int slot, int button, ClickType type);
    }

    private final ContainerType type;
    private final Object player;
    private final Map<String, CgItemStorage> bound = new HashMap<>();
    private final Map<String, Integer> counts = new HashMap<>();
    private final List<Refusal> refusals = new ArrayList<>();
    private ClickFilter clicks = (slot, button, kind) -> true;
    /** The session's: whether it stays open, and what its close tells. */
    BooleanSupplier valid = () -> true;
    final List<Runnable> closers = new ArrayList<>();
    private boolean shown, open;
    int menuId = -1;

    ServerContainer(ContainerType type, Object player) {
        this.type = type;
        this.player = Objects.requireNonNull(player, "player");
    }

    public ContainerType type() {
        return type;
    }

    /** Group {@code group}'s slots over {@code storage}, from its first slot. */
    public ServerContainer storage(String group, CgItemStorage storage) {
        if (group.equals(ContainerType.PLAYER)) throw new IllegalArgumentException("the player's group is the player's inventory");
        bound.put(group, Objects.requireNonNull(storage, "storage"));
        return this;
    }

    /** The count of the group sized {@link ContainerType#AT_OPEN}. */
    public ServerContainer count(String group, int count) {
        if (count < 0) throw new IllegalArgumentException("count " + count);
        counts.put(group, count);
        return this;
    }

    /** A rule the server alone answers, refusing what the type's rules accept. */
    public ServerContainer refuse(Refusal refusal) {
        refusals.add(refusal);
        return this;
    }

    /** Sees every click first. */
    public ServerContainer onClick(ClickFilter filter) {
        this.clicks = Objects.requireNonNull(filter);
        return this;
    }

    /** Opens it for the player, titled {@code title}: the session's. False where this version cannot. Once. */
    boolean show(String title) {
        if (shown) throw new IllegalStateException(type.id() + " shown twice");
        shown = true;
        int[] sizes = new int[type.groups().size()];
        for (int g = 0; g < sizes.length; g++) {
            ContainerType.Group group = type.groups().get(g);
            Integer given = counts.get(group.name());
            sizes[g] = group.count() != ContainerType.AT_OPEN ? group.count() : given != null ? given : -1;
            if (sizes[g] < 0) throw new IllegalStateException(type.id() + ": group " + group.name() + " is sized at open and was given no count");
            if (!group.name().equals(ContainerType.PLAYER)) {
                CgItemStorage storage = bound.get(group.name());
                if (storage == null) throw new IllegalStateException(type.id() + ": group " + group.name() + " has no storage");
                if (storage.size() < sizes[g]) throw new IllegalStateException(type.id() + ": group " + group.name() + " has " + sizes[g] + " slots over a storage of " + storage.size());
            }
        }
        bind(type.layout(sizes), group -> group.name().equals(ContainerType.PLAYER) ? CgItemStorage.of(player) : bound.get(group.name()));
        open = CgMenus.open(player, type.id(), title, this, ContainerType.encode(sizes));
        return open;
    }

    /** Closes its menu for the player: the session's, as it ends. Nothing once closed. */
    void close() {
        if (open) CgMenus.close(player, menuId);
    }

    /** Where its groups are; null before it opens. */
    public ContainerType.Layout layout() {
        return layout;
    }

    public boolean isOpen() {
        return open;
    }

    /** The game's id of its menu, once open; -1 before. */
    public int menuId() {
        return menuId;
    }

    @Override
    public boolean accepts(int slot, CgItemStack stack) {
        if (!super.accepts(slot, stack)) return false;
        for (Refusal refusal : refusals) if (refusal.refuses(slot, stack)) return false;
        return true;
    }

    @Override
    public boolean click(int slot, int button, ClickType kind) {
        return clicks.allows(slot, button, kind);
    }

    @Override
    public boolean button(int id) {
        return false;
    }

    @Override
    public boolean stillValid() {
        return valid.getAsBoolean();
    }

    @Override
    public void opened(int menuId) {
        this.menuId = menuId;
    }

    @Override
    public void closed() {
        open = false;
        for (Runnable closer : List.copyOf(closers)) closer.run();
    }

    @Override
    public int data(int i) {
        return 0;
    }
}
