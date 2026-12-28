package com.crystalgui.widget.composite.emoji;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.core.command.ActionIcons;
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
    /** Favourite Emoji and Unfavourite Emoji, and Copy Emoji: the picker's menu, over {@link UiDataKeys#EMOJI}. */
    public static final String FAVOURITE = "emoji.favourite", COPY = "emoji.copy";
    private static final String STAR = "crystalgui:emoji/star";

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
                .menu(MenuId.EDITOR_CONTEXT.at("2_clipboard", 50)
                        .shownWhen(context -> context.data().get(UiDataKeys.EMOJI_PICKER) != null))
                .enabledWhereData(data -> data.get(UiDataKeys.EMOJI_PICKER) != null)
                .runWithData(data -> {
                    EmojiPicker picker = data.get(UiDataKeys.EMOJI_PICKER);
                    if (picker != null) picker.openPicker();
                }));

        registry.register(Command.of(FAVOURITE, "Favourite Emoji")
                .icon(STAR)
                .toggledWhereData(data -> {
                    String emoji = data.get(UiDataKeys.EMOJI);
                    return emoji != null && EmojiMemory.isFavourite(emoji);
                })
                .whenToggled(STAR, "Unfavourite Emoji")
                .enabledWhereData(data -> {
                    String emoji = data.get(UiDataKeys.EMOJI);
                    return emoji != null && (EmojiMemory.isFavourite(emoji)
                            || EmojiMemory.favourites().size() < EmojiMemory.FAVOURITES_MAX);
                })
                .runWithData(data -> {
                    String emoji = data.get(UiDataKeys.EMOJI);
                    if (emoji != null) EmojiMemory.setFavourite(emoji, !EmojiMemory.isFavourite(emoji));
                }));

        registry.register(Command.of(COPY, "Copy Emoji")
                .icon(ActionIcons.COPY)
                .enabledWhereData(data -> data.get(UiDataKeys.EMOJI) != null)
                .runWithData(data -> {
                    String emoji = data.get(UiDataKeys.EMOJI);
                    if (emoji != null) CgHostThread.CLIENT.run(() -> CgClipboard.set(emoji));
                }));
    }
}
