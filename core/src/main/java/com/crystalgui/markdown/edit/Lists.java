package com.crystalgui.markdown.edit;

import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;
import com.crystalgui.text.cursor.TypingRules;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lists and quotes as they are typed. What each key does is IntelliJ's ({@code editor/lists} of its Markdown plugin,
 * Apache-2.0); it works on lines, so a half-typed list is one as well.
 */
final class Lists {

    private static final Pattern QUOTE = Pattern.compile("^(?:[ \\t]*>)+ ?");
    private static final Pattern ITEM = Pattern.compile("^( *)([-+*]|\\d{1,9}[.)])( +|$)(\\[[ xX]](?: +|$))?");
    private static final Pattern RULE = Pattern.compile("^ *([-*_])(?: *\\1){2,} *$");
    private static final Pattern FENCE = Pattern.compile("^ *(?:(?:[-+*]|\\d{1,9}[.)]) +)*(`{3,}|~{3,})(.*)$");

    private Lists() {
    }

    /** One line: the quote it is in, and the item that starts on it if one does. */
    private record Line(String quote, int indent, @Nullable String marker, int gap, String box, String text) {

        static Line of(String line) {
            Matcher quoted = QUOTE.matcher(line);
            String quote = quoted.find() ? quoted.group() : "", rest = line.substring(quote.length());
            Matcher item = ITEM.matcher(rest);
            if (item.find() && !RULE.matcher(rest).matches()) {
                String box = item.group(4) == null ? "" : item.group(4);
                return new Line(quote, item.group(1).length(), item.group(2), item.group(3).length(), box, rest.substring(item.end()));
            }
            int indent = 0;
            while (indent < rest.length() && rest.charAt(indent) == ' ') indent++;
            return new Line(quote, indent, null, 0, "", rest.substring(indent));
        }

        boolean isItem() {
            return marker != null;
        }

        boolean isBlank() {
            return marker == null && text.trim().isEmpty();
        }

        /** Where what an item holds starts, from the end of its quote. */
        int content() {
            return indent + marker.length() + (gap == 0 || gap > 4 ? 1 : gap);
        }

        /** The column its words start at. */
        int prefix() {
            return quote.length() + indent + (marker == null ? 0 : marker.length() + gap + box.length());
        }

        boolean isOrdered() {
            return isItem() && Character.isDigit(marker.charAt(0));
        }

        int number() {
            return Integer.parseInt(marker.substring(0, marker.length() - 1));
        }

        char kind() {
            return marker.charAt(marker.length() - 1);
        }

        Line at(int indent) {
            return new Line(quote, Math.max(0, indent), marker, gap, box, text);
        }

        Line numbered(int number) {
            return new Line(quote, indent, number + String.valueOf(kind()), gap, box, text);
        }

        Line holding(String text) {
            return new Line(quote, indent, marker, gap, box, text);
        }

        @Override
        public String toString() {
            StringBuilder out = new StringBuilder(quote);
            pad(out, indent);
            if (marker != null) pad(out.append(marker), gap);
            return out.append(box).append(text).toString();
        }
    }

    private static void pad(StringBuilder out, int by) {
        for (int i = 0; i < by; i++) out.append(' ');
    }

    /** The lines of a whole list, and which of them are code. */
    private static final class Block {
        final Rope text;
        final int top, bottom;
        final List<Line> lines = new ArrayList<>();
        final List<Boolean> code = new ArrayList<>();
        /** A line that has come to be where it is, and the one after it, left without what it followed: their numbers are worked out, and not read. */
        int moved = -1, left = -1;
        int row, column;

        Block(Rope text, int row) {
            this.text = text;
            int first = row, last = row;
            Line at = Line.of(text.line(row));
            for (int up = row - 1; up >= 0; up--) {
                Line line = Line.of(text.line(up));
                if (!at.quote.trim().equals(line.quote.trim())) break;
                if (line.isItem()) first = up;
                else if (!line.isBlank() && line.indent == 0 && (up == 0 || Line.of(text.line(up - 1)).isBlank())) break;
            }
            for (int down = row + 1; down < text.lineCount(); down++) {
                Line line = Line.of(text.line(down));
                if (!at.quote.trim().equals(line.quote.trim())) break;
                if (line.isBlank()) continue;
                if (!line.isItem() && line.indent == 0 && Line.of(text.line(down - 1)).isBlank()) break;
                last = down;
            }
            top = first;
            bottom = last;
            String fence = null;
            for (int each = first; each <= last; each++) {
                Line line = Line.of(text.line(each));
                String now = fence(line.toString().substring(line.quote.length()), fence);
                code.add(fence != null);
                lines.add(line);
                fence = now;
            }
        }

