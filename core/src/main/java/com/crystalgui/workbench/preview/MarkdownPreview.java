package com.crystalgui.workbench.preview;

import com.crystalgui.document.Document;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.markdown.MarkdownHtml;
import com.crystalgui.markdown.view.MarkdownView;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.WorkbenchSettings;

/**
 * A Markdown file as its text says it is now, saved or not.
 *
 * <p>Scrolling the text scrolls the page to the same place. Scrolling the page never moves the text.</p>
 */
public final class MarkdownPreview extends PagePreview {

    public static final String CLASS = "markdown-preview";

    /** The sizes its text can have, and the one its stylesheet is written at. */
    private static final int LEAST = 8, MOST = 72;
    private static final float WRITTEN = 12f;

    private final ScrollerView scroller = new ScrollerView();
    private final MarkdownView page = new MarkdownView(host);
    /** The text's scroll offset the page was last put at. */
    private float followed = Float.NaN;
    /** Read by the worker that makes the page. */
    private volatile boolean linkCards;

    public MarkdownPreview(WorkbenchContext workbench, Document document) {
        super(workbench, document);
        root.addClass(CLASS);
        scroller.append(page);
        holds(scroller);
        root.whileConnected(() -> WorkbenchSettings.host(root, workbench).onChanged.connect(change -> {
            resize();
            cards();
        }));
        root.onConnected(() -> {
            resize();
            cards();
            root.document().scheduler().afterLayout(root, seconds -> follow());
        });
    }

    @Override
    public MarkdownView page() {
        return page;
    }

    @Override
    public ScrollerView scroller() {
        return scroller;
    }

    @Override
    protected HtmlNode read(String text) {
        return linkCards ? MarkdownHtml.withLinkCards(text) : MarkdownHtml.of(text);
    }

    private void cards() {
        boolean wanted = workbench.resolve(WorkbenchSettings.PREVIEW_LINK_CARDS);
        if (wanted == linkCards) return;
        linkCards = wanted;
        reread();
    }

    /** How big the page's text is, in pixels: every Markdown preview's. */
    public int fontSize() {
        return Math.max(LEAST, Math.min(MOST, workbench.resolve(WorkbenchSettings.PREVIEW_FONT_SIZE)));
    }

    /** Makes the text of every preview {@code steps} pixels bigger, and says so. */
    @Override
    public void zoomBy(int steps) {
        zoomTo(Math.max(LEAST, Math.min(MOST, fontSize() + steps)));
    }

    @Override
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

    /** Whether {@code address} is a page for the browser, and not a file, a script or anything else. */
    public static boolean isWeb(String address) {
        return WebLink.of(address) != null;
    }

    /** Puts the page where the text is, when the text was scrolled and only then. */
    private void follow() {
        if (page.page() == null || scroller.box() == null) return;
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
}
