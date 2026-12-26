package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A CSS rendering test: a tree and a stylesheet prepared from Chromium's own parse of the page, elements named as their
 * HTML tags, text as {@code UIText}. No theme: a browser's defaults stand in for this engine's, so starting values that
 * differ by design are not what is measured.
 */
final class CssPage implements Page {

    /** A browser's defaults, at no specificity so a test's rules beat them. */
    private static final String BROWSER = """
            :where(.wpt) { box-sizing: content-box; flex-shrink: 1; flex-direction: row; white-space-collapse: collapse; }
            :where(html, body, div, p, h1, h2, h3, h4, h5, h6, ul, ol, li, dl, dt, dd, pre, blockquote, figure, hr,
                   section, article, header, footer, nav, main, aside, address, center, form, fieldset, legend, menu,
                   br, caption, x, y, z) { display: block; }
            :where(span, a, b, i, em, strong, code, sup, sub, small, big, abbr, font, u, s, label, q, cite, var, kbd,
                   samp, mark, time, nobr, bdi, bdo, dfn, ins, del, tt) { display: inline; }
            :where(html) { width: 800px; height: 600px; color: #000000; font-size: 16px; font-family: "Times New Roman"; }
            :where(body) { margin: 8px; }
            :where(p, dl, ul, ol, menu) { margin-top: 1em; margin-bottom: 1em; }
            :where(ul, ol, menu) { padding-left: 40px; }
            :where(li) { display: list-item; }
            :where(ul, menu) { list-style-type: disc; }
            :where(ol) { list-style-type: decimal; }
            :where(ul ul, ol ul) { list-style-type: circle; margin-top: 0; margin-bottom: 0; }
            *::marker { position: absolute; right: 100%; white-space: pre; }
            :where(dd) { margin-left: 40px; }
            :where(blockquote, figure) { margin: 1em 40px; }
            :where(h1) { font-size: 2em; margin-top: 0.67em; margin-bottom: 0.67em; font-weight: bold; }
            :where(h2) { font-size: 1.5em; margin-top: 0.83em; margin-bottom: 0.83em; font-weight: bold; }
            :where(h3) { font-size: 1.17em; margin-top: 1em; margin-bottom: 1em; font-weight: bold; }
            :where(h4) { margin-top: 1.33em; margin-bottom: 1.33em; font-weight: bold; }
            :where(h5) { font-size: 0.83em; margin-top: 1.67em; margin-bottom: 1.67em; font-weight: bold; }
            :where(h6) { font-size: 0.67em; margin-top: 2.33em; margin-bottom: 2.33em; font-weight: bold; }
            :where(b, strong) { font-weight: bold; }
            :where(i, em, cite, var, address, dfn) { font-style: italic; }
            :where(pre, code, kbd, samp, tt) { font-family: monospace; }
            :where(pre) { white-space: pre; margin-top: 1em; margin-bottom: 1em; }
            :where(center) { text-align: center; }
            :where(table) { display: table; border-spacing: 2px; }
            :where(thead) { display: table-header-group; }
            :where(tbody) { display: table-row-group; }
            :where(tfoot) { display: table-footer-group; }
            :where(tr) { display: table-row; }
            :where(td, th) { display: table-cell; padding: 1px; }
            :where(th) { font-weight: bold; text-align: center; }
            """;

    private static final String STAGE = """
            .wpt-stage { width: 800px; height: 600px; background-color: #FFFFFF; overflow: hidden; display: block;
                         pointer-events: none; }
            .wpt-bits { position: fixed; left: 660px; top: 596px; flex-direction: row; height: 4px; z-index: 2147483647; }
            .wpt-bit { width: 10px; height: 4px; }
            .wpt-on { background-color: #000000; }
            .wpt-off { background-color: #FFFFFF; }
            """;

    private static final StyleSheet STAGE_SHEET = StyleSheet.parse(STAGE, "the wpt css stage"),
            BROWSER_SHEET = StyleSheet.parse(BROWSER, "a browser's defaults");

    /** The index in cells, read back from the picture: a wrong picture shows another number. */
    static final int BITS = 14;

    /** An element named as an HTML tag, its attributes there for selectors. */
    private static final class Tag extends UIElement {
        final Map<String, String> attributes = new HashMap<>();

        Tag(String tag) {
            super(Name.of(tag));
        }

        @Override
        @Nullable
        public String attributeText(String name) {
            String written = attributes.get(name);
            return written != null ? written : super.attributeText(name);
        }
    }

