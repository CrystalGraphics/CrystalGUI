package com.crystalgui.style.property.visual.backdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.api.paint.effect.CgFilter;

/** backdrop-filter reads CSS's chain in order, the glass past it, and writes what it read. */
public class BackdropFilterValueTest {

    @Test
    public void cssFunctionsInTheOrderWritten() {
        CgBackdropFilter f = BackdropFilterValue.parse("grayscale(1) contrast(1.2) blur(8px)");
        assertEquals(CgBackdropFilter.of(CgFilter.grayscale(1f).then(CgFilter.contrast(1.2f)).then(CgFilter.blur(8f))), f);
        assertEquals(CgBackdropFilter.Lens.NONE, f.lens());
    }

    @Test
    public void theTaskbarsDeclarationReadsBackAsWritten() {
        String css = "blur(8px) saturate(1.25) luminosity(0.3) tint(#20202013) noise(0.02) fallback(#2B2D30)";
        CgBackdropFilter taskbar = BackdropFilterValue.parse(css);
        assertEquals(8f, taskbar.blur(), 0f);
        assertEquals(0.3f, taskbar.luminosity(), 0f);
        assertEquals(0.02f, taskbar.lens().grain(), 0f);
        assertEquals(taskbar, BackdropFilterValue.parse(BackdropFilterValue.write(taskbar)));
    }

    @Test
    public void throughIsKeptAndWrittenBack() {
        CgBackdropFilter window = BackdropFilterValue.parse("blur(3px) through()");
        assertTrue(window.through());
        assertNotEquals(BackdropFilterValue.parse("blur(3px)"), window);
        assertEquals(window, BackdropFilterValue.parse(BackdropFilterValue.write(window)));
        assertTrue(window.blur(6f).through());
        assertNull(BackdropFilterValue.parse("through(2px)"));
    }

    @Test
    public void noFilterWithAFallbackIsItsColour() {
        CgBackdropFilter solid = BackdropFilterValue.parse("none fallback(#191A1C)");
        assertTrue(BackdropFilterValue.solid(solid));
        assertEquals(0xFF191A1C, solid.fallback());
        assertEquals(solid, BackdropFilterValue.parse(BackdropFilterValue.write(solid)));
        assertFalse(BackdropFilterValue.solid(CgBackdropFilter.NONE));
        assertFalse(BackdropFilterValue.solid(BackdropFilterValue.parse("blur(0px) fallback(#191A1C)")));
        assertNull(BackdropFilterValue.parse("none blur(4px)"));
    }

    @Test
    public void aMaterialAndItsArgumentsReadBack() {
        String css = "blur(4px) material(mymod:rain, _Amount 1, GLOW on)";
        CgBackdropFilter f = BackdropFilterValue.parse(css);
        assertEquals(4f, f.blur(), 0f);
        assertEquals(1, f.stages().size());
        assertEquals(CgBackdropFilter.of(CgFilter.blur(4f)), f.stages().get(0).look());
        assertEquals(f, BackdropFilterValue.parse(BackdropFilterValue.write(f)));
        assertNotEquals(f, BackdropFilterValue.parse("blur(4px) material(mymod:rain)"));
    }

    @Test
    public void materialsStandAnywhereWithOtherStepsAndALens() {
        String css = "luminosity(0.5) material(mymod:rain) blur(4px) material(mymod:frost) luminosity(0.2) "
                + "tint(#20202013) bezel(8px) ior(1.5)";
        CgBackdropFilter f = BackdropFilterValue.parse(css);
        assertEquals(2, f.stages().size());
        assertEquals(4f, f.stages().get(1).look().blur(), 0f);
        assertEquals(0.2f, f.pane().luminosity(), 0f);
        assertEquals(8f, f.pane().lens().bezel(), 0f);
        // Each luminosity() takes the declaration's tint
        assertEquals(f.pane().tint(), f.stages().get(0).look().filter().steps().get(0).color());
        assertEquals(f, BackdropFilterValue.parse(BackdropFilterValue.write(f)));
        assertNull(BackdropFilterValue.parse("material(rain)"));
    }