        boolean isItem(int at) {
            return !code.get(at) && lines.get(at).isItem();
        }

        /** The item that line {@code at} is in, -1 for none. */
        int owner(int at) {
            if (code.get(at)) return -1;
            boolean blank = false;
            Line from = lines.get(at);
            for (int up = at; up >= 0; up--) {
                Line line = lines.get(up);
                if (isItem(up) && (up == at || from.indent >= line.content() || !blank && !from.isBlank())) return up;
                blank |= line.isBlank();
            }
            return -1;
        }

        /** The item {@code at} is a part of, or the one before it in the same list. */
        int before(int at, boolean parent) {
            int indent = lines.get(at).indent;
            for (int up = at - 1; up >= 0; up--) {
                if (!isItem(up)) continue;
                Line line = lines.get(up);
                if (indent >= line.content()) return parent ? up : -1;
                if (!parent && line.indent <= indent) return up;
                indent = Math.min(indent, line.indent);
            }
            return -1;
        }

        /** The last line of the item at {@code at}. */
        int end(int at) {
            int last = at, content = lines.get(at).content();
            for (int down = at + 1; down < lines.size(); down++) {
                Line line = lines.get(down);
                if (line.isBlank()) continue;
                if (line.indent < content && (isItem(down) || lines.get(down - 1).isBlank())) break;
                last = down;
            }
            return last;
        }

        void shift(int from, int to, int by) {
            for (int each = from; each <= to; each++) {
                Line line = lines.get(each);
                if (line.isBlank()) continue;
                lines.set(each, line.at(line.indent + by));
                if (each == row) column = Math.max(line.quote.length(), column + by);
            }
        }

        void insert(int at, Line line) {
            lines.add(at, line);
            code.add(at, false);
        }

        private static final class Level {
            Line was;
            int number, step = -1, by;
        }

        /** Counts every list on from line {@code from}: by one, or not at all where its first two numbers are the same. */
        void renumber(int from) {
            List<Level> levels = new ArrayList<>();
            for (int each = 0; each < lines.size(); each++) {
                Line line = lines.get(each);
                if (line.isBlank()) continue;
                Level before = null;
                boolean item = isItem(each);
                boolean lazy = !item && each > 0 && !lines.get(each - 1).isBlank();
                while (!lazy && !levels.isEmpty() && line.indent < levels.get(levels.size() - 1).was.content()) before = levels.remove(levels.size() - 1);
                int by = 0;
                for (Level level : levels) by += level.by;
                Line now = by == 0 ? line : line.at(line.indent + by);
                if (item) {
                    Level level = new Level();
                    level.was = line;
                    if (line.isOrdered()) {
                        boolean follows = before != null && before.was.isOrdered() && before.was.kind() == line.kind();
                        level.number = line.number();
                        if (follows) {
                            level.step = before.step >= 0 ? before.step : each != moved && line.number() == before.was.number() ? 0 : 1;
                            if (each >= from) level.number = before.number + level.step;
                        } else if (each == moved || each == left) {
                            level.number = 1;
                        }
                        now = now.numbered(level.number);
                        level.by = now.marker.length() - line.marker.length();
                    }
                    levels.add(level);
                }
                if (each == row) column = Math.max(line.quote.length(), column + by + (now.isItem() ? now.marker.length() - line.marker.length() : 0));
                lines.set(each, now);
            }
        }

        /** What turned the text into these lines, as one change to the least of it. */
        TypingRules.Edit edit() {
            int start = text.lineStartOffset(top), end = text.lineEndOffset(bottom), caret = start + column;
            StringBuilder made = new StringBuilder();
            for (int each = 0; each < lines.size(); each++) {
                if (each > 0) made.append('\n');
                if (each == row) caret = start + made.length() + Math.min(column, lines.get(each).toString().length());
                made.append(lines.get(each));
            }
            return least(text, start, end, made.toString(), Selection.caret(caret));
        }
    }

