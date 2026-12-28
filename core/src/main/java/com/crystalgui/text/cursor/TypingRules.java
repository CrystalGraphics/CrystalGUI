package com.crystalgui.text.cursor;

import com.crystalgui.text.Change;
import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What a language does in place of an editor's own answer to a key: a list goes on at Enter, a table's next cell is at
 * Tab. A tokenizer that has them answers for them.
 *
 * <pre>{@code
 * TypingRules rules = tokenizer.as(TypingRules.class);       // null where a key does what it does anywhere
 * TypingRules.Edit edit = rules.key(text, caret, TypingRules.Key.ENTER);
 * }</pre>
 *
 * <ul>
 *   <li>Null leaves the key to the editor.</li>
 *   <li>Asked only while there is one caret.</li>
 * </ul>
 */
public interface TypingRules {

    enum Key { ENTER, SHIFT_ENTER, TAB, SHIFT_TAB, BACKSPACE }

    /** Changes to the text, none for a move alone, and what is selected once they are in it. */
    record Edit(List<Change> changes, Selection after) {
        /** One change, and the caret after what it puts in. */
        public static Edit of(int from, int to, String text) {
            return new Edit(List.of(new Change(from, to, text)), Selection.caret(from + text.length()));
        }
    }

    @Nullable
    Edit key(Rope text, Selection at, Key key);

    /** @param typed what was typed, which the edit has to put in itself */
    @Nullable
    default Edit typed(Rope text, Selection at, char typed) {
        return null;
    }

    @Nullable
    default Edit pasted(Rope text, Selection at, String pasted) {
        return null;
    }
}
