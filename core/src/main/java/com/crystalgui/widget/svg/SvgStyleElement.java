package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;

/**
 * {@code <style>}: CSS written inside an {@code svg}, which styles the whole document it is in, as the web's does,
 * for as long as the element is in it.
 *
 * <pre>{@code
 * svg.append(new SvgStyleElement(".ring { stroke-color: gold; stroke-width: 4px }"));
 * }</pre>
 */
public final class SvgStyleElement extends SvgNode {

    public static final Name NAME = Name.of("style");

    private final StyleSheet sheet;
    @Nullable
    private UIDocument installedIn;

    public SvgStyleElement(String css) {
        super(NAME);
        this.sheet = StyleSheet.parse(css, "an svg's style element");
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
}
