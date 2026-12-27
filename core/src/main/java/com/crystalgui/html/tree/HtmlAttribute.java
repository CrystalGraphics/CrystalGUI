package com.crystalgui.html.tree;

import javax.annotation.Nullable;

/** One attribute, its name in lower case unless SVG or MathML spells it otherwise. {@code prefix} is {@code xlink}, {@code xml}, {@code xmlns} or null. */
public record HtmlAttribute(@Nullable String prefix, String name, String value) {

    public HtmlAttribute(String name, String value) {
        this(null, name, value);
    }

    /** As a selector and a script name it: {@code xlink:href}. */
    public String qualified() {
        return prefix == null ? name : prefix + ":" + name;
    }
}
