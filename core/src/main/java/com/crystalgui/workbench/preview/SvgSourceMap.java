package com.crystalgui.workbench.preview;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Where each element of an XML text starts and ends, numbered in the order their start tags come, as
 * {@code SvgNode.sourceIndex} counts them.
 *
 * <pre>{@code
 * SvgSourceMap map = SvgSourceMap.of(text);
 * int element = map.at(caret);          // the innermost one around the caret, or -1
 * int offset = map.start(node.sourceIndex());
 * }</pre>
 *
 * <p>Reads unfinished text as far as it goes: an element never closed runs to the end.</p>
 */
final class SvgSourceMap {

    private final List<int[]> elements = new ArrayList<>();   // start, end (past the last '>'), parent

    static SvgSourceMap of(CharSequence text) {
        SvgSourceMap map = new SvgSourceMap();
        String s = text.toString();
        int length = s.length();
        Deque<Integer> open = new ArrayDeque<>();
        int at = s.indexOf('<');
        while (at >= 0 && at + 1 < length) {
            int next;
            if (s.startsWith("<!--", at)) next = past(s, "-->", at + 4);
            else if (s.startsWith("<![CDATA[", at)) next = past(s, "]]>", at + 9);
            else if (s.startsWith("<?", at)) next = past(s, "?>", at + 2);
            else if (s.startsWith("<!", at)) next = declaration(s, at);
            else {
                next = tagEnd(s, at + 1);
                if (s.charAt(at + 1) == '/') {
                    if (!open.isEmpty()) map.elements.get(open.pop())[1] = next;
                } else if (Character.isLetter(s.charAt(at + 1)) || s.charAt(at + 1) == '_') {
                    boolean empty = next >= 2 && s.charAt(next - 1) == '>' && s.charAt(next - 2) == '/';
                    map.elements.add(new int[]{at, empty ? next : length, open.isEmpty() ? -1 : open.peek()});
                    if (!empty) open.push(map.elements.size() - 1);
                }
            }
            at = s.indexOf('<', next);
        }
        return map;
    }

    /** The innermost element around {@code offset}, or -1. */
    int at(int offset) {
        int found = -1;
        for (int i = 0; i < elements.size(); i++) {
            int[] each = elements.get(i);
            if (each[0] > offset) break;
            if (offset < each[1]) found = i;
        }
        return found;
    }

    /** The element {@code element} is in, or -1. */
    int parent(int element) {
        return elements.get(element)[2];
    }

    /** Where {@code element}'s start tag begins, or -1 where there is none so numbered. */
    int start(int element) {
        return element < 0 || element >= elements.size() ? -1 : elements.get(element)[0];
    }

    private static int past(String s, String end, int from) {
        int found = s.indexOf(end, from);
        return found < 0 ? s.length() : found + end.length();
    }

    /** Past a tag's {@code >}, which an attribute's value may hold. */
    private static int tagEnd(String s, int from) {
        char quote = 0;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return i + 1;
            } else if (c == '<') {
                // Still being typed
                return i;
            }
        }
        return s.length();
    }

    /** Past a DOCTYPE, with the subset in brackets it may have. */
    private static int declaration(String s, int from) {
        int brackets = 0;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '[') brackets++;
            else if (c == ']') brackets--;
            else if (c == '>' && brackets <= 0) return i + 1;
        }
        return s.length();
    }
}
