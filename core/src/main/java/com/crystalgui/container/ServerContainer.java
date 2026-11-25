package com.crystalgui.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgraphics.mc.container.CgMenus;
import com.crystalgraphics.mc.container.ClickType;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgui.net.window.Networked;
import com.crystalgui.net.window.Presentation;
import com.crystalgui.net.window.ServerWindow;
import com.crystalgui.net.window.ServerWindows;
import com.crystalgui.net.window.UiType;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

import javax.annotation.Nullable;

/**
 * One container open for one player, on the server: its storages, and the rules only the server answers. Made by
 * {@link ContainerType#open}, shown by {@link #show}; from then the game runs it as any menu, asking it each rule.
 *
 * <pre>{@code
 * ServerContainer open = GRINDER.open(serverPlayer)
 *         .storage("input", grinder.input())
 *         .storage("output", grinder.output())
 *         .data("progress", grinder::progress)
 *         .onButton(0, grinder::toggle)                          // a screen's Action.Button(0)
 *         .refuse((slot, stack) -> grinder.jammed())             // the server's say, past the type's rules
 *         .stillValid(() -> grinder.near(serverPlayer))
 *         .onClose(grinder::stopWatching);
 * open.show("Grinder");
 * }</pre>
 *
 * With a networked window in its screen, beside the slots: the author's buttons and values, the server deciding.
 *
 * <pre>{@code
 * ARCHIVE.open(serverPlayer)
 *         .storage("page", page)
 *         .window(PagePanel.TYPE, archive)                       // io.on, project, stream: see Networked
 *         .show("Archive");
 * }</pre>
 *
 * <ul>
 *   <li>Every group but the player's needs a storage; the player's is the player's own inventory. A group sized
 *       {@link ContainerType#AT_OPEN} needs {@link #count} too.</li>
 *   <li>A paged group is a {@link CgItemStorage#window}: move its start and the game sends the page.</li>
 *   <li>Server thread. The carried stack goes back to the player however it closes, before {@link #onClose} runs.</li>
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
    private final Map<String, IntSupplier> data = new HashMap<>();
    private final Map<Integer, Runnable> buttons = new HashMap<>();
    private final List<Refusal> refusals = new ArrayList<>();
    private final List<Runnable> closers = new ArrayList<>();
    private BooleanSupplier valid = () -> true;
    private ClickFilter clicks = (slot, button, kind) -> true;
    private boolean shown, open;
    private int menuId = -1;
    @Nullable
    private IntFunction<ServerWindow<?>> windowOpener;
    @Nullable
    private ServerWindow<?> window;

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

    /** Data slot {@code name}'s value, read each tick and synced. */
    public ServerContainer data(String name, IntSupplier value) {
        if (!type.data().contains(name)) throw new IllegalArgumentException(type.id() + " declares no data " + name);
        data.put(name, value);
        return this;
    }

    /** What button {@code id} does: a screen's {@code Action.Button}, the game's {@code clickMenuButton}. */
    public ServerContainer onButton(int id, Runnable action) {
        buttons.put(id, action);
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

    /**
     * A networked window over {@code model} in the container's screen ({@code ContainerView.windowIn}): opened with it,
     * closed with it. Needs CrystalGUI's connection to the player; none opens without one.
     */
    public <P extends UIElement & Networked<M>, M> ServerContainer window(UiType<P, M> panel, @Nullable M model) {
        Objects.requireNonNull(panel, "panel");
        windowOpener = id -> {
            CgProtocolConnection<Object> connection = CgNetwork.forPlayer(player);
            return connection == null ? null : ServerWindows.of(connection).open(panel, model, Presentation.container(id));
        };
        return this;
    }

    /** Its networked window while open; null for none. */
    @Nullable
    public ServerWindow<?> window() {
        return window;
    }

    /** Whether it may stay open, asked each tick; false closes it. */
    public ServerContainer stillValid(BooleanSupplier rule) {
        this.valid = Objects.requireNonNull(rule);
        return this;
    }

    public ServerContainer onClose(Runnable action) {
        closers.add(action);
        return this;
    }

    /**
     * Opens it for the player, titled {@code title}. False when this version cannot open it (no host, or one with no
     * opener yet). Once.
     */
    public boolean show(String title) {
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
        if (open && windowOpener != null && menuId >= 0) window = windowOpener.apply(menuId);
        return open;
    }

    /** Where its groups are; null before {@link #show}. */
    public ContainerType.Layout layout() {
        return layout;
    }

    public boolean isOpen() {
        return open;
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
        Runnable action = buttons.get(id);
        if (action == null) return false;
        action.run();
        return true;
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
        if (window != null) window.close("its container closed");
        window = null;
        for (Runnable closer : closers) closer.run();
    }

    @Override
    public int data(int i) {
        IntSupplier value = data.get(type.data().get(i));
        return value == null ? 0 : value.getAsInt();
    }
}
