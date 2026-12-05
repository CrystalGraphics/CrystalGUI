package com.crystalgui.render.image;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterialInstance;
import com.crystalgraphics.asset.kind.CgAssetKinds;
import com.crystalgraphics.material.CgMaterialProperty;
import com.crystalgraphics.render.CgFrameClock;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNotNull;

/** {@code material()}'s arguments on a loaded material: a child of it, refused ones left out. */
public class MaterialArgumentsTest {

    private static CgMaterialDefinition base;

    @BeforeClass
    public static void material() {
        CgAssetKinds.register();
        MaterialArguments.built = m -> true;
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
        // Plain keywords too, on or off
        assertFalse(CgMaterial.of(child("FIXED off")).isKeywordEnabled("FIXED"));
    }

    @Test
    public void aKeywordSetNotBuiltIsWaitedFor() {
        MaterialArguments.built = m -> false;
        try {
            assertNull(child("GLOW on, _Speed 9"));
            assertNotNull("values alone change no program", child("_Speed 9"));
        } finally {
            MaterialArguments.built = m -> true;
        }
        assertNotNull("asked again once built", child("GLOW on, _Speed 9"));
    }

    @Test
    public void whatTheMaterialDoesNotTakeIsLeftOutAndTheRestApply() {
        for (String refused : Arrays.asList("_Nope 1", "_Speed fast", "_Speed 1 2", "_Offset 1", "_First 3",
                "FIXED maybe", "GLOW maybe", "SHAPE round", "SHAPE_SOFT on", "_Speed 1f", "_Speed NaN",
                "_Mask url(cguitest:textures/none.png)", "_Mask url(data:image/png;base64,bm90IGEgcGljdHVyZQ==)",
                "_Mask url(cguitest:textures/none.svg)", "_Mask red")) {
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

    private static CgUiImage of(String arguments) {
        return new CgUiImage.Material(base.id(), arguments);
    }

    private static CgUiImage mix(CgUiImage from, CgUiImage to, float t) {
        return new CgUiImage.CrossFade(from, to, t);
    }

    private static float[] moved(CgUiImage image, String name) {
        MaterialArguments.Moving now = MaterialArguments.moving(base, image);
        CgMaterialInstance instance = CgMaterial.of(now.child()).instance();
        now.write(instance);
        for (CgMaterialProperty p : instance.properties()) {
            if (p.getName().equals(name)) return p.getFloatValue();
        }
        throw new AssertionError(name);
    }

    @Test
    public void numbersAndColoursMix() {
        assertArrayEquals(new float[] {4f}, moved(mix(of("_Speed 1"), of("_Speed 7"), 0.5f), "_Speed"), 1e-5f);
        assertArrayEquals(new float[] {3f, 5f}, moved(mix(of("_Offset 2 4"), of("_Offset 4 6"), 0.5f), "_Offset"), 1e-5f);
        // Premultiplied, as CSS: half of opaque blue and half-alpha red
        float a = 128 / 255f, mixed = (1f + a) / 2f;
        assertArrayEquals(new float[] {a / 2f / mixed, 0f, 0.5f / mixed, mixed},
                moved(mix(of("_First #0000ff"), of("_First #ff000080"), 0.5f), "_First"), 1e-5f);
    }

    @Test
    public void aNameOneSideLeavesOutMixesWithTheMaterialsOwn() {
        assertArrayEquals(new float[] {5f}, moved(mix(of(""), of("_Speed 7"), 0.5f), "_Speed"), 1e-5f);
        assertArrayEquals(new float[] {2f}, moved(mix(of("_Speed 1"), of("_Offset 1 1"), 0.5f), "_Speed"), 1e-5f);
    }

    @Test
    public void aFadeInterruptedMixesFromWhereItWas() {
        CgUiImage first = mix(of("_Speed 1"), of("_Speed 5"), 0.5f);
        assertArrayEquals(new float[] {7f}, moved(mix(first, of("_Speed 11"), 0.5f), "_Speed"), 1e-5f);
    }

    @Test
    public void otherKeywordsCannotMixAndOtherIdsAreNoMix() {
        CgUiImage keywords = mix(of("GLOW on"), of("_Speed 2"), 0.25f);
        assertNull(MaterialArguments.moving(base, keywords));
        assertEquals("the nearer side", of("GLOW on"), MaterialArguments.nearer(keywords, 0f));
        assertNull(MaterialArguments.id(mix(of(""), new CgUiImage.Material("test:materials/other"), 0.5f)));
        assertNull(MaterialArguments.id(mix(of(""), CgUiImage.color(0xFF000000), 0.5f)));
        assertEquals(base.id(), MaterialArguments.id(mix(mix(of(""), of("_Speed 1"), 0.5f), of(""), 0.5f)));
    }

    @Test
    public void movingValuesAreNeverWrittenOnAChildSomethingElseDraws() {
        CgMaterialDefinition moving = MaterialArguments.moving(base, of("_Speed 2")).child();
        assertNotSame(base, moving);
        assertNotSame(child("_Speed 2"), moving);
        assertSame("one child however the numbers move", moving,
                MaterialArguments.moving(base, of("_Speed 9")).child());
    }

    @Test
    public void newValuesAgainAndAgainChangeOften() {
        CgUiImage.Material once = new CgUiImage.Material("test:materials/hover", "_Speed 2");
        assertFalse(MaterialArguments.changesOften(once));
        CgFrameClock.advance();
        assertFalse("the same value is no change", MaterialArguments.changesOften(once));
        boolean often = false;
        for (int i = 0; i < 5; i++) {
            CgFrameClock.advance();
            often = MaterialArguments.changesOften(new CgUiImage.Material("test:materials/bar", "_Speed " + i));
        }
        assertTrue(often);
        for (int i = 0; i < 100; i++) CgFrameClock.advance();
        assertFalse("still again", MaterialArguments.changesOften(
                new CgUiImage.Material("test:materials/bar", "_Speed 4")));
        assertFalse("many at once is one change", manyInOneFrame());
    }

    private static boolean manyInOneFrame() {
        boolean often = false;
        for (int i = 0; i < 20; i++) {
            often |= MaterialArguments.changesOften(new CgUiImage.Material("test:materials/page", "_Speed " + i));
        }
        return often;
    }
}
