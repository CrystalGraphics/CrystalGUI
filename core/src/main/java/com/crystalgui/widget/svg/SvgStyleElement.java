package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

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
    @Nullable
    private UIDocument installedIn;

    SvgStyleElement(String css) {
        super(NAME);
        this.sheet = StyleSheet.parse(CascadeDeclarations.lengths(css), "an svg's style element");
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
        sheet = StyleSheet.parse(CascadeDeclarations.lengths(css), "an svg's style element");
        if (installedIn != null) installedIn.styles().addStylesheet(sheet);
    }
}
