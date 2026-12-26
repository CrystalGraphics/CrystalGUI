package com.crystalgui.harness.scene;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.image.CgImage;
import com.crystalgraphics.image.CgImages;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

import dev.vfyjxf.taffy.style.TaffyPosition;
import java.util.Base64;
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
 * {@code html} for a page whose {@code svg}s are taken out of it; {@code margin} {@code 0} or {@code 8}, the pixels round the page's svg.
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
            .m20 { margin: 20px; }
            /* A browser page starts at 16px Times, which the W3C pages are laid out in */
            .stage svg { font-size: 16px; font-family: "Times New Roman"; }
            /* A standalone file's percentages are of the window */
            .window { width: 800px; height: 600px; align-items: flex-start; }
            """;
    private static final int SETTLE = 9, WAIT = 3, HOLD_LIMIT = 3600, UPLOAD = 90;
    private static final Pattern DATA_IMAGE = Pattern.compile("href\\s*=\\s*[\"'](data:image/(?!svg)[^\"']+)[\"']");
    private static final Pattern WOFF = Pattern.compile("url\\(\\s*['\"]?([\\w./-]+\\.woff)['\"]?\\s*\\)");

    private static String inline(String text, Path beside) throws IOException {
        Matcher found = WOFF.matcher(text);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            Path file = beside.resolve(found.group(1));
            if (!Files.exists(file)) continue;
            found.appendReplacement(out, "url(data:font/woff;base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(file)) + ")");
        }
        return found.appendTail(out).toString();
    }

    private static final Pattern SHORTHAND = Pattern.compile("(?<![-\\w])font:[^;}\"]+");
    private static final Pattern FAMILY = Pattern.compile("font-family=\"([^\"]+)\"");
    private static final Pattern STANDALONE_SIZE = Pattern.compile("<svg\\b[^>]*\\s(width|height)\\s*=\\s*[\"'](?!100%)[^\"']*[\"']", Pattern.DOTALL);

    private final List<String[]> tests = new ArrayList<>();
    private Path root;
    private Path log;
    private UIElement stage, bits;
    private int next, phase, waited, uploading;
    /**
     * Null until the test is loaded, then its {@code data:} pictures, which decode on a worker: it is photographed once
     * they are on the GPU.
     */
    private volatile List<CgImage> decoding;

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
            decoding = null;
            document().execute(() -> load(test));
        } else if (phase == SETTLE - 3 && waited++ < HOLD_LIMIT && held()) {
            return;
        } else if (phase == SETTLE) {
            ctx.getArtifactService().requestCapture("t" + tests.get(next)[0]);
        }
        if (++phase > SETTLE + 1) {
            phase = 0;
            waited = 0;
            uploading = 0;
            next++;
        }
    }

    private boolean held() {
        List<CgImage> images = decoding;
        if (images == null) return true;
        if (images.isEmpty()) return false;
        return images.stream().anyMatch(image -> !image.ready() && image.error() == null) || uploading++ < UPLOAD;
    }

    private void load(String[] test) {
        stage.removeAll();
        List<CgImage> pictures = new ArrayList<>();
        // The test's index in twelve cells, read back from the capture: a stale frame shows another number
        bits.removeAll();
        int index = Integer.parseInt(test[0]);
        for (int b = 0; b < 12; b++) bits.append(new UIElement().addClass("bit").addClass((index >> b & 1) == 1 ? "on" : "off"));
        boolean ok = false;
        try {
            String text = Files.readString(root.resolve(test[1]), StandardCharsets.UTF_8);
            String margin = test.length > 3 ? test[3] : "0";
            boolean html = test[2].equals("html");
            if (html && text.contains("<body style=\"margin:20px\">")) margin = "20";
            UIElement page = new UIElement();
            page.addClass("m" + margin);
            if (!html) page.addClass("window");
            ok = true;
            for (String source : html ? drawings(text) : List.of(viewportUnits(text))) {
                if (!source.contains("xmlns=\"http://www.w3.org/2000/svg\"") && !source.contains("xmlns='http://www.w3.org/2000/svg'")) {
                    source = source.replaceFirst("<svg\\b", "<svg xmlns=\"http://www.w3.org/2000/svg\"");
                }
                // A browser falls back to its default font, Times, where nothing a list names loads
                source = FAMILY.matcher(source).replaceAll("font-family=\"$1, 'Times New Roman'\"");
                source = SHORTHAND.matcher(source).replaceAll("$0, 'Times New Roman'");
                // The suite's fonts are files outside the game, which a sheet may not name: given to it written out
                source = inline(source, root.resolve(test[1]).getParent());
                SvgElement svg = SvgElement.parse(source);
                if (svg == null) {
                    ok = false;
                    break;
                }
                // -Dcrystalgui.harness.wpt.time=<seconds>: the animation clock held there, for SMIL against a browser's
                String frozen = System.getProperty("crystalgui.harness.wpt.time");
                if (frozen != null) svg.pauseAnimations().setCurrentTime(Float.parseFloat(frozen));
                if (!html && !STANDALONE_SIZE.matcher(source).find()) svg.addClass("fill");
                page.append(svg);
                for (Matcher m = DATA_IMAGE.matcher(source); m.find(); ) pictures.add(CgImages.of(m.group(1)));
            }
            if (ok && html) covers(text, page);
            if (ok) stage.append(page);
        } catch (IOException | RuntimeException e) {
            ok = false;
        }
        decoding = pictures;
        try {
            Files.writeString(log, test[0] + "\t" + (ok ? "ok" : "failed") + "\n",
                    StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // the capture still tells
        }
    }

    private static final Pattern COVER = Pattern.compile("<div style=\"position: absolute; background: (\\w+); "
            + "left: (\\d+)(?:px)?; top: (\\d+)(?:px)?; width: (\\d+)px; height: (\\d+)px\"></div>");

    /** A page's empty, absolutely placed boxes, which hide part of a drawing. */
    private static void covers(String source, UIElement page) {
        Matcher m = COVER.matcher(source);
        while (m.find()) {
            Integer colour = CgCssColors.parse(m.group(1));
            if (colour == null) continue;
            UIElement box = new UIElement();
            box.generalStyle(g -> g.background(CgUiImage.color(colour)));
            box.layout(l -> l.positionType(TaffyPosition.ABSOLUTE).left(Float.parseFloat(m.group(2)))
                    .top(Float.parseFloat(m.group(3))).width(Float.parseFloat(m.group(4))).height(Float.parseFloat(m.group(5))));
            page.append(box);
        }
    }

    private static final Pattern TAG = Pattern.compile("<(/?)svg\\b[^>]*?(/?)>", Pattern.CASE_INSENSITIVE);
    private static final Pattern OPEN_TAG = Pattern.compile("<[a-zA-Z][^>]*>");
    private static final Pattern UNQUOTED = Pattern.compile("(\\s[\\w:-]+=)([^\\s\"'>]+)(?=[\\s/>])(?=(?:[^\"']*([\"'])(?:(?!\\3).)*\\3)*[^\"']*$)");
    private static final Pattern PAGE_RULE = Pattern.compile("\\bsvg(?:#[\\w-]+)?\\s*\\{([^}]*)}");
    private static final Pattern STYLE = Pattern.compile("\\sstyle=[\"']");
    private static final Pattern SHEET = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL);
    private static final Pattern SVG_RULE = Pattern.compile("(?<=^|})\\s*svg(?:#[\\w-]+)?\\s*\\{[^}]*}");
    private static final Pattern BARE_VIEWBOX = Pattern.compile("\\sviewBox(?=[\\s/>])", Pattern.CASE_INSENSITIVE);
    private static final Pattern WINDOW = Pattern.compile("(\\d+(?:\\.\\d+)?)v([wh])\\b");

    /**
     * A page's drawings as XML, much as a browser's HTML parser reads them: each top-level {@code svg}, its attributes
     * quoted, the page's rules for {@code svg} on its root and its other head rules in a {@code <style>}. A hidden one
     * only holds what the next names.
     */
    private static List<String> drawings(String page) {
        StringBuilder rules = new StringBuilder();
        Matcher rule = PAGE_RULE.matcher(page);
        while (rule.find()) rules.append(rule.group(1).replaceAll("\\s+", " "));
        StringBuilder sheet = new StringBuilder();
        int first = page.indexOf("<svg");
        for (Matcher m = SHEET.matcher(first < 0 ? page : page.substring(0, first)); m.find(); ) {
            sheet.append(SVG_RULE.matcher(m.group(1).trim()).replaceAll(""));
        }
        String others = sheet.toString().isBlank() ? "" : "<style><![CDATA[" + sheet + "]]></style>";
        List<String> out = new ArrayList<>();
        String hidden = "";
        Matcher tag = TAG.matcher(page);
        int depth = 0, start = 0;
        while (tag.find()) {
            if (tag.group(1).isEmpty()) {
                if (depth++ == 0) start = tag.start();
                if (!tag.group(2).isEmpty()) depth--;
                continue;
            }
            if (--depth > 0) continue;
            String svg = quoted(page.substring(start, tag.end()));
            int body = svg.indexOf('>') + 1;
            String head = svg.substring(0, body);
            if (head.contains("display: none") || head.contains("display:none")) {
                hidden = "<defs>" + svg.substring(body, svg.lastIndexOf("</")) + "</defs>";
                continue;
            }
            if (rules.length() > 0) {
                // The element's own style is written after the page's, so it wins
                Matcher own = STYLE.matcher(head);
                String sizes = rules.toString().trim();
                head = own.find() ? head.substring(0, own.end()) + sizes + ';' + head.substring(own.end())
                        : head.replaceFirst("<svg\\b", "<svg style=\"" + sizes + "\"");
            }
            if (svg.contains("xlink:") && !head.contains("xmlns:xlink")) {
                head = head.replaceFirst("<svg\\b", "<svg xmlns:xlink=\"http://www.w3.org/1999/xlink\"");
            }
            out.add(head + others + hidden + svg.substring(body));
            hidden = "";
        }
        return out;
    }

    private static String quoted(String svg) {
        return OPEN_TAG.matcher(svg).replaceAll(found -> Matcher.quoteReplacement(BARE_VIEWBOX.matcher(
                UNQUOTED.matcher(found.group()).replaceAll("$1\"$2\"").replace(" viewbox=", " viewBox="))
                .replaceAll(" viewBox=\"\"")));
    }

    /**
     * {@code vw} and {@code vh} of the 800 by 600 window a browser draws the file in, not of the harness's. A nested
     * {@code <svg>}'s are left: a browser does not size one by them.
     */
    private static String viewportUnits(String text) {
        int root = text.indexOf("<svg");
        return OPEN_TAG.matcher(text).replaceAll(tag -> Matcher.quoteReplacement(
                tag.start() > root && tag.group().startsWith("<svg") ? tag.group() : inWindow(tag.group())));
    }

    private static String inWindow(String tag) {
        return WINDOW.matcher(tag).replaceAll(found ->
                Float.parseFloat(found.group(1)) * (found.group(2).equals("w") ? 8f : 6f) + "px");
    }
}
