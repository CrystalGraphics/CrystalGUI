package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgui.workbench.LocalFiles;
import com.crystalgui.workbench.EditorOpenOptions;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.ContentProvider;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.html.view.LinkBubble;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.widget.texteditor.part.FontSizePill;
import com.crystalgui.workbench.editor.ProjectLinks;
import com.crystalgui.workbench.WorkbenchContext;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

/**
 * A text file as the page it makes, saved or not: read on a worker after each edit, with its pictures, stylesheets and links
 * looked up beside the file.
 */
public abstract class PagePreview implements DocumentEditor {

    /** The preview a command is about. */
    public static final DataKey<PagePreview> PAGE = DataKey.create("workbench.pagePreview", PagePreview.class);

    private static final String SCROLL = "page.scroll";

    protected final WorkbenchContext workbench;
    protected final Document document;
    protected final Root root = new Root();
    protected final FontSizePill pill = new FontSizePill(this::resetZoom);
    protected final HtmlHost host = new Project();
    private final LinkBubble bubble = new LinkBubble();
    /** What the project's pictures on another computer are, by address; empty for one that isn't there. */
    private final Map<String, String> fetched = new HashMap<>();
    /** The files the page links to as stylesheets. */
    private final Map<Resource, Linked> linked = new HashMap<>();
    /** Those it links to on the web, by address. */
    private final Map<String, StyleSheet> webSheets = new HashMap<>();
    private boolean stale = true, refetched, restyled;
    /** The newest page read, until its stylesheets are here: a page isn't shown without them, as in a browser. */
    @Nullable
    private HtmlNode coming;
    /** Where the page was scrolled to when it was last open; NaN once it is there. */
    private float kept = Float.NaN;
    /** The part of the page to go to once there is one, as a link names it. */
    @Nullable
    private String section;

    protected PagePreview(WorkbenchContext workbench, Document document) {
        this.workbench = workbench;
        this.document = document;
        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.onConnected(() -> {
            root.document().scheduler().every(root, seconds -> tick());
            root.document().scheduler().afterLayout(root, seconds -> restore());
        });
    }

    /** Puts {@code content}, which holds the page, under the link's address and the zoom. */
    protected final void holds(UIElement content) {
        root.append(content).append(bubble).append(pill);
    }

    @Override
    public UIElement view() {
        return root;
    }

    public abstract HtmlView page();

    /** What the page scrolls in. */
    public abstract ScrollerView scroller();

    /** The page {@code text} makes. On a worker. */
    protected abstract HtmlNode read(String text);

    /** Makes the page {@code steps} sizes bigger, up to its largest or down to its smallest, and says so. */
    public abstract void zoomBy(int steps);

    public abstract void resetZoom();

    /** Puts the part of the page that a link to {@code #name} means at the top, now or once the page is made. */
    public void showSection(String name) {
        section = name;
    }

