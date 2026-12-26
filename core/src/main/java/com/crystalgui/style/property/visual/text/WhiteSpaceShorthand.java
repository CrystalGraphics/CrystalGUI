package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.sheet.StyleRule;

import java.util.List;
import java.util.Locale;

/**
 * CSS {@code white-space}: what happens to spaces and line breaks ({@code white-space-collapse}), and whether lines
 * wrap (the {@code white-space} property itself, as {@code text-wrap-mode} writes it).
 *
 * <pre>
 *   white-space: pre;                 // as written, one line per break
 *   white-space: pre-line;            // spaces collapse, breaks stay, lines wrap
 *   white-space: preserve nowrap;     // the two parts by name, in either order
 *   white-space: nowrap;              // wrapping only
 * </pre>
 *
 * <p>Unlike CSS, {@code normal}, {@code nowrap} and {@code wrap} say nothing about spaces: text here keeps them
 * unless {@code white-space-collapse} says otherwise.</p>
 */
public final class WhiteSpaceShorthand implements Shorthand {

    /** What {@code normal}, {@code nowrap} and {@code wrap} set {@code white-space-collapse} to; CSS's is "collapse". */
    private static final String UNSTATED = null;

    @Override
    public String name() {
        return "white-space";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.WHITE_SPACE, WebCompat.WHITE_SPACE_COLLAPSE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        String text = value.trim().toLowerCase(Locale.ROOT);
        String collapse = null;
        boolean wraps = true;
        switch (text) {
            case "normal" -> collapse = UNSTATED;
            case "pre" -> {
                collapse = "preserve";
                wraps = false;
            }
            case "pre-wrap" -> collapse = "preserve";
            case "pre-line" -> collapse = "preserve-breaks";
            default -> {
                String mode = null;
                for (String word : text.split("\\s+")) {
                    switch (word) {
                        case "collapse", "preserve", "preserve-breaks", "break-spaces" -> {
                            if (collapse != null) return false;
                            collapse = word;
                        }
                        case "wrap", "nowrap" -> {
                            if (mode != null) return false;
                            mode = word;
                        }
                        default -> {
                            return false;
                        }
                    }
                }
                wraps = !"nowrap".equals(mode);
                if (collapse == null) collapse = UNSTATED;
            }
        }
        boolean keeps = "preserve".equals(collapse) || "break-spaces".equals(collapse);
        String wrapping = wraps ? keeps ? "pre-wrap" : "normal" : keeps ? "pre" : "nowrap";
        out.add(Shorthand.declaration(StylePropertyRegistry.WHITE_SPACE, wrapping, important));
        if (collapse != null) out.add(Shorthand.declaration(WebCompat.WHITE_SPACE_COLLAPSE, collapse, important));
        return true;
    }
}
