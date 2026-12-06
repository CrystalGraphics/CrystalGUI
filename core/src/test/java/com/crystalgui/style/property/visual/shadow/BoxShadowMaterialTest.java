package com.crystalgui.style.property.visual.shadow;

import com.crystalgui.render.image.CgUiImage;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** {@code box-shadow: ... material()}: the material stands where the colour does. */
public class BoxShadowMaterialTest {

    private static ShadowList read(String raw) {
        ShadowList list = ShadowList.parse(raw, ShadowGrammar.BOX);
        assertNotNull(raw, list);
        return list;
    }

    @Test
    public void readsAMaterialInTheColoursPlaceAndWritesItBack() {
        ShadowList list = read("0 0 12px 6px material(mymod:aura, _Speed 2), 2px 2px 4px #000000 inset");
        assertEquals(new CgUiImage.Material("mymod:aura", "_Speed 2"), list.get(0).material());
        assertEquals(6f, list.get(0).spread(), 0f);
        assertNull(list.get(1).material());
        assertEquals(list, read(list.toString()));
        assertNotNull(read("material(mymod:aura) 0 0 8px inset").get(0).material());
    }

    @Test
    public void aTransitionBetweenTwoMaterialsIsACrossFadeAndOneBetweenTwoOfOneIdMixesValues() {
        Shadow aura = read("0 0 12px 6px material(mymod:aura)").get(0);
        Shadow neon = read("0 0 12px 6px material(mymod:neon)").get(0);
        CgUiImage mixed = Shadow.lerp(aura, neon, 0.25f).material();
        CgUiImage.CrossFade fade = (CgUiImage.CrossFade) mixed;
        assertEquals(aura.material(), fade.from());
        assertEquals(neon.material(), fade.to());
        assertEquals(0.25f, fade.t(), 0f);

        Shadow warm = read("0 0 12px 6px material(mymod:aura, _Speed 2)").get(0);
        // One id: a mix of its values, which is that material and not a fade of two
        assertEquals("mymod:aura", com.crystalgui.render.image.MaterialArguments.id(Shadow.lerp(aura, warm, 0.5f).material()));
    }

    @Test
    public void refusesAColourBesideItASecondOneAndTextsOwnWords() {
        assertNull(ShadowList.parse("0 0 8px red material(mymod:aura)", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("0 0 8px material(mymod:aura) material(mymod:aura)", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("0 0 8px material(mymod:aura) plus-lighter", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("0 0 8px material(aura)", ShadowGrammar.BOX));
        assertNull(ShadowList.parse("0 0 8px material(mymod:aura)", ShadowGrammar.TEXT_LEVEL_3));
    }
}
