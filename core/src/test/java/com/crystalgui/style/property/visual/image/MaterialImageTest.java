package com.crystalgui.style.property.visual.image;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** {@code material()} as an image: every box image property takes it but {@code mask}, and text keeps taking it. */
public class MaterialImageTest {

    private static Object computed(String declaration) {
        List<StyleRule.Declaration> out = DeclarationParser.parseBlock(declaration);
        return out.isEmpty() ? null : out.get(0).value().compute();
    }

    @Test
    public void boxImagePropertiesTakeAMaterial() {
        CgUiImage.Material aurora = new CgUiImage.Material("mymod:aurora");
        assertEquals(aurora, computed("background-image: material(mymod:aurora);"));
        assertEquals(aurora, computed("overlay: material( mymod:aurora );"));
        Object layered = computed("background-image: linear-gradient(red, blue), material(mymod:aurora);");
        assertTrue(layered instanceof CgUiImage.Layers l && l.layers().get(1).equals(aurora));
        assertEquals("written back as read", "material(mymod:aurora)",
                StylePropertyRegistry.BACKGROUND_IMAGE.write(aurora));
    }

    @Test
    public void anIdNamesItsNamespaceAndAMaskTakesNone() {
        assertNull(computed("background-image: material(aurora);"));
        assertNull(computed("background-image: material();"));
        assertNull("a mask reads alpha, which a material has none of", computed("mask: material(mymod:aurora);"));
        assertNull(computed("mask: linear-gradient(red, blue), material(mymod:aurora);"));
        assertTrue(computed("mask: linear-gradient(red, blue);") instanceof CgUiImage.Gradient);
    }

    @Test
    public void textStillTakesAMaterialAndNothingElseNew() {
        assertEquals(new CgUiImage.Material("mymod:fire"), computed("fill-image: material(mymod:fire);"));
        assertNull("text draws no picture", computed("fill-image: image(\"mymod:textures/a.png\");"));
    }
}
