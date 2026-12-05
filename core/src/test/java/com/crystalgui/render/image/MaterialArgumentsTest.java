package com.crystalgui.render.image;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.asset.kind.CgAssetKinds;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** {@code material()}'s arguments on a loaded material: a child of it, refused ones left out. */
public class MaterialArgumentsTest {

    private static CgMaterialDefinition base;

    @BeforeClass
    public static void material() {
        CgAssetKinds.register();
        base = CgMaterialDefinition.of("test:materials/args", "cguitest:shaders/args.shader")
                .keyword("FIXED").value("_Speed", 3f).build();
    }

    private static CgMaterialDefinition child(String arguments) {
        return MaterialArguments.child(base, new CgUiImage.Material(base.id(), arguments));
    }

    private static float[] value(CgMaterialDefinition d, String name) {
        return d.constants().get(name);
    }

    @Test
    public void numbersColoursAndVectorsBecomeTheChildsValues() {
        CgMaterialDefinition d = child("_Speed 50%, _Offset 7px 8, _First #ff000080");
        assertArrayEquals(new float[] {0.5f}, value(d, "_Speed"), 1e-6f);
        assertArrayEquals(new float[] {7f, 8f}, value(d, "_Offset"), 0f);
        assertArrayEquals(new float[] {1f, 0f, 0f, 128 / 255f}, value(d, "_First"), 1e-6f);
        assertTrue("its parent's keywords stay", d.permutation().keywords().contains("FIXED"));
        assertSame("equal arguments, one child", d, child("_Offset 7 8, _Speed 0.5, _First rgb(255 0 0 / 50.2%)"));
    }

    @Test
    public void keywordsPickTheVariant() {
        CgMaterial m = CgMaterial.of(child("GLOW on, SHAPE hard"));
        assertTrue(m.isKeywordEnabled("GLOW"));
        assertTrue(m.isKeywordEnabled("SHAPE_HARD"));
        assertFalse(m.isKeywordEnabled("SHAPE_SOFT"));
        assertTrue(m.isKeywordEnabled("FIXED"));
        assertFalse(CgMaterial.of(child("GLOW off")).isKeywordEnabled("GLOW"));
    }

    @Test
    public void whatTheMaterialDoesNotTakeIsLeftOutAndTheRestApply() {
        for (String refused : Arrays.asList("_Nope 1", "_Speed fast", "_Speed 1 2", "_Offset 1", "_First 3",
                "FIXED on", "GLOW maybe", "SHAPE round", "_Speed 1f", "_Speed NaN",
                "_Mask url(C:/secret.png)", "_Mask url(/etc/passwd)", "_Mask url(https://example.com/a.png)",
                "_Mask url(mymod:../../a.png)", "_Mask red")) {
            assertSame(refused, base, child(refused));
        }
        assertArrayEquals(new float[] {2f}, value(child("_Nope 1, _Speed 2"), "_Speed"), 0f);
        assertSame(base, child(""));
        assertNotSame(base, child("_Speed 2"));
    }

    @Test
    public void aNameTwiceOrAValuelessOneIsNoArgumentList() {
        assertEquals(null, MaterialArguments.pairs("_Speed 1, _Speed 2"));
        assertEquals(null, MaterialArguments.pairs("_Speed"));
        assertEquals("[_First, _Offset]", MaterialArguments.pairs("_First rgb(1, 2, 3), _Offset 1 2").keySet().toString());
    }
}
