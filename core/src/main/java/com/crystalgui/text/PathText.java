package com.crystalgui.text;

/**
 * Lets a label wrap a long path between its folders, as {@code <wbr>} does on a web page. Text wraps as in Chrome,
 * which doesn't break after a slash, so a path too long for its line is otherwise cut between letters.
 *
 * <pre>{@code
 * Tooltip.attach(tab, PathText.breakable(resource.path()));
 * new UIText(PathText.breakable("Could not read " + file));   // any message that may hold a path
 * }</pre>
 *
 * <p>The result holds zero-width spaces: show it, and keep the original for copying, comparing and opening.</p>
 */
public final class PathText {

    private static final char ZERO_WIDTH_SPACE = '\u200B';

    private PathText() {}

    /** {@code text} with a break opportunity after each run of {@code /} or {@code \}; the same string without one. */
    public static String breakable(String text) {
        StringBuilder out = null;
        int copied = 0;
        for (int i = 0; i + 1 < text.length(); i++) {
            if (!separator(text.charAt(i)) || separator(text.charAt(i + 1))) continue;
            if (out == null) out = new StringBuilder(text.length() + 16);
            out.append(text, copied, i + 1).append(ZERO_WIDTH_SPACE);
            copied = i + 1;
        }
        return out == null ? text : out.append(text, copied, text.length()).toString();
    }

    private static boolean separator(char c) {
        return c == '/' || c == '\\';
    }
}
