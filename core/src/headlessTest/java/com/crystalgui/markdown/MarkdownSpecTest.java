package com.crystalgui.markdown;

import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Every example of the CommonMark spec, and GitHub's for what it adds, as trees: what we make of the Markdown against what a
 * browser makes of the HTML the example gives.
 */
public class MarkdownSpecTest {

    /** Examples ours differs from on purpose, by the reason. */
    private static final Map<String, String> OTHERWISE = new HashMap<>();

    static {
        for (int each : new int[] {602, 606, 608, 611, 612}) OTHERWISE.put("commonmark.json " + each, "GitHub links a bare address");
        for (int each : new int[] {170, 171, 172, 173, 176, 178}) {
            OTHERWISE.put("commonmark.json " + each, "GitHub shows a script, a style and a textarea as text");
        }
        OTHERWISE.put("gfm-extensions.json 20", "it only asks for no crash");
    }

    @Test
    public void commonMark() throws IOException {
        run("commonmark.json");
    }

    @Test
    public void gitHub() throws IOException {
        run("gfm.json");
    }

    @Test
    public void gitHubsOwnTests() throws IOException {
        run("gfm-extensions.json");
    }

    private static void run(String file) throws IOException {
        JsonArray examples = read(file);
        List<String> wrong = new ArrayList<>();
        for (JsonElement each : examples) {
            JsonArray example = each.getAsJsonArray();
            String name = example.get(0).getAsString();
            String wanted = shown(HtmlParser.document("<!doctype html>" + example.get(2).getAsString()));
            String made = shown(MarkdownHtml.of(example.get(1).getAsString()));
            if (!wanted.equals(made) && !OTHERWISE.containsKey(file + " " + name.split(" ")[0])) {
                wrong.add(name + "\n--- markdown\n" + example.get(1).getAsString() + "--- wanted\n" + wanted + "--- made\n" + made);
            }
        }
        System.out.println("MARKDOWN " + file + ": " + (examples.size() - wrong.size()) + " of " + examples.size());
        assertTrue(String.join("\n\n", wrong), wrong.isEmpty());
    }

    private static JsonArray read(String file) throws IOException {
        try (InputStream in = MarkdownSpecTest.class.getResourceAsStream("spec-examples.zip"); ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry entry = zip.getNextEntry(); entry != null; entry = zip.getNextEntry()) {
                if (entry.getName().equals(file)) return new JsonParser().parse(new InputStreamReader(zip, StandardCharsets.UTF_8)).getAsJsonArray();
            }
        }
        throw new IOException(file);
    }

    /** The tree a line each, without what a browser shows no difference for, and what we add for links and the sheet. */
    private static String shown(HtmlNode page) {
        StringBuilder out = new StringBuilder();
        for (HtmlNode each : page.first("html").children()) show(each, 0, false, out);
        return out.toString();
    }

    private static void show(HtmlNode node, int depth, boolean kept, StringBuilder out) {
        String indent = "  ".repeat(depth);
        if (node.kind() == HtmlNode.Kind.TEXT) {
            String text = kept ? node.text() : node.text().replaceAll("[ \\t\\n]+", " ").trim();
            if (!text.isEmpty()) out.append(indent).append('"').append(text).append("\"\n");
            return;
        }
        if (node.kind() != HtmlNode.Kind.ELEMENT) {
            out.append(indent).append(node.kind()).append(' ').append(node.text()).append('\n');
            return;
        }
        out.append(indent).append('<').append(node.name());
        List<HtmlAttribute> attributes = new ArrayList<>(node.attributes());
        attributes.sort(Comparator.comparing(HtmlAttribute::name));
        for (HtmlAttribute each : attributes) {
            boolean ours = each.name().equals("id") && node.name().matches("h[1-6]")
                    || each.name().startsWith("data-footnote") || each.name().equals("aria-label")
                    || each.name().equals("class") && (each.value().contains("task-list") || each.value().equals("markdown-body"));
            if (!ours) out.append(' ').append(each.name()).append('=').append(each.value());
        }
        out.append(">\n");
        for (HtmlNode child : node.children()) show(child, depth + 1, kept || node.is("pre") || node.is("textarea"), out);
    }

    @Test
    public void aNodeRemembersWhereItWasWritten() {
        String text = "---\ntitle: Quests\n---\n# Quests\n\nBring **five** fangs, <b>now</b>.\n\n- one\n- two\n";
        HtmlNode page = MarkdownHtml.of(text);
        assertEquals("# Quests", text.substring(page.first("h1").from(), page.first("h1").to()));
        assertEquals("**five**", text.substring(page.first("strong").from(), page.first("strong").to()));
        assertEquals("<b>now</b>", text.substring(page.first("b").from(), page.first("b").to()));
        assertEquals("- one", text.substring(page.first("li").from(), page.first("li").to()));
        assertEquals("quests", page.first("h1").attribute("id"));
    }

    @Test
    public void htmlAndMarkdownNest() {
        HtmlNode page = MarkdownHtml.of("<div align=center>\n\n**Bold** and <details><summary>*More*</summary></details>\n\n</div>\n\nAfter");
        assertEquals("center", page.first("div").attribute("align"));
        assertEquals("p", page.first("div").children().stream().filter(n -> n.kind() == HtmlNode.Kind.ELEMENT).findFirst().get().name());
        assertEquals("em", page.first("summary").children().get(0).name());
        assertEquals("body", page.first("body").children().get(page.first("body").children().size() - 2).parent().name());
    }

    /** What IntelliJ's page has beyond GitHub's: definition lists, and marked words. */
    @Test
    public void definitionListsAndMarkedWords() {
        same("Wolf\n: An *animal* that\nhowls.\n: It eats first.\n\nAfter",
                "<dl><dt>Wolf</dt><dd>An <em>animal</em> that howls.</dd><dd>It eats first.</dd></dl><p>After</p>");
        same("One\nTwo\n: Both", "<dl><dt>One</dt><dt>Two</dt><dd>Both</dd></dl>");
        same("Wolf\n\n: Howls\n\n  - twice\n\n: Eats", "<dl><dt>Wolf</dt><dd><p>Howls</p><ul><li>twice</li></ul></dd><dd>Eats</dd></dl>");
        same(": alone", "<p>: alone</p>");
        same("a\n:b", "<p>a :b</p>");
        same("==so== a==b =c=", "<p><mark>so</mark> a==b =c=</p>");
        same("Title\n==", "<h1>Title</h1>");
    }

    private static void same(String markdown, String html) {
        assertEquals(markdown, shown(HtmlParser.document("<!doctype html>" + html)), shown(MarkdownHtml.of(markdown)));
    }
}
