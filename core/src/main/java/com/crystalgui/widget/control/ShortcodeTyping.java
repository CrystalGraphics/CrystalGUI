package com.crystalgui.widget.control;

import com.crystalgraphics.api.font.CgEmojiShortcodes;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.overlay.SuggestionList;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Discord's emoji shortcodes in a {@link TextField}: {@code :so} lists 😭 {@code :sob:} and the rest under the caret,
 * Enter or Tab takes the first (or the one the arrows chose), and typing the closing colon of a whole name, {@code :sob:},
 * turns it into the emoji. The names are Discord's ({@link CgEmojiShortcodes}).
 *
 * <ul>
 *   <li>A shortcode starts at the start of the text or after anything but a letter, digit, {@code _} or {@code :}, so
 *       {@code 12:30}, {@code a:hover} and {@code ::part} open nothing. After an emoji is fine:
 *       {@code :thumbsup::skin-tone-3:} is a thumbs up in that tone.</li>
 *   <li>The list opens from two letters, as Discord's does.</li>
 *   <li>Only typing converts: a pasted {@code :sob:} stays as written.</li>
 * </ul>
 */
final class ShortcodeTyping {

    /** On the list's popover. */
    static final String LIST_CLASS = "__emoji-shortcodes__";
    /** On each row: the emoji, then its {@code :name:}. */
    static final String ROW_CLASS = "__emoji-shortcode__";

    private static final int SHOWN_FROM = 2;
    /** Every match, as Discord's autocomplete lists them: the list scrolls. */
    private static final int LIMIT = 0;

    private final TextField field;
    @Nullable
    private SuggestionList<CgEmojiShortcodes.Match> list;

    ShortcodeTyping(TextField field) {
        this.field = field;
    }

    boolean claims(int key) {
        return list != null && list.claims(key);
    }

    boolean handle(int key) {
        return list != null && list.handle(key);
    }

    /** After {@code typed} went into the field: a closing colon converts a whole name, anything else refreshes the list. */
    void typed(char typed) {
        if (typed == ':' && convertClosed()) {
            hide();
            return;
        }
        refresh();
    }

    /** The list follows the caret: after a delete, a move or a click. */
    void refresh() {
        int start = start(field.getCaret());
        String query = start < 0 ? null : field.getText().substring(start + 1, field.getCaret());
        if (query == null || query.length() < SHOWN_FROM) {
            hide();
            return;
        }
        List<CgEmojiShortcodes.Match> matches = CgEmojiShortcodes.matching(query, LIMIT);
        if (matches.isEmpty()) {
            hide();
            return;
        }
        list().show(matches);
    }

    void hide() {
        if (list != null) list.hide();
    }

    /** {@code :sob:} just typed, its closing colon before the caret: the name between the two, if Discord has it. */
    private boolean convertClosed() {
        int caret = field.getCaret();
        if (caret < 1 || field.hasSelection()) return false;
        int start = start(caret - 1);
        if (start < 0) return false;
        String emoji = CgEmojiShortcodes.emoji(field.getText().substring(start + 1, caret - 1));
        if (emoji == null) return false;
        field.replaceRange(start, caret, emoji);
        return true;
    }

    private void accept(CgEmojiShortcodes.Match match) {
        int start = start(field.getCaret());
        if (start >= 0) field.replaceRange(start, field.getCaret(), match.emoji());
    }

    /** The opening colon of the shortcode ending at {@code end}, or -1 when there is none. */
    private int start(int end) {
        String text = field.getText();
        if (field.hasSelection() || end > text.length()) return -1;
        int at = end;
        while (at > 0 && isNameChar(text.charAt(at - 1))) at--;
        if (at == 0 || text.charAt(at - 1) != ':') return -1;
        int colon = at - 1;
        if (colon > 0) {
            int before = Character.codePointBefore(text, colon);
            if (Character.isLetterOrDigit(before) || before == '_' || before == ':') return -1;
        }
        return colon;
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '+' || c == '-';
    }

    private SuggestionList<CgEmojiShortcodes.Match> list() {
        if (list == null) {
            // AUTO and never taking focus, as TextControl's list: the caret stays in the field, a press away closes it
            Popover popover = new Popover().restoresFocus(false);
            popover.setMode(Popover.Mode.AUTO);
            popover.addClass(LIST_CLASS);
            popover.setOffset(1f);   // a pixel clear of the field, never touching it
            list = new SuggestionList<CgEmojiShortcodes.Match>(field, popover, match -> {
                UIElement row = new UIElement();
                row.addClass(ROW_CLASS);
                row.append(new UIText(match.emoji()));
                row.append(new UIText(":" + match.name() + ":"));
                return row;
            }, this::accept).firstActive(true).tabAccepts(true);
        }
        return list;
    }
}
