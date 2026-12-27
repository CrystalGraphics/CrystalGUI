package com.crystalgui.workbench.preview;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.ui.input.keymap.Keymap;

import java.util.function.Consumer;
import java.util.function.Predicate;

/** What a {@link MarkdownPreview} can be told to do, by the wheel or from the palette. */
public final class MarkdownCommands {

    public static final String ZOOM_IN = "markdown.zoomIn";
    public static final String ZOOM_OUT = "markdown.zoomOut";
    public static final String ZOOM_RESET = "markdown.zoomReset";

    private MarkdownCommands() {
    }

    static void register() {
        Commands.process().contribute(MarkdownCommands.class, MarkdownCommands::declare);
    }

    // The wheel alone, as in the text: the keys zoom the application
    static void bindKeys(Keymap keymap) {
        keymap.bind("Mod+WheelUp", ZOOM_IN);
        keymap.bind("Mod+WheelDown", ZOOM_OUT);
    }

    private static void declare(Commands registry) {
        registry.register(on(ZOOM_IN, "Preview Font Zoom In", preview -> preview.zoomBy(1), preview -> preview.fontSize() < MarkdownPreview.MOST)
                .icon(ActionIcons.ZOOM_IN));
        registry.register(on(ZOOM_OUT, "Preview Font Zoom Out", preview -> preview.zoomBy(-1), preview -> preview.fontSize() > MarkdownPreview.LEAST)
                .icon(ActionIcons.ZOOM_OUT));
        registry.register(on(ZOOM_RESET, "Preview Font Zoom Reset", MarkdownPreview::resetZoom, preview -> true).icon(ActionIcons.RESET));
    }

    private static Command on(String id, String label, Consumer<MarkdownPreview> action, Predicate<MarkdownPreview> when) {
        return Command.of(id, label).enabledWhen(context -> {
            MarkdownPreview preview = context.data().get(MarkdownPreview.MARKDOWN);
            return preview != null && when.test(preview);
        }).run(context -> {
            MarkdownPreview preview = context.data().get(MarkdownPreview.MARKDOWN);
            if (preview != null) action.accept(preview);
        });
    }
}
