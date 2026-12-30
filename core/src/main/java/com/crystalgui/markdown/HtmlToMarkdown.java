package com.crystalgui.markdown;

import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HTML as Markdown, for what is pasted from a web page, a word processor or a spreadsheet. A port of Turndown's rules
 * and its GFM plugin's (MIT, Dom Christie).
 *
 * <pre>{@code
 * HtmlToMarkdown.of("<h1>Wolves</h1><p>They <b>howl</b>.</p>");   // "# Wolves\n\nThey **howl**."
 * HtmlToMarkdown.of("<table><tr><th>Item</th></tr><tr><td>Bone</td></tr></table>");
 * }</pre>
 *
 * <ul>
 *   <li>Nothing is run and nothing is fetched. A picture keeps its address; one carried inside the HTML is left as its
 *       description.</li>
 *   <li>Parses the whole string, so call it off the frame thread for a large page.</li>
 * </ul>
 */
public final class HtmlToMarkdown {

    private static final Set<String> IGNORED = new HashSet<>(Arrays.asList("head", "script", "style", "meta", "title",
            "noscript", "template", "button", "input", "select", "textarea", "iframe", "object", "svg"));
    private static final Set<String> BLOCKS = new HashSet<>(Arrays.asList("address", "article", "aside", "body",
            "caption", "center", "dd", "details", "dialog", "dir", "div", "dl", "dt", "fieldset", "figcaption", "figure",
            "footer", "form", "h1", "h2", "h3", "h4", "h5", "h6", "header", "html", "main", "menu", "nav", "p", "section",
            "summary", "tbody", "tfoot", "thead", "tr"));
    private static final Pattern SPACES = Pattern.compile("[ \\t\\r\\n\\f]+");
    private static final Pattern LANGUAGE = Pattern.compile("(?:language|lang|highlight-source)-([\\w+#-]+)");
    private static final Pattern ORDERED_LOOKALIKE = Pattern.compile("^(\\d+)\\. ");

    private HtmlToMarkdown() {
    }

    public static String of(String html) {
        return of(HtmlParser.document(html));
    }

    public static String of(HtmlNode page) {
        StringBuilder out = new StringBuilder();
        children(page, out);
        return tidy(out.toString());
    }

    /** No runs of blank lines, none at either end. */
    private static String tidy(String markdown) {
        String tidy = markdown.replaceAll("\n{3,}", "\n\n");
        int from = 0, to = tidy.length();
        while (from < to && tidy.charAt(from) == '\n') from++;
        while (to > from && Character.isWhitespace(tidy.charAt(to - 1))) to--;
        return tidy.substring(from, to);
    }

    private static void children(HtmlNode node, StringBuilder out) {
        for (HtmlNode child : node.children()) node(child, out);
    }

    private static String inside(HtmlNode node) {
        StringBuilder out = new StringBuilder();
        children(node, out);
        return out.toString();
    }

    private static void node(HtmlNode node, StringBuilder out) {
        if (node.kind() == HtmlNode.Kind.TEXT) {
            text(node.text(), out);
            return;
        }
        if (node.kind() != HtmlNode.Kind.ELEMENT) return;
        String tag = node.name().toLowerCase(Locale.ROOT);
        if (IGNORED.contains(tag) || hidden(node)) return;
        switch (tag) {
            case "h1", "h2", "h3", "h4", "h5", "h6" -> {
                String content = oneLine(inside(node));
                if (content.isEmpty()) return;
                block(out, "######".substring(0, tag.charAt(1) - '0') + " " + content);
            }
            case "br" -> out.append("  \n");
            case "hr" -> block(out, "---");
            case "blockquote" -> {
                String content = tidy(inside(node));
                if (!content.isEmpty()) block(out, "> " + content.replace("\n", "\n> "));
            }
            case "ul", "ol" -> list(node, out);
            case "li" -> block(out, "- " + tidy(inside(node)));
            case "pre" -> fence(node, out);
            case "code", "kbd", "samp", "tt" -> code(node.text(), out);
            case "a" -> link(node, out);
            case "img" -> picture(node, out);
            case "table" -> table(node, out);
            case "em", "i", "cite", "var" -> wrap(out, "_", inside(node), styled(node, "font-style", "normal"));
            case "strong", "b" -> wrap(out, "**", inside(node), styled(node, "font-weight", "normal")
                    || styled(node, "font-weight", "400"));
            case "del", "s", "strike" -> wrap(out, "~~", inside(node), false);
            default -> {
                if (BLOCKS.contains(tag)) block(out, tidy(inside(node)));
                else styledRun(node, out);
            }
        }
    }

