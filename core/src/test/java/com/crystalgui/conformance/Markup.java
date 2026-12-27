package com.crystalgui.conformance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * The elements a test page writes in its {@code <template id="target-template">}, made anew for each target. Elements and
 * their attributes only: the text in them decides no computed value the tests read.
 *
 * <pre>{@code
 * Markup template = Markup.template(page.body());   // null where the page has none
 * template.appendTo(container);
 * }</pre>
 */
record Markup(String tag, Map<String, String> attributes, List<Markup> children) {

    /** An element named as an HTML tag, its attributes there for selectors. */
    static final class Tag extends UIElement {
        private final Map<String, String> written = new HashMap<>();

        Tag(String tag) {
            super(Name.of(tag));
        }

        @Override
        public String attributeText(String name) {
            String value = written.get(name);
            return value != null ? value : super.attributeText(name);
        }
    }

    /** The template's content, under a nameless root; null where {@code body} has no template. */
    static Markup template(String body) {
        HtmlNode template = template(HtmlParser.document(body));
        return template == null ? null : new Markup("", Map.of(), elements(template.content()));
    }

    private static HtmlNode template(HtmlNode in) {
        for (HtmlNode each : in.children()) {
            if (each.is("template") && "target-template".equals(each.attribute("id"))) return each;
            HtmlNode found = template(each);
            if (found != null) return found;
        }
        return null;
    }

    /** {@code html}'s elements under a nameless root, its scripts, styles and comments left out. */
    static Markup of(String html) {
        return new Markup("", Map.of(), elements(HtmlParser.fragment(html)));
    }

    private static List<Markup> elements(HtmlNode in) {
        List<Markup> out = new ArrayList<>();
        for (HtmlNode each : in.children()) {
            if (each.kind() != HtmlNode.Kind.ELEMENT || each.is("script") || each.is("style") || each.is("template")) continue;
            Map<String, String> attributes = new HashMap<>();
            for (HtmlAttribute one : each.attributes()) attributes.put(one.name(), one.value());
            out.add(new Markup(each.name(), attributes, elements(each)));
        }
        return out;
    }

    /** Makes this root's elements inside {@code parent}. */
    void appendTo(UIElement parent) {
        appendTo(parent, null);
    }

    /** {@link #appendTo}, writing each inline style into {@code rules} as a rule that outranks the page's own. */
    void appendTo(UIElement parent, StringBuilder rules) {
        for (Markup each : children) {
            Tag made = new Tag(each.tag);
            each.attributes.forEach((name, value) -> {
                if (name.equals("id")) made.setId(value);
                else if (name.equals("class")) {
                    for (String one : value.trim().split("\\s+")) if (!one.isEmpty()) made.addClass(one);
                } else made.written.put(name, value);
            });
            String style = each.attributes.get("style");
            if (rules != null && style != null) {
                String mark = "wpt-inline" + rules.length();
                made.addClass(mark);
                rules.append(":is(.").append(mark).append(", #no#no) { ").append(style).append(" } ");
            }
            parent.append(made);
            each.appendTo(made, rules);
        }
    }
}