    private void tick() {
        if (root.box() == null) return;
        for (Linked each : linked.values()) each.follow();
        if (coming != null && linked.values().stream().noneMatch(Linked::isLoading)) {
            HtmlNode next = coming;
            coming = null;
            restyled = false;
            page().update(next);
        }
        if (restyled && page().page() != null) {
            restyled = false;
            page().restyle();
        }
        if (refetched && page().page() != null) {
            refetched = false;
            page().show(page().page());
        }
        if (section != null && page().page() != null && !stale) {
            page().scrollTo(section);
            section = null;
        }
        if (!stale) return;
        stale = false;
        Rope text = ((TextDocumentModel) document.model()).buffer().document();
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> read(text.toString())).onDone(read -> {
            if (read == null) return;
            coming = read;
            for (String each : HtmlView.stylesheets(read)) host.parsedStylesheet(each);
        }).submit();
    }

    private void restore() {
        if (Float.isNaN(kept) || page().page() == null || scroller().box() == null) return;
        scroller().box().setScroll(0f, kept);
        kept = Float.NaN;
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        out.putFloat(SCROLL, scroller().scrollTop());
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        kept = in.getFloat(SCROLL, 0f);
    }

    @Override
    public void disposeView() {
        for (Linked each : linked.values()) each.close();
        linked.clear();
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
    }

    protected final class Root extends UIElement implements DataProvider {

        @Override
        public Object getData(DataKey<?> key) {
            return key == PAGE ? PagePreview.this : null;
        }

        @Override
        protected void registerCommands(Commands registry) {
            super.registerCommands(registry);
            PageCommands.register();
        }

        @Override
        protected void bindKeys() {
            super.bindKeys();
            PageCommands.bindKeys(keymap());
        }
    }

    /**
     * A stylesheet file that the page links to, of the project or beside an outside page: as it is in an editor, or as it
     * was last saved. Read once for each change, on a worker: a site's own can be megabytes.
     */
    private final class Linked {

        private final Resource file;
        /** What the sheet's relative addresses resolve against. */
        private final String name;
        /** A project file's; null for an outside one, whose watcher is polled. */
        @Nullable
        private final WorkspaceClient.Watch watch;
        @Nullable
        private final ContentProvider.Watcher outside;
        @Nullable
        private String saved;
        /** Whether what was saved has been asked for and hasn't come. */
        private boolean fetching;
        /** What {@link #sheet} was read from, or is being: a {@link Rope} in an editor, else the text. */
        @Nullable
        private Object source;
        private boolean parsing;
        @Nullable
        private StyleSheet sheet;

        Linked(Resource file) {
            this.file = file;
            name = file.isProject() ? file.asPath().toString() : LocalFiles.file(file).toString().replace('\\', '/');
            ContentProvider provider = file.isProject() ? null : workbench.workspace().providerFor(file);
            outside = provider == null ? null : provider.watch(file);
            watch = file.isProject() ? workbench.workspace().watch(file, false) : null;
            if (watch != null) watch.onChanged.connect(changes -> fetch());
            fetch();
        }

        private void fetch() {
            fetching = true;
            workbench.workspace().read(file).then(found -> {
                fetching = false;
                String now = new String(found.bytes(), StandardCharsets.UTF_8);
                if (!now.equals(saved)) saved = now;
            }).onError(missing -> fetching = false);
        }

        @Nullable
        private Rope edited() {
            Document open = workbench.documents().get(file);
            return open != null && open.model() instanceof TextDocumentModel text ? text.buffer().document() : null;
        }

        boolean isLoading() {
            return parsing || fetching && sheet == null && edited() == null;
        }

        /** Reads it again where its text is not what it was read from. */
        void follow() {
            if (outside != null && outside.poll() != null) fetch();
            Rope edited = edited();
            Object now = edited != null ? edited : saved;
            if (now == null || now == source) return;
            source = now;
            parsing = true;
            JobScheduler.shared().job(CgJobKey.of(this, "sheet"), CgJobLane.LATENCY, ctx -> parsed(now.toString()))
                    .onDone(read -> {
                        if (now != source) return;
                        parsing = false;
                        if (read == null) return;
                        sheet = read;
                        restyled = true;
                    }).submit();
        }

        /** Null for one that can't be read at all, which mustn't hold the page up. */
        @Nullable
        private StyleSheet parsed(String css) {
            try {
                return HtmlView.sheet(css, name);
            } catch (RuntimeException wrong) {
                CrystalGuiCore.LOGGER.warn("A page's stylesheet can't be read: {}", name, wrong);
                return null;
            }
        }

        void close() {
            if (watch != null) watch.dispose();
            if (outside != null) outside.dispose();
            if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
        }
    }

    /** The page's pictures and links, looked up beside the file and then from the project's folder. */
    private final class Project implements HtmlHost {

        @Override
        @Nullable
        public String picture(String address) {
            if (address.startsWith("data:") || WebLink.of(address) != null) return address;
            Path outside = LocalFiles.beside(document.resource(), address);
            if (outside != null) return outside.toString().replace('\\', '/');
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
        @Nullable
        public StyleSheet parsedStylesheet(String address) {
            URI web = WebLink.of(address.startsWith("//") ? "https:" + address : address);
            // As a sheet's own @import of it: fetched once, and the page restyles when it lands
            if (web != null) {
                return webSheets.computeIfAbsent(web.toASCIIString(),
                        url -> HtmlView.sheet("@import url(\"" + url + "\");", "a page's link"));
            }
            Path outside = LocalFiles.beside(document.resource(), address);
            if (outside != null) return linked.computeIfAbsent(LocalFiles.resource(outside), Linked::new).sheet;
            CgPath path = file(address);
            return path == null ? null : linked.computeIfAbsent(Resource.of(path), Linked::new).sheet;
        }

        @Override
        public void open(String address) {
            if (WebLink.of(address) != null) {
                WebLink.open(WebLink.of(address));
                return;
            }
            Path outside = LocalFiles.beside(document.resource(), address);
            if (outside != null) {
                workbench.open(LocalFiles.resource(outside));
                return;
            }
            CgPath path = file(address);
            if (path == null) return;
            int hash = address.indexOf('#');
            String part = hash < 0 ? "" : address.substring(hash + 1);
            if (path.equals(document.resource().asPath())) page().scrollTo(part);
            else workbench.open(Resource.of(path), EditorOpenOptions.DEFAULT.then(part.isEmpty() ? null : () -> showSection(path, part)));
        }

        @Override
        public void over(@Nullable String address) {
            Path outside = address == null ? null : LocalFiles.beside(document.resource(), address);
            if (outside != null) {
                bubble.show(outside.toString());
                return;
            }
            CgPath path = address == null || address.startsWith("#") ? null : file(address);
            int rest = path == null ? -1 : address.indexOf('#');
            bubble.show(path == null ? address : String.join("/", path.segments()) + (rest < 0 ? "" : address.substring(rest)));
        }
    }

    /** Another file was opened by a link to a part of it: its page goes there, and its text where the text is what shows. */
    private void showSection(CgPath path, String part) {
        TextEditor text = workbench.editorFor(path);
        PreviewSplit split = text == null ? null : PreviewSplit.around(text);
        if (split == null || !(split.preview() instanceof PagePreview other)) return;
        other.showSection(part);
        if (split.layout() == PreviewLayout.PREVIEW) return;
        Rope source = text.buffer().document();
        JobScheduler.shared().job(CgJobKey.of(other, "section"), CgJobLane.LATENCY, ctx -> HtmlView.target(other.read(source.toString()), part))
                .onDone(found -> {
                    if (found != null && found.from() >= 0) text.setCaret(found.from()).revealCaret();
                }).submit();
    }

    /** The project file {@code address} means, by way of nothing outside the project; null where it is none. */
    @Nullable
    private CgPath file(String address) {
        return ProjectLinks.file(document.resource().asPath(), address);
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
        String name = path.toString(), type = CgImageTypes.mimeType(name);
        // A page may name a picture the engine does not read, which its own element then says
        return type != null ? type : "image/" + name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }
}