    private static boolean hidden(HtmlNode node) {
        return node.attribute("hidden") != null || styled(node, "display", "none");
    }

    private static boolean styled(HtmlNode node, String property, String value) {
        String style = node.attribute("style");
        if (style == null) return false;
        for (String declaration : style.split(";")) {
            int colon = declaration.indexOf(':');
            if (colon > 0 && declaration.substring(0, colon).trim().equalsIgnoreCase(property)
                    && declaration.substring(colon + 1).trim().toLowerCase(Locale.ROOT).startsWith(value)) {
                return true;
            }
        }
        return false;
    }

    /** A span as Google Docs writes bold and italic. */
    private static void styledRun(HtmlNode node, StringBuilder out) {
        String content = inside(node);
        boolean bold = styled(node, "font-weight", "bold") || styled(node, "font-weight", "700")
                || styled(node, "font-weight", "800") || styled(node, "font-weight", "900");
        StringBuilder run = new StringBuilder();
        if (bold) wrap(run, "**", content, false);
        else run.append(content);
        if (styled(node, "font-style", "italic")) {
            String marked = run.toString();
            run.setLength(0);
            wrap(run, "_", marked, false);
        }
        append(out, run.toString());
    }

    private static void text(String raw, StringBuilder out) {
        String collapsed = SPACES.matcher(raw).replaceAll(" ");
        boolean startsLine = out.length() == 0 || out.charAt(out.length() - 1) == '\n';
        if (collapsed.startsWith(" ") && (startsLine || out.charAt(out.length() - 1) == ' ')) collapsed = collapsed.substring(1);
        if (!collapsed.isEmpty()) out.append(escape(collapsed.replace('\u00a0', ' '), startsLine));
    }

