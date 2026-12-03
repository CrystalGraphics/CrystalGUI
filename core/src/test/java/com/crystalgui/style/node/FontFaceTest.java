package com.crystalgui.style.node;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * {@code font-weight} and {@code font-style} — the two face properties.
 *
 * <h3>What is worth asserting, and what is not</h3>
 *
 * <p>Not the pixels. Synthetic bold is a rasteriser-side embolden and there is no honest way to assert
 * "these glyphs look heavier" from here. What <em>is</em> assertable is the thing that actually broke
 * for every other property of this kind in this codebase: whether the value reaches the shaper at all.
 * {@code UIText.styleSpanCount()} exists for exactly that reason — it is the only observable that a
 * declaration reached the paint rather than merely resolving through the cascade — and it is what
 * caught a {@code text-decoration-line} that had never once drawn.</p>
 *
 * <p>The measurement assertions matter for the same reason from the other end: an embolden makes text
 * WIDER, so if the weight reaches the glyphs but not the measurement, a bold label is sized for the
 * thin version and truncates inside its own box.</p>
 */
public class FontFaceTest extends UiDocumentTestBase {


    private UIText build(String content, java.util.function.Consumer<UIText> configure) {
        UIElement root = new UIElement().layout(l -> l.width(400).height(400));
        UIText text = new UIText(content);
        configure.accept(text);
        root.append(text);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        settle();
        settle();
        return text;
    }

    private void settle() {
        frame();
    }

    // ── parsing ─────────────────────────────────────────────────────────────

    @Test
    public void keywordsParse() {
        StyleSheet sheet = StyleSheet.parse("text { font-weight: bold; font-style: italic; }");
        assertEquals(1, sheet.getRules().size());
    }

    /** A number keeps its value, so a variable face draws it; 600 and up is what a two-face family draws bold. */
    @Test
    public void aNumericWeightKeepsItsValue() {
        assertEquals(FontWeight.NORMAL, new com.crystalgui.style.property.visual.text.FontWeightValue("400").compute());
        assertEquals(550.5f, new com.crystalgui.style.property.visual.text.FontWeightValue("550.5").compute().value(), 0f);
        assertEquals(FontWeight.BOLD, new com.crystalgui.style.property.visual.text.FontWeightValue("bold").compute());
        assertTrue(!FontWeight.of(599).isBold());
        assertTrue(FontWeight.of(600).isBold());
        assertEquals("550", FontWeight.of(550).css());
        assertEquals("halfway by number", 550f, FontWeight.interpolate(FontWeight.NORMAL, FontWeight.BOLD, 0.5f).value(), 0f);
    }

    /**
     * An out-of-range number is REFUSED rather than clamped, and the refusal degrades to "no value"
     * rather than propagating — {@code StyleValue.compute} catches, warns and yields null, which is what
     * keeps one malformed declaration from breaking the sheet around it.
     */
    @Test
    public void anOutOfRangeWeightIsRefusedRatherThanClamped() {
        assertNull(new com.crystalgui.style.property.visual.text.FontWeightValue("1200").compute());
        assertNull(new com.crystalgui.style.property.visual.text.FontWeightValue("nonsense").compute());
    }

    /** {@code oblique} takes an angle, 14 degrees when it has none, and animates by it; {@code italic} does not. */
    @Test
    public void obliqueTakesAnAngle() {
        assertEquals(FontStyle.OBLIQUE, style("oblique"));
        assertEquals(14f, style("oblique").angle(), 0f);
        assertEquals(20f, style("oblique 20deg").angle(), 0f);
        assertEquals(-10f, style("oblique -10deg").angle(), 0f);
        assertEquals(90f, style("oblique 0.25turn").angle(), 1e-4f);
        assertEquals(FontStyle.ITALIC, style("italic"));
        assertNull("past 90 degrees", style("oblique 91deg"));
        assertNull("an angle needs its unit", style("oblique 20"));
        assertEquals("oblique 20deg", style("oblique 20deg").css());
        assertEquals("normal is 0 degrees", 7f, FontStyle.interpolate(FontStyle.NORMAL, FontStyle.oblique(14f), 0.5f).angle(), 0f);
        assertEquals("italic changes halfway", FontStyle.NORMAL, FontStyle.interpolate(FontStyle.NORMAL, FontStyle.ITALIC, 0.4f));
    }

