package com.crystalgui.workbench.preview;

import com.crystalgui.workbench.WorkbenchSettings;
import com.crystalgui.widget.texteditor.part.FontSizePill;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.command.Commands;
import com.crystalgui.html.view.LinkBubble;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.html.view.HtmlView;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.markdown.view.MarkdownView;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.WorkbenchContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * A Markdown file as its text says it is now, saved or not.
 *
 * <p>Scrolling the text scrolls the page to the same place. Scrolling the page never moves the text.</p>
 */
public final class MarkdownPreview implements DocumentEditor {

    public static final String CLASS = "markdown-preview";

    /** The preview a command is about. */
    public static final DataKey<MarkdownPreview> MARKDOWN = DataKey.create("workbench.markdownPreview", MarkdownPreview.class);

    private static final String SCROLL = "markdown.scroll";
    /** The sizes its text can have, and the one its stylesheet is written at. */
    static final int LEAST = 8, MOST = 72;
    private static final float WRITTEN = 12f;

    private final WorkbenchContext workbench;
    private final Document document;
    private final Root root = new Root();
    private final ScrollerView scroller = new ScrollerView();
    private final LinkBubble bubble = new LinkBubble();
    private final FontSizePill pill = new FontSizePill(this::resetZoom);
    private final MarkdownView page = new MarkdownView(new Project());
    /** What the project's pictures on another computer are, by address; empty for one that isn't there. */
    private final Map<String, String> fetched = new HashMap<>();
    private boolean stale = true, refetched;
    /** The text's scroll offset the page was last put at. */
    private float followed = Float.NaN, kept = Float.NaN;
    /** The part of the page to go to once there is one, as a link names it. */
    @Nullable
    private String section;

    public MarkdownPreview(WorkbenchContext workbench, Document document) {
        this.workbench = workbench;
        this.document = document;
        root.addClass(CLASS);
        root.append(scroller).append(bubble).append(pill);
        scroller.append(page);
        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.whileConnected(() -> WorkbenchSettings.host(root, workbench).onChanged.connect(change -> resize()));
        root.onConnected(() -> {
            resize();
            root.document().scheduler().every(root, seconds -> tick());
            root.document().scheduler().afterLayout(root, seconds -> follow());
        });
    }

    @Override
    public UIElement view() {
        return root;
    }

    public MarkdownView page() {
        return page;
    }

    /** What the page scrolls in. */
    public ScrollerView scroller() {
        return scroller;
    }

    /** How big the page's text is, in pixels: every Markdown preview's. */
    public int fontSize() {
        return Math.max(LEAST, Math.min(MOST, workbench.resolve(WorkbenchSettings.PREVIEW_FONT_SIZE)));
    }

    /** Makes the text of every preview {@code steps} pixels bigger, and says so. */
    public void zoomBy(int steps) {
        zoomTo(Math.max(LEAST, Math.min(MOST, fontSize() + steps)));
    }

    public void resetZoom() {
        zoomTo(WorkbenchSettings.PREVIEW_FONT_SIZE.getDefaultValue());
    }

    private void zoomTo(int size) {
        WorkbenchSettings.host(root, workbench).set(WorkbenchSettings.EDITED_AT, WorkbenchSettings.PREVIEW_FONT_SIZE, size);
        resize();
        pill.show(size, WorkbenchSettings.PREVIEW_FONT_SIZE.getDefaultValue());
    }

