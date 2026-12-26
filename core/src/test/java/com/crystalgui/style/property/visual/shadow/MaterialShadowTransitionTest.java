package com.crystalgui.style.property.visual.shadow;

import static org.junit.Assert.assertNotNull;

import org.junit.Test;

import com.crystalgui.style.sheet.DeclarationParser;

/** A material shadow transitions in from none: it is there from the start, growing. */
public class MaterialShadowTransitionTest {

    @Test
    public void theMaterialIsThereBeforeHalfway() {
        ShadowList to = (ShadowList) DeclarationParser.parseBlock("box-shadow: 0 0 8px 4px material(crystalgraphics:glow)")
                .get(0).value().compute();
        assertNotNull(ShadowList.interpolate(ShadowList.NONE, to, 0.1f).get(0).material());
        assertNotNull(ShadowList.interpolate(to, ShadowList.NONE, 0.9f).get(0).material());
    }
}