    private static FontStyle style(String css) {
        return new com.crystalgui.style.property.visual.text.FontStyleValue(css).compute();
    }

    // ── it reaches the shaper ───────────────────────────────────────────────

    /**
     * <b>The load-bearing one.</b> A plain label must stay on the unspanned shaping path — AGENTS.md
     * records that routing ordinary text through a one-span document shifts every label in the engine by
     * a fraction of a pixel.
     */
    @Test
    public void anOrdinaryLabelUsesNoSpansAtAll() {
        UIText text = build("hello", t -> { });
        assertEquals("a label with no face properties must not take the styled path",
                0, text.styleSpanCount());
    }

    /** And a bold one does — which is the only evidence the weight reached the shaper. */
    @Test
    public void aBoldLabelEmitsASpanCoveringItsWholeText() {
        UIText text = build("hello", t -> t.generalStyle(g -> g.fontWeight(FontWeight.BOLD)));
        assertEquals("font-weight resolved but never reached the shaper", 1, text.styleSpanCount());
    }

    @Test
    public void anItalicLabelEmitsASpanToo() {
        UIText text = build("hello", t -> t.generalStyle(g -> g.fontStyle(FontStyle.ITALIC)));
        assertEquals(1, text.styleSpanCount());
    }

    // ── geometry ────────────────────────────────────────────────────────────

    /**
     * Emboldening widens the glyphs, and the element has to be measured at the weight it paints — else
     * the box is sized for the thin version and the text truncates inside it.
     *
     * <p>Asserted as "at least as wide", not "wider": whether a given font's synthetic bold actually adds
     * advance is the rasteriser's business and a bitmap font may add none. What must never happen is the
     * bold label measuring NARROWER than the regular one, which is what a measurement path that ignored
     * the weight would produce as soon as the two shaping paths diverged.</p>
     */
    @Test
    public void aBoldLabelIsMeasuredAtItsOwnWeight() {
        float regular = build("wwwwwwwwww", t -> { }).box().width();
        float bold = build("wwwwwwwwww", t -> t.generalStyle(g -> g.fontWeight(FontWeight.BOLD)))
                .box().width();
        assertTrue("bold measured NARROWER than regular (" + bold + " < " + regular + "),"
                + " which means the measurement path ignored the weight", bold >= regular - 0.5f);
    }

    // ── inheritance ─────────────────────────────────────────────────────────

    /**
     * <b>This one genuinely inherits, unlike {@code font-size}.</b> Inheritance applies only where there
     * is no candidate at any origin, and the user-agent sheet's {@code * { font-size: 10 }} puts one on
     * every element — which is why a {@code font-size} on a wrapper never reaches the label inside it.
     * Nothing writes a universal {@code font-weight}, so this one does reach.
     *
     * <p>Worth pinning precisely because it is the asymmetry someone will later "fix" by adding a
     * universal rule, which would silently disable this.</p>
     */
    @Test
    public void weightInheritsThroughAWrapperEvenThoughFontSizeCannot() {
        UIElement wrapper = new UIElement();
        UIText label = new UIText("hi");
        wrapper.append(label);

        UIElement root = new UIElement().layout(l -> l.width(400).height(400));
        root.append(wrapper);
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        wrapper.generalStyle(g -> g.fontWeight(FontWeight.BOLD));
        settle();
        settle();

        assertEquals("font-weight must inherit to the label inside a wrapper",
                FontWeight.BOLD, label.getStyle().getGeneralGroup().fontWeight());
        assertEquals("and it must reach the shaper from there", 1, label.styleSpanCount());
    }

    // ── registration ────────────────────────────────────────────────────────

    /** Both are reachable by CSS name — the thing that makes them parseable in a stylesheet at all. */
    @Test
    public void bothAreRegisteredUnderTheirCssNames() {
        assertEquals(StylePropertyRegistry.FONT_WEIGHT, StylePropertyRegistry.byName("font-weight"));
        assertEquals(StylePropertyRegistry.FONT_STYLE, StylePropertyRegistry.byName("font-style"));
    }
}
