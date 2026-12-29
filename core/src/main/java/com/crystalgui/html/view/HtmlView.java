package com.crystalgui.html.view;

import com.crystalgraphics.storage.web.CgDataUrl;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.io.UnsupportedEncodingException;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.sheet.MediaQuery;
import com.crystalgui.html.element.HtmlDetails;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.html.element.HtmlAttributes;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlElementFactory;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.element.HtmlPatch;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.SyntaxHighlighting;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.texteditor.part.ColorSwatches;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows an HTML page, as a browser does.
 *
 * <pre>{@code
 * HtmlView page = new HtmlView(host);
 * page.addStylesheet(HtmlView.sheet("body { font: 14px var(--font-ui) } h1 { color: gold }", "mymod:page"));
 * page.show(HtmlParser.document("<h1>Quests</h1><p>Bring <b>five</b> wolf fangs."));
 * scroller.append(page);                      // it is as tall as its page, and does not scroll by itself
 * }</pre>
 *
 * <ul>
 *   <li>The page is in a tree of its own: no rule of the app reaches it, and none of its rules reaches the app.</li>
 *   <li>In its sheets a type is a tag, {@code :root} is {@code html}, and every property starts as the web's does.</li>
 *   <li>Its {@code <style>}s are read, and scripts are not.</li>
 * </ul>
 */
public class HtmlView extends UIElement {

    public static final Name NAME = Name.of("htmlview");

    private static final String TAGS = "crystalgui:html/html.css";

    private final HtmlHost host;
    private final HtmlElementFactory factory;
    private final ShadowRoot shadow = attachShadow();
    private final List<StyleSheet> added = new ArrayList<>(), own = new ArrayList<>();
    @Nullable
    private StyleEngine styles;
    @Nullable
    private HtmlNode page;

    public HtmlView(HtmlHost host) {
        super(NAME);
        this.host = host;
        factory = new HtmlElementFactory(new Inside(), this::finish);
        onConnected(this::attach);
    }

    @Override
    protected void disconnected() {
        detach();
        super.disconnected();
    }

    /** A page's stylesheet: {@code p} in it is the tag. Keep one, and give it to every view that uses it. */
    public static StyleSheet sheet(String css, String name) {
        return StyleSheet.parse(css, name, HtmlAttributes.TYPES);
    }

    /** What every tag looks like before a page says anything. */
    public static StyleSheet tags() {
        return StyleSheetRegistry.file(TAGS, css -> StyleSheet.userAgent(css, TAGS, HtmlAttributes.TYPES));
    }

    /** Adds a sheet to this page alone, over those before it and under the page's own {@code <style>}s. */
    public HtmlView addStylesheet(StyleSheet sheet) {
        detach();
        added.add(sheet);
        attach();
        return this;
    }

    public HtmlView removeStylesheet(StyleSheet sheet) {
        detach();
        added.remove(sheet);
        attach();
        return this;
    }

    /** The page shown, or null before there is one. */
    @Nullable
    public HtmlNode page() {
        return page;
    }

    /** Shows {@code page}, a document or a piece of one, in place of what was here. */
    public HtmlView show(HtmlNode page) {
        this.page = page;
        detach();
        own.clear();
        styles(page);
        for (UIElement child : new ArrayList<>(shadow.children())) shadow.remove(child);
        factory.clear();
        HtmlNode root = page.first("html");
        if (root == null) root = page.is("html") ? page : null;
        if (root != null) {
            shadow.append(web(factory.create(root)));
        } else {
            // A piece of a page still inherits from an html
            UIElement around = web(factory.create(HtmlNode.element("html")));
            factory.fill(around, page.children());
            shadow.append(around);
        }
        for (HtmlElement each : new HtmlElement[] {part("html"), part("body")}) if (each != null) each.onBackground(this::propagate);
        attach();
        propagate();
        return this;
    }

    /**
     * Shows the next version of the page, and makes again only what differs from the one here: a {@code <details>} that was
     * opened stays open, and nothing the same moves or loads again. The first is a {@link #show}, and so is one whose styles or
     * head differ.
     */
    public HtmlView update(HtmlNode next) {
        HtmlNode was = page == null ? null : page.first("body"), now = next.first("body");
        HtmlElement body = part("body");
        if (was == null || now == null || body == null || !HtmlPatch.alike(was, now) || !sameAround(page, next)) return show(next);
        page = next;
        HtmlPatch.apply(factory, body, was, now);
        return this;
    }

    /** Asks the host for the page's stylesheets again, after one changed. Its elements stay as they are. */
    public void restyle() {
        if (page == null) return;
        detach();
        own.clear();
        styles(page);
        attach();
        propagate();
    }

    /** The address of each stylesheet {@code page} links to, in order. */
    public static List<String> stylesheets(HtmlNode page) {
        List<String> all = new ArrayList<>();
        stylesheets(page, all);
        return all;
    }

