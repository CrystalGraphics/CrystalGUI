package com.crystalgui.headless;

import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.template.mirror.UIElementMirror;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.google.gson.JsonObject;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * {@code line-height} and {@code caret-width} — values that used to be
 * private constants in {@code TextField}, so no theme could touch the caret.
 *
 * <p>This half covers what a <b>server</b> can do with them: read defaults, and serialize authored
 * values to a client. The CSS-facing half lives in {@code TextStylePropertiesCssTest} in the normal
 * test set, because {@code StyleSheet} cannot be class-loaded without CrystalGraphics — its
 * {@code DEFAULT} field reads the built-in stylesheet at class-init. That split is the documented
 * boundary, not an accident.</p>
 */
public class TextStylePropertiesTest {

    /** The guard for the whole change: defaults must equal the constants they replaced. */
    @Test
    public void defaultsMatchTheConstantsTheyReplaced() {
        var style = new TextField().getStyle().getGeneralGroup();
        // `normal`, asserted as the sentinel rather than a number precisely because this set has no
        // CrystalGraphics: `normal` means "ask the font", and that reading it here does NOT try to is
        // the property under test. The sentinel becomes pixels only in TextField.paintOverlay.
        assertTrue("line-height defaults to `normal`", Float.isNaN(style.lineHeight()));
        assertEquals("was CARET_WIDTH", 1f, style.caretWidth(), 0.0001f);
    }

    @Test
    public void bothAreMarkedInheritable() {
        assertTrue(StylePropertyRegistry.LINE_HEIGHT.isInheritable());
        assertTrue(StylePropertyRegistry.CARET_WIDTH.isInheritable());
    }

    /** Inheritance itself, without going near a stylesheet. */
    @Test
    public void aChildSeesAnAncestorsValues() {
        UIElement root = new UIElement();
        TextField field = new TextField();
        root.append(field);

        root.getStyle().getGeneralGroup().lineHeight(2f).caretWidth(3f);

        var child = field.getStyle().getGeneralGroup();
        assertEquals(2f, child.lineHeight(), 0.0001f);
        assertEquals(3f, child.caretWidth(), 0.0001f);
    }

    /** An element's own value wins over an inherited one. */
    @Test
    public void anOwnValueBeatsAnInheritedOne() {
        UIElement root = new UIElement();
        TextField field = new TextField();
        root.append(field);

        root.getStyle().getGeneralGroup().caretWidth(3f);
        field.getStyle().getGeneralGroup().caretWidth(7f);

        assertEquals(7f, field.getStyle().getGeneralGroup().caretWidth(), 0.0001f);
    }

    // ── Transitions come free from the property types ───────────────────────

    /** {@code FloatProperty} sets an interpolator in their constructors, so
     * {@code transition: line-height 200ms} works with no extra wiring. */
    @Test
    public void bothCanAnimate() {
        assertTrue(StylePropertyRegistry.LINE_HEIGHT.isAllowTransition());
        assertTrue(StylePropertyRegistry.CARET_WIDTH.isAllowTransition());
    }

    // ── Serialization ───────────────────────────────────────────────────────

    /** Float- and Integer-valued properties are already in StyleValueCodecs, so these travel free. */
    @Test
    public void bothRoundTripToAClient() {
        UIElement element = new UIElement();
        element.getStyle().getGeneralGroup()
                .lineHeight(1.75f)
                .caretWidth(4f);

        for (CgDynamicOps<?> ops : new CgDynamicOps<?>[]{CgJsonOps.INSTANCE, CgPlainOps.INSTANCE}) {
            var style = roundTrip(element, ops).getStyle().getGeneralGroup();
            assertEquals(1.75f, style.lineHeight(), 0.0001f);
            assertEquals(4f, style.caretWidth(), 0.0001f);
        }
    }

    private static <T> UIElement roundTrip(UIElement source, CgDynamicOps<T> ops) {
        return new UIElementMirror<>(ops).decode(new UIElementMirror<>(ops).describe(source));
    }

    /** A widget that never had them set must not carry them over the wire. */
    @Test
    public void defaultsAreNotSent() {
        JsonObject encoded = new UIElementMirror<>(CgJsonOps.INSTANCE)
                .describe(new TextField()).getAsJsonObject();
        assertFalse("an unstyled field should carry no style block at all", encoded.has("style"));
    }
}
