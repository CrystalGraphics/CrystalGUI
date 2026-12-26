package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Draws web-platform-tests' {@code svg/} files one after another on an 800 by 600 white stage, a capture each, for a
 * script to compare with what Chromium draws. Not a pass or fail by itself.
 *
 * <p>{@code -Dcrystalgui.harness.wpt.time=<seconds>} holds every test's animation clock there instead of letting it run.</p>
 *
 * <p>{@code -Dcrystalgui.harness.wpt.manifest=<file>}: one test a line, {@code index<TAB>path<TAB>kind<TAB>margin}, the
 * path relative to {@code -Dcrystalgui.harness.wpt.root}; {@code kind} {@code svg} for a standalone file and
 * {@code html} for a page whose one {@code svg} is taken out of it; {@code margin} {@code 0} or {@code 8}, the pixels round the page's svg.
 * Captures {@code t<index>}; {@code <index><TAB>ok|failed} lines go to {@code load.txt} beside them.</p>
 */
public class CgWptSvgScene extends UiDocumentScene {

    private static final String STYLES = """
            /* Nothing is hovered: a page's <title> would open a tooltip over the picture */
            .stage { width: 800px; height: 600px; background-color: #FFFFFF; overflow: hidden; flex-direction: column;
                     pointer-events: none; }
            .fill { width: 800px; height: 600px; }
            .bits { flex-direction: row; height: 10px; margin-top: 10px; }
            .bit { width: 10px; height: 10px; }
            .on { background-color: #000000; }
            .off { background-color: #FFFFFF; }
            .m0 { margin: 0; }
            .m8 { margin: 8px; }
            /* A browser page starts at 16px Times, which the W3C pages are laid out in */
            .stage svg { font-size: 16px; font-family: "Times New Roman"; }
            /* A standalone file's percentages are of the window */
            .window { width: 800px; height: 600px; align-items: flex-start; }
            """;
    private static final int SETTLE = 9, WAIT = 3;
    private static final Pattern FAMILY = Pattern.compile("font-family=([\"])([^\"']+)\\1");
    private static final Pattern STANDALONE_SIZE = Pattern.compile("<svg\\b[^>]*\\s(width|height)\\s*=\\s*[\"'](?!100%)[^\"']*[\"']", Pattern.DOTALL);

    private final List<String[]> tests = new ArrayList<>();
    private Path root;
    private Path log;
    private UIElement stage, bits;
    private int next, phase;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the wpt svg scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        root = Paths.get(System.getProperty("crystalgui.harness.wpt.root", "."));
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
        stage = new UIElement().addClass("stage");
        top.append(stage);
        bits = new UIElement().addClass("bits");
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
        } else if (phase == SETTLE) {
            ctx.getArtifactService().requestCapture("t" + tests.get(next)[0]);
        }
        if (++phase > SETTLE + 1) {
            phase = 0;
            next++;
        }
    }

    private void load(String[] test) {
        stage.removeAll();
        // The test's index in twelve cells, read back from the capture: a stale frame shows another number
        bits.removeAll();
        int index = Integer.parseInt(test[0]);
        for (int b = 0; b < 12; b++) bits.append(new UIElement().addClass("bit").addClass((index >> b & 1) == 1 ? "on" : "off"));
        boolean ok = false;
        try {
            String text = Files.readString(root.resolve(test[1]), StandardCharsets.UTF_8);
            String margin = test.length > 3 ? test[3] : "0";
            if (test[2].equals("html")) text = extract(text);
            if (!text.contains("xmlns=\"http://www.w3.org/2000/svg\"") && !text.contains("xmlns='http://www.w3.org/2000/svg'")) {
                text = text.replaceFirst("<svg\\b", "<svg xmlns=\"http://www.w3.org/2000/svg\"");
            }
            // A browser falls back to its default font, Times, where nothing a list names loads
            text = FAMILY.matcher(text).replaceAll("font-family=$1$2, 'Times New Roman'$1");
            SvgElement svg = SvgElement.parse(text);
            if (svg != null) {
                // -Dcrystalgui.harness.wpt.time=<seconds>: the animation clock held there, for SMIL against a browser's
                String frozen = System.getProperty("crystalgui.harness.wpt.time");
                if (frozen != null) svg.pauseAnimations().setCurrentTime(Float.parseFloat(frozen));
                if (test[2].equals("svg") && !STANDALONE_SIZE.matcher(text).find()) svg.addClass("fill");
                UIElement page = new UIElement();
                page.addClass("0".equals(margin) ? "m0" : "m8");
                if (test[2].equals("svg")) page.addClass("window");
                page.append(svg);
                stage.append(page);
                ok = true;
            }
        } catch (IOException | RuntimeException e) {
            ok = false;
        }
        try {
            Files.writeString(log, test[0] + "\t" + (ok ? "ok" : "failed") + "\n",
                    StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // the capture still tells
        }
    }

    /** The one svg of a page: from its first {@code <svg} to its last {@code </svg>}. */
    private static String extract(String page) {
        Matcher open = Pattern.compile("<svg\\b", Pattern.CASE_INSENSITIVE).matcher(page);
        if (!open.find()) return page;
        int end = page.toLowerCase().lastIndexOf("</svg>");
        return end < 0 ? page.substring(open.start()) : page.substring(open.start(), end + 6);
    }
}
