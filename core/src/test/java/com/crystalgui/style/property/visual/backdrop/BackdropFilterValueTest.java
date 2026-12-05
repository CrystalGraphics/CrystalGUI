package com.crystalgui.style.property.visual.backdrop;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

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
    public void aMaterialEndsTheListAndReadsBack() {
        String css = "blur(4px) material(mymod:rain, _Amount 1, GLOW on)";
        CgBackdropFilter f = BackdropFilterValue.parse(css);
        assertEquals(4f, f.blur(), 0f);
        assertEquals(1, f.material().ops().size());
        assertEquals(CgBackdropFilter.of(CgFilter.blur(4f)).filter(), f.filter());
        assertEquals(f, BackdropFilterValue.parse(BackdropFilterValue.write(f)));
        assertNotEquals(f, BackdropFilterValue.parse("blur(4px) material(mymod:rain)"));
    }

    @Test
    public void aMaterialAnywhereElseOrWithALensRefusesTheList() {
        assertNull(BackdropFilterValue.parse("material(mymod:rain) blur(4px)"));
        assertNull(BackdropFilterValue.parse("material(mymod:rain) material(mymod:rain)"));
        assertNull(BackdropFilterValue.parse("bezel(8px) material(mymod:rain)"));
        assertNull(BackdropFilterValue.parse("material(mymod:rain) noise(0.1)"));
        assertNull(BackdropFilterValue.parse("material(rain)"));
    }

    @Test
    public void theSameMaterialLetsTheRestBlend() {
        CgBackdropFilter from = BackdropFilterValue.parse("blur(2px) material(mymod:rain)");
        CgBackdropFilter to = BackdropFilterValue.parse("blur(12px) material(mymod:rain)");
        assertEquals(BackdropFilterValue.parse("blur(7px) material(mymod:rain)"),
                BackdropFilterValue.interpolate(from, to, 0.5f));
        CgBackdropFilter plain = BackdropFilterValue.parse("blur(12px)");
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