    private static void stylesheets(HtmlNode from, List<String> into) {
        for (HtmlNode each : from.children()) {
            if (links(each)) into.add(each.attribute("href"));
            else stylesheets(each, into);
        }
    }

    /** A link whose {@code rel} names {@code stylesheet} among its words, and not {@code alternate}. */
    private static boolean links(HtmlNode node) {
        String rel = node.is("link") ? node.attribute("rel") : null;
        if (rel == null || node.attribute("href") == null) return false;
        boolean sheet = false;
        for (String word : rel.trim().split("\\s+")) {
            if (word.equalsIgnoreCase("alternate")) return false;
            sheet |= word.equalsIgnoreCase("stylesheet");
        }
        return sheet;
    }

    /** A linked sheet: a {@code data:} address is read here, and anything else is the host's to find. */
    @Nullable
    private StyleSheet linked(String address) {
        if (!CgDataUrl.is(address)) return host.parsedStylesheet(address);
        try {
            return sheet(new String(CgDataUrl.parse(address, MAX_DATA_SHEET).body(), StandardCharsets.UTF_8), "a page's data: sheet");
        } catch (IOException bad) {
            CrystalGuiCore.LOGGER.warn("HtmlView: {}: {}", CgDataUrl.describe(address), bad.getMessage());
            return null;
        }
    }

    private static final int MAX_DATA_SHEET = 1 << 20;

    /** Whether all but the bodies of the two is the same, and neither body brings styles of its own. */
    private static boolean sameAround(HtmlNode a, HtmlNode b) {
        HtmlNode html = a.first("html"), other = b.first("html");
        if (html == null || other == null || !HtmlPatch.alike(html, other)) return false;
        HtmlNode head = a.first("head"), next = b.first("head");
        if (head == null ? next != null : next == null || !head.same(next)) return false;
        return !brings(a.first("body")) && !brings(b.first("body"));
    }

    private static boolean brings(HtmlNode node) {
        if (node.is("style") || node.is("link")) return true;
        for (HtmlNode each : node.children()) if (brings(each)) return true;
        return false;
    }

    /** What stands in the page for {@code node}, one of {@link #page()}'s; null for one that shows nothing. */
    @Nullable
    public UIElement elementOf(HtmlNode node) {
        return factory.made(node);
    }

    /**
     * Scrolls to the part of the page a link to {@code #name} means, as a browser does: what has that {@code id}, or an
     * {@code <a name>}. {@code "top"} and nothing at all are its top.
     *
     * <pre>{@code
     * view.scrollTo("quests");     // <h2 id="quests">, opening any <details> it is in
     * }</pre>
     *
     * @return whether the page has it
     */
    public boolean scrollTo(String name) {
        if (page == null) return false;
        HtmlNode target = target(page, name);
        if (target == null && name.indexOf('%') >= 0) target = target(page, decoded(name));
        UIElement to = target == null ? null : elementOf(target);
        if (to == null) {
            if (!name.isEmpty() && !name.equalsIgnoreCase("top")) return false;
            to = this;
        }
        for (UIElement at = to; at != null && at != this; at = at.composedParent()) {
            if (at instanceof HtmlDetails details && !details.isOpen()) details.attribute("open", "");
        }
        scrolling.disconnect();
        if (document() == null) return true;
        UIElement start = to;
        // What was far away is laid out only now that it is near, and takes the size it has
        int[] left = {SCROLL_FRAMES};
        scrolling = document().scheduler().afterLayout(this, (seconds, self) -> {
            // One in what is far away has no box yet: what it is in comes near first
            UIElement near = start;
            while (near != null && near.box() == null) near = near.composedParent();
            if (left[0]-- == 0 || near == null) self.disconnect();
            else near.box().scrollToStart();
        });
        return true;
    }

    private static final int SCROLL_FRAMES = 8;
    private Connection scrolling = Connection.DISCONNECTED;

    /** What a link to {@code #name} means in {@code in}: the first with that {@code id}, or else the first link of that name. */
    @Nullable
    public static HtmlNode target(HtmlNode in, String name) {
        if (name.isEmpty()) return null;
        HtmlNode found = having(in, "id", name);
        return found != null ? found : having(in, "name", name);
    }

    @Nullable
    private static HtmlNode having(HtmlNode in, String attribute, String value) {
        for (HtmlNode each : in.children()) {
            if (each.kind() == HtmlNode.Kind.ELEMENT && value.equals(each.attribute(attribute)) && (attribute.equals("id") || each.is("a"))) return each;
            HtmlNode below = having(each, attribute, value);
            if (below != null) return below;
        }
        return null;
    }

    private static String decoded(String name) {
        try {
            return URLDecoder.decode(name.replace("+", "%2B"), "UTF-8");
        } catch (IllegalArgumentException | UnsupportedEncodingException written) {
            return name;
        }
    }

    /** What the page's elements ask: its host, but for a link to a part of this page. */
    private final class Inside implements HtmlHost {

