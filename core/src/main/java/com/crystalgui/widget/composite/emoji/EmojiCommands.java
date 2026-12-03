package com.crystalgui.widget.composite.emoji;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.data.UiDataKeys;

/**
 * {@code Edit ▸ Emoji…}, {@code Mod+E}: opens the emoji picker of the text you are in, as Discord's {@code Ctrl+E} and the
 * right-click Emoji & Symbols of macOS. Enabled wherever the focused widget offers a picker ({@link UiDataKeys#EMOJI_PICKER}):
 * a text field, and a text editor where emoji may be typed.
 *
 * <pre>{@code
 * EmojiCommands.register();                                   // idempotent; TextField and TextEditor do it
 * ContextMenu.builder().item(EmojiCommands.EMOJI);            // a menu row: label, shortcut and enablement come with it
 * }</pre>
 */
public final class EmojiCommands {

    public static final String EMOJI = "edit.emoji";

    private EmojiCommands() {
    }

    /** Registers into {@link Commands#process()}. Idempotent. */
    public static void register() {
        Commands.process().contribute(EmojiCommands.class, EmojiCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(Command.of(EMOJI, "Emoji…")
                .binding("Mod+E")
                .menu(MenuId.MAIN_EDIT, "3_insert", 10)
                .enabledWhereData(data -> data.get(UiDataKeys.EMOJI_PICKER) != null)
                .runWithData(data -> {
                    EmojiPicker picker = data.get(UiDataKeys.EMOJI_PICKER);
                    if (picker != null) picker.openPicker();
                }));
    }
}