    /** What Markdown would otherwise read as its own marks. */
    private static String escape(String text, boolean startsLine) {
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // An underscore inside a word opens nothing
            boolean mark = c == '\\' || c == '*' || c == '`' || c == '[' || c == ']'
                    || c == '_' && !(i > 0 && i + 1 < text.length() && Character.isLetterOrDigit(text.charAt(i - 1))
                            && Character.isLetterOrDigit(text.charAt(i + 1)));
            if (mark) out.append('\\');
            out.append(c);
        }
        String escaped = out.toString();
        if (!startsLine) return escaped;
        if (escaped.startsWith("#") || escaped.startsWith(">") || escaped.startsWith("- ") || escaped.startsWith("+ ")
                || escaped.startsWith("---") || escaped.startsWith("===") || escaped.startsWith("~~~")) {
            return "\\" + escaped;
        }
        Matcher ordered = ORDERED_LOOKALIKE.matcher(escaped);
        return ordered.find() ? ordered.group(1) + "\\. " + escaped.substring(ordered.end()) : escaped;
    }

    private static void block(StringBuilder out, String content) {
        if (content.isEmpty()) return;
        trimLine(out);
        if (out.length() > 0) out.append("\n\n");
        out.append(content).append("\n\n");
    }

    private static void trimLine(StringBuilder out) {
        while (out.length() > 0 && (out.charAt(out.length() - 1) == ' ' || out.charAt(out.length() - 1) == '\n')) {
            out.setLength(out.length() - 1);
        }
    }

    /** Appends inline content, without a second space or one at a line's start. */
    private static void append(StringBuilder out, String content) {
        if (content.startsWith(" ") && (out.length() == 0 || out.charAt(out.length() - 1) == ' '
                || out.charAt(out.length() - 1) == '\n')) {
            content = content.substring(1);
        }
        out.append(content);
    }

    /** Marks go inside the spaces around the content, or Markdown does not read them. */
    private static void wrap(StringBuilder out, String mark, String content, boolean plain) {
        String core = content.trim();
        if (plain || core.isEmpty() || core.contains("\n\n")) {
            append(out, content);
            return;
        }
        int at = content.indexOf(core);
        append(out, content.substring(0, at) + mark + core + mark + content.substring(at + core.length()));
    }

    private static String oneLine(String content) {
        return content.replace("  \n", " ").replaceAll("\\s*\n\\s*", " ").trim();
    }

    private static void list(HtmlNode list, StringBuilder out) {
        boolean ordered = list.is("ol");
        int number = 1;
        String start = list.attribute("start");
        if (start != null) {
            try {
                number = Integer.parseInt(start.trim());
            } catch (NumberFormatException ignored) {
                // Counted from one, as a browser does
            }
        }
        StringBuilder items = new StringBuilder();
        for (HtmlNode item : list.children()) {
            if (item.kind() != HtmlNode.Kind.ELEMENT) continue;
            if (!item.is("li")) {
                // A list put straight into a list belongs to the item before it
                StringBuilder under = new StringBuilder();
                node(item, under);
                String nested = tidy(under.toString());
                if (!nested.isEmpty()) items.append("\n  ").append(nested.replace("\n", "\n  "));
                continue;
            }
            String marker = ordered ? number++ + ". " : "- ";
            HtmlNode box = checkbox(item);
            String content = tidy(inside(item)).replaceAll("\n\n(?=(?:- |\\d+\\. ))", "\n");
            if (box != null) content = (box.attribute("checked") != null ? "[x] " : "[ ] ") + content.trim();
            String indent = "    ".substring(0, Math.min(4, marker.length()));   // the content column
            if (items.length() > 0) items.append('\n');
            items.append(marker).append(content.replace("\n", "\n" + indent));
        }
        boolean nested = list.parent() != null && list.parent().is("li");
        if (!nested) {
            block(out, items.toString());
            return;
        }
        trimLine(out);
        if (out.length() > 0) out.append('\n');
        out.append(items).append('\n');
    }

    @Nullable
    private static HtmlNode checkbox(HtmlNode item) {
        for (HtmlNode each : item.children()) {
            if (each.is("input") && "checkbox".equalsIgnoreCase(each.attribute("type"))) return each;
            if (each.is("p")) return checkbox(each);
        }
        return null;
    }

    private static void fence(HtmlNode pre, StringBuilder out) {
        HtmlNode code = pre.first("code");
        String text = pre.text();
        if (text.endsWith("\n")) text = text.substring(0, text.length() - 1);
        String language = "";
        for (HtmlNode each : new HtmlNode[]{code, pre, pre.parent()}) {
            String classes = each == null ? null : each.attribute("class");
            Matcher matcher = classes == null ? null : LANGUAGE.matcher(classes);
            if (matcher != null && matcher.find()) {
                language = matcher.group(1);
                break;
            }
        }
        String fence = "```";
        while (text.contains(fence)) fence += "`";
        block(out, fence + language + "\n" + text + "\n" + fence);
    }

    private static void code(String text, StringBuilder out) {
        String line = text.replace('\n', ' ');
        if (line.isEmpty()) return;
        String mark = "`";
        while (line.contains(mark)) mark += "`";
        String pad = line.startsWith("`") || line.endsWith("`") ? " " : "";
        out.append(mark).append(pad).append(line).append(pad).append(mark);
    }

    private static void link(HtmlNode node, StringBuilder out) {
        String content = inside(node);
        String href = node.attribute("href");
        if (href == null || href.isEmpty() || href.startsWith("javascript:") || href.startsWith("#")
                || content.contains("\n\n")) {
            append(out, content);
            return;
        }
        String label = content.trim();
        if (label.isEmpty()) return;
        String title = node.attribute("title");
        // A browser copies an address as a link to itself, which is that address and nothing to write around it
        if (isAddress(href, node.text().trim()) && (title == null || title.isEmpty() || title.equals(href))) {
            append(out, (content.startsWith(" ") ? " " : "") + href + (content.endsWith(" ") ? " " : ""));
            return;
        }
        if (title != null && !title.isEmpty()) href = address(href) + " \"" + title.replace("\"", "\\\"") + '"';
        else href = address(href);
        append(out, (content.startsWith(" ") ? " " : "") + "[" + label + "](" + href + ")"
                + (content.endsWith(" ") ? " " : ""));
    }

    /** Whether {@code words} are the web address {@code href}, and Markdown would link them whole if written bare. */
    private static boolean isAddress(String href, String words) {
        return words.equals(href) && (href.startsWith("http://") || href.startsWith("https://"))
                && href.indexOf(' ') < 0 && href.indexOf('<') < 0 && "?!.,:*_~'\")".indexOf(href.charAt(href.length() - 1)) < 0;
    }

    private static String address(String address) {
        return address.indexOf(' ') >= 0 || address.indexOf('(') >= 0 || address.indexOf(')') >= 0
                ? "<" + address + ">" : address;
    }

    private static void picture(HtmlNode node, StringBuilder out) {
        String src = node.attribute("src");
        String alt = node.attribute("alt");
        String label = alt == null ? "" : SPACES.matcher(alt).replaceAll(" ").trim();
        if (src == null || src.isEmpty() || src.startsWith("data:") || src.startsWith("file:")) {
            out.append(escape(label, false));
            return;
        }
        out.append("![").append(label).append("](").append(address(src)).append(')');
    }

    // ------------------------------------------------------------ tables

    private static void table(HtmlNode table, StringBuilder out) {
        List<HtmlNode> rows = new ArrayList<>();
        rows(table, rows);
        List<List<String>> cells = new ArrayList<>();
        List<HtmlNode> first = new ArrayList<>();
        int columns = 0;
        for (HtmlNode row : rows) {
            List<String> written = new ArrayList<>();
            for (HtmlNode cell : row.children()) {
                if (!cell.is("td") && !cell.is("th")) continue;
                if (cells.isEmpty()) first.add(cell);
                written.add(oneLine(tidy(inside(cell))).replace("|", "\\|"));
                for (int span = span(cell); span > 1; span--) written.add("");
            }
            if (written.isEmpty()) continue;
            columns = Math.max(columns, written.size());
            cells.add(written);
        }
        // A table of one cell lays a page out, and says nothing a paragraph would not
        if (columns < 2 && cells.size() < 2) {
            block(out, tidy(inside(table)));
            return;
        }
        StringBuilder markdown = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            row(markdown, cells.get(i), columns);
            if (i > 0) continue;
            markdown.append('\n').append('|');
            for (int column = 0; column < columns; column++) {
                markdown.append(' ').append(rule(column < first.size() ? first.get(column) : null)).append(" |");
            }
        }
        block(out, markdown.toString());
    }

    private static void row(StringBuilder out, List<String> cells, int columns) {
        if (out.length() > 0) out.append('\n');
        out.append('|');
        for (int column = 0; column < columns; column++) {
            out.append(' ').append(column < cells.size() ? cells.get(column) : "").append(" |");
        }
    }

    private static int span(HtmlNode cell) {
        String span = cell.attribute("colspan");
        try {
            return span == null ? 1 : Math.min(32, Integer.parseInt(span.trim()));
        } catch (NumberFormatException ignored) {
            return 1;
        }
    }

    private static String rule(@Nullable HtmlNode cell) {
        String align = cell == null ? null : cell.attribute("align");
        if (align == null && cell != null) {
            if (styled(cell, "text-align", "center")) align = "center";
            else if (styled(cell, "text-align", "right")) align = "right";
        }
        if ("center".equalsIgnoreCase(align)) return ":---:";
        return "right".equalsIgnoreCase(align) ? "---:" : "---";
    }

    private static void rows(HtmlNode node, List<HtmlNode> rows) {
        for (HtmlNode child : node.children()) {
            if (child.is("tr")) rows.add(child);
            else if (child.is("thead") || child.is("tbody") || child.is("tfoot")) rows(child, rows);
        }
    }
}
