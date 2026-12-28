package com.crystalgui.markdown.edit;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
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

    private MarkdownCommands() {
    }

    public static void declare(Commands commands) {
        add(commands, BOLD, "Bold", (text, at) -> MarkdownTyping.toggle(text, at, "**"));
        add(commands, ITALIC, "Italic", (text, at) -> MarkdownTyping.toggle(text, at, "_"));
        add(commands, STRIKETHROUGH, "Strikethrough", (text, at) -> MarkdownTyping.toggle(text, at, "~~"));
        add(commands, CODE, "Code", (text, at) -> MarkdownTyping.toggle(text, at, "`"));
        add(commands, LINK, "Create Link", MarkdownTyping::link);
        add(commands, CONTENTS, "Insert or Update Table of Contents", MarkdownTyping::contents);
        add(commands, REFORMAT_TABLE, "Reformat Table", MarkdownTyping::reformatTable);
        for (int level = 0; level <= 6; level++) {
            int deep = level;
            add(commands, HEADING + level, level == 0 ? "Normal Text" : "Heading " + level, (text, at) -> MarkdownTyping.heading(text, at, deep));
        }
    }

    private static void add(Commands commands, String id, String label, BiFunction<Rope, Selection, TypingRules.Edit> does) {
        commands.register(Command.of(id, label).enabledWhen(context -> editor(context) != null).run(context -> {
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
