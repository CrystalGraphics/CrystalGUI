package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgui.style.sheet.SheetUrls;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * The element of a {@code <style>} node: its text is a stylesheet, added to the document while the element is in it.
 *
 * <pre>{@code
 * svg.append(new SvgStyleNode(".track { stroke-color: #8cf }"));   // a sheet for the whole document
 * }</pre>
 */
final class SvgStyleElement extends UIElement {

    static final Name NAME = Name.of("style");

    private StyleSheet sheet;
    /** The drawing's file, which a relative {@code url()} is read beside; null for text and a drawing made in Java. */
    @Nullable
    private final String file;
    @Nullable
    private UIDocument installedIn;

    SvgStyleElement(String css, @Nullable String file) {
        super(NAME);
        this.file = file;
        this.sheet = parse(css);
    }

    private StyleSheet parse(String css) {
        String resolved = SheetUrls.resolve(CascadeDeclarations.lengths(css), file);
        // Named by its text: a sheet of one name replaces what the last declared, and every drawing has its own
        return StyleSheet.parse(resolved, "an svg's style element " + Integer.toHexString(resolved.hashCode()),
                SvgElement.STYLE_TYPES);
    }

    @Override
    public boolean hasLayoutBox() {
        return false;
    }

    @Override
    protected void connected() {
        super.connected();
        UIDocument document = document();
        if (document != null) {
            document.styles().addStylesheet(sheet);
            installedIn = document;
        }
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        if (installedIn != null) installedIn.styles().removeStylesheet(sheet);
        installedIn = null;
    }

    /** Replaces the sheet, in the document it is installed in. */
    void css(String css) {
        if (installedIn != null) installedIn.styles().removeStylesheet(sheet);
        sheet = parse(css);
        if (installedIn != null) installedIn.styles().addStylesheet(sheet);
    }
}
