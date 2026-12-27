package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** One piece of a page's text, as {@link HtmlTokenizer} cuts it. */
final class HtmlToken {

    enum Type { DOCTYPE, START, END, COMMENT, INSTRUCTION, TEXT, EOF }

    final Type type;
    /** A tag's name, in lower case; an instruction's as it is written. */
    String name = "";
    List<HtmlAttribute> attributes = new ArrayList<>(0);
    boolean selfClosing;
    /** The characters of text, a comment or an instruction. */
    String data = "";
    @Nullable
    String publicId, systemId;
    boolean forceQuirks;
    int from = -1, to = -1;

    HtmlToken(Type type) {
        this.type = type;
    }

    static HtmlToken doctype(String name) {
        HtmlToken made = new HtmlToken(Type.DOCTYPE);
        made.name = name;
        return made;
    }

    static HtmlToken start(String name) {
        HtmlToken made = new HtmlToken(Type.START);
        made.name = name;
        return made;
    }

    static HtmlToken end(String name) {
        HtmlToken made = new HtmlToken(Type.END);
        made.name = name;
        return made;
    }

    @Nullable
    String attribute(String name) {
        for (HtmlAttribute each : attributes) if (each.name().equals(name)) return each.value();
        return null;
    }

    boolean starts(String tag) {
        return type == Type.START && name.equals(tag);
    }

    @Override
    public String toString() {
        return type + " " + name + attributes + data;
    }
}
