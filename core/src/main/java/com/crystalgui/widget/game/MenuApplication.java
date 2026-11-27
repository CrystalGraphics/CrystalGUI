package com.crystalgui.widget.game;

import javax.annotation.Nullable;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.dispose.Disposable;

/**
 * An application showing every menu of one of the game's own types, laid out by a {@link MenuPage}: the client launches
 * it as the game opens the menu, as a screen at the game's GUI scale, and it ends with the menu.
 *
 * <pre>{@code
 * MenuApplication furnace = MenuApplication.of("mymod:furnace", "minecraft:furnace", "mymod:screens/furnace");
 * furnace.replaceGameScreen();       // every furnace the server opens shows it
 * furnace.restoreGameScreen();       // the game's own screen again
 * }</pre>
 *
 * <ul>
 *   <li>A mod's own container is a kind with {@code .container(type)}, opened by the server; this is for vanilla's.</li>
 *   <li>Installed on the client's runtime: with none (a server) it does nothing.</li>
 * </ul>
 */
public final class MenuApplication {

    private final ApplicationKind kind;
    /** The runtime's thread's. */
    @Nullable
    private Disposable installed;

    private MenuApplication(ApplicationKind kind) {
        this.kind = kind;
    }

    /** The application {@code id} for menus of {@code menuType}, laid out by the document {@code documentAsset}. */
    public static MenuApplication of(String id, String menuType, String documentAsset) {
        return new MenuApplication(ApplicationKind.define(id).menu(menuType).presents(Presentation.SCREEN)
                .screen(s -> s.gameScale()).content(app -> MenuPage.of(documentAsset)).build());
    }

    public ApplicationKind kind() {
        return kind;
    }

    /** Shows it instead of the game's screen whenever the game opens a menu of its type, from the runtime's next turn. Client. */
    public MenuApplication replaceGameScreen() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        if (runtime != null) runtime.host().execute(() -> {
            if (installed == null) installed = runtime.applications().install(kind);
        });
        return this;
    }

    /** The game's own screen again, undoing {@link #replaceGameScreen}, from the runtime's next turn. Client. */
    public MenuApplication restoreGameScreen() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        if (runtime != null) runtime.host().execute(() -> {
            if (installed != null) installed.dispose();
            installed = null;
        });
        return this;
    }
}
