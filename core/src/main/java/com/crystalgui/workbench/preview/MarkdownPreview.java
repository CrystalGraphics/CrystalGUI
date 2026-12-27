package com.crystalgui.workbench.preview;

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

    private static final String SCROLL = "markdown.scroll";

    private final WorkbenchContext workbench;
    private final Document document;
    private final ScrollerView root = new ScrollerView();
    private final MarkdownView page = new MarkdownView(new Project());
    /** What the project's pictures on another computer are, by address; empty for one that isn't there. */
    private final Map<String, String> fetched = new HashMap<>();
    private boolean stale = true, refetched;
    /** The text's scroll offset the page was last put at. */
    private float followed = Float.NaN, kept = Float.NaN;

    public MarkdownPreview(WorkbenchContext workbench, Document document) {
        this.workbench = workbench;
        this.document = document;
        root.addClass(CLASS);
        root.append(page);
        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.onConnected(() -> {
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
        if (!stale) return;
        stale = false;
        Rope text = ((TextDocumentModel) document.model()).buffer().document();
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> MarkdownHtml.of(text.toString())).onDone(read -> {
            if (read != null) page.update(read);
        }).submit();
    }

    /** Puts the page where the text is, when the text was scrolled and only then. */
    private void follow() {
        if (page.page() == null || root.box() == null) return;
        if (!Float.isNaN(kept)) {
            root.box().setScroll(0f, kept);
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
        if (!first) root.box().setScroll(0f, Math.min(topOf(text), root.box().maxScrollTop()));
    }

    /** How far down the page is what the text has at its top. */
    private float topOf(TextEditor text) {
        float line = text.lineHeight();
        Rope source = text.buffer().document();
        int row = text.rowAtTopOfViewport(), start = source.lineStartOffset(row), length = source.lineEndOffset(row) - start;
        float into = line > 0f ? text.scrollTop() / line - (float) Math.floor(text.scrollTop() / line) : 0f;
        float at = start + into * (length + 1);
        HtmlNode body = page.page().first("body");
        float zoom = page.computedStyle().effectiveZoom() / root.computedStyle().effectiveZoom();
        float from = 0f, fromY = 0f, end = source.length(), endY = root.box().scrollHeight();
        for (HtmlNode each : body.children()) {
            if (each.kind() != HtmlNode.Kind.ELEMENT || each.from() < 0) continue;
            UIElement made = page.elementOf(each);
            Box box = made == null ? null : made.box();
            if (box == null) continue;
            float y = Box.originIn(box, root.box()).y + root.scrollTop();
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
        out.putFloat(SCROLL, root.scrollTop());
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        kept = in.getFloat(SCROLL, 0f);
    }

    @Override
    public void disposeView() {
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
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
            if (path != null) workbench.openFile(path);
        }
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
