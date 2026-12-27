package com.crystalgui.language.java;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Where a Java file starts: its first type and that type's {@code public static void main(String[])}, read off the
 * text as {@link ProjectSourceSymbols} reads a declaration.
 *
 * <pre>{@code
 * JavaEntryPoint start = JavaEntryPoint.in(source);      // null for a file with no main
 * if (start != null) mark(start.typeRow(), start.mainRow());
 * }</pre>
 *
 * <p>Only what {@code ScriptHost} can run: a {@code main} in a nested type or a second one of the file isn't.</p>
 *
 * @param type    the type's name
 * @param typeRow the row its name is on, counted from 0
 * @param mainRow the row {@code main} is on
 */
public record JavaEntryPoint(String type, int typeRow, int mainRow) {

    private static final Pattern MAIN = Pattern.compile("void\\s+main\\s*\\(\\s*(?:final\\s+)?(?:java\\.lang\\.)?String"
            + "\\s*(?:\\[\\s*]\\s*\\w+|\\.\\.\\.\\s*\\w+|\\w+\\s*\\[\\s*])\\s*\\)");

    @Nullable
    public static JavaEntryPoint in(@Nullable String source) {
        // Nearly every file has none, and a tree asks about each it shows
        if (source == null || !source.contains("main")) return null;
        String type = null;
        int typeAt = 0;
        boolean isInterface = false;
        Set<String> modifiers = new HashSet<>();
        int depth = 0;
        int at = 0;
        while (at < source.length()) {
            char here = source.charAt(at);
            if (source.startsWith("//", at)) {
                at = endOr(source, source.indexOf('\n', at), 0);
            } else if (source.startsWith("/*", at)) {
                at = endOr(source, source.indexOf("*/", at + 2), 2);
            } else if (source.startsWith("\"\"\"", at)) {
                at = pastTextBlock(source, at + 3);
            } else if (here == '"' || here == '\'') {
                at = ProjectSourceSymbols.pastLiteral(source, at, here);
            } else if (Character.isJavaIdentifierStart(here)) {
                int start = at;
                at = ProjectSourceSymbols.pastIdentifier(source, at);
                String word = source.substring(start, at);
                boolean annotation = start > 0 && source.charAt(start - 1) == '@';
                if (depth == 0 && type == null && !annotation && declares(word)) {
                    int name = ProjectSourceSymbols.skipSpace(source, at);
                    int end = ProjectSourceSymbols.pastIdentifier(source, name);
                    // `record` is a name everywhere else
                    if (end == name) continue;
                    type = source.substring(name, end);
                    typeAt = name;
                    isInterface = word.equals("interface");
                    at = end;
                } else if (depth == 1 && word.equals("void")) {
                    Matcher main = MAIN.matcher(source).region(start, source.length());
                    if (main.lookingAt() && modifiers.contains("static") && (isInterface || modifiers.contains("public"))) {
                        return new JavaEntryPoint(type, rowOf(source, typeAt), rowOf(source, source.indexOf("main", start)));
                    }
                } else if (depth == 1) {
                    modifiers.add(word);
                }
            } else {
                if (here == '{') depth++;
                // A second type of the file: nothing starts it
                if (here == '}' && --depth == 0 && type != null) return null;
                if (here == '{' || here == '}' || here == ';') modifiers.clear();
                at++;
            }
        }
        return null;
    }

    private static boolean declares(String word) {
        return word.equals("class") || word.equals("interface") || word.equals("enum") || word.equals("record");
    }

    private static int pastTextBlock(String source, int at) {
        while (at < source.length() && !source.startsWith("\"\"\"", at)) at += source.charAt(at) == '\\' ? 2 : 1;
        return Math.min(source.length(), at + 3);
    }

    private static int endOr(String source, int found, int past) {
        return found < 0 ? source.length() : found + past;
    }

    private static int rowOf(String source, int offset) {
        int row = 0;
        for (int i = 0; i < offset; i++) if (source.charAt(i) == '\n') row++;
        return row;
    }
}
