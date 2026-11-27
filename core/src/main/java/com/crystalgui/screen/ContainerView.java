package com.crystalgui.screen;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.mc.container.Action;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.ContainerMirror;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIDocument;

import javax.annotation.Nullable;

/**
 * A document's view of the player's open container: the game's menu mirrored on the host's thread, each change
 * handed to the document as a delta, and the player's actions sent back through the game's own call. An application's
 * slots read it through {@code ContainerSlots}; a page that draws a menu its own way reads it directly.
 *
 * <pre>{@code
 * ContainerView view = ContainerView.of(panel);                        // while panel is in a document
 * view.onUpdate.connect(update -> {                                    // on the document
 *     if (update.closed()) return;
 *     for (int i : update.slots()) show(i, update.menu().slot(i).stack());   // only what changed
 * });
 * ContainerInteraction input = view.interaction();                     // vanilla's gestures: press, move, release, keys
 * slotElement.onMouseDown.subscribe((el, e) -> input.press(slotIndex, e.getButtonId(), shift), false, true);
 * }</pre>
 *
 * <ul>
 *   <li>{@link #onUpdate} fires on the document with a {@link ContainerMirror.Update}: the first one has every slot, the
 *       next only the slots, cursor or state that differ; {@code closed()} when the player has no menu. Nothing fires
 *       while nothing changed.</li>
 *   <li>The game is asked every 20 ms for its slots' hashes; only a slot whose hash moved is copied.</li>
 *   <li>{@link #act} may be called from any thread: it is made on the client thread against the menu last shown, so an
 *       action on a menu that has since closed is dropped by the game.</li>
 * </ul>
 */
public final class ContainerView {

    private static final long PERIOD_NANOS = 20_000_000L;

    /** Each change of the menu, on the document. */
    public final Signal.Value<ContainerMirror.Update> onUpdate = new Signal.Value<>();

    /** Where updates are handed; null while an owner-scoped view's owner is in no document. */
    @Nullable
    private volatile UIDocument document;
    private final ContainerInteraction interaction;
    @Nullable
    private volatile CgContainers.Menu menu;
    // The host thread's.
    private ContainerMirror mirror;
    /** The only menu type followed; null for all. */
    @Nullable
    private String menuType;
    // The host thread's: whether the last update handed on was a menu of ours.
    private boolean ours;
    private long readAt;
    private boolean readOnce;

    private ContainerView(@Nullable UIDocument document) {
        this.document = document;
        this.interaction = new ContainerInteraction(this::menu, this::mayPlace, click -> act(click), System::currentTimeMillis);
    }

    /**
     * Follows the player's open menu from any document while {@code owner} is in one: a window's, a HUD's. Polled each
     * host frame ({@link CgUiScreen#onHostFrame}) and no longer once {@code owner} leaves its document. On the document.
     *
     * <pre>{@code
     * ContainerView menu = ContainerView.of(hudPanel);
     * menu.onUpdate.connect(update -> showFuel(update.menu()));
     * }</pre>
     */
    public static ContainerView of(UIElement owner) {
        return of(owner, null);
    }

    /**
     * As {@link #of(UIElement)}, following only menus of {@code menuType}: another type's menu reads as none, a container
     * application's view while the game shows another's. Null follows every menu.
     */
    public static ContainerView of(UIElement owner, @Nullable String menuType) {
        ContainerView view = new ContainerView(null);
        view.menuType = menuType;
        owner.whileConnected(() -> {
            view.document = owner.document();
            Connection[] hook = new Connection[1];
            hook[0] = CgUiScreen.onHostFrame(() -> {
                // A closed application's document is released with its nodes still connected
                UIDocument polled = view.document;
                if (polled != null && polled.isReleased()) {
                    hook[0].disconnect();
                    view.document = null;
                    return;
                }
                view.poll();
            });
            return () -> {
                hook[0].disconnect();
                view.document = null;
            };
        });
        return view;
    }

    /**
     * A view of no open menu: {@code menuType}'s slots as vanilla lays them, holding sample stacks, which nothing acts
     * on. What the UI Builder's Library shows a container screen with.
     *
     * <pre>{@code
     * ContainerSlots slots = ContainerSlots.of(ContainerView.preview("minecraft:furnace")).bind(furnaceDocument);
     * }</pre>
     */
    public static ContainerView preview(String menuType) {
        ContainerView view = new ContainerView(null);
        view.menu = MenuSamples.of(menuType);
        return view;
    }

    /** The menu as the document last saw it; null with none. */
    @Nullable
    public CgContainers.Menu menu() {
        return menu;
    }

    /** This screen's mouse and key gestures, turned into actions on this view. On the document. */
    public ContainerInteraction interaction() {
        return interaction;
    }

    /** Sends {@code action} against the menu shown, through the game's own call. Any thread. */
    public void act(Action action) {
        CgContainers.Menu shown = menu;
        if (shown == null || shown.id() == MenuSamples.NO_WINDOW) return;
        int id = shown.id();
        CgHostThread.CLIENT.run(() -> CgContainers.act(id, action));
    }


    /** Closes the open container as the player does, telling the server. Any thread. */
    public void close() {
        act(new Action.Close());
    }

    /** What the document can tell of a drag target: a result takes nothing, the server settles the rest. */
    private boolean mayPlace(int slot) {
        CgContainers.Menu shown = menu;
        return shown != null && slot >= 0 && slot < shown.slots().size() && shown.slot(slot).kind() != SlotKind.RESULT;
    }

    /** Host thread. */
    private void poll() {
        UIDocument to = document;
        if (to == null) return;
        long now = System.nanoTime();
        if (readOnce && now - readAt < PERIOD_NANOS) return;
        readAt = now;
        if (mirror == null) mirror = CgContainers.mirror();
        ContainerMirror.Update update = mirror.poll();
        if (update == null && readOnce) return;
        readOnce = true;
        if (update != null && menuType != null) {
            boolean mine = update.menu() != null && menuType.equals(update.menu().type());
            if (!mine) {
                if (!ours) return;
                update = new ContainerMirror.Update(null, false, true, new int[0], false, false);
            }
            ours = mine;
        }
        ContainerMirror.Update handed = update;
        to.execute(() -> {
            menu = handed == null ? null : handed.menu();
            if (handed != null) onUpdate.emit(handed);
        });
    }
}
