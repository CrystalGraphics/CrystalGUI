package com.crystalgui.markdown.edit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.crystalgui.text.ChangeSet;
import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;
import com.crystalgui.text.cursor.TypingRules;
import com.crystalgui.text.cursor.TypingRules.Key;
import org.junit.Test;

import java.util.ArrayList;
import java.util.function.BiFunction;

/** Each case is the text before and after, {@code |} the caret and {@code <>} the ends of a selection. A table's bars are {@code !}. */
public class MarkdownTypingTest {

    private static final MarkdownTyping RULES = MarkdownTyping.RULES;

    private static String does(String before, BiFunction<Rope, Selection, TypingRules.Edit> what) {
        int from = before.indexOf('<'), to = before.indexOf('>', from + 1) - 1, caret = before.indexOf('|');
        boolean selected = caret < 0;
        String text = (selected ? before.replaceFirst("<", "").replaceFirst(">", "") : before.replaceFirst("\\|", "")).replace('!', '|');
        Selection at = selected ? new Selection(from, to) : Selection.caret(caret);
        TypingRules.Edit edit = what.apply(Rope.of(text), at);
        if (edit == null) return null;
        String after = edit.changes().isEmpty() ? text : ChangeSet.of(text.length(), new ArrayList<>(edit.changes())).apply(Rope.of(text)).toString();
        after = after.replace('|', '!');
        int start = edit.after().start(), end = edit.after().end();
        return start == end ? after.substring(0, start) + "|" + after.substring(start)
                : after.substring(0, start) + "<" + after.substring(start, end) + ">" + after.substring(end);
    }

    private static void key(Key key, String before, String after) {
        assertEquals(after, does(before, (text, at) -> RULES.key(text, at, key)));
    }

    private static void left(Key key, String before) {
        assertNull(before, does(before, (text, at) -> RULES.key(text, at, key)));
    }

    @Test
    public void enterGoesOnWithAList() {
        key(Key.ENTER, "- a|", "- a\n- |");
        key(Key.ENTER, "- a|b", "- a\n- |b");
        key(Key.ENTER, "- [x] a|", "- [x] a\n- [ ] |");
        key(Key.ENTER, "text\n\n  * a|\n  * b", "text\n\n  * a\n  * |\n  * b");
        key(Key.ENTER, "> - a|", "> - a\n> - |");
        key(Key.ENTER, "- a\n  more|", "- a\n  more\n- |");
        left(Key.ENTER, "text|");
        left(Key.ENTER, "|- a");
        left(Key.ENTER, "- a  |");
        left(Key.ENTER, "```\n- a|\n```");
        left(Key.ENTER, "- - -|");
    }

    @Test
    public void numbersCountOn() {
        key(Key.ENTER, "1. a|\n2. b\n3. c", "1. a\n2. |\n3. b\n4. c");
        key(Key.ENTER, "1. a|\n1. b", "1. a\n1. |\n1. b");
        key(Key.ENTER, "3) a|", "3) a\n4) |");
        key(Key.ENTER, "8. a\n9. b|\n10. c\n    more", "8. a\n9. b\n10. |\n11. c\n    more");
        key(Key.ENTER, "8. a|\n9. b\n   more", "8. a\n9. |\n10. b\n    more");
        key(Key.ENTER, "1. a|\n   1. b\n   2. c\n2. d", "1. a\n   1. |\n   2. b\n   3. c\n2. d");
    }

    @Test
    public void enterInAnEmptyItemLeavesTheList() {
        key(Key.ENTER, "- a\n- |", "- a\n|");
        key(Key.ENTER, "- [ ] |", "|");
        key(Key.ENTER, "- a\n  - |", "- a\n- |");
        key(Key.ENTER, "1. a\n2. b\n   1. |\n3. c", "1. a\n2. b\n3. |\n4. c");
        key(Key.ENTER, "1. a\n2. |\n3. c", "1. a\n|\n2. c");
    }

    @Test
    public void enterGoesOnWithAQuote() {
        key(Key.ENTER, "> a|", "> a\n> |");
        key(Key.ENTER, "> > a|b", "> > a\n> > |b");
        key(Key.ENTER, "> a\n> |", "> a\n|");
        key(Key.ENTER, "```|```", "```\n|\n```");
    }

    @Test
    public void tabNestsAnItem() {
        key(Key.TAB, "- a\n- b|", "- a\n  - b|");
        key(Key.TAB, "1. a\n2. |b\n   more\n3. c", "1. a\n   1. |b\n      more\n2. c");
        key(Key.TAB, "1. a\n   1. b\n2. c|\n3. d", "1. a\n   1. b\n   2. c|\n2. d");
        key(Key.TAB, "- a\n<- b\n- c>", "- a\n<  - b\n  - c>");
        left(Key.TAB, "- a|");
        left(Key.TAB, "text|");
        key(Key.SHIFT_TAB, "- a\n  - b|\n    - c", "- a\n- b|\n  - c");
        key(Key.SHIFT_TAB, "1. a\n   1. b|\n   2. c\n2. d", "1. a\n2. b|\n   1. c\n3. d");
        left(Key.SHIFT_TAB, "- a|");
    }

