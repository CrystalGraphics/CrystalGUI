package com.crystalgui.conformance;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

    private static final Pattern TEMPLATE = Pattern.compile("<template[^>]*id=\"target-template\"[^>]*>(.*?)</template>", Pattern.DOTALL);
    private static final Pattern UNSHOWN = Pattern.compile("(?s)<(script|style|template)\\b.*?</\\1>|<!--.*?-->");
    private static final Pattern TAG = Pattern.compile("<(/?)([a-zA-Z][\\w-]*)((?:\\s+[\\w-]+(?:\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+))?)*)\\s*/?>");
    private static final Pattern ATTRIBUTE = Pattern.compile("([\\w-]+)(?:\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s>]+)))?");
    private static final List<String> VOID = List.of("br", "img", "input", "hr", "meta", "link");

    /** The template's content, under a nameless root; null where {@code body} has no template. */
    static Markup template(String body) {
        Matcher template = TEMPLATE.matcher(body);
        return template.find() ? of(template.group(1)) : null;
    }

    /** {@code html}'s elements under a nameless root, its scripts, styles and comments left out. */
    static Markup of(String html) {
        Markup root = new Markup("", Map.of(), new ArrayList<>());
        List<Markup> open = new ArrayList<>(List.of(root));
        Matcher tag = TAG.matcher(UNSHOWN.matcher(html).replaceAll(""));
        while (tag.find()) {
            String name = tag.group(2).toLowerCase(Locale.ROOT);
            if (tag.group(1).equals("/")) {
                for (int i = open.size() - 1; i > 0; i--) {
                    if (open.get(i).tag.equals(name)) {
                        open.subList(i, open.size()).clear();
                        break;
                    }
                }
                continue;
            }
            Map<String, String> attributes = new HashMap<>();
            Matcher attribute = ATTRIBUTE.matcher(tag.group(3));
            while (attribute.find()) {
                String value = attribute.group(2) != null ? attribute.group(2)
                        : attribute.group(3) != null ? attribute.group(3) : attribute.group(4);
                attributes.put(attribute.group(1), value == null ? "" : value);
            }
            Markup made = new Markup(name, attributes, new ArrayList<>());
            open.get(open.size() - 1).children.add(made);
            if (!VOID.contains(name)) open.add(made);
        }
        return root;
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