    /** The whole page grows with its text, as a browser's zoom has it. What is at the top of the view stays there. */
    private void resize() {
        page.getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.ZOOM, fontSize() / WRITTEN);
    }

    /** Puts the part of the page that a link to {@code #name} means at the top, now or once the page is made. */
    public void showSection(String name) {
        section = name;
    }

    /** Whether {@code address} is a page for the browser, and not a file, a script or anything else. */
    public static boolean isWeb(String address) {
        return WebLink.of(address) != null;
    }

    private void tick() {
        if (root.box() == null) return;
        if (refetched && page.page() != null) {
            refetched = false;
            page.show(page.page());
        }
        if (section != null && page.page() != null && !stale) {
            page.scrollTo(section);
            section = null;
        }
        if (!stale) return;
        stale = false;
        Rope text = ((TextDocumentModel) document.model()).buffer().document();
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> MarkdownHtml.of(text.toString())).onDone(read -> {
            if (read != null) page.update(read);
        }).submit();
    }

    /** Puts the page where the text is, when the text was scrolled and only then. */
    private void follow() {
        if (page.page() == null || scroller.box() == null) return;
        if (!Float.isNaN(kept)) {
            scroller.box().setScroll(0f, kept);
            kept = Float.NaN;
        }
        PreviewSplit split = PreviewSplit.around(root);
        if (split == null || split.layout() != PreviewLayout.BOTH) return;
        TextEditor text = split.text().editor();
        float top = text.scrollTop();
        if (top == followed) return;
        boolean first = Float.isNaN(followed);
        followed = top;
        // Opened where it was last left: the text hasn't moved since
        // At once, not eased: the text eases already, and the page would trail behind it
        if (!first) scroller.box().setScroll(0f, Math.min(topOf(text), scroller.box().maxScrollTop()));
    }

    /** How far down the page is what the text has at its top. */
    private float topOf(TextEditor text) {
        float line = text.lineHeight();
        Rope source = text.buffer().document();
        int row = text.rowAtTopOfViewport(), start = source.lineStartOffset(row), length = source.lineEndOffset(row) - start;
        float into = line > 0f ? text.scrollTop() / line - (float) Math.floor(text.scrollTop() / line) : 0f;
        float at = start + into * (length + 1);
        HtmlNode body = page.page().first("body");
        float zoom = page.computedStyle().effectiveZoom() / scroller.computedStyle().effectiveZoom();
        float from = 0f, fromY = 0f, end = source.length(), endY = scroller.box().scrollHeight();
        for (HtmlNode each : body.children()) {
            if (each.kind() != HtmlNode.Kind.ELEMENT || each.from() < 0) continue;
            UIElement made = page.elementOf(each);
            Box box = made == null ? null : made.box();
            if (box == null) continue;
            float y = Box.originIn(box, scroller.box()).y + scroller.scrollTop();
            if (each.from() > at) {
                end = each.from();
                endY = y;
                break;
            }
            from = each.from();
            fromY = y;
            if (each.to() >= at && each.to() > each.from()) {
                end = each.to();
                endY = y + box.height() * zoom;
                break;
            }
            from = Math.max(each.from(), each.to());
            fromY = y + box.height() * zoom;
        }
        return end <= from ? fromY : fromY + (endY - fromY) * Math.min(1f, (at - from) / (end - from));
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        out.putFloat(SCROLL, scroller.scrollTop());
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        kept = in.getFloat(SCROLL, 0f);
    }

    @Override
    public void disposeView() {
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
    }

    private final class Root extends UIElement implements DataProvider {

        @Override
        public Object getData(DataKey<?> key) {
            return key == MARKDOWN ? MarkdownPreview.this : null;
        }

        @Override
        protected void registerCommands(Commands registry) {
            super.registerCommands(registry);
            MarkdownCommands.register();
        }

        @Override
        protected void bindKeys() {
            super.bindKeys();
            MarkdownCommands.bindKeys(keymap());
        }
    }

    /** The page's pictures and links, looked up beside the file and then from the project's folder. */
    private final class Project implements HtmlHost {

        @Override
        @Nullable
        public String picture(String address) {
            if (address.startsWith("data:") || WebLink.of(address) != null) return address;
            CgPath path = file(address);
            if (path == null) return null;
            String local = onDisk(path);
            if (local != null) return local;
            String known = fetched.get(path.toString());
            if (known != null) return known.isEmpty() ? null : known;
            fetched.put(path.toString(), "");
            workbench.workspace().read(Resource.of(path)).then(found -> {
                fetched.put(path.toString(), "data:" + type(path) + ";base64," + Base64.getEncoder().encodeToString(found.bytes()));
                refetched = true;
            });
            return null;
        }

        @Override
        public void open(String address) {
            if (WebLink.of(address) != null) {
                WebLink.open(WebLink.of(address));
                return;
            }
            CgPath path = file(address);
            if (path == null) return;
            int hash = address.indexOf('#');
            String part = hash < 0 ? "" : address.substring(hash + 1);
            if (path.equals(document.resource().asPath())) page.scrollTo(part);
            else workbench.openFile(path, part.isEmpty() ? null : () -> showSection(path, part));
        }

        @Override
        public void over(@Nullable String address) {
            CgPath path = address == null || address.startsWith("#") ? null : file(address);
            int rest = path == null ? -1 : address.indexOf('#');
            bubble.show(path == null ? address : String.join("/", path.segments()) + (rest < 0 ? "" : address.substring(rest)));
        }
    }

    /** Another file was opened by a link to a part of it: its page goes there, and its text where the text is what shows. */
    private void showSection(CgPath path, String part) {
        TextEditor text = workbench.editorFor(path);
        PreviewSplit split = text == null ? null : PreviewSplit.around(text);
        if (split == null || !(split.preview() instanceof MarkdownPreview other)) return;
        other.showSection(part);
        if (split.layout() == PreviewLayout.PREVIEW) return;
        Rope source = text.buffer().document();
        JobScheduler.shared().job(CgJobKey.of(other, "section"), CgJobLane.LATENCY, ctx -> HtmlView.target(MarkdownHtml.of(source.toString()), part))
                .onDone(found -> {
                    if (found != null && found.from() >= 0) text.setCaret(found.from()).revealCaret();
                }).submit();
    }

    /** The project file {@code address} means, by way of nothing outside the project; null where it is none. */
    @Nullable
    private CgPath file(String address) {
        CgPath here = document.resource().asPath();
        String name = address.replaceFirst("[?#].*$", "").replace("%20", " ");
        if (here == null || name.isEmpty() || name.indexOf(':') >= 0) return null;
        CgPath folder = name.startsWith("/") ? CgPath.of(here.project(), "") : here.parent();
        try {
            return folder == null ? null : folder.resolve(name.startsWith("/") ? name.substring(1) : name);
        } catch (IllegalArgumentException outside) {
            return null;
        }
    }

    /** Where the file is on this computer, or null for a project on another. */
    @Nullable
    private static String onDisk(CgPath path) {
        Path folder = CgIO.mounts().get(CgIO.projectNamespace(path.project()));
        if (folder == null || !folder.endsWith(SourceRoots.RESOURCES)) return null;
        for (int up = SourceRoots.RESOURCES.split("/").length; up > 0 && folder != null; up--) folder = folder.getParent();
        if (folder == null) return null;
        Path file = folder.resolve(String.join("/", path.segments()));
        return Files.isRegularFile(file) ? file.toAbsolutePath().toString().replace('\\', '/') : null;
    }

    private static String type(CgPath path) {
        String name = path.toString(), extension = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return "image/" + (extension.equals("svg") ? "svg+xml" : extension.equals("jpg") ? "jpeg" : extension);
    }
}