    /** {@code made} in place of a piece of {@code text}, without the start and the end that are the same. */
    static TypingRules.Edit least(Rope text, int from, int to, String made, Selection after) {
        String was = text.text(from, to);
        int same = 0, most = Math.min(was.length(), made.length());
        while (same < most && was.charAt(same) == made.charAt(same)) same++;
        int tail = 0;
        while (tail < most - same && was.charAt(was.length() - 1 - tail) == made.charAt(made.length() - 1 - tail)) tail++;
        TypingRules.Edit one = TypingRules.Edit.of(from + same, to - tail, made.substring(same, made.length() - tail));
        return new TypingRules.Edit(one.changes(), after);
    }

    /** The fence open after {@code line}, given the one open before it; null for none. */
    @Nullable
    private static String fence(String line, @Nullable String open) {
        Matcher fence = FENCE.matcher(line);
        if (!fence.find()) return open;
        String marks = fence.group(1), rest = fence.group(2);
        if (open == null) return marks.charAt(0) == '`' && rest.indexOf('`') >= 0 ? null : marks;
        return marks.charAt(0) == open.charAt(0) && marks.length() >= open.length() && rest.trim().isEmpty() ? null : open;
    }

    /** Whether a line is in a block of code, its last mark included. */
    static boolean isCode(Rope text, int row) {
        String open = null;
        for (int each = 0; each < row; each++) {
            String line = text.line(each);
            if (line.indexOf('`') < 0 && line.indexOf('~') < 0) continue;
            open = fence(line.substring(Line.of(line).quote.length()), open);
        }
        return open != null;
    }

    @Nullable
    static TypingRules.Edit enter(Rope text, int at) {
        int row = text.offsetToPoint(at).row(), column = at - text.lineStartOffset(row);
        String whole = text.line(row);
        Line line = Line.of(whole);
        String left = whole.substring(0, column), right = whole.substring(column);
        // Between the marks of ```| ```, a line of its own for the code
        if (left.trim().startsWith("```") && right.trim().startsWith("```")) {
            String indent = left.substring(0, left.indexOf('`'));
            return new TypingRules.Edit(TypingRules.Edit.of(at, at, "\n" + indent + "\n" + indent).changes(), Selection.caret(at + 1 + indent.length()));
        }
        if (isCode(text, row)) return null;
        Block block = new Block(text, row);
        int here = row - block.top, owner = block.owner(here);
        if (owner < 0) return line.quote.isEmpty() || column < line.quote.length() ? null : quoted(text, at, row, line);
        Line item = block.lines.get(owner);
        if (owner == here && column <= line.quote.length() + line.indent) return null;
        if (line.isBlank() || line.quote.length() + line.indent >= column && here > 0 && block.lines.get(here - 1).isBlank()) {
            return line.quote.isEmpty() ? null : quoted(text, at, row, line);
        }
        block.row = here;
        block.column = column;
        if (owner == here && line.text.trim().isEmpty()) {
            if (block.before(here, true) >= 0) return outdent(block, here, here);
            block.lines.set(here, new Line(line.quote, line.indent, null, 0, "", ""));
            block.column = line.quote.length() + line.indent;
            block.renumber(here);
            return block.edit();
        }
        // Two spaces at the end are a line break, and not a new item
        if (right.isEmpty() && left.endsWith("  ")) return null;
        if (owner == here && column < line.prefix()) {
            column = line.prefix();
            left = whole.substring(0, column);
            right = whole.substring(column);
        }
        // At the end of an item that holds a list, the new one is the first of that list
        boolean nested = right.trim().isEmpty() && here + 1 < block.lines.size() && block.isItem(here + 1) && block.before(here + 1, true) == owner;
        Line like = nested ? block.lines.get(here + 1) : item;
        Line made = new Line(like.quote, like.indent, like.marker, Math.max(1, like.gap), like.box.isEmpty() ? "" : "[ ] ", right.replaceFirst("^ +", ""));
        block.lines.set(here, Line.of(left));
        block.insert(here + 1, made);
        if (nested) {
            block.moved = here + 2;
        } else if (like.isOrdered()) {
            int before = block.before(owner, false);
            int after = here + 2 < block.lines.size() ? next(block, here + 1) : -1;
            boolean same = before >= 0 ? number(block, before) == like.number() : after >= 0 && number(block, after) == like.number();
            block.lines.set(here + 1, made.numbered(like.number() + (same ? 0 : 1)));
        }
        block.row = here + 1;
        block.column = block.lines.get(here + 1).prefix();
        block.renumber(here + 1);
        return block.edit();
    }

