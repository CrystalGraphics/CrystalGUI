package com.crystalgui.harness.scene.conformance;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.markdown.view.MarkdownView;
import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A page as {@link HtmlView} shows it.
 *
 * <pre>{@code
 * new HtmlPage(7, () -> HtmlPage.file(path));      // read by this engine, from the file Chrome was given
 * new HtmlPage(8, () -> ChromeTree.read(path));    // read by Chrome: the picture tests, whose sheets are prepared
 * }</pre>
 */
final class HtmlPage implements Page, HtmlHost {

    /** What to show, and a sheet over a browser's own; empty for none. */
    record Source(HtmlNode document, String css, boolean markdown) {
        Source(HtmlNode document, String css) {
            this(document, css, false);
        }
    }

    interface Reader {
        Source read() throws IOException;
    }

    private final int index;
    private final Reader reader;
    private final List<CgImage> pictures = new ArrayList<>();
    private boolean loaded;
    private HtmlView view;

    HtmlPage(int index, Reader reader) {
        this.index = index;
        this.reader = reader;
    }

    static Source file(Path file) throws IOException {
        // A file's address is one of the mounted set; a data: address is its own, quoted or not
        String text = Files.readString(file, StandardCharsets.UTF_8).replaceAll("url\\(([\"']?)(?!data:)", "url($1wpt:");
        return new Source(HtmlParser.document(text), "");
    }

    /** One of Markdown, and a sheet that sets the theme's variables and how far down it is. */
    static Source markdown(Path file, Path sheet) throws IOException {
        return new Source(MarkdownHtml.of(Files.readString(file, StandardCharsets.UTF_8)), Files.readString(sheet, StandardCharsets.UTF_8), true);
    }

    @Override
    public int index() {
        return index;
    }

    @Override
    public Comparison comparison() {
        return Comparison.CSS;
    }

    /** Its files are the page's own, mounted as {@code wpt:}. */
    @Override
    public String picture(String address) {
        if (address.isEmpty()) return address;
        String file = address.contains(":") ? address : "wpt:" + address;
        if (!file.endsWith(".svg") && !file.startsWith("data:image/svg")) pictures.add(CgImages.of(file));
        return file;
    }

    /** A picture decodes on a worker, and is laid out the frame after it lands. */
    @Override
    public boolean ready() {
        boolean was = loaded;
        loaded = pictures.stream().allMatch(image -> image.ready() || image.error() != null);
        return pictures.isEmpty() || was && loaded;
    }

    @Override
    public MediaQuery.Screen screen() {
        return new MediaQuery.Screen(800f, 600f, 1f, false);
    }

    @Override
    public void build(UIDocument document) throws Exception {
        document.styles().addStylesheet(Pages.STAGE_SHEET);
        UIElement top = new UIElement(), stage = new UIElement().addClass("wpt-stage");
        Source source = reader.read();
        view = source.markdown() ? new MarkdownView(this) : new HtmlView(this);
        if (!source.css().isEmpty()) view.addStylesheet(HtmlView.sheet(source.css(), "a wpt test " + index));
        view.show(source.document());
        // The window: what a height of 100% is of, and as much as the page behind it paints
        view.layout(l -> l.widthPercent(100f).heightPercent(100f));
        stage.append(view);
        top.append(stage);
        top.append(Pages.bits(index));
        Pages.fill(document, top);
    }

    /** Where every element is in the page, beside its picture: {@code tag x y width height}, in document order. */
    @Override
    public void dispose() {
        String out = System.getProperty("crystalgui.harness.conformance.out");
        if (out == null || !Boolean.getBoolean("crystalgui.harness.conformance.keep") || view == null) return;
        StringBuilder rects = new StringBuilder();
        rects(view.shadowRoot(), rects);
        try {
            Files.writeString(Path.of(out, "t" + index + ".rects"), rects);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void rects(UINode in, StringBuilder out) {
        for (UIElement child : in.children()) {
            if (child instanceof HtmlTag tag) {
                out.append(tag.html().tag());
                Box box = child.box();
                if (box == null) {
                    out.append(" -");
                } else {
                    float x = 0f, y = 0f;
                    for (Box at = box; at != null && at.node() != view; at = at.placedIn()) {
                        x += at.x();
                        y += at.y();
                    }
                    out.append(String.format(Locale.ROOT, " %.2f %.2f %.2f %.2f", x, y, box.width(), box.height()));
                }
                out.append('\n');
            }
            rects(child, out);
        }
    }
}
