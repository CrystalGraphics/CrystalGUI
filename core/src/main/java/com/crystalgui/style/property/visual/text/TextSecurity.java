package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

/**
 * {@code -webkit-text-security}: draws each character of a text as a bullet, as Chromium does for a password. It
 * changes what is laid out and drawn, never the text itself, so what is selected and copied is the real string.
 *
 * <pre>{@code
 * .secret { -webkit-text-security: disc; }       // "hunter2" is drawn as seven bullets
 * }</pre>
 */
public enum TextSecurity {
    NONE(0), DISC('•'), CIRCLE('◦'), SQUARE('▪');

    public static final StyleProperty<TextSecurity> PROPERTY =
            StylePropertyRegistry.create("-webkit-text-security", TextSecurity.class, NONE).setInheritable(true);

    private final char bullet;

    TextSecurity(int bullet) {
        this.bullet = (char) bullet;
    }

    /** {@code text} as it is drawn: one bullet for each character (a surrogate pair is one). */
    public String mask(String text) {
        if (this == NONE || text.isEmpty()) return text;
        StringBuilder out = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ) {
            int c = text.codePointAt(i);
            i += Character.charCount(c);
            out.append(bullet);
        }
        return out.toString();
    }

    /** Forces the enum, so its property registers. */
    public static void init() {
    }
}
