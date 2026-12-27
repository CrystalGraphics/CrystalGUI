package com.crystalgui.harness.scene.conformance;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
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

    /**
     * What a browser's own sheet adds to CSS's initial values, which {@code CssDefaults.WEB} gives the page; at no
     * specificity so a test's rules beat them.
     */
    private static final String BROWSER = """
            :where(span, a, b, i, em, strong, code, sup, sub, small, big, abbr, font, u, s, label, q, cite, var, kbd,
                   samp, mark, time, nobr, bdi, bdo, dfn, ins, del, tt) { display: inline; }
            :where(html) { display: flow-root; width: 800px; height: 600px; color: #000000; font-size: 16px; font-family: "Times New Roman";
                           white-space-collapse: collapse; }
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
            :where(u, ins) { text-decoration-line: underline; }
            :where(s, strike, del) { text-decoration-line: line-through; }
            :where(sub) { vertical-align: sub; font-size: smaller; }
            :where(sup) { vertical-align: super; font-size: smaller; }
            :where(small) { font-size: smaller; }
            :where(big) { font-size: larger; }
            :where(.wpt-text) { display: inline; }
            :where(br[data-wpt-line]) { height: 1lh; }
            /* Inside an inline element a br is a preserved newline: a block there breaks nothing */
            :where(span, a, b, i, em, strong, code, font, u, s, small, big, label, mark) > br:not([data-wpt-line]) { display: inline; }
            :where(span, a, b, i, em, strong, code, font, u, s, small, big, label, mark) > br:not([data-wpt-line])::before { content: "\\A"; white-space: pre; }
            :where(ruby) { display: ruby; }
            :where(rt) { display: ruby-text; font-size: 50%; line-height: normal; }
            :where(rp) { display: none; }
            :where(nobr) { white-space: nowrap; }
            :where([dir="ltr"]) { direction: ltr; }
            :where([dir="rtl"]) { direction: rtl; }
            :where(bdo) { unicode-bidi: bidi-override; }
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
                         pointer-events: none; isolation: isolate; }
            .wpt-bits { position: fixed !important; left: 640px !important; top: 596px !important; flex-direction: row !important; height: 4px !important; z-index: 2147483647 !important; display: flex !important; }
            .wpt-bit { width: 9px !important; height: 4px !important; display: block !important; }
            .wpt-on { background-color: #000000 !important; }
            .wpt-off { background-color: #FFFFFF !important; }
            """;

    private static final StyleSheet STAGE_SHEET = StyleSheet.parse(STAGE, "the wpt css stage"),
            BROWSER_SHEET = StyleSheet.parse(BROWSER, "a browser's defaults");

    /** The index in cells, read back from the picture: a wrong picture shows another number. */
    static final int BITS = 16;
    /** Where the cells are: a row from here, {@code CELL} wide each. */
    static final int BITS_X = 640, BITS_Y = 596, CELL = 9;

    /** An element named as an HTML tag, its attributes there for selectors. */
    private static final class Tag extends UIElement {
        final Map<String, String> attributes = new HashMap<>();

        Tag(String tag) {
            // Element names here are lowercase; inline SVG's and MathML's aren't
            super(Name.of(tag.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "-")));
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

    CssPage(int index, Path tree) {
        this.index = index;
        this.tree = tree;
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
        stage.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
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
                    testSheet = StyleSheet.parse(text(part[1]), "a wpt test " + index);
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
                        parent.append(new UIText(text(part[2])).addClass("wpt").addClass("wpt-text"));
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
