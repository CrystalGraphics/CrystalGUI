package com.crystalgui.html.element;

import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.PageLink;
import com.crystalgui.html.tree.HtmlNode;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * The element of an HTML tag that needs no class of its own: {@code html.css} says how it looks.
 *
 * <pre>{@code
 * HtmlElement cell = ...;                 // <td colspan="2" align="right">
 * cell.attribute("align");                // "right"
 * cell.attribute("class", "total");       // .total { ... } matches it from now on
 * }</pre>
 */
public class HtmlElement extends UIElement implements HtmlTag, DataProvider {

    private static final int MOST_COLUMNS = 1000, MOST_ROWS = 65534;

    private final HtmlAttributes html;

    protected HtmlElement(HtmlNode node) {
        super(HtmlAttributes.name(node.name()));
        html = new HtmlAttributes(this, node);
    }

    /** What a menu opens and copies, on a link. */
    @Nullable
    PageLink link;

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == UiDataKeys.LINK && link != null && attribute("href") != null ? link : null;
    }

    @Override
    public final HtmlAttributes html() {
        return html;
    }

    @Nullable
    public final String attribute(String name) {
        return html.get(name);
    }

    /** Sets an attribute, or takes it away where {@code value} is null. */
    public final void attribute(String name, @Nullable String value) {
        if (!html.put(name, value)) return;
        attributeTextChanged(name);
        html.style();
        attributesChanged();
    }

    @Override
    public void attributesChanged() {
    }

    final void changed(String name) {
        attributeTextChanged(name);
    }

    /** {@code :target} is the one state of the engine's own that a page's rules ask for by an attribute. */
    @Override
    @Nullable
    public String attributeText(String name) {
        if (name.equals("is-target")) return super.attributeText(name);
        // setId() does not write the map, and an empty id="" is only in the map
        if (name.equals("id") && !getId().isEmpty()) return getId();
        return html.get(name);
    }

    /** One written with no value is there: {@code <details open>}. */
    @Override
    public boolean hasAttribute(String name) {
        if (name.equals("is-target")) return super.hasAttribute(name);
        return name.equals("id") ? attributeText(name) != null : html.has(name);
    }

    /** {@code html} is a page's {@code :root}, though it is in the view's shadow tree. */
    @Override
    public boolean isRoot() {
        return html.tag().equals("html");
    }

    /** What to do when the background of {@code html} or {@code body} changes, which a view paints all of itself with. */
    @Nullable
    private Runnable background;

    public final void onBackground(Runnable moved) {
        background = moved;
    }

    private boolean taken;

    /** Whether the view paints this one's background, over all of the page. */
    public final void takeBackground(boolean taken) {
        if (this.taken == taken) return;
        this.taken = taken;
        repaint();
    }

    @Override
    public boolean backgroundTaken() {
        return taken;
    }

    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        if (background != null && (property == StylePropertyRegistry.BACKGROUND_COLOR
                || property == StylePropertyRegistry.BACKGROUND_IMAGE || property == WebCompat.COLOR_SCHEME)) background.run();
    }

    @Override
    public int columnSpan() {
        return switch (html.tag()) {
            case "td", "th" -> span("colspan", MOST_COLUMNS);
            case "col", "colgroup" -> span("span", MOST_COLUMNS);
            default -> 1;
        };
    }

    @Override
    public int rowSpan() {
        String tag = html.tag();
        if (!tag.equals("td") && !tag.equals("th")) return 1;
        // 0 is every row left in its group
        Integer written = HtmlHints.integer(html.get("rowspan"));
        return written != null && written == 0 ? MOST_ROWS : span("rowspan", MOST_ROWS);
    }

    private int span(String attribute, int most) {
        Integer value = HtmlHints.integer(html.get(attribute));
        return value == null || value < 1 ? 1 : Math.min(value, most);
    }

    @Override
    public boolean isChecked() {
        return html.tag().equals("input") && html.has("checked");
    }

    @Override
    public boolean isEnabled() {
        return super.isEnabled() && !html.has("disabled");
    }

    protected static String lower(@Nullable String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    protected final void holdsText(boolean value) {
        setHasText(value);
    }
}
