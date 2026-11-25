package com.crystalgui.screen;

import com.crystalgui.desktop.DesktopWindowMount;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

/**
 * Pairs a container's networked window ({@code Presentation.container(menuId)}) with the screen showing that menu
 * ({@link ContainerView#windowIn}): the window's open and the menu's travel apart, so whichever arrives first waits.
 *
 * <ul>
 *   <li>The window is built on the screen's document, in the element it named.</li>
 *   <li>The screen going away reports the window closed by the player; the server closing it reports nothing.</li>
 * </ul>
 */
final class ContainerParts implements DesktopWindowMount.Containers {

    static final ContainerParts INSTANCE = new ContainerParts();

    /** Windows whose screen is not up yet, by menu id. */
    private final Map<Integer, Part> waiting = new HashMap<>();
    /** Screens up, by menu id. */
    private final Map<Integer, Host> hosts = new HashMap<>();

    private ContainerParts() {
    }

    @Override
    public synchronized DesktopWindowMount.Screens.Shown attach(int menuId, BiConsumer<UIDocument, UIElement> build,
                                                              Runnable closedByUser) {
        Part part = new Part(menuId, build, closedByUser);
        Host host = hosts.get(menuId);
        if (host != null && host.part == null) mount(part, host);
        else waiting.put(menuId, part);
        return part;
    }

    /** Menu {@code menuId}'s screen is up, its window to go in {@code where}. On that screen's document. */
    synchronized void up(int menuId, UIElement where) {
        UIDocument document = where.document();
        if (document == null) return;
        Host host = new Host(document, where);
        hosts.put(menuId, host);
        Part part = waiting.remove(menuId);
        if (part != null) mount(part, host);
    }

    /** Menu {@code menuId}'s screen went away: its window is the player's to close. On that screen's document. */
    void down(int menuId, UIElement where) {
        Part closed = null;
        synchronized (this) {
            Host host = hosts.get(menuId);
            if (host == null || host.where != where) return;
            hosts.remove(menuId);
            if (host.part != null && !host.part.ended) {
                host.part.ended = true;
                closed = host.part;
            }
        }
        if (closed != null) closed.closedByUser.run();
    }

    // Under the lock
    private static void mount(Part part, Host host) {
        host.part = part;
        part.host = host;
        host.document.execute(() -> {
            if (!part.ended) part.build.accept(host.document, host.where);
        });
    }

    private static final class Host {
        final UIDocument document;
        final UIElement where;
        @Nullable
        Part part;

        Host(UIDocument document, UIElement where) {
            this.document = document;
            this.where = where;
        }
    }

    private final class Part implements DesktopWindowMount.Screens.Shown {
        final int menuId;
        final BiConsumer<UIDocument, UIElement> build;
        final Runnable closedByUser;
        @Nullable
        Host host;
        boolean ended;

        Part(int menuId, BiConsumer<UIDocument, UIElement> build, Runnable closedByUser) {
            this.menuId = menuId;
            this.build = build;
            this.closedByUser = closedByUser;
        }

        // The server or the connection ended it
        @Override
        public void close() {
            Host in;
            synchronized (ContainerParts.this) {
                if (ended) return;
                ended = true;
                waiting.remove(menuId, this);
                in = host;
                if (in != null && in.part == this) in.part = null;
            }
            if (in != null) in.document.execute(in.where::removeAll);
        }
    }
}
