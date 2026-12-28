package com.crystalgui.markdown.edit;

import com.crystalgui.text.Rope;
import com.crystalgui.text.Selection;
import com.crystalgui.text.cursor.TypingRules;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Tables as they are typed: the next cell, a row more, and columns kept as wide as their widest cell. What each key does is
 * IntelliJ's ({@code editor/tables} of its Markdown plugin, Apache-2.0).
 */
final class Tables {

    private static final Pattern SEPARATOR = Pattern.compile("^ *\\|?(?: *:?-+:? *\\|)* *:?-+:? *\\|? *$");
    /** Where the caret is, in a cell being laid out again. No keyboard types it. */
    private static final char CARET = '\uE0FF';

    private final Rope text;
    private final int top;
    /** Each row's cells, as they are between their bars. The second is the line of dashes. */
    private final List<List<String>> rows = new ArrayList<>();
    private final List<String> indents = new ArrayList<>();

    private Tables(Rope text, int top) {
        this.text = text;
        this.top = top;
    }

    /** The table that line {@code row} is of, null for none. Every row of it has to start and end with a bar. */
    @Nullable
    static Tables at(Rope text, int row) {
        if (cells(text.line(row)) == null || Lists.isCode(text, row)) return null;
        int top = row, bottom = row;
        while (top > 0 && cells(text.line(top - 1)) != null) top--;
        while (bottom + 1 < text.lineCount() && cells(text.line(bottom + 1)) != null) bottom++;
        if (bottom == top || !SEPARATOR.matcher(text.line(top + 1)).matches()) return null;
        Tables table = new Tables(text, top);
        for (int each = top; each <= bottom; each++) {
            String line = text.line(each);
            table.indents.add(line.substring(0, line.indexOf('|')));
            table.rows.add(cells(line));
        }
        return table;
    }

    @Nullable
    private static List<String> cells(String line) {
        String trimmed = line.trim();
        if (trimmed.length() < 2 || trimmed.charAt(0) != '|') return null;
        List<String> cells = new ArrayList<>();
        int from = 1;
        for (int i = 1; i < trimmed.length(); i++) {
            if (trimmed.charAt(i) == '\\') i++;
            else if (trimmed.charAt(i) == '|') {
                cells.add(trimmed.substring(from, i));
                from = i + 1;
            }
        }
        return from == trimmed.length() && !cells.isEmpty() ? cells : null;
    }

    /** Which cell of a line a column is in, -1 for none. */
    private int cell(int row, int column) {
        int at = indents.get(row).length() + 1;
        List<String> cells = rows.get(row);
        for (int each = 0; each < cells.size(); each++) {
            int end = at + cells.get(each).length();
            if (column >= at && column <= end) return each;
            at = end + 1;
        }
        return -1;
    }

    private int start(int row, int cell) {
        int at = indents.get(row).length() + 1;
        for (int each = 0; each < cell; each++) at += rows.get(row).get(each).length() + 1;
        return at;
    }

    // ------------------------------------------------------------ as wide as the widest

    private static int width(String words) {
        int width = 0;
        for (int i = 0; i < words.length(); ) {
            int c = words.codePointAt(i);
            i += Character.charCount(c);
            if (c == CARET || Character.getType(c) == Character.NON_SPACING_MARK || c == 0x200D || c >= 0xFE00 && c <= 0xFE0F) continue;
            boolean wide = Character.isIdeographic(c) || c >= 0x1100 && c <= 0x115F || c >= 0x3000 && c <= 0x30FF || c >= 0xAC00 && c <= 0xD7A3
                    || c >= 0xFF01 && c <= 0xFF60 || c >= 0x1F300 && c <= 0x1FAFF;
            width += wide ? 2 : 1;
        }
        return width;
    }

    /**
     * Whether every bar is under the one above, but for those of row {@code but}, which is being typed. A table that is
     * not is somebody's own, and left as it is.
     */
    private boolean isAligned(int but) {
        if (rows.size() == 2) but = -1;
        List<String> first = rows.get(but == 0 ? 1 : 0);
        for (List<String> row : rows) {
            if (row == (but < 0 ? null : rows.get(but))) continue;
            if (row.size() != first.size()) return false;
            for (int each = 0; each < row.size(); each++) if (width(row.get(each)) != width(first.get(each))) return false;
        }
        return true;
    }