    private final int index;
    private final Path tree;
    private StyleEngine styles;
    private UIElement stage;
    @Nullable
    private Tag html;
    @Nullable
    private StyleSheet testSheet, canvasSheet;

    /** The at-rules whose names every document shares. */
    private static final Pattern SHARED = Pattern.compile(
            "@(font-face|counter-style|custom-media|function|location|font-palette-values|font-feature-values|mixin)\\b");

    private final String shared;

    CssPage(int index, Path tree) throws IOException {
        this.index = index;
        this.tree = tree;
        this.shared = declarations(tree);
    }

    @Override
    public String shared() {
        return shared;
    }

    /** The test's at-rules whose names every document shares, as written. */
    private static String declarations(Path tree) throws IOException {
        StringBuilder out = new StringBuilder();
        for (String line : Files.readAllLines(tree, StandardCharsets.UTF_8)) {
            if (!line.startsWith("S\t")) continue;
            String css = text(line.substring(2));
            Matcher rule = SHARED.matcher(css);
            while (rule.find()) {
                int at = css.indexOf('{', rule.start()), depth = 0;
                for (; at >= 0 && at < css.length(); at++) {
                    if (css.charAt(at) == '{') depth++;
                    else if (css.charAt(at) == '}' && --depth == 0) break;
                }
                out.append(css, rule.start(), at < 0 ? css.length() : Math.min(at + 1, css.length())).append('\n');
            }
        }
        return out.toString();
    }

    @Override
    public int index() {
        return index;
    }

    @Override
    public Comparison comparison() {
        return Comparison.CSS;
    }

    @Override
    public void build(UIDocument document) throws Exception {
        styles = document.styles();
        styles.addStylesheet(STAGE_SHEET);
        styles.addStylesheet(BROWSER_SHEET);
        UIElement top = new UIElement();
        stage = new UIElement().addClass("wpt-stage");
        top.append(stage);
        UIElement bits = new UIElement().addClass("wpt-bits");
        for (int b = 0; b < BITS; b++) {
            bits.append(new UIElement().addClass("wpt-bit").addClass((index >> b & 1) == 1 ? "wpt-on" : "wpt-off"));
        }
        top.append(bits);
        Pages.fill(document, top);
        List<UIElement> open = new ArrayList<>();
        Tag last = null;
        for (String line : Files.readAllLines(tree, StandardCharsets.UTF_8)) {
            String[] part = line.split("\t", -1);
            switch (part[0]) {
                case "S" -> {
                    testSheet = StyleSheet.parse(text(part[1]), "a wpt test");
                    styles.addStylesheet(testSheet);
                }
                case "A" -> {
                    String value = text(part[2]);
                    if (last == null) break;
                    last.attributes.put(part[1], value);
                    if (part[1].equals("id")) last.setId(value);
                    if (part[1].equals("class")) {
                        for (String each : value.trim().split("\\s+")) if (!each.isEmpty()) last.addClass(each);
                    }
                }
                case "E", "T" -> {
                    int depth = Integer.parseInt(part[1]);
                    while (open.size() > depth) open.remove(open.size() - 1);
                    UIElement parent = open.isEmpty() ? stage : open.get(open.size() - 1);
                    if (part[0].equals("T")) {
                        parent.append(new UIText(text(part[2])).addClass("wpt"));
                    } else {
                        last = new Tag(part[2]);
                        last.addClass("wpt");
                        if (html == null) html = last;
                        parent.append(last);
                        open.add(last);
                    }
                }
                default -> {
                }
            }
        }
    }

    @Override
    public void settle(int age) {
        if (age == 1) canvasBackground();
    }

    @Override
    public void dispose() {
        if (testSheet != null) styles.removeStylesheet(testSheet);
        if (canvasSheet != null) styles.removeStylesheet(canvasSheet);
    }

    /** The page's canvas takes the root's background, or the body's where the root has none, as CSS has it. */
    private void canvasBackground() {
        if (html == null) return;
        int argb = html.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
        if ((argb >>> 24) == 0) {
            for (var child : html.children()) {
                if (child instanceof Tag tag && tag.name().local().equals("body")) argb = tag.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
            }
        }
        if ((argb >>> 24) == 0) return;
        canvasSheet = StyleSheet.parse(String.format(".wpt-stage { background-color: #%06X%02X; }", argb & 0xFFFFFF, argb >>> 24), "a canvas background");
        styles.addStylesheet(canvasSheet);
    }

    private static String text(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
