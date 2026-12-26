package com.crystalgui.style.property.visual.motion;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;

import static com.crystalgui.style.property.StylePropertyRegistry.*;

/**
 * CSS {@code offset: [position]? [path [distance || rotate]?]? [/ anchor]?}.
 *
 * <pre>{@code
 * offset: path('M 0 0 L 200 0') 50% reverse;
 * offset: left top ray(90deg) 20px / center;
 * }</pre>
 */
public final class OffsetShorthand implements Shorthand {

    @Override
    public String name() {
        return "offset";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(OFFSET_POSITION, OFFSET_PATH, OFFSET_DISTANCE, OFFSET_ROTATE, OFFSET_ANCHOR);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        int slash = slash(value);
        String anchor = slash < 0 ? null : value.substring(slash + 1).trim();
        if (anchor != null && OffsetPoint.anchor(anchor) == null) return false;

        String before = (slash < 0 ? value : value.substring(0, slash)).trim();
        if (before.isEmpty()) return false;
        List<String> words = CssParsingUtil.splitComponents(before);
        int at = 0;
        while (at < words.size() && !words.get(at).endsWith(")") && !words.get(at).equals("none")) at++;
        String position = at == 0 ? null : String.join(" ", words.subList(0, at));
        if (position != null && OffsetPoint.position(position) == null) return false;
        String path = at < words.size() ? words.get(at++) : null;
        if (path != null && OffsetPath.parse(path) == null) return false;
        if (position == null && path == null) return false;
        String distance = null;
        StringBuilder rotate = new StringBuilder();
        boolean split = false;
        for (; at < words.size(); at++) {
            String word = words.get(at);
            if (OffsetRotate.parse(word) != null && LengthPercent.parse(word) == null) {
                // The rotation's words are together: a distance may not come between them
                if (split) return false;
                rotate.append(rotate.isEmpty() ? "" : " ").append(word);
            } else if (distance == null && LengthPercent.parse(word) != null) {
                distance = word;
                split = !rotate.isEmpty();
            } else {
                return false;
            }
        }
        if (!rotate.isEmpty() && OffsetRotate.parse(rotate.toString()) == null) return false;

        add(out, OFFSET_POSITION, position, important);
        add(out, OFFSET_PATH, path, important);
        add(out, OFFSET_DISTANCE, distance, important);
        add(out, OFFSET_ROTATE, rotate.isEmpty() ? null : rotate.toString(), important);
        add(out, OFFSET_ANCHOR, anchor, important);
        return true;
    }

    /** The {@code /} before the anchor: the first one outside every bracket, or -1. */
    private static int slash(String value) {
        int depth = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == '/' && depth == 0) return i;
        }
        return -1;
    }

    private static void add(List<StyleRule.Declaration> out, StyleProperty<?> property, String value, boolean important) {
        out.add(value != null ? Shorthand.declaration(property, value, important)
                : Shorthand.initial(property, important));
    }
}
