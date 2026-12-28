package com.crystalgui.widget.texteditor.doc;

import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.view.MarkdownView;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.function.Consumer;

import javax.annotation.Nullable;

/**
 * A comment's documentation as a page: the HTML a language engine makes of it, with its samples coloured.
 *
 * <pre>{@code
 * DocumentationView body = new DocumentationView(address -> resolver.describe(address, this::show), bubble::show);
 * body.setCodeLanguage(Language.JAVA);
 * body.show("Bring <b>five</b> fangs.<pre>pack.add(fang);</pre>");
 * }</pre>
 */
final class DocumentationView extends HtmlView {

    private static final String LOOK = "crystalgui:html/documentation.css", SYNTAX = "crystalgui:editor/syntax";

    @Nullable
    private Language language;

    /**
     * @param follow given the address of a link that is clicked
     * @param over   given the address of the link the pointer is on, and null once it is on none
     */
    DocumentationView(Consumer<String> follow, Consumer<String> over) {
        super(new HtmlHost() {
            /** A comment's pictures are beside pages nobody made: what they are called is shown. */
            @Override
            @Nullable
            public String picture(String address) {
                return null;
            }

            @Override
            public void open(String address) {
                follow.accept(address);
            }

            @Override
            public void over(@Nullable String address) {
                over.accept(address);
            }
        });
        addStylesheet(StyleSheetRegistry.file(LOOK, css -> sheet(css, LOOK)));
        addStylesheet(StyleSheetRegistry.of(SYNTAX));
    }

    /** What a sample that names no language is written in. */
    void setCodeLanguage(@Nullable Language language) {
        this.language = language;
    }

    /** @return whether there is anything to read in it */
    boolean show(@Nullable String html) {
        HtmlNode page = HtmlParser.document(html == null ? "" : html);
        samples(page);
        show(page);
        return !page.text().isBlank() || page.first("img") != null;
    }

    /** Each sample without the blank lines around it and the indent all its lines share. */
    private static void samples(HtmlNode in) {
        for (HtmlNode each : new ArrayList<>(in.children())) {
            if (!each.is("pre")) {
                samples(each);
                continue;
            }
            HtmlNode code = null;
            boolean plain = true;
            for (HtmlNode child : each.children()) {
                if (child.is("code") && child.first("a") == null) code = child;
                else plain &= child.kind() == HtmlNode.Kind.TEXT;
            }
            if (!plain) continue;
            String source = each.text().replace("\t", "    ").stripTrailing().stripIndent().replaceFirst("^(?:[ ]*\n)+", "");
            for (HtmlNode child : new ArrayList<>(each.children())) if (child != code) child.remove();
            if (code == null) {
                code = HtmlNode.element("code");
                each.append(code);
            }
            for (HtmlNode child : new ArrayList<>(code.children())) child.remove();
            code.append(HtmlNode.text(source));
        }
    }

    @Override
    protected UIElement finish(HtmlNode node, UIElement made) {
        HtmlNode code = node.is("pre") && node.children().size() == 1 ? node.children().get(0) : null;
        if (code == null || !code.is("code")) return made;
        Language named = MarkdownView.language(code.attribute("class"));
        if (named == null) named = language;
        if (named != null && !code.text().isEmpty()) code(made.children().get(0), code.text(), named);
        return made;
    }
}
