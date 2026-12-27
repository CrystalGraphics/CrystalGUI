package com.crystalgui.style.property.visual.filter;

import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgui.style.property.FontRelative;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.StyleValue;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * The Web Platform Tests for {@code filter}, ported case for case.
 *
 * <ul>
 *   <li>{@code css/filter-effects/parsing/filter-parsing-valid.html}</li>
 *   <li>{@code css/filter-effects/parsing/filter-parsing-invalid.html}</li>
 *   <li>{@code css/filter-effects/parsing/filter-computed.html}</li>
 *   <li>{@code css/filter-effects/animation/filter-interpolation-001.html} to {@code -004.html}</li>
 * </ul>
 *
 * <p><b>Skipped:</b> {@code calc()} and {@code url()}, which are not read; {@code mm} and {@code cm}; the cases from
 * {@code neutralKeyframe}, {@code inherit}, {@code initial} and {@code unset}, which are the cascade's and not this
 * value's; and the one at 2147483648, a check for an integer overflow.</p>
 *
 * <p>Colours are written {@code #rrggbb} here, where a browser writes {@code rgb()}.</p>
 */
public class FilterWptTest {

    private static FilterList read(String raw) {
        FilterList list = FilterList.parse(raw);
        assertNotNull(raw, list);
        return list;
    }

    /** {@code raw}'s computed value is written {@code expected}, which reads back as the same value. */
    private static void computed(String raw, String expected) {
        FilterList list = read(raw);
        assertEquals(raw, expected, list.toString());
        assertEquals(raw, list, read(expected));
    }

    // ── filter-parsing-valid.html, filter-computed.html ──────────────────────────────────────────

    @Test
    public void computedValues() {
        for (String same : new String[]{
                "none", "blur(100px)", "blur(5px)", "brightness(0)", "brightness(1)", "contrast(0)", "contrast(1)",
                "contrast(2)", "grayscale(1)", "grayscale(0)", "hue-rotate(90deg)", "hue-rotate(10deg)",
                "hue-rotate(-370.2deg)", "invert(0)", "invert(1)", "opacity(0)", "opacity(1)", "saturate(0)",
                "saturate(1)", "saturate(5.5)", "sepia(0)", "sepia(1)",
                "brightness(0.5) brightness(0.25)", "brightness(0.5) grayscale(0.25)", "contrast(0.5) contrast(0.25)",
                "contrast(0.5) grayscale(0.25)", "grayscale(0.5) grayscale(0.25)", "grayscale(0.25) brightness(0.5)",
                "grayscale(0.25) contrast(0.5)", "hue-rotate(10deg) grayscale(0.25)", "invert(0.5) invert(0.25)",
                "invert(0.5) grayscale(0.25)", "opacity(0.5) opacity(0.25)", "opacity(0.5) grayscale(0.25)",
                "saturate(0.5) saturate(0.25)", "saturate(0.5) grayscale(0.25)", "sepia(0.5) sepia(0.25)",
                "sepia(0.5) grayscale(0.25)",
                "grayscale(0.5) sepia(0.25) saturate(0.75) hue-rotate(35deg) invert(0.2) opacity(0.9) blur(5px)"}) {
            computed(same, same);
        }
        computed("blur()", "blur(0px)");
        computed("blur(0)", "blur(0px)");
        computed("hue-rotate()", "hue-rotate(0deg)");
        computed("hue-rotate(0)", "hue-rotate(0deg)");
        computed("hue-rotate(10.0deg)", "hue-rotate(10deg)");
        computed("hue-rotate(10grad)", "hue-rotate(9deg)");
        computed("hue-rotate(0.5turn)", "hue-rotate(180deg)");
        for (String f : new String[]{"brightness", "contrast", "grayscale", "invert", "opacity", "saturate", "sepia"}) {
            computed(f + "()", f + "(1)");
            computed(f + "(1.0)", f + "(1)");
            computed(f + "(50%)", f + "(0.5)");
        }
        for (String f : new String[]{"brightness", "contrast", "saturate"}) computed(f + "(300%)", f + "(3)");
        for (String f : new String[]{"grayscale", "invert", "opacity", "sepia"}) {
            computed(f + "(300%)", f + "(1)");
            computed(f + "(2)", f + "(1)");
        }
        computed("grayscale(50%) sepia(25%) saturate(75%) invert(20%) opacity(90%) brightness(60%) contrast(30%)",
                "grayscale(0.5) sepia(0.25) saturate(0.75) invert(0.2) opacity(0.9) brightness(0.6) contrast(0.3)");
    }

    @Test
    public void computedShadows() {
        computed("drop-shadow(1px 2px)", "drop-shadow(currentcolor 1px 2px 0px)");
        computed("drop-shadow(1px 2px 3px)", "drop-shadow(currentcolor 1px 2px 3px)");
        computed("drop-shadow(0 0 0)", "drop-shadow(currentcolor 0px 0px 0px)");
        computed("drop-shadow(rgb(4, 5, 6) 1px 2px)", "drop-shadow(#040506 1px 2px 0px)");
        computed("drop-shadow(1px 2px rgb(4, 5, 6))", "drop-shadow(#040506 1px 2px 0px)");
        computed("drop-shadow(rgba(4, 5, 6, 0.75) 1px 2px 3px)", "drop-shadow(#040506bf 1px 2px 3px)");
        computed("drop-shadow(red 1px 2px 3px)", "drop-shadow(#ff0000 1px 2px 3px)");
        computed("drop-shadow(1px 2px 3px red)", "drop-shadow(#ff0000 1px 2px 3px)");
        computed("drop-shadow(#abc 0 0 0)", "drop-shadow(#aabbcc 0px 0px 0px)");
        // Ours, past Filter Effects 1: a spread
        computed("drop-shadow(0 0 12px 6px red)", "drop-shadow(#ff0000 0px 0px 12px 6px)");
    }

    // ── filter-parsing-invalid.html ──────────────────────────────────────────────────────────────

    @Test
    public void invalidValues() {
        for (String raw : new String[]{
                "auto", "none hue-rotate(0deg)",
                "blur(10)", "blur(-100px)", "blur(1)", "blur(-1px)", "blur(10%)", "blur(1px 1px)", "blur(1em, 1em)",
                "blur(10px, 10px)", "blur(1em,)", "blur(-2px)",
                "brightness(-20)", "brightness(-2)", "brightness(-1.1)", "brightness(-0.6)", "contrast(-0.2)",
                "contrast(-0.8)", "grayscale(-0.2)", "sepia(-0.01)", "sepia(0.5 0.5 3.0)", "sepia(0.1, 0.1)",
                "drop-shadow(10 20)", "drop-shadow(10% 20%)", "drop-shadow(1px)", "drop-shadow(1px 2px 3px 4px 5px)",
                "drop-shadow(rgb(4, 5, 6))", "drop-shadow()", "drop-shadow(red)", "drop-shadow(red 1px)",
                "drop-shadow(red 1 2 3)", "drop-shadow(red 1px 2px 3px inset)",
                "drop-shadow(red, 1px, 2px, 3px)", "drop-shadow(10px 10px -1px red)",
                "hue-rotate(90)", "hue-rotate(10)", "hue-rotate(10px)", "hue-rotate(10deg 4)",
                "hue-rotate(10deg, 5deg)", "hue-rotate(10deg,)", "url(#a #b)"}) {
            assertNull(raw, FilterList.parse(raw));
        }
        for (String f : new String[]{"brightness", "contrast", "grayscale", "invert", "opacity", "saturate", "sepia"}) {
            for (String a : new String[]{"-20", "30px", "10px", "0.5 0.5", "0.5, 0.5", "0.5,", "-0.5", "-10%"}) {
                assertNull(f + "(" + a + ")", FilterList.parse(f + "(" + a + ")"));
            }
        }
    }

    @Test
    public void whatElseItReadsAndDoesNot() {
        computed("BLUR(2PX)sepia( 50% )", "blur(2px) sepia(0.5)");
        computed("drop-shadow(rgb(4, 5, 6)1px 2px)", "drop-shadow(#040506 1px 2px 0px)");
        // Another file's filter is taken, written back, and draws nothing
        computed("url(x.svg#f) blur(2px)", "url(x.svg#f) blur(2px)");
        for (String raw : new String[]{"", "  ", "blur", "blur (2px)", "blur(2px", "blur(2px))", "blur(2px), sepia(1)",
                "(2px)", "blur(1e99px)", "brightness(1e99)", "brightness(0x10)", "brightness(1f)", "brightness(NaN)",
                "hue-rotate(45 deg)", "tint(red)", "bezel(8px)"}) {
            assertNull(raw, FilterList.parse(raw));
        }
    }

    @Test
    public void oneBadFunctionTakesTheWholeValueWithIt() {
        assertNull(StylePropertyRegistry.FILTER.valueParser.parse("grayscale(1) blurr(2px)").compute());
    }

    // ── filter-interpolation-001.html to -004.html ───────────────────────────────────────────────

    /** {@code steps} alternates a progress and the value there. */
    private static void between(String from, String to, Object... steps) {
        for (int i = 0; i < steps.length; i += 2) {
            float at = ((Number) steps[i]).floatValue();
            FilterList made = FilterList.interpolate(read(from), read(to), at), want = read((String) steps[i + 1]);
            String what = from + " to " + to + " at " + at + ": " + made + ", not " + want;
            assertEquals(what, want.size(), made.size());
            for (int f = 0; f < want.size(); f++) {
                FilterFunction m = made.get(f), w = want.get(f);
                assertEquals(what, w.kind(), m.kind());
                assertEquals(what, w.amount(), m.amount(), 1e-4f);
                if (w.shadow() == null) continue;
                assertEquals(what, w.shadow().x(), m.shadow().x(), 1e-4f);
                assertEquals(what, w.shadow().y(), m.shadow().y(), 1e-4f);
                assertEquals(what, w.shadow().blur(), m.shadow().blur(), 1e-4f);
                assertEquals(what, Integer.toHexString(w.shadow().color().resolve(BLUE)),
                        Integer.toHexString(m.shadow().color().resolve(BLUE)));
            }
        }
    }

    private static final int BLUE = 0xFF0000FF;

    @Test
    public void matchingLists() {
        between("hue-rotate(0deg) blur(6px)", "hue-rotate(180deg) blur(10px)",
                -0.5, "hue-rotate(-90deg) blur(4px)", 0, "hue-rotate(0deg) blur(6px)",
                0.25, "hue-rotate(45deg) blur(7px)", 0.5, "hue-rotate(90deg) blur(8px)",
                1, "hue-rotate(180deg) blur(10px)", 1.5, "hue-rotate(270deg) blur(12px)");
        between("hue-rotate(80deg)", "hue-rotate(100grad)",
                -0.5, "hue-rotate(75deg)", 0.25, "hue-rotate(82.5deg)", 1.5, "hue-rotate(95deg)");
    }

    @Test
    public void listsOfDifferentLengths() {
        between("none", "opacity(0.5) hue-rotate(180deg)",
                -0.5, "opacity(1) hue-rotate(-90deg)", 0, "opacity(1) hue-rotate(0deg)",
                0.25, "opacity(0.875) hue-rotate(45deg)", 1, "opacity(0.5) hue-rotate(180deg)",
                1.5, "opacity(0.25) hue-rotate(270deg)");
        between("blur(6px)", "blur(10px) hue-rotate(180deg)",
                -0.5, "blur(4px) hue-rotate(-90deg)", 0, "blur(6px) hue-rotate(0deg)",
                0.5, "blur(8px) hue-rotate(90deg)", 1.5, "blur(12px) hue-rotate(270deg)");
        between("hue-rotate(180deg)", "none",
                -0.5, "hue-rotate(270deg)", 0.25, "hue-rotate(135deg)", 1, "hue-rotate(0deg)",
                1.5, "hue-rotate(-90deg)");
    }

    @Test
    public void mismatchedListsSwitchHalfway() {
        between("grayscale(0) blur(0px)", "blur(10px)",
                0, "grayscale(0) blur(0px)", 0.49, "grayscale(0) blur(0px)", 0.5, "blur(10px)", 1, "blur(10px)");
    }

    @Test
    public void whatIsMissingChangesNothing() {
        between("none", "blur(10px)", -1, "blur(0px)", 0, "blur(0px)", 0.5, "blur(5px)", 1.5, "blur(15px)");
        for (String f : new String[]{"brightness", "contrast", "saturate"}) {
            between(f + "(0)", "none", -1, f + "(0)", 0.5, f + "(0.5)", 1, f + "(1)", 1.5, f + "(1.5)");
            between(f + "(0)", f + "()", -1, f + "(0)", 0.5, f + "(0.5)", 1, f + "()", 1.5, f + "(1.5)");
        }
        between("opacity(0)", "none", -1, "opacity(0)", 0.5, "opacity(0.5)", 1, "opacity(1)", 1.5, "opacity(1)");
        for (String f : new String[]{"grayscale", "invert", "sepia"}) {
            between("none", f + "(1)", -1, f + "(0)", 0, f + "(0)", 0.5, f + "(0.5)", 1.5, f + "(1)");
            between(f + "(0)", f + "()", -1, f + "(0)", 0.5, f + "(0.5)", 1, f + "()", 1.5, f + "(1)");
        }
        between("none", "hue-rotate(360deg)", -1, "hue-rotate(-360deg)", 0.5, "hue-rotate(180deg)",
                1.5, "hue-rotate(540deg)");
        between("blur()", "blur(10px)", -1, "blur(0px)", 0, "blur()", 0.5, "blur(5px)", 1.5, "blur(15px)");
    }

    @Test
    public void shadows() {
        between("none", "drop-shadow(20px 10px green)",
                -1, "drop-shadow(-20px -10px transparent)", 0, "drop-shadow(0px 0px 0px transparent)",
                0.5, "drop-shadow(10px 5px rgba(0, 128, 0, 0.5))", 1, "drop-shadow(20px 10px green)",
                1.5, "drop-shadow(30px 15px #00C000)");
        between("drop-shadow(0px 0px)", "drop-shadow(20px 10px 30px green)",
                -1, "drop-shadow(-20px -10px blue)", 0, "drop-shadow(0px 0px blue)",
                0.5, "drop-shadow(10px 5px 15px rgb(0, 64, 128))", 1, "drop-shadow(20px 10px 30px green)",
                1.5, "drop-shadow(30px 15px 45px rgb(0, 192, 0))");
    }

    // ── What the port adds ───────────────────────────────────────────────────────────────────────

    @Test
    public void emIsTheElementsOwn() {
        StyleValue<FilterList> value = StylePropertyRegistry.FILTER.valueParser
                .parse("blur(0.5em) drop-shadow(1em 0 0.25em red) /* blur(2px) */");
        FontRelative<?> relative = (FontRelative<?>) value;
        assertTrue(relative.isFontRelative());
        assertEquals("blur(8px) drop-shadow(#ff0000 16px 0px 4px)", relative.resolveAgainst(16f).toString());
    }

    @Test
    public void aShadowsLastLengthIsItsSigmaAndItsColourTheElements() {
        CgFilter.Step step = read("drop-shadow(1px 2px 6px)").toCg(0xFF112233).steps().get(0);
        assertEquals(CgFilter.dropShadow(1f, 2f, 6f, 6f, 0xFF112233).steps().get(0), step);
        assertEquals(CgFilter.dropShadow(1f, 2f, 6f, 6f, 4f, 0xFF112233).steps().get(0),
                read("drop-shadow(1px 2px 6px 4px)").toCg(0xFF112233).steps().get(0));
    }
}