    private static String spaces(int count) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) out.append(' ');
        return out.toString();
    }

    private String laid(int row, int column, int width) {
        String words = rows.get(row).get(column).trim();
        String dashes = column < rows.get(1).size() ? rows.get(1).get(column).trim() : "-";
        boolean left = dashes.startsWith(":"), right = dashes.endsWith(":");
        if (row == 1) {
            StringBuilder out = new StringBuilder(left ? ":" : "-");
            for (int i = 0; i < width - 2; i++) out.append('-');
            return out.append(right ? ":" : "-").toString();
        }
        int room = Math.max(0, width - 2 - width(words)), before = right ? left ? room / 2 : room : 0;
        return " " + spaces(before) + words + spaces(room - before) + " ";
    }

    /** The whole table laid out again, and the caret where its mark was. */
    private TypingRules.Edit laid(Selection otherwise) {
        List<Integer> widths = new ArrayList<>();
        for (int row = 0; row < rows.size(); row++) {
            for (int each = 0; each < rows.get(row).size(); each++) {
                if (widths.size() <= each) widths.add(5);
                if (row != 1) widths.set(each, Math.max(widths.get(each), width(rows.get(row).get(each).trim()) + 2));
            }
        }
        StringBuilder out = new StringBuilder();
        for (int row = 0; row < rows.size(); row++) {
            out.append(row == 0 ? "" : "\n").append(indents.get(row)).append('|');
            for (int each = 0; each < rows.get(row).size(); each++) out.append(laid(row, each, widths.get(each))).append('|');
        }
        int from = text.lineStartOffset(top), to = text.lineEndOffset(top + rows.size() - 1);
        int caret = out.indexOf(String.valueOf(CARET));
        if (caret >= 0) out.deleteCharAt(caret);
        return Lists.least(text, from, to, out.toString(), caret < 0 ? otherwise : Selection.caret(from + caret));
    }

    @Nullable
    static TypingRules.Edit reformat(Rope text, int at) {
        int row = text.offsetToPoint(at).row();
        Tables table = at(text, row);
        if (table == null) return null;
        int column = at - text.lineStartOffset(row), cell = table.cell(row - table.top, column);
        if (cell >= 0 && row != table.top + 1) table.mark(row - table.top, cell, column - table.start(row - table.top, cell), "");
        return table.laid(Selection.caret(at));
    }

    private void mark(int row, int cell, int column, String typed) {
        String was = rows.get(row).get(cell);
        rows.get(row).set(cell, was.substring(0, column) + typed + CARET + was.substring(column));
    }

    // ------------------------------------------------------------ keys

    /** {@code typed} at the caret, or a character less before it for null, and the columns around it moved to fit. */
    @Nullable
    static TypingRules.Edit typed(Rope text, int at, @Nullable String typed) {
        int row = text.offsetToPoint(at).row(), column = at - text.lineStartOffset(row);
        Tables table = at(text, row);
        if (table == null || row == table.top + 1 || !table.isAligned(row - table.top)) return null;
        row -= table.top;
        int cell = table.cell(row, column);
        if (cell < 0) return null;
        int in = column - table.start(row, cell);
        String was = table.rows.get(row).get(cell);
        if (typed == null) {
            // The space beside a bar is the table's own
            if (in == 0 || was.substring(0, in).trim().isEmpty()) return null;
            int by = Character.charCount(was.codePointBefore(in));
            table.rows.get(row).set(cell, was.substring(0, in - by) + was.substring(in));
            table.mark(row, cell, in - by, "");
        } else {
            table.mark(row, cell, in, typed);
        }
        return table.laid(Selection.caret(at));
    }

    @Nullable
    static TypingRules.Edit next(Rope text, int at, boolean forward) {
        int line = text.offsetToPoint(at).row();
        Tables table = at(text, line);
        if (table == null) return null;
        int row = line - table.top, cell = table.cell(row, at - text.lineStartOffset(line));
        if (cell < 0) return null;
        cell += forward ? 1 : -1;
        if (cell < 0 || cell >= table.rows.get(row).size()) {
            row += forward ? 1 : -1;
            if (row == 1) row += forward ? 1 : -1;
            if (row < 0) return null;
            if (row >= table.rows.size()) return new TypingRules.Edit(List.of(), Selection.caret(text.lineEndOffset(line)));
            cell = forward ? 0 : table.rows.get(row).size() - 1;
        }
        String words = table.rows.get(row).get(cell);
        int start = text.lineStartOffset(table.top + row) + table.start(row, cell), from = Math.min(1, words.length());
        if (!words.trim().isEmpty()) {
            from = 0;
            while (words.charAt(from) == ' ') from++;
            if (!forward) {
                from = words.length();
                while (words.charAt(from - 1) == ' ') from--;
            }
        }
        return new TypingRules.Edit(List.of(), Selection.caret(start + from));
    }

    /** A line break in the cell, and at a second Enter a new line in its place. */
    @Nullable
    static TypingRules.Edit enter(Rope text, int at) {
        int row = text.offsetToPoint(at).row();
        Tables table = at(text, row);
        if (table == null || row == table.top + 1 || table.cell(row - table.top, at - text.lineStartOffset(row)) < 0) return null;
        int start = at - BREAK.length();
        if (start >= 0 && text.text(start, at).equals(BREAK)) return TypingRules.Edit.of(start, at, "\n");
        TypingRules.Edit laid = typed(text, at, BREAK);
        return laid != null ? laid : TypingRules.Edit.of(at, at, BREAK);
    }

    private static final String BREAK = "<br/>";

    /** An empty row under the caret's, and the caret in its first cell. */
    @Nullable
    static TypingRules.Edit row(Rope text, int at) {
        int row = text.offsetToPoint(at).row();
        Tables table = at(text, row);
        if (table == null) return null;
        int under = Math.max(1, row - table.top);
        boolean aligned = table.isAligned(-1);
        List<String> cells = new ArrayList<>();
        for (String each : table.rows.get(0)) cells.add(aligned ? spaces(width(each)) : "  ");
        int end = text.lineEndOffset(table.top + under), caret = end + 1 + table.indents.get(0).length() + 2;
        return new TypingRules.Edit(TypingRules.Edit.of(end, end, "\n" + table.indents.get(0) + "|" + String.join("|", cells) + "|").changes(), Selection.caret(caret));
    }
}
