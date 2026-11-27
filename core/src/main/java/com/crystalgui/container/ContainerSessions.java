package com.crystalgui.container;

import java.util.function.BooleanSupplier;

/**
 * An application session's side of its container: opening its menu with the session and closing it with it. The
 * session calls this; an author configures the container in the open's {@code container(c -> ...)} and never calls it.
 *
 * <pre>{@code
 * ServerContainer c = ContainerSessions.begin(kind.container(), player);
 * configure.accept(c);
 * if (ContainerSessions.open(c, title, session::isOpen, () -> session.close(CloseReason.CLIENT))) send(c.menuId());
 * }</pre>
 */
public final class ContainerSessions {

    private ContainerSessions() {
    }

    /** A container of {@code type} for {@code player}, to be configured before {@link #open}. */
    public static ServerContainer begin(ContainerType type, Object player) {
        return type.open(player);
    }

    /**
     * Opens {@code container}'s menu titled {@code title}: open while {@code valid}, {@code closed} told once it closes,
     * however it does. False where this version cannot open it.
     */
    public static boolean open(ServerContainer container, String title, BooleanSupplier valid, Runnable closed) {
        container.valid = valid;
        container.closers.add(closed);
        return container.show(title);
    }

    /** Closes {@code container}'s menu, if it is still the player's. */
    public static void close(ServerContainer container) {
        container.close();
    }
}
