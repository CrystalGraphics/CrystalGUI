package com.crystalgui.markdown.edit;

import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.text.Change;
import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;
import com.crystalgui.text.WordClassifier;
import com.crystalgui.text.cursor.TypingRules;

import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Typing Markdown as IntelliJ has it: Enter goes on with a list or a quote, Tab nests an item or goes to the next cell of
 * a table, and an address pasted over words makes them a link.
 *
 * <pre>{@code
 * // "1. wolves|"  and Enter:  "1. wolves\n2. |"
 * TypingRules.Edit edit = MarkdownTyping.RULES.key(text, Selection.caret(9), TypingRules.Key.ENTER);
 * // "wolves" selected, and Ctrl+B:  "**wolves**"
 * TypingRules.Edit bold = MarkdownTyping.toggle(text, new Selection(0, 6), "**");
 * }</pre>
 */
public final class MarkdownTyping implements TypingRules {

    public static final MarkdownTyping RULES = new MarkdownTyping();

    private static final Pattern ADDRESS = Pattern.compile("(?:https?|ftp)://\\S+|mailto:\\S+@\\S+");
    private static final Pattern HEADING = Pattern.compile("^( {0,3})(#{1,6})(?:[ \\t]+|$)");
    private static final Pattern CONTENTS = Pattern.compile("(?ms)^<!-- TOC -->$.*?^<!-- TOC -->$");
    private static final WordClassifier WORDS = new WordClassifier(WordClassifier.DEFAULT_SEPARATORS.replace("_", ""));

    private MarkdownTyping() {
    }

    @Nullable
    @Override
    public Edit key(Rope text, Selection at, Key key) {
        Edit edit = at.isEmpty() ? inTable(text, at.head(), key) : null;
        if (edit != null) return edit;
        return switch (key) {
            case ENTER -> at.isEmpty() ? Lists.enter(text, at.head()) : null;
            case TAB -> Lists.move(text, at, true);
            case SHIFT_TAB -> Lists.move(text, at, false);
            case BACKSPACE -> at.isEmpty() ? Lists.backspace(text, at.head()) : null;
            case SHIFT_ENTER -> null;
        };
    }

    @Nullable
    private static Edit inTable(Rope text, int at, Key key) {
        return switch (key) {
            case ENTER -> Tables.enter(text, at);
            case SHIFT_ENTER -> Tables.row(text, at);
            case TAB -> Tables.next(text, at, true);
            case SHIFT_TAB -> Tables.next(text, at, false);
            case BACKSPACE -> Tables.typed(text, at, null);
        };
    }

    @Nullable
    @Override
    public Edit typed(Rope text, Selection at, char typed) {
        if (at.isEmpty() && typed == '`') {
            // The third of a fence stands alone, where one more would be closed
            int row = text.offsetToPoint(at.head()).row(), start = text.lineStartOffset(row);
            String line = text.line(row);
            if (line.trim().equals("``") && at.head() == start + line.length()) return Edit.of(at.head(), at.head(), "`");
        }
        if (at.isEmpty()) return typed == '|' || typed == '\\' ? null : Tables.typed(text, at.head(), String.valueOf(typed));
        // Over a selection, a mark goes around it
        if (typed != '*' && typed != '_' && typed != '~') return null;
        String mark = String.valueOf(typed);
        return new Edit(List.of(new Change(at.start(), at.start(), mark), new Change(at.end(), at.end(), mark)), new Selection(at.anchor() + 1, at.head() + 1));
    }

    @Nullable
    @Override
    public Edit pasted(Rope text, Selection at, String pasted) {
        String address = pasted.trim(), words = text.text(at.start(), at.end());
        if (words.trim().isEmpty() || words.indexOf('\n') >= 0 || !ADDRESS.matcher(address).matches() || ADDRESS.matcher(words.trim()).matches()) return null;
        int row = text.offsetToPoint(at.start()).row();
        String before = text.text(text.lineStartOffset(row), at.start());
        boolean inCode = before.chars().filter(c -> c == '`').count() % 2 == 1;
        if (inCode || before.endsWith("(") || before.endsWith("<") || Lists.isCode(text, row)) return null;
        return Edit.of(at.start(), at.end(), "[" + words + "](" + address + ")");
    }

    // ------------------------------------------------------------ what a command does