        @Override
        @Nullable
        public String picture(String address) {
            return host.picture(address);
        }

        @Override
        @Nullable
        public String stylesheet(String address) {
            return host.stylesheet(address);
        }

        @Override
        @Nullable
        public StyleSheet parsedStylesheet(String address) {
            return host.parsedStylesheet(address);
        }

        @Override
        public void open(String address) {
            if (address.startsWith("#")) scrollTo(address.substring(1));
            else host.open(address);
        }

        @Override
        public void over(@Nullable String address) {
            host.over(address);
        }

        @Override
        public MediaQuery.Screen screen() {
            return host.screen();
        }
    }

    /** An element is made, with everything in it, and in no page yet: answers it, or one of the view's own around it. */
    protected UIElement finish(HtmlNode node, UIElement made) {
        return made;
    }

    /**
     * Puts {@code source} in {@code holder} in place of what is there, in the colours of {@code language}, with a
     * {@code .swatch} before each colour written in it, as the text editor has.
     */
    protected static void code(UIElement holder, String source, Language language) {
        for (UIElement each : new ArrayList<>(holder.children())) holder.remove(each);
        List<SyntaxToken> tokens = SyntaxHighlighting.tokenize(source, language);
        int from = 0;
        for (ColorSwatches.Swatch each : ColorSwatches.in(source, tokens, null)) {
            if (each.column() > from) holder.append(code(source, tokens, from, each.column()));
            holder.append(new UIElement().addClass("swatch").generalStyle(g -> g.backgroundColor(each.argb())));
            from = each.column();
        }
        holder.append(code(source, tokens, from, source.length()));
    }

    private static UIText code(String source, List<SyntaxToken> tokens, int from, int to) {
        UIText text = new UIText(source.substring(from, to));
        SyntaxHighlighting.colour(text, tokens, from, to);
        return text;
    }

    /** {@code html} itself, or its {@code body}. */
    @Nullable
    private HtmlElement part(String tag) {
        if (shadow.children().isEmpty() || !(shadow.children().get(0) instanceof HtmlElement html)) return null;
        if (tag.equals("html")) return html;
        for (UIElement child : html.children()) if (child instanceof HtmlElement body && body.html().tag().equals(tag)) return body;
        return null;
    }

    /** Whose background is all of the page's: {@code html}'s, or its {@code body}'s where it has none. */
    @Nullable
    private HtmlElement behind;
    /** Paints that background in place of this, or null. */
    @Nullable
    private UIElement painter;

    /** Has {@code painter}, which this is in, paint the page's background over all of itself. */
    final void paintedBy(UIElement painter) {
        this.painter = painter;
    }

    /** @see #backgroundFrom */
    @Nullable
    final UIElement background() {
        return behind;
    }

    @Override
    @Nullable
    public UIElement backgroundFrom() {
        return painter == null ? behind : null;
    }

    /** As in a browser: however short {@code html} is, an image starts at its corner, is as large as it says of it, and goes on past it. */
    @Override
    @Nullable
    public UIElement backgroundArea() {
        return behind == null ? null : part("html");
    }

    private void propagate() {
        HtmlElement html = part("html"), body = part("body");
        HtmlElement from = html == null || painted(html) || body == null ? html : body;
        if (html != null) html.takeBackground(from == html);
        if (body != null) body.takeBackground(from == body);
        behind = from;
        (painter == null ? this : painter).repaint();
    }

    private static boolean painted(HtmlElement part) {
        return part.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR) >>> 24 != 0
                || part.computedStyle().get(StylePropertyRegistry.BACKGROUND_IMAGE) != CgUiImage.NONE;
    }

    /** Whether the page says it can be dark, and is in a dark theme. */
    final boolean isDark() {
        HtmlElement html = part("html");
        return html != null && html.computedStyle().get(WebCompat.COLOR_SCHEME).contains("dark") && !html.getStyle().environment().theme().isLight();
    }

    private static UIElement web(UIElement root) {
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        return root;
    }

    private void styles(HtmlNode from) {
        for (HtmlNode each : from.children()) {
            if (each.is("style")) own.add(sheet(each.text(), "a page's style"));
            else if (links(each)) {
                StyleSheet sheet = linked(each.attribute("href"));
                // Linked twice, it is as the last one says
                own.remove(sheet);
                if (sheet != null) own.add(sheet);
            } else {
                styles(each);
            }
        }
    }

    private List<StyleSheet> sheets() {
        List<StyleSheet> all = new ArrayList<>();
        all.add(tags());
        all.addAll(added);
        all.addAll(own);
        return all;
    }

    private void attach() {
        UIDocument document = document();
        if (document == null || styles != null) return;
        styles = document.styles();
        for (StyleSheet each : sheets()) styles.addStylesheet(each, shadow);
    }

    private void detach() {
        if (styles == null) return;
        for (StyleSheet each : sheets()) styles.removeStylesheet(each, shadow);
        styles = null;
    }
}
