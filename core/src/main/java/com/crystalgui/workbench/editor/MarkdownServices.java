package com.crystalgui.workbench.editor;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.text.Rope;
import com.crystalgui.text.TextBuffer;
import com.crystalgui.text.TextPoint;
import com.crystalgui.text.lang.CompletionItem;
import com.crystalgui.text.lang.CompletionList;
import com.crystalgui.text.lang.CompletionProvider;
import com.crystalgui.text.lang.DeclarationSite;
import com.crystalgui.text.lang.LanguageServices;
import com.crystalgui.text.lang.Resolver;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.lang.SymbolKind;
import com.crystalgui.text.lang.TypeRef;
import com.crystalgui.text.lang.Versioned;
import com.crystalgui.workbench.Workbench;

import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Markdown's links in the text editor, as IntelliJ has them: one can be followed, and its file, the section it goes to and
 * the language of a fence are completed from what there is.
 */
public final class MarkdownServices implements LanguageServices, Resolver, CompletionProvider {

    /** An address being written, up to the caret: a link's, a definition's or a tag's. */
    private static final Pattern ADDRESS = Pattern.compile("(?:]\\(<?|^ {0,3}\\[[^\\]]+]: *<?|\\b(?:src|href)=[\"'])([^\\s()<>\"']*)$");
    private static final Pattern FENCE = Pattern.compile("^[\\s>]*(?:(?:[-+*]|\\d{1,9}[.)]) +)?(?:`{3,}|~{3,}) *([\\w+#-]*)$");
    private static final Pattern DEFINITION = Pattern.compile("^ {0,3}\\[[^\\]]+]: *<?([^\\s>]+)");
    private static final List<String> LANGUAGES = List.of("bash", "c", "cpp", "csharp", "css", "diff", "glsl", "go", "gradle", "groovy",
            "html", "ini", "java", "javascript", "js", "json", "kotlin", "markdown", "php", "properties", "python", "rust", "sh", "sql",
            "svg", "text", "toml", "typescript", "xml", "yaml");

    private final Workbench workbench;
    private final TextBuffer buffer;
    @Nullable
    private final CgPath here;

    public MarkdownServices(Workbench workbench, TextBuffer buffer, Resource file) {
        this.workbench = workbench;
        this.buffer = buffer;
        this.here = file.asPath();
    }

    @Override
    public String id() {
        return "markdown";
    }

    @Override
    public Resolver resolver() {
        return this;
    }

    @Override
    public CompletionProvider completion() {
        return this;
    }

    // ------------------------------------------------------------ following one

    @Override
    public void resolveAt(int offset, Consumer<Versioned<SymbolInfo>> answer) {
        long version = buffer.version();
        Rope text = buffer.document();
        JobScheduler.shared().job(CgJobKey.of(this, "link"), CgJobLane.LATENCY, context -> {
            HtmlNode page = MarkdownHtml.of(text.toString());
            String address = address(text, page, offset);
            if (address == null) return null;
            HtmlNode there = address.startsWith("#") ? HtmlView.target(page, address.substring(1)) : null;
            return new Found(address, there == null || there.from() < 0 ? null : text.offsetToPoint(there.from()));
        }).onDone(found -> {
            if (found == null) answer.accept(Versioned.none(version));
            else site(found, site -> answer.accept(Versioned.of(version, site == null ? null
                    : new SymbolInfo(found.address, SymbolKind.LABEL, null, null, null, Set.of(), site))));
        }).submit();
    }

    /** A link's address, and where it goes when that is in this file. */
    private record Found(String address, @Nullable TextPoint here) {
    }

    private void site(Found found, Consumer<DeclarationSite> answer) {
        if (found.here != null) {
            answer.accept(new DeclarationSite(null, found.here, found.here));
            return;
        }
        TextPoint top = new TextPoint(0, 0);
        if (WebLink.of(found.address) != null) {
            int colon = found.address.indexOf(':');
            answer.accept(new DeclarationSite(Resource.of(found.address.substring(0, colon).toLowerCase(Locale.ROOT), found.address.substring(colon + 1)), top, top));
            return;
        }
        CgPath path = ProjectLinks.file(here, found.address);
        if (path == null) {
            answer.accept(null);
            return;
        }
        Resource file = Resource.of(path);
        String part = ProjectLinks.part(found.address);
        if (part.isEmpty()) {
            answer.accept(new DeclarationSite(file, top, top));
            return;
        }
        read(path, text -> {
            HtmlNode there = HtmlView.target(MarkdownHtml.of(text), part);
            TextPoint at = there == null || there.from() < 0 ? top : Rope.of(text).offsetToPoint(there.from());
            answer.accept(new DeclarationSite(file, at, at));
        });
    }

    private void read(CgPath path, Consumer<String> then) {
        workbench.workspace().read(Resource.of(path)).then(found -> then.accept(new String(found.bytes(), StandardCharsets.UTF_8).replace("\r\n", "\n")));
    }

