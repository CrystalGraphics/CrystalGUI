package com.crystalgui.workbench.server;

import java.util.Objects;
import java.util.function.Function;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.ui.dom.UIElement;

/**
 * A workbench tab over a server's state: the server opens {@code kind} for the player, as for any application, and the
 * tab's content is built over its replica of {@code state}. An extension registers it with the workbench's
 * {@link ServerPanels}.
 *
 * <pre>{@code
 * public static final ServerPanel<Machine> MACHINE = ServerPanel.of(MachineExample.KIND, MachineExample.STATE,
 *         "Machine", machine -> new MachineView(machine));
 *
 * // a WorkbenchExtension's activate(workbench):
 * workbench.serverPanels().register(MACHINE);
 * workbench.serverPanels().open(MACHINE, "furnace-12");     // the key the server's onAsk reads as its route
 * }</pre>
 *
 * <ul>
 *   <li>The server answers through {@code kind}'s {@code onAsk}; a refusal drops the tab.</li>
 *   <li>{@code kind} must hold {@code state}.</li>
 * </ul>
 */
public record ServerPanel<T>(ApplicationKind kind, StateKey<T> state, String title, Function<Replica<T>, UIElement> content) {

    public ServerPanel {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(content, "content");
        if (!kind.states().contains(state)) throw new IllegalArgumentException(kind.id() + " holds no state " + state);
    }

    /** A panel over {@code kind}'s {@code state}, titled {@code title}, its content made by {@code content}. */
    public static <T> ServerPanel<T> of(ApplicationKind kind, StateKey<T> state, String title,
                                        Function<Replica<T>, UIElement> content) {
        return new ServerPanel<>(kind, state, title, content);
    }

    /** Its tab's type id: the kind's. */
    public String id() {
        return kind.id();
    }
}
