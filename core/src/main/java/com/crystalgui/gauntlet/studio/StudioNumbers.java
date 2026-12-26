package com.crystalgui.gauntlet.studio;

import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * A tree written as numbers, one line an element: two trees that draw the same write the same text.
 *
 * <pre>{@code
 * StringBuilder out = new StringBuilder();
 * StudioNumbers.write(out, "app", document, document);     // every element, placed from the document's corner
 * StudioNumbers.write(out, "window", desktop, frame);      // one subtree, placed from its own corner
 * }</pre>
 *
 * <p>Each tree ends with two lines saying what reaches it, {@code uses}: the stylesheets its document holds and the
 * element types written.</p>
 *
 * <p>A line is tab separated: the tree's name, the path from {@code top}, the element, its corners and size, what's
 * scrolled and painted past it, what's on top at its centre, where its text's lines fall, then each value that isn't
 * the property's initial one. Call it on the document's thread, after its layout.</p>
 */
final class StudioNumbers {

    /** An object written by its identity, which no two runs share. */
    private static final Pattern IDENTITY = Pattern.compile("@[0-9a-f]{5,}");
    /** Pixels between the lines sampled down a text, under any line's height. */
    private static final float TEXT_STEP = 4f;

    private StudioNumbers() {
    }

    static void write(StringBuilder out, String tree, UIDocument document, UIElement top) {
        List<StyleProperty<?>> properties = new ArrayList<>(StylePropertyRegistry.all());
        properties.sort((a, b) -> a.name.compareTo(b.name));
        Box root = document.box();
        Box from = top.box();
        Vector2f origin = from == null || top == document
                ? new Vector2f() : Transform2D.apply(from.localToWorld(), 0f, 0f, new Vector2f());
        Set<String> types = new TreeSet<>();
        element(out, tree, "0", top, root, origin, properties, types);
        Set<String> sheets = new TreeSet<>();
        for (StyleSheet sheet : document.styles().getSheets()) sheets.addAll(sheet.names());
        out.append("uses\t").append(tree).append(" sheets\t").append(String.join(" ", sheets)).append('\n');
        out.append("uses\t").append(tree).append(" types\t").append(String.join(" ", types)).append('\n');
    }

    private static void element(StringBuilder out, String tree, String path, UIElement at, @Nullable Box root,
                                Vector2f origin, List<StyleProperty<?>> properties, Set<String> types) {
        types.add(at.tagName());
        out.append(tree).append('\t').append(path).append('\t').append(name(at)).append('\t');
        Box box = at.box();
        if (box == null) {
            out.append("no box\t\t\t");
        } else {
            corner(out, box, 0f, 0f, origin);
            corner(out, box, box.width(), 0f, origin);
            corner(out, box, 0f, box.height(), origin);
            number(out.append(' '), box.width());
            number(out.append('x'), box.height());
            out.append(" scroll ");
            number(out, box.scrollLeft());
            number(out.append(','), box.scrollTop());
            if (box.hasInk()) {
                number(out.append(" ink "), box.inkX0() - origin.x);
                number(out.append(','), box.inkY0() - origin.y);
                number(out.append(','), box.inkX1() - origin.x);
                number(out.append(','), box.inkY1() - origin.y);
            }
            out.append('\t').append(onTop(root, box)).append('\t');
            if (at instanceof UIText text) lines(out, text, box);
            out.append('\t');
        }
        ComputedStyle style = at.computedStyle();
        for (StyleProperty<?> property : properties) value(out, style, property);
        out.append('\n');
        List<UIElement> children = at.composedChildren();
        for (int i = 0; i < children.size(); i++) {
            element(out, tree, path + "/" + i, children.get(i), root, origin, properties, types);
        }
    }

    private static String name(UIElement element) {
        StringBuilder out = new StringBuilder(element.tagName().replace("crystalgui:", ""));
        if (!element.id().isEmpty()) out.append('#').append(element.id());
        List<String> classes = new ArrayList<>(element.classes());
        Collections.sort(classes);
        for (String each : classes) out.append('.').append(each);
        if (element.partName() != null) out.append("::part(").append(element.partName()).append(')');
        if (element instanceof UIText text) out.append(" \"").append(clean(text.getText())).append('"');
        return out.toString();
    }

    private static void corner(StringBuilder out, Box box, float x, float y, Vector2f origin) {
        Vector2f at = Transform2D.apply(box.localToWorld(), x, y, new Vector2f());
        number(out, at.x - origin.x);
        number(out.append(','), at.y - origin.y);
        out.append(' ');
    }

    /** The element painted over this one's centre, itself included, whether or not it takes the pointer. */
    private static String onTop(@Nullable Box root, Box box) {
        if (root == null) return "";
        Vector2f at = Transform2D.apply(box.localToWorld(), box.width() / 2f, box.height() / 2f, new Vector2f());
        Box hit = root.pick(at.x, at.y, skipped -> false);
        return hit == null ? "nothing" : hit == box ? "itself" : name(hit.node());
    }

    /** The offset under the left, middle and right of each line: moves when a line breaks or aligns elsewhere. */
    private static void lines(StringBuilder out, UIText text, Box box) {
        for (float y = TEXT_STEP / 2f; y < box.height(); y += TEXT_STEP) {
            out.append(text.offsetAt(0.5f, y)).append(',').append(text.offsetAt(box.width() / 2f, y)).append(',')
                    .append(text.offsetAt(box.width() - 0.5f, y)).append(';');
        }
    }

    private static <T> void value(StringBuilder out, ComputedStyle style, StyleProperty<T> property) {
        T value = style.get(property);
        if (value == null || value.equals(property.initialValue)) return;
        String written;
        try {
            written = property.write(value);
        } catch (RuntimeException unwritable) {
            written = String.valueOf(value);
        }
        out.append(property.name).append('=').append(clean(IDENTITY.matcher(written).replaceAll("@"))).append('\t');
    }

    private static String clean(String text) {
        return text.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "").replace("\t", "\\t");
    }

    private static void number(StringBuilder out, float value) {
        float rounded = Math.round(value * 100f) / 100f;
        out.append(String.format(Locale.ROOT, "%s", rounded == 0f ? 0f : rounded));
    }
}
