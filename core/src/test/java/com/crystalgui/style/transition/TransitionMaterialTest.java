package com.crystalgui.style.transition;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

/** A {@code transition} item's {@code material()}: how it is read, written, and what a running one is worth. */
public class TransitionMaterialTest {

    private static final CgUiImage.Material BURN = new CgUiImage.Material("mymod:burn", "_Edge 2, GLOW on");

    @Test
    public void readsTheMaterialLastAndWritesItBack() {
        List<TransitionSpec> specs = TransitionSpec.parse(
                "background-image 600ms ease material(mymod:burn, _Edge 2, GLOW on), opacity 0.2s 0.1s");
        assertEquals(BURN, specs.get(0).material());
        assertEquals(600_000_000L, specs.get(0).durationNanos());
        assertNull(specs.get(1).material());
        assertEquals(specs.get(0).material(), TransitionSpec.parse(TransitionSpec.write(specs)).get(0).material());
        // The easing and the delay may be left out before it
        assertEquals(BURN, TransitionSpec.parse("mask 1s material(mymod:burn, _Edge 2, GLOW on)").get(0).material());
    }

    @Test
    public void refusesWhatIsNotAMaterialOrHasNoDuration() {
        assertThrows(IllegalArgumentException.class, () -> TransitionSpec.parse("mask 1s material(burn)"));
        assertThrows(IllegalArgumentException.class, () -> TransitionSpec.parse("mask material(mymod:burn)"));
        assertThrows(IllegalArgumentException.class, () -> TransitionSpec.parse("mask material(mymod:burn) 1s"));
    }

    @Test
    public void aRunningOneIsAChangeThroughItAndEndsOnTheNewImage() {
        CgUiImage red = CgUiImage.color(0xFFFF0000), blue = CgUiImage.color(0xFF0000FF);
        var running = new ActiveTransition<>(StylePropertyRegistry.BACKGROUND_IMAGE, red, blue, 0L, 0L, 100L,
                CgEasings.LINEAR, BURN);
        assertSame(red, running.currentValue(0L));
        // Two colours would otherwise mix: the material was asked for
        assertEquals(new CgUiImage.Change(red, blue, 0.25f, BURN), running.currentValue(25L));
        assertSame(blue, running.currentValue(100L));
    }
}