    /**
     * Puts {@code mark} around the selection, or takes it away where it is. With nothing selected, the word at the caret.
     *
     * @param mark {@code **}, {@code _}, {@code ~~} or a backtick
     */
    public static Edit toggle(Rope text, Selection at, String mark) {
        int from = at.start(), to = at.end();
        if (at.isEmpty()) {
            int row = text.offsetToPoint(from).row(), first = text.lineStartOffset(row), last = text.lineEndOffset(row);
            while (from > first && isWord(text.charAt(from - 1))) from--;
            while (to < last && isWord(text.charAt(to))) to++;
        }
        char c = mark.charAt(0);
        int size = mark.length();
        for (char each : c == '*' || c == '_' ? new char[] {'*', '_'} : new char[] {c}) {
            // The marks can be in the selection, or around it
            for (int in = 0; in <= 1; in++) {
                int before = in == 1 ? run(text, from, 1, to, each) : run(text, from - 1, -1, text.length(), each);
                int after = in == 1 ? run(text, to - 1, -1, text.length(), each) : run(text, to, 1, text.length(), each);
                int around = Math.min(before, after);
                boolean has = c == '*' || c == '_' ? size == 1 ? around % 2 == 1 : around >= 2 : around >= size;
                if (!has || in == 1 && to - from < 2 * size) continue;
                int left = in == 1 ? from : from - size, right = in == 1 ? to - size : to;
                Selection after1 = at.isEmpty() ? Selection.caret(Math.max(left, at.head() - size)) : new Selection(left, left + (right - left - size));
                return new Edit(List.of(new Change(left, left + size, ""), new Change(right, right + size, "")), after1);
            }
        }
        List<Change> changes = from == to ? List.of(new Change(from, from, mark + mark)) : List.of(new Change(from, from, mark), new Change(to, to, mark));
        return new Edit(changes, at.isEmpty() ? Selection.caret(at.head() + size) : new Selection(from + size, to + size));
    }

    private static boolean isWord(char c) {
        return WORDS.isWordPart(c);
    }

    private static int run(Rope text, int at, int by, int end, char of) {
        int count = 0;
        while (at >= 0 && at < end && text.charAt(at) == of) {
            count++;
            at += by;
        }
        return count;
    }

    /** {@code [words](|)}, or {@code [|]()} with nothing selected; a link's own words where the selection is one. */
    public static Edit link(Rope text, Selection at) {
        String words = text.text(at.start(), at.end());
        Matcher link = Pattern.compile("\\[([^\\]\\n]*)]\\([^)\\n]*\\)").matcher(words);
        if (link.matches()) return new Edit(List.of(new Change(at.start(), at.end(), link.group(1))), new Selection(at.start(), at.start() + link.group(1).length()));
        int caret = words.isEmpty() ? at.start() + 1 : at.start() + words.length() + 3;
        return new Edit(List.of(new Change(at.start(), at.end(), "[" + words + "]()")), Selection.caret(caret));
    }

    /** Makes the caret's line a heading of {@code level}, or words again for 0. */
    public static Edit heading(Rope text, Selection at, int level) {
        int start = text.lineStartOffset(text.offsetToPoint(at.head()).row());
        Matcher heading = HEADING.matcher(text.line(text.offsetToPoint(at.head()).row()));
        int was = heading.find() ? heading.end() : 0;
        StringBuilder mark = new StringBuilder();
        for (int i = 0; i < level; i++) mark.append('#');
        if (level > 0) mark.append(' ');
        return new Edit(List.of(new Change(start, start + was, mark.toString())), Selection.caret(Math.max(start, at.head() - was) + mark.length()));
    }

    /** How deep a heading the caret's line is, 0 for none. */
    public static int heading(Rope text, int at) {
        Matcher heading = HEADING.matcher(text.line(text.offsetToPoint(at).row()));
        return heading.find() ? heading.group(2).length() : 0;
    }

    /** Lays a table out again, its columns as wide as their widest cell; null where the caret is in none. */
    @Nullable
    public static Edit reformatTable(Rope text, Selection at) {
        return Tables.reformat(text, at.head());
    }

    /** Puts a list of links to every heading at the caret, or brings the one that is there up to date. */
    public static Edit contents(Rope text, Selection at) {
        String all = text.toString();
        StringBuilder list = new StringBuilder("<!-- TOC -->\n");
        headings(MarkdownHtml.of(all), list);
        list.append("<!-- TOC -->");
        Matcher old = CONTENTS.matcher(all);
        if (old.find()) return Lists.least(text, old.start(), old.end(), list.toString(), Selection.caret(Math.min(at.head(), old.start())));
        return Edit.of(at.start(), at.end(), list.toString());
    }

    private static void headings(HtmlNode in, StringBuilder out) {
        for (HtmlNode each : in.children()) {
            String tag = each.name();
            // Those of the file itself, and not of a quote or a list in it
            if (each.is("body") || each.is("html")) headings(each, out);
            if (tag == null || tag.length() != 2 || tag.charAt(0) != 'h' || !Character.isDigit(tag.charAt(1)) || each.attribute("id") == null) continue;
            for (int i = 1; i < tag.charAt(1) - '0'; i++) out.append("  ");
            out.append("* [").append(each.text().trim()).append("](#").append(each.attribute("id")).append(")\n");
        }
    }
}
