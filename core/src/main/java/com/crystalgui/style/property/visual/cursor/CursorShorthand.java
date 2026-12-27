package com.crystalgui.style.property.visual.cursor;

import static com.crystalgui.style.property.StylePropertyRegistry.CURSOR;
import static com.crystalgui.style.property.StylePropertyRegistry.CURSOR_IMAGE;

import java.util.List;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/**
 * CSS {@code cursor: [url() [x y],]* keyword}: the keyword and, before it, any pictures. A cursor written without
 * pictures takes away the ones inherited.
 *
 * <pre>{@code
 * button { cursor: pointer; }
 * .map   { cursor: url("textures/gui/compass.png") 8 8, crosshair; }
 * }</pre>
 */
public final class CursorShorthand implements Shorthand {

    @Override
    public String name() {
        return "cursor";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(CURSOR, CURSOR_IMAGE);
    }

    /** {@code light-dark()} chooses a cursor between addresses and {@code none}: a gradient is neither. */
    private static boolean mixesGradient(String images) {
        return images.contains("light-dark(") && images.contains("-gradient(");
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> parts = CssParsingUtil.splitTopLevelCommas(value);
        if (parts.isEmpty()) return false;
        String keyword = parts.get(parts.size() - 1).trim();
        if (CURSOR.valueParser.parse(keyword).compute() == null) return false;
        String images = String.join(", ", parts.subList(0, parts.size() - 1));
        if (!images.isEmpty() && (CursorImages.parse(images) == null || mixesGradient(images))) return false;
        out.add(Shorthand.declaration(CURSOR, keyword, important));
        out.add(images.isEmpty() ? Shorthand.initial(CURSOR_IMAGE, important)
                : Shorthand.declaration(CURSOR_IMAGE, images, important));
        return true;
    }
}
