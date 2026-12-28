package com.crystalgui.markdown.edit;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;
import com.crystalgui.text.cursor.TypingRules;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.widget.texteditor.EditorCommands;
import com.crystalgui.widget.texteditor.TextEditor;

import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

/** What an editor of Markdown can be told to do, with IntelliJ's keys. Off in any other language, whose keys these then are. */
public final class MarkdownCommands {

    public static final String BOLD = "markdown.bold", ITALIC = "markdown.italic", STRIKETHROUGH = "markdown.strikethrough";
    public static final String CODE = "markdown.code", LINK = "markdown.link", CONTENTS = "markdown.tableOfContents";
    public static final String REFORMAT_TABLE = "markdown.reformatTable", HEADING = "markdown.heading";

    /** {@code Format}, in the right-click menu of a Markdown file. */
    public static final MenuId FORMAT_MENU = MenuId.of("editor/context/markdown").nestedIn(MenuId.EDITOR_CONTEXT, "Format", "4_code", 10);

    /** {@code Format ▸ Heading}. */
    public static final MenuId HEADING_MENU = MenuId.of("editor/context/markdown/heading").nestedIn(FORMAT_MENU, "Heading", "2_line", 10);

    private MarkdownCommands() {
    }

    public static void declare(Commands commands) {
        add(commands, FORMAT_MENU.at("1_text", 10), BOLD, "Bold", (text, at) -> MarkdownTyping.toggle(text, at, "**"));
        add(commands, FORMAT_MENU.at("1_text", 20), ITALIC, "Italic", (text, at) -> MarkdownTyping.toggle(text, at, "_"));
        add(commands, FORMAT_MENU.at("1_text", 30), STRIKETHROUGH, "Strikethrough", (text, at) -> MarkdownTyping.toggle(text, at, "~~"));
        add(commands, FORMAT_MENU.at("1_text", 40), CODE, "Code", (text, at) -> MarkdownTyping.toggle(text, at, "`"));
        add(commands, FORMAT_MENU.at("1_text", 50), LINK, "Create Link", MarkdownTyping::link);
        add(commands, FORMAT_MENU.at("3_block", 20), CONTENTS, "Insert or Update Table of Contents", MarkdownTyping::contents);
        add(commands, FORMAT_MENU.at("3_block", 10), REFORMAT_TABLE, "Reformat Table", MarkdownTyping::reformatTable);
        for (int level = 0; level <= 6; level++) {
            int deep = level;
            add(commands, HEADING_MENU.at("1_level", level), HEADING + level, level == 0 ? "Normal Text" : "Heading " + level, (text, at) -> MarkdownTyping.heading(text, at, deep));
        }
    }

    private static void add(Commands commands, MenuId.Placement place, String id, String label,
                            BiFunction<Rope, Selection, TypingRules.Edit> does) {
        commands.register(Command.of(id, label).menu(place.shownWhen(context -> editor(context) != null)).enabledWhen(context -> editor(context) != null).run(context -> {
            TextEditor editor = editor(context);
            TypingRules.Edit edit = editor == null ? null : does.apply(editor.buffer().document(), editor.selections().primary());
            if (edit != null) editor.apply(edit);
        }));
    }

    @Nullable
    private static TextEditor editor(CommandContext context) {
        TextEditor editor = EditorCommands.nearest(UIElement.sourceOf(context));
        return editor != null && !editor.isReadOnly() && editor.tokenizer().as(TypingRules.class) instanceof MarkdownTyping ? editor : null;
    }

    /** On an editor's own keymap, before the keys that every editor has: these give way outside Markdown. */
    public static void bindDefaults(Keymap keymap) {
        keymap.bind("Mod+B", BOLD);
        keymap.bind("Mod+I", ITALIC);
        keymap.bind("Mod+Shift+S", STRIKETHROUGH);
        keymap.bind("Mod+Shift+C", CODE);
        keymap.bind("Mod+Shift+U", LINK);
    }
}
