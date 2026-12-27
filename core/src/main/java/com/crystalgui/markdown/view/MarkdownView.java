package com.crystalgui.markdown.view;

import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.LanguageRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.text.SyntaxHighlighting;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Locale;

/**
 * Shows Markdown as IntelliJ does, in the colours of the theme and the editor's scheme, its code coloured.
 *
 * <pre>{@code
 * MarkdownView page = new MarkdownView(host).text("# Quests\n\nBring **five** wolf fangs.");
 * scroller.append(page);                      // as tall as its page, and does not scroll by itself
 * }</pre>
 *
 * <p>{@code --markdown-font-size} set on it, or on anything around it, is how big its text is. For a page read on another
 * thread, {@link #show} takes what {@link MarkdownHtml#of} made there.</p>
 */
public class MarkdownView extends HtmlView {

    /** IntelliJ's, unedited: where it looks wrong here, the engine is what to fix. */
    private static final String LAYOUT = "crystalgui:html/intellij/default.css";
    private static final String COLOURS = "crystalgui:html/markdown.css", SYNTAX = "crystalgui:editor/syntax";

    public MarkdownView(HtmlHost host) {
        super(host);
        addStylesheet(StyleSheetRegistry.file(LAYOUT, css -> sheet(css, LAYOUT)));
        addStylesheet(StyleSheetRegistry.file(COLOURS, css -> sheet(css, COLOURS)));
        addStylesheet(StyleSheetRegistry.of(SYNTAX));
    }

    public MarkdownView text(String markdown) {
        show(MarkdownHtml.of(markdown));
        return this;
    }

    /** Colours a block of code, and puts a button to copy it on its corner. */
    @Override
    protected UIElement finish(HtmlNode node, UIElement made) {
        HtmlNode code = node.is("pre") && node.children().size() == 1 ? node.children().get(0) : null;
        if (code == null || !code.is("code")) return made;
        String source = code.text();
        Language language = language(code.attribute("class"));
        if (language != null && !source.isEmpty()) {
            UIText text = new UIText(source);
            SyntaxHighlighting.highlight(text, source, language);
            UIElement inside = made.children().get(0);
            for (UIElement each : new ArrayList<>(inside.children())) inside.remove(each);
            inside.append(text);
        }
        UIElement copy = new UIElement().addClass("copy");
        copy.events.getGroup(MouseEvent.Up.class).connect(event -> {
            if (event.getButtonId() == 0 && event.isWasPressTarget()) UiClipboard.process().put(TransferData.of(source));
        });
        UIElement around = new UIElement().addClass("code");
        around.append(made);
        around.append(copy);
        return around;
    }

    /** The language a fence names, as {@code language-java}, or null for one nothing here colours. */
    @Nullable
    static Language language(@Nullable String classes) {
        if (classes == null || !classes.startsWith("language-")) return null;
        String name = classes.substring("language-".length()).toLowerCase(Locale.ROOT);
        String extension = switch (name) {
            case "javascript" -> "js";
            case "typescript" -> "ts";
            case "python" -> "py";
            case "kotlin" -> "kt";
            case "bash", "shell", "zsh" -> "sh";
            case "markdown" -> "md";
            case "yaml" -> "yml";
            case "jsonc", "json5" -> "json";
            default -> name;
        };
        String file = "code." + extension;
        return LanguageRegistry.isKnown(file) ? LanguageRegistry.forFileName(file).language() : null;
    }
}
