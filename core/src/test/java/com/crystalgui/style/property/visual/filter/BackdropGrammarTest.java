package com.crystalgui.style.property.visual.filter;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.property.visual.backdrop.BackdropFilterValue;

/** {@code backdrop-filter} reads what {@code filter} has too as {@code filter} does. */
public class BackdropGrammarTest {

    @Test
    public void theSharedFunctionsAreStrict() {
        for (String ok : new String[] {"blur()", "brightness()", "saturate(150%)", "hue-rotate(0)", "blur(4px) tint(#000)"}) {
            assertNotNull(ok, BackdropFilterValue.parse(ok));
        }
        for (String bad : new String[] {"blur(-1px)", "blur(10%)", "brightness(10px)", "contrast(-0.5)",
                "hue-rotate(90)", "none hue-rotate(0deg)", "blur(4)"}) {
            assertNull(bad, BackdropFilterValue.parse(bad));
        }
    }
}
