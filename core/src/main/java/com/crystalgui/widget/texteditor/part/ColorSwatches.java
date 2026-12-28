package com.crystalgui.widget.texteditor.part;

import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.variable.VarText;
import com.crystalgui.style.variable.VariableTable;
import com.crystalgui.text.syntax.SyntaxToken;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The colours written on each row, and where: what {@link ColorSwatchesPart} draws a square for, and what the editor
 * leaves room before.
 *
 * <p>Read from what the grammar calls a colour, {@code value.color}, a colour's name among the other words, and a call
 * such as {@code rgb(...)} or {@code var(...)}, and the value of a markup attribute that holds one,
 * {@code string.attribute.color}, so any language whose highlight query uses those names has them. Kept apart from the
 * row's tokens because an edit drops the token being typed: a swatch has to stay put through that, or the text would jump
 * with every key.</p>
 */
public final class ColorSwatches {

    /** How many characters' room a swatch takes in its line. */
    public static final int ROOM = 2;

    /** The colour written at {@code column} of its row. */
    public record Swatch(int column, int argb) {
    }

    private static final String LITERAL = "value.color", WORD = "value", FUNCTION = "value.function",
            ATTRIBUTE = "string.attribute.color";

    private final Map<Integer, List<Swatch>> rows = new HashMap<>();

    /** What a {@code var()} is, or null where nothing says and none has a swatch. */
    @Nullable
    private VariableTable variables;

    /** Whether they are other ones, and what was {@link #read} is to be read again. */
    public boolean setVariables(@Nullable VariableTable next) {
        boolean same = next == null || variables == null ? next == variables : next.values().equals(variables.values());
        variables = next;
        return !same;
    }

    public List<Swatch> on(int row) {
        return rows.getOrDefault(row, List.of());
    }

    /** The columns {@link #on} has a colour at, for {@code CursorColumns.expand}. */
    public int[] columnsOn(int row) {
        return on(row).stream().mapToInt(Swatch::column).toArray();
    }

    /** What {@code row} has now that the grammar has named its parts. Whether that is anything new. */
    public boolean read(int row, String line, List<SyntaxToken> tokens) {
        List<Swatch> found = in(line, tokens, variables);
        if (found.isEmpty()) return rows.remove(row) != null;
        return !found.equals(rows.put(row, found));
    }

    /**
     * Every colour written in {@code line}, in order. Its columns are {@code line}'s, which may be several lines of code.
     *
     * @param variables what a {@code var()} is, or null for one to have no swatch
     */
    public static List<Swatch> in(String line, List<SyntaxToken> tokens, @Nullable VariableTable variables) {
        List<Swatch> found = null;
        for (SyntaxToken token : tokens) {
            int end = Math.min(token.end(), line.length());
            int start = token.start();
            if (start >= end) continue;
            if (token.name().equals(ATTRIBUTE)) {
                // Some grammars count the quotes in; the square goes inside them
                if (isQuote(line.charAt(start))) start++;
                if (end > start && isQuote(line.charAt(end - 1))) end--;
            }
            Integer argb = switch (token.name()) {
                case LITERAL, WORD -> ColorValue.parseCssColor(line.substring(start, end));
                case ATTRIBUTE -> colorOf(line.substring(start, end), variables);
                case FUNCTION -> call(line, start, end, variables);
                default -> null;
            };
            if (argb == null) continue;
            if (found == null) found = new ArrayList<>();
            found.add(new Swatch(start, argb));
        }
        if (found == null) return List.of();
        found.sort((a, b) -> Integer.compare(a.column(), b.column()));
        return found;
    }

    private static boolean isQuote(char c) {
        return c == '"' || c == '\'';
    }

    /** {@code rgb(...)}, up to the bracket that closes it on this line. */
    @Nullable
    private static Integer call(String line, int from, int open, @Nullable VariableTable variables) {
        int depth = 0;
        for (int i = open; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth == 0) return colorOf(line.substring(from, i + 1), variables);
            else if (depth == 0) return null;
        }
        return null;
    }

    @Nullable
    private static Integer colorOf(String value, @Nullable VariableTable variables) {
        if (!value.contains("var(")) return ColorValue.parseCssColor(value);
        // Each colour in it has a square of its own
        if (variables == null || value.startsWith("light-dark(")) return null;
        VarText text = VarText.parse(value);
        String filled = text == null ? null : text.substitute(variables::get);
        return filled == null ? null : ColorValue.parseCssColor(filled.trim());
    }

    /**
     * Follows an edit inside {@code row} until the grammar has read it again: a hex colour still being typed shows what
     * it is so far, and one whose start was typed over goes.
     */
    public void edited(int row, int column, int replaced, int inserted, String line) {
        List<Swatch> had = rows.get(row);
        if (had == null) return;
        List<Swatch> kept = new ArrayList<>(had.size());
        for (Swatch each : had) {
            int at = each.column();
            if (at >= column + replaced && (at > column || replaced == 0)) at += inserted - replaced;
            else if (at >= column) continue;
            if (at < line.length()) kept.add(new Swatch(at, hexAt(line, at, each.argb())));
        }
        if (kept.isEmpty()) rows.remove(row);
        else rows.put(row, kept);
    }

    private static int hexAt(String line, int at, int before) {
        if (line.charAt(at) != '#') return before;
        int end = at + 1;
        while (end < line.length() && Character.digit(line.charAt(end), 16) >= 0) end++;
        Integer argb = ColorValue.parseCssColor(line.substring(at, end));
        return argb == null ? before : argb;
    }

    /**
     * Lines were added or taken away at {@code atRow}: every row below is another one. A row split at {@code column},
     * and nothing of it replaced, takes what followed there along, after the {@code indent} characters put before it.
     */
    public void renumber(int atRow, int delta, int column, boolean replacing, int indent) {
        if (rows.isEmpty()) return;
        Map<Integer, List<Swatch>> moved = new HashMap<>();
        if (delta > 0 && !replacing) {
            List<Swatch> stay = new ArrayList<>(), follow = new ArrayList<>();
            for (Swatch each : on(atRow)) {
                if (each.column() < column) stay.add(each);
                else follow.add(new Swatch(each.column() - column + indent, each.argb()));
            }
            if (!stay.isEmpty()) moved.put(atRow, stay);
            if (!follow.isEmpty()) moved.put(atRow + delta, follow);
        }
        rows.forEach((row, swatches) -> {
            if (row < atRow) moved.put(row, swatches);
            else if (row > atRow && row + delta > atRow) moved.put(row + delta, swatches);
        });
        rows.clear();
        rows.putAll(moved);
    }

    public void clear() {
        rows.clear();
    }
}
