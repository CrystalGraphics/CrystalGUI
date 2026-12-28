package com.crystalgui.html.element;

import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.html.tree.HtmlAttribute;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.ElementDeclarations;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.regex.Pattern;
import java.util.AbstractMap;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/**
 * What every element made from an HTML tag has, whichever class it is: its attributes as written, which selectors ask,
 * and the style they stand for. An {@link HtmlTag} holds one.
 */
public final class HtmlAttributes {

    public static final String NAMESPACE = "html";

    /** SVG's own tags. The ones HTML has too, such as {@code a}, are HTML's in a page's sheets. */
    // Threads: immutable
    private static final Set<String> SVG_TAGS = new HashSet<>(Arrays.asList(("svg g defs symbol use switch path rect circle ellipse line polyline "
            + "polygon image text tspan textpath clippath mask marker pattern lineargradient radialgradient stop filter foreignobject").split(" ")));

    /** The types of a page's sheets: {@code p} there is the page's, and not an element of the UI. {@code svg} and what is in one are drawings'. */
    public static final Map<String, String> TYPES = new AbstractMap<>() {
        @Override
        public String get(Object type) {
            String tag = local((String) type);
            return SVG_TAGS.contains(tag) ? SvgElement.typeOf(tag) : NAMESPACE + ":" + tag;
        }

        @Override
        public Set<Entry<String, String>> entrySet() {
            return Collections.emptySet();
        }
    };

    private final UIElement element;
    private HtmlNode node;
    /** Says its {@code title} while the pointer rests on it. */
    @Nullable
    private Tooltip hint;
    private final Map<String, String> values = new LinkedHashMap<>();

    public HtmlAttributes(UIElement element, HtmlNode node) {
        this.element = element;
        this.node = node;
        for (HtmlAttribute each : node.attributes()) put(each.qualified(), each.value());
    }

    /** What an element made from {@code tag} is called: {@code html:p}. */
    public static Name name(String tag) {
        return Name.of(NAMESPACE, local(tag));
    }

    /** A tag as a name may be written: a page can call one anything. */
    private static String local(String tag) {
        return tag.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "-");
    }

    /** What it was made from, which says where in the file it is. */
    public HtmlNode node() {
        return node;
    }

    public String tag() {
        return node.name();
    }

    @Nullable
    public String get(String name) {
        return values.get(name);
    }

    public boolean has(String name) {
        return values.containsKey(name);
    }

    boolean put(String name, @Nullable String value) {
        String was = value == null ? values.remove(name) : values.put(name, value);
        if (value == null ? was == null : value.equals(was)) return false;
        String now = value == null ? "" : value;
        switch (name) {
            case "id" -> element.setId(now);
            case "class" -> {
                for (String each : words(was)) element.removeClass(each);
                for (String each : words(now)) element.addClass(each);
            }
            case "lang" -> element.set(Attribute.LANG, now);
            case "title" -> {
                if (hint == null && !now.isEmpty()) hint = Tooltip.attach(element, now);
                else if (hint != null) hint.setText(now);
            }
            default -> {
            }
        }
        return true;
    }

    private static String[] words(@Nullable String value) {
        return value == null || value.trim().isEmpty() ? new String[0] : value.trim().split("\\s+");
    }

    /** Writes what the attributes say of its style. Once it is where it goes, as a cell asks its table. */
    void style() {
        ElementDeclarations.clearHints(element);
        String hints = HtmlHints.of(node);
        List<StyleRule.Declaration> ofFont = null;
        if (!hints.isEmpty()) {
            List<StyleRule.Declaration> all = DeclarationParser.parseBlock(hints);
            // Those of its font size go through the cascade, where it is known. The rest are the same for every element
            ofFont = all.stream().filter(HtmlAttributes::ofFont).toList();
            ElementDeclarations.hint(element, ofFont.isEmpty() ? all : all.stream().filter(each -> !ofFont(each)).toList());
        }
        element.getStyle().setHinted(ofFont);
        String inline = values.get("style");
        element.getStyle().setDeclared(inline == null ? null : DeclarationParser.parseBlock(inline));
        Map<String, String> now = inline == null ? Map.of() : DeclarationParser.parseVariables(inline);
        for (String gone : element.getStyle().inlineVariables().keySet().toArray(new String[0])) if (!now.containsKey(gone)) element.getStyle().setInlineVariable(gone, null);
        now.forEach(element.getStyle()::setInlineVariable);
    }

    private static final Pattern FONT_SIZED = Pattern.compile("[0-9.]em\\b");

    private static boolean ofFont(StyleRule.Declaration each) {
        String said = each.value().rawValue;
        return said != null && FONT_SIZED.matcher(said).find();
    }

    /** Takes the attributes of {@code other}, telling {@code changed} the name of each that is not as it was. */
    boolean become(HtmlNode other, Consumer<String> changed) {
        node = other;
        boolean any = false;
        Map<String, String> next = new LinkedHashMap<>();
        for (HtmlAttribute each : other.attributes()) next.put(each.qualified(), each.value());
        for (String gone : values.keySet().toArray(new String[0])) {
            if (!next.containsKey(gone) && put(gone, null)) {
                any = true;
                changed.accept(gone);
            }
        }
        for (Map.Entry<String, String> each : next.entrySet()) {
            if (put(each.getKey(), each.getValue())) {
                any = true;
                changed.accept(each.getKey());
            }
        }
        return any;
    }
}
