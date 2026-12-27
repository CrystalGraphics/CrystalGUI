package com.crystalgui.workbench.preview;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.ui.input.keymap.Keymap;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** What a {@link PagePreview} can be told to do, by the wheel or from the palette. */
public final class PageCommands {

    public static final String ZOOM_IN = "preview.zoomIn";
    public static final String ZOOM_OUT = "preview.zoomOut";
    public static final String ZOOM_RESET = "preview.zoomReset";

    private PageCommands() {
    }

    static void register() {
        Commands.process().contribute(PageCommands.class, PageCommands::declare);
    }

    // The wheel alone, as in the text: the keys zoom the application
    static void bindKeys(Keymap keymap) {
        keymap.bind("Mod+WheelUp", ZOOM_IN);
        keymap.bind("Mod+WheelDown", ZOOM_OUT);
    }

    private static void declare(Commands registry) {
        registry.register(on(ZOOM_IN, "Preview Zoom In", preview -> preview.zoomBy(1), preview -> preview.canZoom(1))
                .icon(ActionIcons.ZOOM_IN));
        registry.register(on(ZOOM_OUT, "Preview Zoom Out", preview -> preview.zoomBy(-1), preview -> preview.canZoom(-1))
                .icon(ActionIcons.ZOOM_OUT));
        registry.register(on(ZOOM_RESET, "Preview Zoom Reset", PagePreview::resetZoom, preview -> true).icon(ActionIcons.RESET));
    }

    private static Command on(String id, String label, Consumer<PagePreview> action, Predicate<PagePreview> when) {
        return Command.of(id, label).enabledWhen(context -> {
            PagePreview preview = context.data().get(PagePreview.PAGE);
            return preview != null && when.test(preview);
        }).run(context -> {
            PagePreview preview = context.data().get(PagePreview.PAGE);
            if (preview != null) action.accept(preview);
        });
    }
}
