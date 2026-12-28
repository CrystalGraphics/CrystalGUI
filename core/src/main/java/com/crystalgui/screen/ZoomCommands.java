package com.crystalgui.screen;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * An application's zoom from the keyboard and the wheel, as a browser's: Ctrl + and Ctrl − (and Ctrl + wheel) step
 * along {@link UiScale#ZOOM_STEPS}, Ctrl 0 returns to 100 %. The wheel strokes are declared defaults, the keymap's
 * outermost scope: an element binding them itself (a {@code TextEditor}'s font zoom) wins under the pointer. Each acts on the application whose document the key reached, and is remembered under
 * {@code appearance.zoom.<id>}.
 *
 * <pre>{@code
 * Commands.process().run(ZoomCommands.ZOOM_IN, context);   // what Ctrl + does, from a palette or a menu
 * }</pre>
 *
 * <p>Disabled outside an application's document: the desktop's own scale is a setting, not a zoom.</p>
 */
public final class ZoomCommands {

    public static final String ZOOM_IN = "view.zoomIn";
    public static final String ZOOM_OUT = "view.zoomOut";
    public static final String ZOOM_RESET = "view.zoomReset";

    private static boolean registered;

    private ZoomCommands() {
    }

    /** Idempotent. */
    public static synchronized void register() {
        if (registered) return;
        registered = true;
        Commands registry = Commands.process();
        // Both spellings: the numeric keypad's keys are other key codes.
        registry.register(Command.of(ZOOM_IN, "Zoom In")
                .binding("Mod+Equals", "Mod+Add", "Mod+WheelUp")
                .run(context -> withApp(context, UiScale::zoomIn))
                .enabledWhen(context -> {
                    String app = appOf(context);
                    return app != null && UserSettings.current().zoom(app) < UiScale.ZOOM_STEPS[UiScale.ZOOM_STEPS.length - 1];
                }));
        registry.register(Command.of(ZOOM_OUT, "Zoom Out")
                .binding("Mod+Minus", "Mod+Subtract", "Mod+WheelDown")
                .run(context -> withApp(context, UiScale::zoomOut))
                .enabledWhen(context -> {
                    String app = appOf(context);
                    return app != null && UserSettings.current().zoom(app) > UiScale.ZOOM_STEPS[0];
                }));
        registry.register(Command.of(ZOOM_RESET, "Reset Zoom")
                .binding("Mod+0", "Mod+Numpad0")
                .run(context -> withApp(context, UiScale::resetZoom))
                .enabledWhen(context -> {
                    String app = appOf(context);
                    return app != null && UserSettings.current().zoom(app) != 1f;
                }));
    }

    /** Runs {@code action} on the application the key reached, then shows where its zoom now is. */
    private static void withApp(CommandContext context, Consumer<String> action) {
        UIDocument document = documentOf(context);
        String app = document == null ? null : UiScale.appOf(document);
        if (app == null) return;
        action.accept(app);
        ZoomIndicator.show(document, app);
    }

    @Nullable
    private static String appOf(CommandContext context) {
        UIDocument document = documentOf(context);
        return document == null ? null : UiScale.appOf(document);
    }

    // With nothing focused the key resolves on the document itself, which belongs to no document
    @Nullable
    private static UIDocument documentOf(CommandContext context) {
        Object source = context.data().source();
        if (source instanceof UIDocument document) return document;
        return source instanceof UIElement element ? element.document() : null;
    }
}
