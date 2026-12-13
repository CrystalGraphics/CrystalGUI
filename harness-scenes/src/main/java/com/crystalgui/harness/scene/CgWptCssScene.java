package com.crystalgui.harness.scene;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * Draws web-platform-tests' CSS rendering tests one after another on an 800 by 600 white stage, a capture each, for a
 * script (run it at {@code -Dharness.width=800 -Dharness.height=600}, so viewport units match; the bottom right 140 by
 * 4 pixels number the capture). A script to compare with what Chromium draws. Not a pass or fail by itself.
 *
 * <p>A test is a tree and a stylesheet prepared from Chromium's own parse of the page: elements named as their HTML
 * tags, text as {@code UIText}. A browser's default styles stand in for this engine's, so starting values that differ by
 * design are not what is measured.</p>
 *
 * <p>{@code -Dcrystalgui.harness.wpt.manifest=<file>}: one test a line, {@code index<TAB>tree file}. Captures
 * {@code t<index>}; {@code <index><TAB>ok|failed} lines go to {@code -Dcrystalgui.harness.wpt.log}.</p>
 */
public class CgWptCssScene extends UiDocumentScene {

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

    private static final int SETTLE = 20, BACKGROUND = 12, WAIT = 3, BITS = 14;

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

    private final List<String[]> tests = new ArrayList<>();
    private Path log;
    private UIElement stage, bits;
    @Nullable
    private Tag html;
    @Nullable
    private StyleSheet testSheet, canvasSheet;
    private int next, phase;

    /** No theme stack: a page starts with a browser's defaults and nothing of this engine's. */
    @Override
    protected boolean bare() {
        return true;
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(STAGE, "the wpt css stage"));
        styles.addStylesheet(StyleSheet.parse(BROWSER, "a browser's defaults"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        try {
            for (String line : Files.readAllLines(Paths.get(System.getProperty("crystalgui.harness.wpt.manifest")))) {
                if (!line.isBlank()) tests.add(line.split("\t"));
            }
            log = Paths.get(System.getProperty("crystalgui.harness.wpt.log", "load.txt"));
            Files.writeString(log, "");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        UIElement top = new UIElement();
        stage = new UIElement().addClass("wpt-stage");
        top.append(stage);
        bits = new UIElement().addClass("wpt-bits");
        top.append(bits);
        return top;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (next >= tests.size()) {
            if (++phase > WAIT) finish();
            return;
        }
        if (phase == 0) {
            String[] test = tests.get(next);
            document().execute(() -> load(test));
        } else if (phase == BACKGROUND) {
            document().execute(this::canvasBackground);
        } else if (phase == SETTLE) {
            ctx.getArtifactService().requestCapture("t" + tests.get(next)[0]);
        }
        if (++phase > SETTLE + 1) {
            phase = 0;
            next++;
        }
    }

    private void load(String[] test) {
        StyleEngine styles = document().styles();
        stage.removeAll();
        if (testSheet != null) styles.removeStylesheet(testSheet);
        if (canvasSheet != null) styles.removeStylesheet(canvasSheet);
        testSheet = canvasSheet = null;
        html = null;
        // The test's index in cells, read back from the capture: a stale frame shows another number
        bits.removeAll();
        int index = Integer.parseInt(test[0]);
        for (int b = 0; b < BITS; b++) bits.append(new UIElement().addClass("wpt-bit").addClass((index >> b & 1) == 1 ? "wpt-on" : "wpt-off"));
        boolean ok = false;
        try {
            List<UIElement> open = new ArrayList<>();
            Tag last = null;
            for (String line : Files.readAllLines(Paths.get(test[1]), StandardCharsets.UTF_8)) {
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
            ok = true;
        } catch (IOException | RuntimeException | StackOverflowError e) {
            ok = false;
        }
        try {
            Files.writeString(log, test[0] + "\t" + (ok ? "ok" : "failed") + "\n", StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // the capture still tells
        }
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
        document().styles().addStylesheet(canvasSheet);
    }

    private static String text(String encoded) {
        return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
    }
}
