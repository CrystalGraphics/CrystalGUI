package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.visual.BoxReflect;

/** {@code -webkit-box-reflect}'s grammar. */
public class BoxReflectTest {

    @Test
    public void aDirectionAnOffsetAndAMaskRead() {
        BoxReflect r = BoxReflect.parse("below 4px linear-gradient(transparent, white)");
        assertEquals(BoxReflect.Direction.BELOW, r.direction());
        assertEquals(4f, r.offset().value, 0f);
        assertTrue(r.mask() instanceof com.crystalgui.render.image.CgUiImage.Gradient);
        assertEquals(BoxReflect.Direction.RIGHT, BoxReflect.parse("right").direction());
        assertTrue(BoxReflect.parse("none").isNone());
    }

    @Test
    public void whatIsNotAReflectionIsRefused() {
        assertNull(BoxReflect.parse("sideways"));
        assertNull(BoxReflect.parse("below 4px nonsense(1)"));
        assertNull(BoxReflect.parse(""));
    }
}
