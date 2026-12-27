package com.crystalgui.ui.dom;

import com.crystalgui.style.property.visual.text.CounterStyleRule;
import com.crystalgui.style.property.visual.text.CounterStyles;
import com.crystalgui.style.property.visual.text.CounterFormat;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.text.CounterChanges;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.property.visual.text.Quotes;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS counters and quote depth, which depend on every element before one: one walk of the flat tree in document order,
 * giving each {@code ::before} and {@code ::after} that counts the string it comes to.
 *
 * <p>A counter made by {@code counter-reset} is seen by its element's contents and its later siblings, and goes when
 * its parent ends. An element that is {@code display: none} counts nothing.</p>
 */
final class CounterWalk implements GeneratedContent.Counting {

    /** A counter in force: its name, value, and the depth of the element that made it. */
    private static final class Counter {
        final String name;
        final int depth;
        int value;

        Counter(String name, int depth, int value) {
            this.name = name;
            this.depth = depth;
            this.value = value;
        }
    }

    private final UIDocument document;
    private final List<Counter> counters = new ArrayList<>();
    private int quoteDepth;
    /** What the element being counted is, for a counter used before any element made it. */
    private int depth;
    private Quotes quotes = Quotes.AUTO;

    private CounterWalk(UIDocument document) {
        this.document = document;
    }

    static void update(UIDocument document) {
        new CounterWalk(document).element(document, 0);
    }

    private void element(UIElement element, int at) {
        if (element.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE) return;
        depth = at;
        change(element.computedStyle().get(StylePropertyRegistry.COUNTER_RESET),
                element.computedStyle().get(StylePropertyRegistry.COUNTER_INCREMENT),
                element.computedStyle().get(StylePropertyRegistry.COUNTER_SET));
        marker(element);
        listItem(element);
        pseudo(element, GeneratedContent.BEFORE, at + 1);
        for (UIElement child : element.composedChildren()) {
            if (child.generatedFor() == null) element(child, at + 1);
        }
        pseudo(element, GeneratedContent.AFTER, at + 1);
        // What its children made goes with them
        while (!counters.isEmpty() && counters.get(counters.size() - 1).depth > at) counters.remove(counters.size() - 1);
    }

    /**
     * A list item adds one to the {@code list-item} counter of its own list: the one it or a sibling before it made, or
     * one its list reset.
     */
    private void listItem(UIElement element) {
        ComputedStyle style = element.computedStyle();
        String text = null;
        if (style.get(StylePropertyRegistry.INLINE_DISPLAY) == InlineDisplay.LIST_ITEM) {
            Counter counter = innermost(LIST_ITEM);
            if (counter == null || counter.depth < depth - 1) counter = make(LIST_ITEM, 0);
            // Its own set comes after the one it adds, so it stands
            if (style.get(StylePropertyRegistry.COUNTER_INCREMENT).changes().stream().noneMatch(c -> c.name().equals(LIST_ITEM))
                    && style.get(StylePropertyRegistry.COUNTER_SET).changes().stream().noneMatch(c -> c.name().equals(LIST_ITEM))) {
                counter.value++;
            }
            text = markerText(style.get(WebCompat.LIST_STYLE_TYPE), counter.value);
        }
        if (element.countedListMarker(text)) element.generatedContentChanged();
    }

    /** {@code list-style-type}'s text for item {@code value}, with the space or full stop that follows it. */
    @Nullable
    private static String markerText(String type, int value) {
        if (type.equals("none")) return null;
        if (type.startsWith("\"") || type.startsWith("'")) return type.substring(1, type.length() - 1);
        CounterFormat format = CounterStyles.resolve(type);
        // CSS: a style nothing defines counts as decimal
        if (format == null) format = CounterStyles.resolve("decimal");
        if (format instanceof CounterStyleRule rule) return rule.prefix() + format.format(value) + rule.suffix();
        boolean bullet = type.equals("disc") || type.equals("circle") || type.equals("square")
                || type.startsWith("disclosure") || type.startsWith("symbols(");
        return format.format(value) + (bullet ? " " : ". ");
    }

    private static final String LIST_ITEM = "list-item";

    /** A scroll marker reads the counters where its element is. */
    private void marker(UIElement element) {
        HighlightStyle style = document.styles().highlightStyle(element, ScrollControls.MARKER);
        if (style.isEmpty()) return;
        GeneratedContent content = style.get(StylePropertyRegistry.CONTENT, GeneratedContent.NONE);
        if (content.counts()) element.countedMarker = content.text(element::attributeText, this);
    }

    private void pseudo(UIElement element, String name, int at) {
        HighlightStyle style = document.styles().highlightStyle(element, name);
        String text = null;
        if (!style.isEmpty()) {
            GeneratedContent content = element.pseudoContent(name, style);
            if (content.pieces() != null) {
                depth = at;
                change(element.pseudoCounters(name, style, StylePropertyRegistry.COUNTER_RESET),
                        element.pseudoCounters(name, style, StylePropertyRegistry.COUNTER_INCREMENT),
                        element.pseudoCounters(name, style, StylePropertyRegistry.COUNTER_SET));
                if (content.counts()) {
                    quotes = element.computedStyle().get(StylePropertyRegistry.QUOTES);
                    text = content.text(element::attributeText, this);
                }
            }
        }
        if (element.counted(name, text)) element.generatedContentChanged();
    }

    private void change(CounterChanges reset, CounterChanges increment, CounterChanges set) {
        for (CounterChanges.Change each : reset.changes()) make(each.name(), each.value());
        for (CounterChanges.Change each : increment.changes()) held(each.name()).value += each.value();
        for (CounterChanges.Change each : set.changes()) held(each.name()).value = each.value();
    }

    /** A new counter, in place of one a sibling made. */
    private Counter make(String name, int value) {
        Counter had = innermost(name);
        if (had != null && had.depth == depth) counters.remove(had);
        Counter made = new Counter(name, depth, value);
        // Kept in depth order, so leaving a level is the end of the list
        int at = counters.size();
        while (at > 0 && counters.get(at - 1).depth > depth) at--;
        counters.add(at, made);
        return made;
    }

    private Counter held(String name) {
        Counter found = innermost(name);
        return found != null ? found : make(name, 0);
    }

    @Nullable
    private Counter innermost(String name) {
        for (int i = counters.size() - 1; i >= 0; i--) {
            if (counters.get(i).name.equals(name)) return counters.get(i);
        }
        return null;
    }

    @Override
    public int[] counter(String name) {
        held(name);
        int count = 0;
        for (Counter each : counters) {
            if (each.name.equals(name)) count++;
        }
        int[] out = new int[count];
        int i = 0;
        for (Counter each : counters) {
            if (each.name.equals(name)) out[i++] = each.value;
        }
        return out;
    }

    @Override
    public String openQuote(boolean written) {
        String mark = written ? quotes.open(quoteDepth) : "";
        quoteDepth++;
        return mark;
    }

    @Override
    public String closeQuote(boolean written) {
        if (quoteDepth == 0) return "";
        quoteDepth--;
        return written ? quotes.close(quoteDepth) : "";
    }
}