    @Test
    public void backspaceTakesAWholeMark() {
        key(Key.BACKSPACE, "- |a", "|a");
        key(Key.BACKSPACE, "1. a\n2. |b\n3. c", "1. a\n|b\n2. c");
        left(Key.BACKSPACE, "- a|");
        left(Key.BACKSPACE, "```\n- |a");
    }

    private static final String TABLE = "! a   ! bcd !\n!-----!----:!\n! one !   2 !";

    @Test
    public void tabGoesThroughATable() {
        key(Key.TAB, "! a|  ! bcd !\n!----!----:!\n! on !   2 !", "! a  ! |bcd !\n!----!----:!\n! on !   2 !");
        key(Key.TAB, "! a  ! bcd| !\n!----!----:!\n! on !   2 !", "! a  ! bcd !\n!----!----:!\n! |on !   2 !");
        key(Key.TAB, "! a  ! bcd !\n!----!----:!\n! on !   2| !", "! a  ! bcd !\n!----!----:!\n! on !   2 !|");
        key(Key.SHIFT_TAB, "! a  ! bcd !\n!----!----:!\n! |on !   2 !", "! a  ! bcd| !\n!----!----:!\n! on !   2 !");
    }

    @Test
    public void aTablesColumnsFitWhatIsTyped() {
        assertEquals("! a    ! bcd !\n!------!----:!\n! onex| !   2 !", type("! a   ! bcd !\n!-----!----:!\n! one| !   2 !", 'x'));
        assertEquals("! a   ! bcd !\n!-----!----:!\n! one !  23| !", type("! a   ! bcd !\n!-----!----:!\n! one !   2| !", '3'));
        assertEquals("a space can be typed", "! a    ! bcd !\n!------!----:!\n! one | !   2 !", type("! a   ! bcd !\n!-----!----:!\n! one| !   2 !", ' '));
        assertNull("one that was never lined up is left alone", type("! a ! bcd !\n!--!--!\n! one! 2|2 !", '3'));
        key(Key.BACKSPACE, "! a    ! bcd !\n!------!----:!\n! onex| !   2 !", "! a   ! bcd !\n!-----!----:!\n! one| !   2 !");
        assertEquals("! a   ! bcd !\n!-----!----:!\n! one|  !   2 !".replace("one|  ", "one| "),
                does("!a|!bcd!\n!-!-:!\n!one!2!", (text, at) -> MarkdownTyping.reformatTable(text, at)).replace("|", "").replace("one ", "one| "));
        key(Key.ENTER, "! a|b ! c !\n!--!--!", "! a<br/>|b ! c !\n!--!--!".replace("<br/>", "<br/>"));
        key(Key.SHIFT_ENTER, "! a   ! bcd !\n!-----!----:!\n! one| !   2 !", TABLE + "\n! |    !     !");
    }

    private static String type(String before, char typed) {
        return does(before, (text, at) -> RULES.typed(text, at, typed));
    }

    @Test
    public void marksGoAroundAndComeOff() {
        toggle("a <word> b", "**", "a **<word>** b");
        toggle("a **<word>** b", "**", "a <word> b");
        toggle("a <**word**> b", "**", "a <word> b");
        toggle("a wo|rd b", "_", "a _wo|rd_ b");
        toggle("a _wo|rd_ b", "_", "a wo|rd b");
        toggle("a **<word>** b", "_", "a **_<word>_** b");
        toggle("a ***<word>*** b", "**", "a *<word>* b");
        toggle("a | b", "`", "a `|` b");
        assertEquals("a *<word>* b", type("a <word> b", '*'));
    }

    private static void toggle(String before, String mark, String after) {
        assertEquals(after, does(before, (text, at) -> MarkdownTyping.toggle(text, at, mark)));
    }

    @Test
    public void linksAndHeadings() {
        BiFunction<Rope, Selection, TypingRules.Edit> paste = (text, at) -> RULES.pasted(text, at, "https://a.b/c");
        assertEquals("see [this](https://a.b/c)|", does("see <this>", paste));
        assertNull(does("see `<this>`", paste));
        assertNull(does("see |", paste));
        assertEquals("[this](|)", does("<this>", MarkdownTyping::link));
        assertEquals("### a|", does("# a|", (text, at) -> MarkdownTyping.heading(text, at, 3)));
        assertEquals("a|", does("# a|", (text, at) -> MarkdownTyping.heading(text, at, 0)));
    }

    @Test
    public void aTableOfContentsIsKeptUpToDate() {
        String text = "\n\n# One & two\n\n## Three `x`\n\n> # Not this";
        String made = contents(text), list = "<!-- TOC -->\n* [One & two](#one--two)\n  * [Three x](#three-x)\n<!-- TOC -->";
        assertEquals(list + text, made);
        assertEquals((list + text).replace("Three", "Four").replace("three", "four"), contents(made.replace("## Three", "## Four")));
    }

    private static String contents(String text) {
        TypingRules.Edit edit = MarkdownTyping.contents(Rope.of(text), Selection.caret(0));
        return ChangeSet.of(text.length(), new ArrayList<>(edit.changes())).apply(Rope.of(text)).toString();
    }
}
