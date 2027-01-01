package com.crystalgui.markdown.view;

import com.crystalgui.markdown.syntax.FenceLanguages;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.text.syntax.Language;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.overlay.Tooltip;
import org.jetbrains.annotations.Nullable;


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

    private static final String COPY = "Copy to clipboard", COPIED = "Copied!";
    private static final float COPIED_SECONDS = 1.5f;

    /** One for every block's button, as a page is made again at each edit. */
    private final Tooltip tip = new Tooltip(COPY).setSide(AnchoredPlacement.Side.RIGHT);

    public MarkdownView(HtmlHost host) {
        super(host);
        addStylesheet(StyleSheetRegistry.file(LAYOUT, css -> sheet(css, LAYOUT)));
        addStylesheet(StyleSheetRegistry.file(COLOURS, css -> sheet(css, COLOURS)));
        addStylesheet(StyleSheetRegistry.of(SYNTAX));
    }

    private boolean linkCards = true;

    /**
     * Whether {@link #text} shows a card under a bare address on a line of its own; true at first. Each card loads from
     * its site, as a picture does. Before {@code text}.
     */
    public MarkdownView linkCards(boolean cards) {
        linkCards = cards;
        return this;
    }

    public MarkdownView text(String markdown) {
        show(linkCards ? MarkdownHtml.withLinkCards(markdown) : MarkdownHtml.of(markdown));
        return this;
    }

    /** Colours a block of code, and puts a button to copy it on its corner. */
    @Override
    protected UIElement finish(HtmlNode node, UIElement made) {
        HtmlNode code = node.is("pre") && node.children().size() == 1 ? node.children().get(0) : null;
        if (code == null || !code.is("code")) return made;
        String source = code.text();
        Language language = language(code.attribute("class"));
        if (language != null && !source.isEmpty()) code(made.children().get(0), source, language);
        UIElement copy = new UIElement().addClass("copy");
        copy.events.getGroup(MouseEvent.Up.class).connect(event -> {
            if (event.getButtonId() != 0 || !event.isWasPressTarget()) return;
            UiClipboard.process().put(TransferData.of(source));
            tip.setText(COPIED).showFor(copy);
            document().scheduler().after(tip, COPIED_SECONDS, () -> tip.setText(COPY));
        });
        copy.onMouseEnter.connect(event -> tip.showAfterDelay(copy));
        copy.onMouseLeave.connect(event -> tip.hide());
        UIElement around = new UIElement().addClass("code");
        around.append(made);
        around.append(copy);
        return around;
    }

    @Override
    protected void disconnected() {
        tip.detach();
        super.disconnected();
    }

    /** The language a fence names, as {@code language-java}, or null for one nothing here colours. */
    @Nullable
    public static Language language(@Nullable String classes) {
        return classes == null || !classes.startsWith("language-") ? null : FenceLanguages.of(classes.substring("language-".length()));
    }
}
