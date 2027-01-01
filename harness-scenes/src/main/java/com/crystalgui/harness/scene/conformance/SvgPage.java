package com.crystalgui.harness.scene.conformance;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.crystalgraphics.api.paint.CgCssColors;
import com.crystalgraphics.harness.ui.HarnessThemes;
import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

import dev.vfyjxf.taffy.style.TaffyPosition;

/**
 * A file of web-platform-tests' {@code svg/}: a standalone one, or the {@code svg}s taken out of a page.
 * {@code -Dcrystalgui.harness.wpt.time=<seconds>} holds its animation clock there instead of letting it run.
 */
final class SvgPage implements Page {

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
            /* A standalone file's percentages are of the window */
            .window { width: 800px; height: 600px; align-items: flex-start; }
            """;
    private static final StyleSheet SHEET_OF_STAGE = StyleSheet.parse(STYLES, "the wpt svg scene");

    private static final Pattern DATA_IMAGE = Pattern.compile("href\\s*=\\s*[\"'](data:image/(?!svg)[^\"']+)[\"']");
    private static final Pattern FONT_FILE = Pattern.compile("url\\(\\s*['\"]?([\\w./-]+\\.(woff|ttf|otf))['\"]?\\s*\\)");
    private static final Pattern LINKED = Pattern.compile("<(?:\\w+:)?link\\b[^>]*\\brel\\s*=\\s*[\"']stylesheet[\"'][^>]*>");
    private static final Pattern HREF = Pattern.compile("\\bhref\\s*=\\s*[\"']([^\"']+)[\"']");

    /** The file {@code name} means in a page beside {@code beside}: from the suite's root where it starts with a slash. */
    private Path suiteFile(String name, Path beside) {
        return name.startsWith("/") ? root.resolve(name.substring(1)) : beside.resolve(name);
    }

    private static final Pattern ROOT = Pattern.compile("<svg\\b[^>]*>");

    /**
     * A browser page starts at 16px Times, which the W3C pages are laid out in. Given as attributes where the root has
     * none: a rule would beat the drawing's own.
     */
    private static String pageFont(String source) {
        Matcher tag = ROOT.matcher(source);
        if (!tag.find()) return source;
        String add = "";
        if (!tag.group().matches("(?s).*\\sfont-size\\s*=.*")) add += " font-size=\"16\"";
        if (!tag.group().matches("(?s).*\\sfont-family\\s*=.*")) add += " font-family=\"Times New Roman\"";
        int at = tag.start() + "<svg".length();
        return source.substring(0, at) + add + source.substring(at);
    }

    private String inline(String text, Path beside) throws IOException {
        Matcher found = FONT_FILE.matcher(text);
        StringBuilder out = new StringBuilder();
        while (found.find()) {
            Path file = suiteFile(found.group(1), beside);
            if (!Files.exists(file)) continue;
            found.appendReplacement(out, "url(data:font/" + found.group(2) + ";base64,"
                    + Base64.getEncoder().encodeToString(Files.readAllBytes(file)) + ")");
        }
        return found.appendTail(out).toString();
    }

    private static final Pattern SHORTHAND = Pattern.compile("(?<![-\\w])font:[^;}\"]+");
    private static final Pattern FAMILY = Pattern.compile("font-family=\"([^\"]+)\"");
    private static final Pattern RULE_FAMILY = Pattern.compile("([^{}<>]*)(\\{[^{}<]*?(?<![-\\w])font-family\\s*:[^;{}!<]+)");

    /** The same fallback in a sheet's rules; {@code @font-face} names one family, so it is left alone. */
    private static String sheetFamilies(String source) {
        return SHEET.matcher(source).replaceAll(sheet -> Matcher.quoteReplacement(RULE_FAMILY.matcher(sheet.group())
                .replaceAll(rule -> Matcher.quoteReplacement(rule.group(1).contains("@font-face") ? rule.group()
                        : rule.group(1) + rule.group(2).stripTrailing() + ", Times New Roman"))));
    }

    private static final Pattern STYLE_FAMILY = Pattern.compile("style=\"[^\"]*?(?<![-\\w])font-family\\s*:[^;\"!]+");
    private static final Pattern STANDALONE_SIZE = Pattern.compile("<svg\\b[^>]*\\s(width|height)\\s*=\\s*[\"'](?!100%)[^\"']*[\"']", Pattern.DOTALL);

    private final int index;
    private final Path root;
    private final String path, kind, margin;
    private final List<CgImage> pictures = new ArrayList<>();

    SvgPage(int index, Path root, String path, String kind, String margin) {
        this.index = index;
        this.root = root;
        this.path = path;
        this.kind = kind;
        this.margin = margin;
    }

    @Override
    public int index() {
        return index;
    }

    @Override
    public Comparison comparison() {
        return Comparison.SVG;
    }

    /** Its {@code data:} pictures decode on a worker. */
    @Override
    public boolean ready() {
        return pictures.stream().allMatch(image -> image.ready() || image.error() != null);
    }

    @Override
    public void build(UIDocument document) throws IOException {
        StyleEngine styles = document.styles();
        HarnessThemes.install(styles, null);
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(SHEET_OF_STAGE);
        // Each drawing has its file's address, as in a browser, so what it names beside it loads
        String files = CgIO.projectNamespace("wpt");
        CgIO.mount(files, root);
        UIElement stage = new UIElement().addClass("stage");
        Pages.fill(document, stage);
        String text = Files.readString(root.resolve(path), StandardCharsets.UTF_8);
            // The sheets the page links, as Ahem's
            for (Matcher link = LINKED.matcher(text); link.find(); ) {
                Matcher href = HREF.matcher(link.group());
                if (!href.find()) continue;
                Path sheet = suiteFile(href.group(1), root.resolve(path).getParent());
                if (Files.exists(sheet)) styles.addStylesheet(StyleSheet.parse(inline(Files.readString(sheet), sheet.getParent())));
            }
            String margin = this.margin;
            boolean html = kind.equals("html");
            if (html && text.contains("<body style=\"margin:20px\">")) margin = "20";
            UIElement page = new UIElement();
            page.addClass("m" + margin);
            if (!html) page.addClass("window");
            boolean ok = true;
            for (String source : html ? drawings(text) : List.of(viewportUnits(text))) {
                if (!source.contains("xmlns=\"http://www.w3.org/2000/svg\"") && !source.contains("xmlns='http://www.w3.org/2000/svg'")) {
                    source = source.replaceFirst("<svg\\b", "<svg xmlns=\"http://www.w3.org/2000/svg\"");
                }
                // A browser falls back to its default font, Times, where nothing a list names loads
                source = FAMILY.matcher(source).replaceAll("font-family=\"$1, 'Times New Roman'\"");
                source = SHORTHAND.matcher(source).replaceAll("$0, 'Times New Roman'");
                source = STYLE_FAMILY.matcher(source).replaceAll("$0, Times New Roman");
                source = sheetFamilies(source);
                // The suite's fonts are files outside the game, which a sheet may not name: given to it written out
                source = inline(source, root.resolve(path).getParent());
                source = pageFont(source);
                SvgElement svg = SvgElement.parse(source);
                if (svg == null) {
                    ok = false;
                    break;
                }
                svg.svgDocument().base(files + ":" + path);
                // -Dcrystalgui.harness.wpt.time=<seconds>: the animation clock held there, for SMIL against a browser's
                String frozen = System.getProperty("crystalgui.harness.wpt.time");
                if (frozen != null) svg.pauseAnimations().setCurrentTime(Float.parseFloat(frozen));
                if (!html && !STANDALONE_SIZE.matcher(source).find()) svg.addClass("fill");
                page.append(svg);
                for (Matcher m = DATA_IMAGE.matcher(source); m.find(); ) pictures.add(CgImages.of(m.group(1)));
            }
            if (ok && html) {
                covers(text, page);
                body(text, page, styles);
            }
            if (!ok) throw new IllegalStateException("no drawing in " + path);
            stage.append(page);
    }

    private static final Pattern NESTING = Pattern.compile("<(/?)(div|section|p|span|table|td|svg)\\b[^>]*?(/?)>");

    /** Whether a page lays a drawing out inside its own boxes, so it takes HTML layout to place it. */
    static boolean laidOut(Path page) {
        try {
            int depth = 0;
            for (Matcher m = NESTING.matcher(Files.readString(page, StandardCharsets.UTF_8)); m.find(); ) {
                boolean closes = !m.group(1).isEmpty();
                if (m.group(2).equals("svg")) {
                    if (!closes && depth > 0) return true;
                } else if (m.group(3).isEmpty()) {
                    depth += closes ? -1 : 1;
                }
            }
            return false;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** The size and transform a page gives its {@code body}, which the drawings are sized and placed by. */
    private static void body(String source, UIElement page, StyleEngine styles) {
        StringBuilder box = new StringBuilder();
        for (Matcher rule = BODY_RULE.matcher(source); rule.find(); ) {
            for (Matcher m = BODY_BOX.matcher(rule.group(1)); m.find(); ) box.append(m.group()).append(';');
        }
        if (box.length() == 0) return;
        page.addClass("body");
        styles.addStylesheet(StyleSheet.parse(".body { " + box + " }"));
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
    private static final Pattern PAGE_RULE = Pattern.compile("\\bsvg(#[\\w-]+)?\\s*\\{([^}]*)}");
    private static final Pattern STYLE = Pattern.compile("\\sstyle=[\"']");
    private static final Pattern SHEET = Pattern.compile("<style[^>]*>(.*?)</style>", Pattern.DOTALL);
    private static final Pattern BODY_RULE = Pattern.compile("(?<![-\\w.#])body\\s*\\{([^}]*)}");
    private static final Pattern BODY_BOX = Pattern.compile("(?<![-\\w])(width|height|transform|transform-origin)\\s*:[^;}]+");
    private static final Pattern BARE_VIEWBOX = Pattern.compile("\\sviewBox(?=[\\s/>])", Pattern.CASE_INSENSITIVE);
    private static final Pattern WINDOW = Pattern.compile("(\\d+(?:\\.\\d+)?)v([wh])\\b");

    /**
     * A page's drawings as XML, much as a browser's HTML parser reads them: each top-level {@code svg}, its attributes
     * quoted, the page's rules for {@code svg} on its root and its other head rules in a {@code <style>}. A hidden one
     * only holds what the next names.
     */
    private static List<String> drawings(String page) {
        StringBuilder sheet = new StringBuilder();
        int first = page.indexOf("<svg");
        for (Matcher m = SHEET.matcher(first < 0 ? page : page.substring(0, first)); m.find(); ) {
            sheet.append(m.group(1).trim());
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
            StringBuilder rules = new StringBuilder();
            for (Matcher rule = PAGE_RULE.matcher(page); rule.find(); ) {
                // A rule that names another element by id stays in the style sheet, for that element
                String id = rule.group(1);
                if (id != null && !Pattern.compile("\\sid=[\"']" + id.substring(1) + "[\"']").matcher(head).find()) continue;
                rules.append(rule.group(2).replaceAll("\\s+", " "));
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

    /** A document inside a {@code data:} address has a window of its own, so its units are left. */
    private static final Pattern DATA_ADDRESS = Pattern.compile("\"data:[^\"]*\"|'data:[^']*'");

    private static String inWindow(String tag) {
        StringBuilder out = new StringBuilder();
        Matcher data = DATA_ADDRESS.matcher(tag);
        int from = 0;
        while (data.find()) {
            out.append(inPixels(tag.substring(from, data.start()))).append(data.group());
            from = data.end();
        }
        return out.append(inPixels(tag.substring(from))).toString();
    }

    private static String inPixels(String text) {
        return WINDOW.matcher(text).replaceAll(found ->
                Float.parseFloat(found.group(1)) * (found.group(2).equals("w") ? 8f : 6f) + "px");
    }
}
