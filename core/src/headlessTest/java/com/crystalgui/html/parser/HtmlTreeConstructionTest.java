package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The browsers' shared tests of what tree a page makes: web-platform-tests' {@code html/syntax/parsing/resources}. */
public class HtmlTreeConstructionTest {

    /** What these need is no parser's: a script that runs, or a drop-down that copies its option into its button. */
    private static final Set<String> NOT_THE_PARSERS = new HashSet<>(Arrays.asList("scripted_adoption01.dat:1", "scripted_ark.dat:1",
            "scripted_foster01.dat:1", "scripted_foster01.dat:12", "scripted_webkit01.dat:1", "scripted_webkit01.dat:14",
            "webkit02.dat:692", "webkit02.dat:706", "webkit02.dat:732", "webkit02.dat:748"));

    record Case(String file, int line, String data, String context, Boolean scripting, String expected) {
    }

    private static List<Case> cases(String file, String text) {
        List<Case> out = new ArrayList<>();
        String part = "", context = null;
        Boolean scripting = null;
        List<String> data = new ArrayList<>(), document = new ArrayList<>();
        int at = 0, start = 0;
        // At \n alone: a carriage return is part of what some tests read
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
        lines.add("#data");
        for (String line : lines) {
            at++;
            if (line.equals("#data") && !part.equals("#data")) {
                if (start > 0) {
                    while (!document.isEmpty() && document.get(document.size() - 1).isEmpty()) document.remove(document.size() - 1);
                    out.add(new Case(file, start, String.join("\n", data), context, scripting, String.join("\n", document)));
                }
                part = line;
                start = at;
                context = null;
                scripting = null;
                data.clear();
                document.clear();
            } else if (!part.equals("#document") && (line.equals("#errors") || line.equals("#new-errors") || line.equals("#document"))) {
                part = line;
            } else if (line.equals("#document-fragment") && !part.equals("#document")) {
                part = line;
            } else if (line.equals("#script-on")) {
                scripting = true;
            } else if (line.equals("#script-off")) {
                scripting = false;
            } else if (line.equals("#description")) {
                part = line;
            } else {
                switch (part) {
                    case "#data" -> data.add(line);
                    case "#document-fragment" -> context = line;
                    case "#document" -> document.add(line);
                    default -> {
                    }
                }
            }
        }
        return out;
    }

    static HtmlNode context(String written) {
        if (written.startsWith("svg ")) return HtmlNode.element(HtmlNode.Space.SVG, written.substring(4), new ArrayList<>());
        if (written.startsWith("math ")) return HtmlNode.element(HtmlNode.Space.MATHML, written.substring(5), new ArrayList<>());
        return HtmlNode.element(written);
    }

    /** As the tests write a tree. */
    static String written(HtmlNode page) {
        StringBuilder out = new StringBuilder();
        for (HtmlNode each : page.children()) write(each, 1, out);
        return out.length() == 0 ? "" : out.substring(0, out.length() - 1);
    }

    private static String space(HtmlNode.Space space) {
        return space == HtmlNode.Space.SVG ? "svg " : space == HtmlNode.Space.MATHML ? "math " : "";
    }

    private static void write(HtmlNode node, int depth, StringBuilder out) {
        String indent = "| " + "  ".repeat(depth - 1);
        switch (node.kind()) {
            case DOCTYPE -> {
                String id = node.attribute("public"), system = node.attribute("system");
                out.append(indent).append("<!DOCTYPE ").append(node.name());
                if (!id.isEmpty() || !system.isEmpty()) out.append(" \"").append(id).append("\" \"").append(system).append('"');
                out.append(">\n");
            }
            case TEXT -> out.append(indent).append('"').append(node.text()).append("\"\n");
            case COMMENT -> out.append(indent).append("<!-- ").append(node.text()).append(" -->\n");
            case INSTRUCTION -> out.append(indent).append("<?").append(node.name()).append(' ').append(node.text()).append("?>\n");
            default -> {
                out.append(indent).append('<').append(space(node.space())).append(node.name()).append(">\n");
                TreeSet<String> sorted = new TreeSet<>();
                for (HtmlAttribute each : node.attributes()) {
                    sorted.add((each.prefix() == null ? "" : each.prefix() + " ") + each.name() + "=\"" + each.value() + "\"");
                }
                for (String each : sorted) out.append(indent).append("  ").append(each).append('\n');
                if (node.content() != null) {
                    out.append(indent).append("  content\n");
                    for (HtmlNode each : node.content().children()) write(each, depth + 2, out);
                }
                for (HtmlNode each : node.children()) write(each, depth + 1, out);
            }
        }
    }

    @Test
    public void everyPageMakesTheTreeItShould() throws IOException {
        int run = 0;
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, String> file : Html5libTests.files("tree-construction").entrySet()) {
            for (Case each : cases(file.getKey(), file.getValue())) {
                if (NOT_THE_PARSERS.contains(each.file + ":" + each.line)) continue;
                run++;
                String made;
                try {
                    HtmlNode in = each.context == null ? null : context(each.context);
                    made = written(HtmlParser.parse(each.data, in, Boolean.TRUE.equals(each.scripting)));
                } catch (RuntimeException | StackOverflowError e) {
                    made = e.toString() + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : "");
                }
                if (!made.equals(each.expected)) {
                    wrong.add(each.file + ":" + each.line + "  " + each.data + "\nexpected\n" + each.expected + "\nmade\n" + made);
                }
            }
        }
        assertTrue("the tests are here", run > 1800);
        assertEquals(wrong.size() + " of " + run + ":\n\n" + String.join("\n\n", wrong.subList(0, Math.min(Integer.getInteger("html.shown", 12), wrong.size()))), 0, wrong.size());
    }
}
