package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * {@code font: italic bold 16px/1.5 "Minecraft", sans-serif}: style and weight first, in any order, then the size,
 * its line height after a slash, and the family list. What is left out goes back to its initial value.
 *
 * <p>A system font keyword alone, such as {@code font: caption}, is at Chrome's size for it, in {@code system-ui}, or on
 * the web's defaults in the family Chrome takes from Windows: see {@link #systemFamily}.</p>
 */
public final class FontShorthand implements Shorthand {

    @Override
    public String name() {
        return "font";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.FONT_STYLE, StylePropertyRegistry.FONT_WEIGHT,
                StylePropertyRegistry.FONT_VARIANT_CAPS, StylePropertyRegistry.FONT_WIDTH,
                StylePropertyRegistry.FONT_SIZE, StylePropertyRegistry.LINE_HEIGHT, StylePropertyRegistry.FONT_FAMILY);
    }

    /** The system fonts CSS names, at the sizes Chrome gives them. */
    private static final Map<String, String> SYSTEM = Map.of("caption", "medium", "icon", "medium", "menu", "12px",
            "message-box", "medium", "small-caption", "12px", "status-bar", "12px");

    private static final String SYSTEM_MARK = "-cg-system-";

    /**
     * The families {@code font: menu} and the other system fonts come to on an element, and any other list as it is.
     *
     * <pre>{@code
     * FontShorthand.systemFamily(families, true);   // [Segoe UI] for menu, [Arial] for caption
     * FontShorthand.systemFamily(families, false);  // [system-ui]
     * }</pre>
     *
     * @param web whether the element is on the web's defaults
     */
    public static List<String> systemFamily(List<String> families, boolean web) {
        if (families.isEmpty() || !families.get(0).startsWith(SYSTEM_MARK)) return families;
        if (!web) return List.of("system-ui");
        String keyword = families.get(0).substring(SYSTEM_MARK.length());
        boolean small = keyword.equals("menu") || keyword.equals("small-caption") || keyword.equals("status-bar");
        return List.of(small ? "Segoe UI" : "Arial");
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String system = SYSTEM.get(value.trim().toLowerCase(Locale.ROOT));
        // The family depends on the element, so it is marked and chosen there; unchosen, it draws as `system-ui`
        String keyword = value.trim().toLowerCase(Locale.ROOT);
        if (system != null) return expand(out, system + " " + SYSTEM_MARK + keyword + ", system-ui", important);
        List<String> words = CssParsingUtil.splitTopLevelSpaces(value.replaceAll("\\s*/\\s*", "/"));
        String style = null, weight = null, caps = null, width = null;
        int at = 0, normals = 0;
        for (; at < words.size(); at++) {
            String word = words.get(at).toLowerCase(Locale.ROOT);
            if (word.equals("normal")) {
                normals++;
            } else if (word.equals("italic") || word.equals("oblique")) {
                if (style != null) return false;
                style = word;
            } else if (word.equals("bold") || word.equals("bolder") || word.equals("lighter") || word.matches("[1-9]00")) {
                if (weight != null) return false;
                weight = word;
            } else if (word.equals("small-caps")) {
                if (caps != null) return false;
                caps = word;
            } else if (word.endsWith("-condensed") || word.endsWith("-expanded") || word.equals("condensed")
                    || word.equals("expanded")) {
                if (width != null) return false;
                width = word;
            } else {
                break;
            }
        }
        // Each of the four before the size is said once, and `normal` fills only what is left unsaid
        int said = (style == null ? 0 : 1) + (weight == null ? 0 : 1) + (caps == null ? 0 : 1) + (width == null ? 0 : 1);
        if (said + normals > 4) return false;
        if (at >= words.size() - 1) return false;
        String size = words.get(at);
        String height = "normal";
        // The size's own, not one inside its calc()
        int slash = -1;
        for (int i = 0, depth = 0; i < size.length() && slash < 0; i++) {
            char c = size.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == '/' && depth == 0) slash = i;
        }
        if (slash >= 0) {
            height = size.substring(slash + 1);
            size = size.substring(0, slash);
        }
        String family = String.join(" ", words.subList(at + 1, words.size()));
        List<StyleRule.Declaration> made = List.of(
                Shorthand.declaration(StylePropertyRegistry.FONT_STYLE, style == null ? "normal" : style, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_WEIGHT, weight == null ? "normal" : weight, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_VARIANT_CAPS, caps == null ? "normal" : caps, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_WIDTH, width == null ? "normal" : width, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_SIZE, size, important),
                Shorthand.declaration(StylePropertyRegistry.LINE_HEIGHT, height, important),
                Shorthand.declaration(StylePropertyRegistry.FONT_FAMILY, family, important));
        for (StyleRule.Declaration each : made) {
            if (each.value().compute() == null) return false;
        }
        out.addAll(made);
        return true;
    }
}
