package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.ColorProperty;

/**
 * Chromium's {@code -webkit-} properties that a sheet may write and that draw nothing on this engine, as on most
 * Chromium builds: they cascade, inherit and serialise like any property, so a sheet written for the web loads whole.
 *
 * <ul>
 *   <li>{@code -webkit-font-smoothing}: macOS text smoothing; CrystalGraphics' {@code text-raster} is the setting here.</li>
 *   <li>{@code -webkit-tap-highlight-color}: the flash a touch gives a link; no element here is a link.</li>
 *   <li>{@code -webkit-user-drag}: which elements the web's drag-and-drop can pick up.</li>
 *   <li>{@code -webkit-user-modify}: the web's {@code contenteditable}; a text box is the editable element here.</li>
 *   <li>{@code -webkit-rtl-ordering}: the web's order of a right-to-left form's controls.</li>
 *   <li>{@code -webkit-text-decorations-in-effect}: Chromium's own bookkeeping of the decorations above an element;
 *       {@code text-decoration-line} and the decorations of ancestors are what draw here.</li>
 *   <li>{@code -webkit-locale}: the language a text's font is chosen for; {@code lang} is this engine's.</li>
 * </ul>
 */
public final class WebkitInertProperties {

    public enum FontSmoothing {
        AUTO, NONE, ANTIALIASED, SUBPIXEL_ANTIALIASED
    }

    public enum UserDrag {
        AUTO, NONE, ELEMENT
    }

    public enum UserModify {
        READ_ONLY, READ_WRITE, READ_WRITE_PLAINTEXT_ONLY
    }

    public enum RtlOrdering {
        LOGICAL, VISUAL
    }

    public static final StyleProperty<FontSmoothing> WEBKIT_FONT_SMOOTHING =
            StylePropertyRegistry.create("-webkit-font-smoothing", FontSmoothing.class, FontSmoothing.AUTO).setInheritable(true);
    public static final StyleProperty<Integer> WEBKIT_TAP_HIGHLIGHT_COLOR =
            StylePropertyRegistry.create(new ColorProperty("-webkit-tap-highlight-color", 0x2E000000)).setInheritable(true);
    public static final StyleProperty<UserDrag> WEBKIT_USER_DRAG =
            StylePropertyRegistry.create("-webkit-user-drag", UserDrag.class, UserDrag.AUTO);
    public static final StyleProperty<UserModify> WEBKIT_USER_MODIFY =
            StylePropertyRegistry.create("-webkit-user-modify", UserModify.class, UserModify.READ_ONLY).setInheritable(true);
    public static final StyleProperty<RtlOrdering> WEBKIT_RTL_ORDERING =
            StylePropertyRegistry.create("-webkit-rtl-ordering", RtlOrdering.class, RtlOrdering.LOGICAL).setInheritable(true);
    /** The decoration lines in effect over this element, which Chromium computes itself; a sheet's value is kept, unused. */
    public static final StyleProperty<String> WEBKIT_TEXT_DECORATIONS_IN_EFFECT =
            StylePropertyRegistry.create("-webkit-text-decorations-in-effect", "none").setInheritable(true);
    public static final StyleProperty<String> WEBKIT_LOCALE =
            StylePropertyRegistry.create("-webkit-locale", "auto").setInheritable(true);

    private WebkitInertProperties() {
    }

    /** Forces the class, so its properties register. */
    public static void init() {
    }
}