    @Nullable
    private static String address(Rope text, HtmlNode page, int offset) {
        Matcher definition = DEFINITION.matcher(text.line(text.offsetToPoint(offset).row()));
        if (definition.find()) return definition.group(1);
        String found = null;
        for (HtmlNode at = page; at != null; ) {
            HtmlNode next = null;
            for (HtmlNode each : at.children()) {
                // The page's own html and body are nowhere in the text
                boolean around = each.from() < 0 ? each.is("html") || each.is("body") : each.from() <= offset && offset <= each.to();
                if (each.kind() == HtmlNode.Kind.ELEMENT && around) next = each;
            }
            at = next;
            if (at == null) break;
            String address = at.attribute(at.is("img") ? "src" : "href");
            if (address != null) found = address;
        }
        return found;
    }

    @Override
    public void expectedTypeAt(int offset, Consumer<Versioned<TypeRef>> answer) {
        answer.accept(Versioned.none(buffer.version()));
    }

    @Override
    public void membersOf(TypeRef type, int contextOffset, Consumer<Versioned<List<SymbolInfo>>> answer) {
        answer.accept(Versioned.none(buffer.version()));
    }

    // ------------------------------------------------------------ writing one

    @Override
    public void complete(Request request, Consumer<Versioned<CompletionList>> answer) {
        long version = buffer.version();
        Rope text = buffer.document();
        int row = text.offsetToPoint(request.offset()).row();
        String line = text.text(text.lineStartOffset(row), request.offset());
        Consumer<List<CompletionItem>> give = items -> answer.accept(Versioned.of(version, CompletionList.complete(items)));
        Matcher fence = FENCE.matcher(line);
        if (fence.find()) {
            // One that closes a block names no language
            give.accept(opens(text, row) ? named(LANGUAGES, SymbolKind.KEYWORD, fence.group(1), request.prefix()) : List.of());
            return;
        }
        Matcher address = ADDRESS.matcher(line);
        if (!address.find()) {
            give.accept(List.of());
            return;
        }
        String written = address.group(1);
        int hash = written.indexOf('#');
        if (hash < 0) {
            give.accept(files(written, request.prefix()));
            return;
        }
        CgPath other = ProjectLinks.file(here, written);
        Consumer<String> sections = page -> JobScheduler.shared().job(CgJobKey.of(this, "sections"), CgJobLane.LATENCY, context -> {
            List<String> names = new ArrayList<>();
            sections(MarkdownHtml.of(page), names);
            return names;
        }).onDone(names -> give.accept(named(names, SymbolKind.LABEL, written.substring(hash + 1), request.prefix()))).submit();
        if (hash == 0) sections.accept(text.toString());
        else if (other != null && workbench.sourceIndex().crawledFiles().contains(other)) read(other, sections);
        else give.accept(List.of());
    }

    @Override
    public void resolveItem(CompletionItem item, Consumer<CompletionItem> answer) {
        answer.accept(item);
    }

    private static boolean opens(Rope text, int row) {
        boolean open = true;
        for (int each = 0; each < row; each++) {
            String line = text.line(each).trim();
            if (line.startsWith("```") || line.startsWith("~~~")) open = !open;
        }
        return open;
    }

    private static void sections(HtmlNode in, List<String> out) {
        for (HtmlNode each : in.children()) {
            String id = each.kind() == HtmlNode.Kind.ELEMENT ? each.attribute("id") : null;
            if (id != null && !id.isEmpty()) out.add(id);
            sections(each, out);
        }
    }

    /** What is in the folder that is written so far, folders with the bar that goes on into them. */
    private List<CompletionItem> files(String written, String prefix) {
        if (here == null || written.indexOf(':') >= 0) return List.of();
        int bar = written.lastIndexOf('/');
        CgPath folder = bar < 0 ? here.parent() : bar == 0 ? CgPath.of(here.project(), "") : ProjectLinks.file(here, written.substring(0, bar));
        if (folder == null) return List.of();
        int depth = folder.path().isEmpty() ? 0 : folder.segments().size();
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (CgPath each : workbench.sourceIndex().crawledFiles()) {
            if (!each.project().equals(folder.project()) || depth > 0 && !folder.contains(each)) continue;
            List<String> segments = each.segments();
            if (segments.size() > depth) names.add(segments.get(depth) + (segments.size() > depth + 1 ? "/" : ""));
        }
        if (bar < 0) names.add("../");
        return named(names, SymbolKind.MODULE, written.substring(bar + 1), prefix);
    }

    /**
     * {@code names} that go on from {@code written}. The editor's word is only {@code prefix}, the end of it: a dash or a dot ends
     * a word, so an item puts in what comes after the ones before.
     */
    private static List<CompletionItem> named(Iterable<String> names, SymbolKind kind, String written, String prefix) {
        String before = written.endsWith(prefix) ? written.substring(0, written.length() - prefix.length()) : written;
        List<CompletionItem> items = new ArrayList<>();
        for (String name : names) {
            if (!name.regionMatches(true, 0, before, 0, before.length())) continue;
            String rest = name.substring(before.length());
            items.add(CompletionItem.builder(name, kind).filterText(rest).insertText(rest.replace(" ", "%20")).build());
        }
        return items;
    }
}
