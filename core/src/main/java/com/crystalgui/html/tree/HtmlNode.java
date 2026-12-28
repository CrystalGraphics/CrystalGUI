package com.crystalgui.html.tree;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Arrays;
import java.util.Locale;

/**
 * A node of a parsed page: what the page says, with no element made of it yet. It needs no document, no fonts and no
 * thread of its own, so a server or a worker can read a page.
 *
 * <pre>{@code
 * HtmlNode page = HtmlParser.document("<h1 id=top>Wolves</h1><p>They <b>howl</b>.");
 * HtmlNode heading = page.first("h1");
 * heading.attribute("id");                       // "top"
 * page.first("p").text();                        // "They howl."
 *
 * for (HtmlNode each : page.first("body").children()) ...
 * }</pre>
 *
 * <ul>
 *   <li>Not changed once a parser has given it out: threads share it.</li>
 *   <li>{@link #from()} and {@link #to()} are where it was written, or -1 where the parser made it up, as a missing
 *       {@code <tbody>}.</li>
 *   <li>A {@code template}'s nodes are in {@link #content()}, not among its children.</li>
 * </ul>
 */
public final class HtmlNode {

    public enum Kind { DOCUMENT, FRAGMENT, DOCTYPE, ELEMENT, TEXT, COMMENT, INSTRUCTION }

    public enum Space { HTML, SVG, MATHML }

    private final Kind kind;
    private final Space space;
    private final String name;
    private List<HtmlAttribute> attributes;
    private List<HtmlNode> children = Collections.emptyList();
    @Nullable
    private StringBuilder text;
    @Nullable
    private HtmlNode parent, content;
    private int from = -1, to = -1;

    private HtmlNode(Kind kind, Space space, String name, List<HtmlAttribute> attributes) {
        this.kind = kind;
        this.space = space;
        this.name = name;
        this.attributes = attributes;
    }

    public static HtmlNode of(Kind kind) {
        return new HtmlNode(kind, Space.HTML, "", Collections.emptyList());
    }

    public static HtmlNode element(String name, HtmlAttribute... attributes) {
        List<HtmlAttribute> held = new ArrayList<>();
        Collections.addAll(held, attributes);
        return element(Space.HTML, name, held);
    }

    public static HtmlNode element(Space space, String name, List<HtmlAttribute> attributes) {
        HtmlNode made = new HtmlNode(Kind.ELEMENT, space, name, attributes);
        if (space == Space.HTML && name.equals("template")) {
            made.content = of(Kind.FRAGMENT);
        }
        return made;
    }

    public static HtmlNode text(String text) {
        HtmlNode made = of(Kind.TEXT);
        made.text = new StringBuilder(text);
        return made;
    }

    public static HtmlNode comment(String text) {
        HtmlNode made = of(Kind.COMMENT);
        made.text = new StringBuilder(text);
        return made;
    }

    /** {@code <?name text>}. */
    public static HtmlNode instruction(String name, String text) {
        HtmlNode made = new HtmlNode(Kind.INSTRUCTION, Space.HTML, name, Collections.emptyList());
        made.text = new StringBuilder(text);
        return made;
    }

    /** {@code name} with its public and system identifiers, empty where it gives none. */
    public static HtmlNode doctype(String name, String publicId, String systemId) {
        List<HtmlAttribute> ids = new ArrayList<>();
        ids.add(new HtmlAttribute("public", publicId));
        ids.add(new HtmlAttribute("system", systemId));
        return new HtmlNode(Kind.DOCTYPE, Space.HTML, name, ids);
    }

    public Kind kind() {
        return kind;
    }

    public Space space() {
        return space;
    }

    /** An element's tag, or the name of a doctype or an instruction; empty for the rest. */
    public String name() {
        return name;
    }

    /** Whether this is the HTML element {@code tag}. */
    public boolean is(String tag) {
        return kind == Kind.ELEMENT && space == Space.HTML && name.equals(tag);
    }

    public List<HtmlAttribute> attributes() {
        return attributes;
    }

    /** An attribute's value, by its {@link HtmlAttribute#qualified()} name; null where it isn't written. */
    @Nullable
    public String attribute(String name) {
        for (HtmlAttribute each : attributes) if (each.qualified().equals(name)) return each.value();
        return null;
    }

    public List<HtmlNode> children() {
        return children;
    }

    @Nullable
    public HtmlNode parent() {
        return parent;
    }

    /** What a {@code template} holds; null for anything else. */
    @Nullable
    public HtmlNode content() {
        return content;
    }

    /** Where in the source it starts, in characters. */
    public int from() {
        return from;
    }

    /** Where in the source it ends: past its end tag, or past the last thing in it where that is left out. */
    public int to() {
        return to;
    }