    @Test
    public void twoMaterialsAndAMaterialAgainstNothingCrossFade() {
        CgBackdropFilter rain = BackdropFilterValue.parse("material(mymod:rain)");
        CgBackdropFilter frost = BackdropFilterValue.parse("material(mymod:frost) bezel(8px) ior(1.5)");
        CgBackdropFilter between = BackdropFilterValue.interpolate(rain, frost, 0.25f);
        assertEquals(CgFilter.Fn.MIX, between.stages().get(0).material().kind() == CgFilter.Kind.MIX
                ? CgFilter.Fn.MIX : null);
        assertEquals(2f, between.lens().bezel(), 0f);
        assertEquals("material(mymod:rain) bezel(2px) ior(1.125)", BackdropFilterValue.write(between));
        CgBackdropFilter in = BackdropFilterValue.interpolate(CgBackdropFilter.NONE, rain, 0.25f);
        assertEquals(CgFilter.Kind.MIX, in.stages().get(0).material().kind());
        CgBackdropFilter back = BackdropFilterValue.interpolate(in, CgBackdropFilter.NONE, 0.5f);
        assertEquals(CgFilter.Kind.MIX, back.stages().get(0).material().kind());
        assertEquals("material(mymod:rain)", BackdropFilterValue.write(back));
    }

    @Test
    public void theSameMaterialLetsTheRestBlend() {
        CgBackdropFilter from = BackdropFilterValue.parse("blur(2px) material(mymod:rain)");
        CgBackdropFilter to = BackdropFilterValue.parse("blur(12px) material(mymod:rain)");
        assertEquals(BackdropFilterValue.parse("blur(7px) material(mymod:rain)"),
                BackdropFilterValue.interpolate(from, to, 0.5f));
        // A material against a blur in one place jumps
        CgBackdropFilter plain = BackdropFilterValue.parse("blur(12px) blur(1px)");
        assertEquals(from, BackdropFilterValue.interpolate(from, plain, 0.4f));
        assertEquals(plain, BackdropFilterValue.interpolate(from, plain, 0.6f));
    }

    @Test
    public void oneMaterialsArgumentsBlend() {
        CgBackdropFilter from = BackdropFilterValue.parse("material(mymod:rain, _Amount 0)");
        CgBackdropFilter to = BackdropFilterValue.parse("material(mymod:rain, _Amount 1)");
        CgBackdropFilter between = BackdropFilterValue.interpolate(from, to, 0.25f);
        assertNotEquals(from, between);
        assertNotEquals(to, between);
        // Written as the end it is nearer
        assertEquals("material(mymod:rain, _Amount 0)", BackdropFilterValue.write(between));
    }

    @Test
    public void halfwayIsTheFilterWrittenHalfway() {
        CgBackdropFilter from = BackdropFilterValue.parse("blur(2px)");
        CgBackdropFilter to = BackdropFilterValue.parse("blur(12px) saturate(1.4) bezel(16px) ior(1.6)");
        assertEquals(BackdropFilterValue.parse("blur(7px) saturate(1.2) bezel(8px) ior(1.3)"),
                BackdropFilterValue.interpolate(from, to, 0.5f));
        assertEquals(BackdropFilterValue.parse("blur(4px)"),
                BackdropFilterValue.interpolate(CgBackdropFilter.NONE, BackdropFilterValue.parse("blur(8px)"), 0.5f));
    }

    @Test
    public void stepsOfTwoKindsInOnePlaceJump() {
        CgBackdropFilter from = BackdropFilterValue.parse("blur(2px)"), to = BackdropFilterValue.parse("grayscale(1)");
        assertSame(from, BackdropFilterValue.interpolate(from, to, 0.4f));
        assertSame(to, BackdropFilterValue.interpolate(from, to, 0.6f));
    }

    @Test
    public void noneAndNothing() {
        assertSame(CgBackdropFilter.NONE, BackdropFilterValue.parse("none"));
        assertNull(BackdropFilterValue.parse("wobble(3)"));
    }
}
