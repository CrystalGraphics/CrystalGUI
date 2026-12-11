package com.crystalgui.style.property.visual.image;

import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.MaterialArguments;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.sheet.DeclarationParser;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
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
    public void anIdNamesItsNamespaceAndAMaskTakesOne() {
        assertNull(computed("background-image: material(aurora);"));
        assertNull(computed("background-image: material();"));
        assertEquals(new CgUiImage.Material("mymod:aurora"), computed("mask: material(mymod:aurora);"));
        assertTrue(computed("mask: linear-gradient(red, blue), material(mymod:aurora);") instanceof CgUiImage.Layers);
    }

    @Test
    public void textTakesAMaterialAndAPicture() {
        assertEquals(new CgUiImage.Material("mymod:fire"), computed("fill-image: material(mymod:fire);"));
        assertTrue(computed("fill-image: url(mymod:textures/a.png);") instanceof CgUiImage.Picture);
        assertNull("an icon is no paint", computed("fill-image: icon(\"crystalgui:general/warningDialog\");"));
    }

    @Test
    public void argumentsAreReadAndWrittenBack() {
        CgUiImage.Material neon = new CgUiImage.Material("mymod:neon", "_First rgb(1, 2, 3), _Speed 2, GLOW on");
        assertEquals(neon, computed("background-image: material(mymod:neon,_First rgb(1, 2, 3) ,  _Speed 2, GLOW on);"));
        assertEquals(neon, computed("fill-image: " + neon.css() + ";"));
        assertEquals(neon.css(), StylePropertyRegistry.BACKGROUND_IMAGE.write(neon));
        assertEquals(neon, computed("background-image: " + neon.css() + ";"));
        Object faded = computed("background-image: cross-fade(" + neon.css() + " 30%, material(mymod:b));");
        assertTrue(String.valueOf(faded), faded instanceof CgUiImage.CrossFade f && f.from().equals(neon));
        assertTrue(computed("background-image: image-set(" + neon.css() + " 1x);") instanceof CgUiImage.ImageSet);
        ShadowList shadow = (ShadowList) computed("text-shadow: 0 0 4px " + neon.css() + ";");
        assertEquals(neon, shadow.get(0).material());
        assertEquals(shadow, computed("text-shadow: " + StylePropertyRegistry.TEXT_SHADOW.write(shadow) + ";"));
    }

    @Test
    public void brokenSyntaxRefusesTheDeclaration() {
        assertNull(computed("background-image: material(mymod:neon, _Speed);"));
        assertNull(computed("background-image: material(mymod:neon, _Speed 1, _Speed 2);"));
        assertNull(computed("background-image: material(mymod:neon,);"));
        assertNull(computed("background-image: material(mymod:neon,, _Speed 1);"));
        assertNull(computed("text-shadow: 0 0 4px material(mymod:neon, _Speed);"));
    }

    @Test
    public void aVariableAndARelativeUrlReachTheArgument() {
        StyleSheet sheet = StyleSheet.parse(".card { --accent: #ffcc00;"
                + " background-image: material(mymod:neon, _First var(--accent), _Mask url(noise.png)); }",
                "mymod:ui/styles/card.css");
        UIDocument document = new UIDocument();
        document.styleEngine().addStylesheet(sheet);
        UIElement card = new UIElement();
        card.addClass("card");
        document.append(card);
        document.update(100, 100);
        CgUiImage.Material drawn = (CgUiImage.Material) card.getStyle().getComputed(StylePropertyRegistry.BACKGROUND_IMAGE);
        assertEquals("#ffcc00", MaterialArguments.pairs(drawn.arguments()).get("_First"));
        assertEquals("url(\"mymod:ui/styles/noise.png\")", MaterialArguments.pairs(drawn.arguments()).get("_Mask"));
    }

    @Test
    public void aShadowsMaterialMixesItsOwnIdAndFadesToAnother() {
        ShadowList red = (ShadowList) computed("text-shadow: 0 0 4px material(mymod:neon, _First red);");
        ShadowList blue = (ShadowList) computed("text-shadow: 0 0 8px material(mymod:neon, _First blue);");
        ShadowList other = (ShadowList) computed("text-shadow: 0 0 4px material(mymod:other);");
        CgUiImage mid = ShadowList.interpolate(red, blue, 0.25f).get(0).material();
        assertTrue(String.valueOf(mid), mid instanceof CgUiImage.CrossFade f && f.t() == 0.25f);
        assertEquals("mymod:neon", MaterialArguments.id(mid));
        // Another id fades in over the first
        assertTrue(ShadowList.interpolate(red, other, 0.25f).get(0).material() instanceof CgUiImage.CrossFade f
                && f.from().equals(red.get(0).material()) && f.to().equals(other.get(0).material()));
    }

    @Test
    public void aVariableAloneStartsTheTransitionOnABoxAndOnText() {
        StyleSheet sheet = StyleSheet.parse(".card { --accent: red;"
                + " background-image: material(mymod:neon, _First var(--accent));"
                + " fill-image: material(mymod:neon, _First var(--accent));"
                + " transition: background-image 1s linear, fill-image 1s linear; }"
                + " .card.hot { --accent: gold; }", "mymod:ui/card.css");
        long[] now = {0};
        TransitionEngine.timeSource(() -> now[0]);
        try {
            fade(sheet, now);
        } finally {
            TransitionEngine.timeSource(System::nanoTime);
        }
    }

    private static void fade(StyleSheet sheet, long[] now) {
        UIDocument document = new UIDocument();
        document.styleEngine().addStylesheet(sheet);
        UIElement card = new UIElement();
        card.addClass("card");
        document.append(card);
        for (int i = 0; i < 3; i++) document.frame(0.05f, 100, 100);
        card.addClass("hot");
        document.frame(0.05f, 100, 100);
        now[0] += 400_000_000L;
        document.frame(0.05f, 100, 100);
        for (Object mid : List.of(card.getStyle().getComputed(StylePropertyRegistry.BACKGROUND_IMAGE),
                card.getStyle().getComputed(StylePropertyRegistry.FILL_IMAGE))) {
            assertTrue(String.valueOf(mid), mid instanceof CgUiImage.CrossFade f && f.t() > 0f && f.t() < 1f
                    && "mymod:neon".equals(MaterialArguments.id(f)));
        }
        now[0] += 700_000_000L;
        document.frame(0.05f, 100, 100);
        assertEquals(new CgUiImage.Material("mymod:neon", "_First gold"),
                card.getStyle().getComputed(StylePropertyRegistry.FILL_IMAGE));
    }
}
