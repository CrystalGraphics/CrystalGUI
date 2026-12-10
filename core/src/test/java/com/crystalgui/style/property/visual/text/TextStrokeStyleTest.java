package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.paint.StrokeWidthList;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/** A text outline's units and keywords. */
public class TextStrokeStyleTest {

    // ── units ────────────────────────────────────────────────────────────────────────────────

    /**
     * {@code em} and {@code %} are the SAME unit for a stroke width, because the percentage already
     * resolves against the font size rather than against a box. {@code px} is the odd one out: it is
     * absolute, so it keeps its thickness while the text scales.
     */
    @Test
    public void emAndPercentAreTheSameWidth() {
        assertEquals(LengthPercent.percent(0.04f), width("0.04em"));
        assertEquals(LengthPercent.percent(0.04f), width("4%"));
        assertEquals("em must fold to a percentage, never to pixels — there is no font size at parse "
                        + "time, and the consumer supplies one as the resolve axis",
                width("4%"), width("0.04em"));
    }

    @Test
    public void pxIsAbsoluteAndNotTheSameAsEm() {
        assertEquals(LengthPercent.px(2f), width("2px"));
        // 2px only equals 0.028em at font-size 72 -- the point is that the two are different KINDS.
        assertNotEquals(width("2px"), width("2em"));
    }

    /** The shared parser must NOT learn em: its percentages are fractions of a box everywhere else. */
    @Test
    public void theSharedLengthParserStillRefusesEm() {
        assertNull("border-radius: 1em would have to mean a whole box width",
                LengthPercent.parse("1em"));
    }

    private static LengthPercent width(String value) {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock("stroke-width: " + value + ";");
        assertEquals("expected one width declaration for " + value, 1, out.size());
        assertSame(StylePropertyRegistry.STROKE_WIDTH, out.get(0).property());
        return ((StrokeWidthList) out.get(0).value().compute()).at(0);
    }

    // ── keywords ─────────────────────────────────────────────────────────────────────────────

    @Test
    public void strokeAlignKeywordsParse() {
        assertEquals(StrokeAlign.OUTSET, parseAlign("outset"));
        assertEquals(StrokeAlign.CENTER, parseAlign("center"));
        assertEquals(StrokeAlign.INSET, parseAlign("inset"));
        assertEquals("outset is the initial — an outline that eats the letterform is never the "
                        + "default", StrokeAlign.OUTSET,
                StylePropertyRegistry.STROKE_ALIGN.initialValue);
    }

    @Test
    public void paintOrderKeywordsParse() {
        List<StyleRule.Declaration> normal = DeclarationParser.parseBlock("paint-order: normal;");
        assertEquals(PaintOrder.NORMAL, normal.get(0).value().compute());

        List<StyleRule.Declaration> stroke = DeclarationParser.parseBlock("paint-order: stroke;");
        assertEquals(PaintOrder.STROKE, stroke.get(0).value().compute());

        assertEquals("normal is the initial: the fill paints over the stroke", PaintOrder.NORMAL,
                StylePropertyRegistry.PAINT_ORDER.initialValue);
    }

    /**
     * A malformed keyword must compute to null, which is what the cascade refuses to turn into a
     * slot — so the property degrades to its initial rather than being poisoned with a null.
     */
    @Test
    public void anUnknownStrokeKeywordComputesToNull() {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock("stroke-align: sideways;");
        for (StyleRule.Declaration declaration : out) {
            assertNull("a keyword no enum constant matches must not compute to a value",
                    declaration.value().compute());
        }
    }

    private static StrokeAlign parseAlign(String keyword) {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock("stroke-align: " + keyword + ";");
        assertEquals(1, out.size());
        return (StrokeAlign) out.get(0).value().compute();
    }
}
