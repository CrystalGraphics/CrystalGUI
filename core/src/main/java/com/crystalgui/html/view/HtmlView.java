package com.crystalgui.html.view;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.html.element.HtmlAttributes;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlElementFactory;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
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
        factory = new HtmlElementFactory(host);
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
        return Tags.SHEET;
    }

    private static final class Tags {
        static final StyleSheet SHEET = StyleSheet.userAgent(read(), TAGS, HtmlAttributes.TYPES);

        private static String read() {
            return CgIO.loadSource(TAGS);
        }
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
        made(shadow);
        for (HtmlElement each : new HtmlElement[] {part("html"), part("body")}) if (each != null) each.onBackground(this::background);
        attach();
        return this;
    }

    /** Its elements are made, and in no document yet: for a view that adds to them. */
    protected void made(UINode page) {
    }

    /** {@code html} itself, or its {@code body}. */
    @Nullable
    private HtmlElement part(String tag) {
        if (shadow.children().isEmpty() || !(shadow.children().get(0) instanceof HtmlElement html)) return null;
        if (tag.equals("html")) return html;
        for (UIElement child : html.children()) if (child instanceof HtmlElement body && body.html().tag().equals(tag)) return body;
        return null;
    }

    /** The colour behind the page: {@code html}'s, or its {@code body}'s where it has none, however short they are. */
    private void background() {
        int colour = 0;
        for (String each : new String[] {"html", "body"}) {
            HtmlElement part = part(each);
            if (part != null && colour >>> 24 == 0) colour = part.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
        }
        getStyle().getGeneralGroup().backgroundColor(colour);
    }

    private static UIElement web(UIElement root) {
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        return root;
    }

    private void styles(HtmlNode from) {
        for (HtmlNode each : from.children()) {
            if (each.is("style")) own.add(sheet(each.text(), "a page's style"));
            else if (each.is("link") && "stylesheet".equalsIgnoreCase(each.attribute("rel")) && each.attribute("href") != null) {
                String css = host.stylesheet(each.attribute("href"));
                if (css != null) own.add(sheet(css, each.attribute("href")));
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
