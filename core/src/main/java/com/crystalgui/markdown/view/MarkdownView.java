package com.crystalgui.markdown.view;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.html.element.HtmlElement;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.text.syntax.LanguageRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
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

    private static final String SHEET = "crystalgui:html/markdown.css", SYNTAX = "crystalgui:editor/syntax";

    private static final class Look {
        static final StyleSheet SHEET = sheet(CgIO.loadSource(MarkdownView.SHEET), MarkdownView.SHEET);
    }

    public MarkdownView(HtmlHost host) {
        super(host);
        addStylesheet(Look.SHEET);
        addStylesheet(StyleSheetRegistry.of(SYNTAX));
    }

    public MarkdownView text(String markdown) {
        show(MarkdownHtml.of(markdown));
        return this;
    }

    @Override
    protected void made(UINode page) {
        for (UIElement each : new ArrayList<>(page.children())) {
            if (each instanceof HtmlElement tag && tag.html().tag().equals("pre")) code(tag);
            else made(each);
        }
    }

    /** Colours a block of code, and puts a button to copy it on its corner. */
    private static void code(HtmlElement block) {
        if (block.children().size() != 1 || !(block.children().get(0) instanceof HtmlElement code) || !code.html().tag().equals("code")) return;
        String source = code.html().node().text();
        Language language = language(code.attribute("class"));
        if (language != null && !source.isEmpty()) {
            UIText text = new UIText(source);
            SyntaxHighlighting.highlight(text, source, language);
            for (UIElement each : new ArrayList<>(code.children())) code.remove(each);
            code.append(text);
        }
        UINode parent = block.parent();
        UIElement around = new UIElement().addClass("code"), copy = new UIElement().addClass("copy");
        parent.insertAt(parent.children().indexOf(block), around);
        around.append(block);
        around.append(copy);
        copy.events.getGroup(MouseEvent.Up.class).connect(event -> {
            if (event.getButtonId() == 0 && event.isWasPressTarget()) UiClipboard.process().put(TransferData.of(source));
        });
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
