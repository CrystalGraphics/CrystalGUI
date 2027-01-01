package com.crystalgui.harness.scene.conformance;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * A test's page as Chrome parsed it, from the file {@code tools/conformance/pictures/convert.py} wrote: {@code S} its one
 * stylesheet, then {@code E depth tag}, {@code A name value} and {@code T depth text}, each value in base64.
 */
final class ChromeTree {

    /** Names the file an element shows, where Chrome found one: an {@code img}, or a drawing of another kind. */
    private static final String PICTURE = "data-wpt-src";

    private ChromeTree() {
    }

    static HtmlPage.Source read(Path file) throws IOException {
        String css = "";
        HtmlNode document = HtmlNode.of(HtmlNode.Kind.DOCUMENT);
        List<HtmlNode> open = new ArrayList<>();
        HtmlNode last = null;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String[] part = line.split("\t", -1);
            switch (part[0]) {
                case "S" -> css = text(part[1]);
                case "A" -> {
                    if (last != null) attribute(last, part[1], text(part[2]));
                }
                case "E", "T" -> {
                    int depth = Integer.parseInt(part[1]);
                    while (open.size() > depth) open.remove(open.size() - 1);
                    HtmlNode parent = open.isEmpty() ? document : open.get(open.size() - 1);
                    if (part[0].equals("T")) {
                        parent.append(HtmlNode.text(text(part[2])));
                    } else {
                        // A drawing keeps its namespace and the case of its names: the view reads it as SVG
                        last = part[2].equals("svg") || parent.space() == HtmlNode.Space.SVG
                                ? HtmlNode.element(HtmlNode.Space.SVG, part[2], new ArrayList<>())
                                : HtmlNode.element(part[2].toLowerCase(Locale.ROOT));
                        parent.append(last);
                        open.add(last);
                    }
                }
                default -> {
                }
            }
        }
        return new HtmlPage.Source(document, css);
    }

    private static void attribute(HtmlNode element, String name, String value) {
        // The sheet has it as a rule, its files found; a drawing reads its own too, as rules reach no shape in it
        if (name.equals("style") && element.space() != HtmlNode.Space.SVG) return;
        if (!name.equals(PICTURE)) {
            // Written before the picture's own address, which is the one there is
            if (!name.equals("src") && !name.equals("srcset") && !name.equals("data")) element.offer(new HtmlAttribute(name, value));
            return;
        }
        if (!element.name().equals("svg")) {
            element.offer(new HtmlAttribute(element.is("object") ? "data" : "src", value));
            return;
        }
        String drawing = value.startsWith("data:") ? new String(Base64.getDecoder().decode(value.substring(value.indexOf(',') + 1)), StandardCharsets.UTF_8)
                : CgIO.loadSource(value);
        HtmlNode drawn = HtmlParser.fragment(drawing).first("svg");
        if (drawn != null) {
            element.parent().append(drawn);
            element.remove();
        }
    }

    private static String text(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
