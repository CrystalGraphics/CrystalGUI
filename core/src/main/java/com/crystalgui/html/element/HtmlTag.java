package com.crystalgui.html.element;

/** An element made from an HTML tag. Its type in CSS is {@code html|p}, or {@code p} in a page's own sheets. */
public interface HtmlTag {

    HtmlAttributes html();

    /** Asks its attributes again, after one changed. */
    void attributesChanged();
}