    /** This node's own text, or all the text inside an element. */
    public String text() {
        if (text != null) return text.toString();
        StringBuilder out = new StringBuilder();
        collect(out);
        return out.toString();
    }

    private void collect(StringBuilder out) {
        for (HtmlNode each : children) {
            if (each.kind == Kind.TEXT) out.append(each.text);
            else each.collect(out);
        }
    }

    // Threads: immutable
    private static final Set<String> VOID = new HashSet<>(Arrays.asList("area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr"));

    /** This and everything in it, written as HTML: a script's {@code outerHTML}. */
    public String markup() {
        StringBuilder out = new StringBuilder();
        write(out);
        return out.toString();
    }

    private void write(StringBuilder out) {
        switch (kind) {
            case TEXT -> {
                boolean raw = parent != null && (parent.is("script") || parent.is("style"));
                out.append(raw ? text() : escaped(text(), false));
                return;
            }
            case COMMENT -> {
                out.append("<!--").append(text).append("-->");
                return;
            }
            case INSTRUCTION -> {
                out.append("<?").append(name).append(' ').append(text).append('>');
                return;
            }
            case DOCTYPE -> {
                out.append("<!DOCTYPE ").append(name).append('>');
                return;
            }
            case ELEMENT -> {
                out.append('<').append(name);
                for (HtmlAttribute each : attributes) {
                    out.append(' ').append(each.qualified()).append("=\"").append(escaped(each.value(), true)).append('"');
                }
                out.append('>');
            }
            default -> {
            }
        }
        for (HtmlNode each : (content == null ? this : content).children) each.write(out);
        if (kind == Kind.ELEMENT && !(space == Space.HTML && VOID.contains(name))) out.append("</").append(name).append('>');
    }

    private static String escaped(String text, boolean attribute) {
        String out = text.replace("&", "&amp;").replace("\u00A0", "&#160;").replace("<", "&lt;").replace(">", "&gt;");
        return attribute ? out.replace("\"", "&quot;") : out;
    }

    /** The first HTML element {@code tag} inside this, in document order; null where there is none. */
    @Nullable
    public HtmlNode first(String tag) {
        for (HtmlNode each : children) {
            if (each.is(tag)) return each;
            HtmlNode found = each.first(tag);
            if (found != null) return found;
        }
        return null;
    }

    /** Whether the two would make the same page, wherever they were written. */
    public boolean same(HtmlNode other) {
        if (this == other) return true;
        if (kind != other.kind || space != other.space || !name.equals(other.name) || children.size() != other.children.size()
                || !attributes.equals(other.attributes)) return false;
        if (text != null && !text.toString().contentEquals(other.text)) return false;
        if (content != null && !content.same(other.content)) return false;
        for (int i = 0; i < children.size(); i++) if (!children.get(i).same(other.children.get(i))) return false;
        return true;
    }

    // ── For whoever builds the tree ─────────────────────────────────────────────

    /** Before {@code next}, or last where it is null. Taken out of where it was. */
    public HtmlNode insert(HtmlNode child, @Nullable HtmlNode next) {
        child.remove();
        if (children.isEmpty()) children = new ArrayList<>(4);
        int at = next == null ? -1 : children.lastIndexOf(next);
        if (at < 0) children.add(child);
        else children.add(at, child);
        child.parent = this;
        return this;
    }

    public HtmlNode append(HtmlNode child) {
        return insert(child, null);
    }

    public void remove() {
        if (parent == null) return;
        // By identity: List.remove would ask equals, and the last is the usual one
        for (int i = parent.children.size() - 1; i >= 0; i--) {
            if (parent.children.get(i) == this) {
                parent.children.remove(i);
                break;
            }
        }
        parent = null;
    }

    /** All of this node's children, moved to the end of {@code target}. */
    public void giveChildrenTo(HtmlNode target) {
        if (children.isEmpty()) return;
        List<HtmlNode> moved = children;
        children = Collections.emptyList();
        if (target.children.isEmpty()) target.children = new ArrayList<>(moved.size());
        for (HtmlNode each : moved) {
            each.parent = target;
            target.children.add(each);
        }
    }

    public void appendText(String more) {
        text.append(more);
    }

    /** Adds {@code attribute} unless one of its name is there. */
    public void offer(HtmlAttribute attribute) {
        if (attribute(attribute.qualified()) != null) return;
        List<HtmlAttribute> held = new ArrayList<>(attributes);
        held.add(attribute);
        attributes = held;
    }

    public HtmlNode at(int from, int to) {
        this.from = from;
        this.to = to;
        return this;
    }

    @Override
    public String toString() {
        return switch (kind) {
            case ELEMENT -> "<" + name + ">";
            case TEXT -> "\"" + text + "\"";
            case COMMENT -> "<!--" + text + "-->";
            default -> kind.name().toLowerCase(Locale.ROOT);
        };
    }
}
