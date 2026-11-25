package com.crystalgui.screen;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.annotation.Nullable;

/**
 * What a {@link ScreenKind}'s builder is given: the screen's document and its root, and the way to close it.
 *
 * <pre>{@code
 * ScreenKind.of("mymod:furnace", screen -> {
 *     screen.root().append(new FurnaceView());
 *     screen.onClosed(() -> model.save());      // on the document, before it is dropped
 * });
 * }</pre>
 *
 * <ul>
 *   <li>The builder and every callback run on the screen's own thread; {@link #close} may be called from any.</li>
 *   <li>The root fills the window. Size the content in the sheet, not from the root's pixels.</li>
 * </ul>
 */
public final class ScreenContext {

    private final ScreenKind kind;
    private final UIDocument document;
    private final UIElement root;
    private final GameScreen screen;
    private final List<Runnable> closed = new ArrayList<>();
    private final List<Runnable> hostFrame = new CopyOnWriteArrayList<>();

    ScreenContext(GameScreen screen, ScreenKind kind, UIDocument document, UIElement root) {
        this.screen = screen;
        this.kind = kind;
        this.document = document;
        this.root = root;
    }

    public ScreenKind kind() {
        return kind;
    }

    public UIDocument document() {
        return document;
    }

    /** The element that fills the window; the screen's content goes in it. */
    public UIElement root() {
        return root;
    }

    /** Closes the screen at the host's next tick. Any thread; nothing if it is already closing. */
    public void close() {
        screen.requestClose();
    }

    /** Runs {@code then} on the document when the screen closes, before the document is dropped. */
    public void onClosed(Runnable then) {
        closed.add(then);
    }

    /**
     * Runs {@code work} on the host's thread, once every host frame while the screen is up: where the game may be
     * asked, since the document never asks it. Hand what it finds to the document with {@code document().execute}.
     *
     * <pre>{@code
     * screen.onHostFrame(() -> {
     *     Menu now = CgContainers.menu();                        // the game's client thread
     *     screen.document().execute(() -> show(now));            // the document's
     * });
     * }</pre>
     *
     * Any thread; a throw in it is the screen's fault. It is dropped when the screen is.
     */
    public void onHostFrame(Runnable work) {
        hostFrame.add(work);
    }

    /** A container screen's panel and slots, as the host's container screen reports them; {@code ContainerSlots} is one. */
    public interface ContainerPanel {

        /** The panel; null while there is none. */
        @Nullable
        UIElement panel();

        /** The menu slot under the pointer; -1 for none. */
        int hovered();

        /** How many slots the open menu has. */
        int slotCount();

        /** The element that is menu slot {@code index}; null for one shown by none. */
        @Nullable
        UIElement slotElement(int index);

        /**
         * Whether the host should move the menu's slots to where these elements are: a mod's own menu, whose slots have
         * no place but ours. A vanilla menu's are where a matching screen draws them already.
         */
        default boolean placesSlots() {
            return false;
        }
    }

    /**
     * The screen's container panel and slots: what a host container screen reports as its own geometry (vanilla's
     * {@code leftPos}, {@code topPos}, image size, hovered slot, each slot's position), so mods reading it find ours. On
     * the document.
     *
     * <pre>{@code
     * screen.containerPanel(ContainerSlots.of(ContainerView.of(screen)).panel(furnace).bind(furnace));
     * }</pre>
     */
    public void containerPanel(ContainerPanel panel) {
        screen.containerPanel(panel);
    }

    /** Render thread: every {@link #onHostFrame} work. */
    void runHostFrame() {
        for (Runnable work : hostFrame) work.run();
    }

    void dropHostFrame() {
        hostFrame.clear();
    }

    /** On the document. */
    void runClosed() {
        for (Runnable then : closed) then.run();
        closed.clear();
    }
}