    private static int number(Block block, int at) {
        return block.lines.get(at).isOrdered() ? block.lines.get(at).number() : -1;
    }

    /** The item after {@code at} in the same list, -1 for none. */
    private static int next(Block block, int at) {
        for (int down = at + 1; down < block.lines.size(); down++) {
            if (block.isItem(down) && block.lines.get(down).indent < block.lines.get(at).content()) {
                return block.lines.get(down).indent >= block.lines.get(at).indent ? down : -1;
            }
        }
        return -1;
    }

    /** A line more of a quote; a line of it that holds nothing ends it. */
    private static TypingRules.Edit quoted(Rope text, int at, int row, Line line) {
        if (line.isBlank()) return TypingRules.Edit.of(text.lineStartOffset(row), text.lineEndOffset(row), "");
        StringBuilder more = new StringBuilder("\n").append(line.quote);
        pad(more, line.indent);
        return TypingRules.Edit.of(at, at, more.toString());
    }

    @Nullable
    static TypingRules.Edit move(Rope text, Selection at, boolean in) {
        int first = text.offsetToPoint(at.start()).row();
        int last = at.isEmpty() ? first : text.offsetToPoint(at.end() - 1).row();
        if (isCode(text, first)) return null;
        Block block = new Block(text, first);
        block.row = text.offsetToPoint(at.head()).row() - block.top;
        block.column = at.head() - text.lineStartOffset(block.top + block.row);
        int from = first - block.top, to = Math.min(last - block.top, block.lines.size() - 1);
        if (at.isEmpty()) from = to = block.owner(from);
        if (from < 0 || !block.isItem(from)) return null;
        TypingRules.Edit edit = in ? indent(block, from, to) : outdent(block, from, to);
        if (edit == null || at.isEmpty()) return edit;
        // A selection goes on being of the same lines
        Rope after = text.replace(edit.changes().get(0).from(), edit.changes().get(0).to(), edit.changes().get(0).insert());
        return new TypingRules.Edit(edit.changes(), new Selection(after.lineStartOffset(first), after.lineEndOffset(last)));
    }

    @Nullable
    private static TypingRules.Edit indent(Block block, int from, int to) {
        int before = block.before(from, false);
        if (before < 0) return null;
        return moveBy(block, from, to, block.lines.get(before).content() - block.lines.get(from).indent);
    }

    @Nullable
    private static TypingRules.Edit outdent(Block block, int from, int to) {
        int parent = block.before(from, true), indent = block.lines.get(from).indent;
        if (parent < 0 && indent == 0) return null;
        return moveBy(block, from, to, (parent < 0 ? 0 : block.lines.get(parent).indent) - indent);
    }

    private static TypingRules.Edit moveBy(Block block, int from, int to, int by) {
        int end = to;
        for (int each = from; each <= to; each++) if (block.isItem(each)) end = Math.max(end, block.end(each));
        block.shift(from, end, by);
        block.moved = from;
        if (end + 1 < block.lines.size() && block.isItem(end + 1) && by < 0) block.left = end + 1;
        block.renumber(from);
        return block.edit();
    }

    /** Takes an item's whole mark at once, from the place its words start. */
    @Nullable
    static TypingRules.Edit backspace(Rope text, int at) {
        int row = text.offsetToPoint(at).row(), column = at - text.lineStartOffset(row);
        Line line = Line.of(text.line(row));
        if (!line.isItem() || line.gap == 0 || column != line.prefix() - line.box.length() || isCode(text, row)) return null;
        Block block = new Block(text, row);
        block.row = row - block.top;
        block.column = line.quote.length() + line.indent;
        block.lines.set(block.row, new Line(line.quote, line.indent, null, 0, "", line.box + line.text));
        block.renumber(block.row);
        return block.edit();
    }
}
