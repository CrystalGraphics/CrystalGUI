package com.crystalgui.style.property.visual.border;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.LinkedHashMap;
import java.util.Map;

import org.junit.Test;

import com.crystalgraphics.api.paint.brush.CgTiling;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.image.BorderImageRepeat;
import com.crystalgui.style.property.visual.border.image.BorderImageSides;
import com.crystalgui.style.property.visual.border.image.BorderImageSlice;
import com.crystalgui.style.sheet.StyleRule;
import com.crystalgui.style.sheet.StyleSheet;

/** {@code border-image}, {@code outline-image}, their longhands, and {@code mask-image}. */
public class BorderImageCssTest {

    private static Map<String, Object> declared(String body) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (StyleRule rule : StyleSheet.parse(".a { " + body + " }").getRules()) {
            for (StyleRule.Declaration d : rule.declarations()) out.put(d.property().name, d.value().compute());
        }
        return out;
    }

    @Test
    public void sliceTakesOneToFourAndFill() {
        BorderImageSlice slice = BorderImageSlice.parse("30% 8 fill");
        assertEquals(new BorderImageSlice.Offset(0.3f, true), slice.top());
        assertEquals(new BorderImageSlice.Offset(8f, false), slice.right());
        assertEquals(slice.top(), slice.bottom());
        assertEquals(slice.right(), slice.left());
        assertEquals(true, slice.fill());
        assertEquals(slice, BorderImageSlice.parse(slice.write()));
        assertEquals(slice, BorderImageSlice.parse("fill 30% 8"));
        assertEquals(30f, slice.top().resolve(100f), 1e-4f);
        assertEquals(4f, slice.right().resolve(4f), 0f);
        for (String bad : new String[] {"", "fill", "1 2 3 4 5", "-1", "4px", "1 fill fill"}) {
            assertNull(bad, BorderImageSlice.parse(bad));
        }
    }

    @Test
    public void widthsAreNumbersLengthsPercentagesOrAuto() {
        BorderImageSides sides = BorderImageSides.parse("2 12px 10% auto", false);
        assertEquals(10f, sides.top().resolve(5f, 100f, 7f), 0f);
        assertEquals(12f, sides.right().resolve(5f, 100f, 7f), 0f);
        assertEquals(10f, sides.bottom().resolve(5f, 100f, 7f), 1e-4f);
        assertEquals(7f, sides.left().resolve(5f, 100f, 7f), 0f);
        assertEquals(sides, BorderImageSides.parse(sides.write(), false));
        assertNull(BorderImageSides.parse("auto", true));
        assertNull(BorderImageSides.parse("10%", true));
        assertNull(BorderImageSides.parse("-2px", false));
        assertNull(BorderImageSides.parse("1em", false));
    }

    @Test
    public void repeatTakesOneOrTwo() {
        assertEquals(new BorderImageRepeat(CgTiling.ROUND, CgTiling.ROUND), BorderImageRepeat.parse("round"));
        assertEquals(new BorderImageRepeat(CgTiling.REPEAT, CgTiling.SPACE), BorderImageRepeat.parse("repeat space"));
        assertNull(BorderImageRepeat.parse("repeat-x"));
        assertNull(BorderImageRepeat.parse("round round round"));
    }

    @Test
    public void outlineImageIsTheSameShapeWithoutAnOutsetAndUncutByDefault() {
        Map<String, Object> d = declared("outline-image: url(mymod:a.png) 16 fill / 2 round;");
        assertEquals(4, d.size());
        assertEquals(BorderImageSlice.parse("16 fill"), d.get("outline-image-slice"));
        assertEquals(BorderImageSides.parse("2", false), d.get("outline-image-width"));
        assertEquals(BorderImageRepeat.parse("round"), d.get("outline-image-repeat"));
        assertEquals(BorderImageSlice.NONE, declared("outline-image: url(mymod:a.png);").get("outline-image-slice"));
        assertEquals(BorderImageSlice.NONE, declared("outline-image-slice: none;").get("outline-image-slice"));
        assertEquals("none", BorderImageSlice.NONE.write());
        assertEquals(0, declared("outline-image: url(mymod:a.png) 4 / 2 / 3px;").size());
        assertEquals(0, declared("border-image-slice: none;").values().stream().filter(v -> v != null).count());
    }

    @Test
    public void everyOutlineFormResetsTheOutlineImage() {
        for (String form : new String[] {"2px solid red", "none"}) {
            Map<String, Object> d = declared("outline-image: url(mymod:a.png) 16 / 2 round; outline: " + form + ";");
            assertEquals(form, BorderImageSlice.NONE, d.get("outline-image-slice"));
            assertEquals(form, BorderImageSides.WIDTH, d.get("outline-image-width"));
            assertEquals(form, BorderImageRepeat.INITIAL, d.get("outline-image-repeat"));
        }
        assertEquals("a picture is outline-image's, never outline's", 0, declared("outline: url(mymod:b.png);").size());
        assertEquals("mymod:b.png",
                ((CgUiImage.Picture) declared("outline-image: url(mymod:b.png);").get("outline-image-source")).path());
    }

    @Test
    public void theShorthandSetsEveryLonghand() {
        Map<String, Object> d = declared("border-image: url(\"mymod:frame.png\") 16 fill / 12px 2 / 4px round space;");
        assertEquals("mymod:frame.png", ((CgUiImage.Picture) d.get("border-image-source")).path());
        assertEquals(BorderImageSlice.parse("16 fill"), d.get("border-image-slice"));
        assertEquals(BorderImageSides.parse("12px 2", false), d.get("border-image-width"));
        assertEquals(BorderImageSides.parse("4px", true), d.get("border-image-outset"));
        assertEquals(BorderImageRepeat.parse("round space"), d.get("border-image-repeat"));
    }

    @Test
    public void whatTheShorthandLeavesOutIsInitial() {
        Map<String, Object> d = declared("border-image: 30 / / 4px url(mymod:a.png);");
        assertEquals(BorderImageSlice.parse("30"), d.get("border-image-slice"));
        assertEquals(BorderImageSides.WIDTH, d.get("border-image-width"));
        assertEquals(BorderImageSides.parse("4px", true), d.get("border-image-outset"));
        assertEquals(BorderImageRepeat.INITIAL, d.get("border-image-repeat"));
        Map<String, Object> none = declared("border-image: none;");
        assertEquals(CgUiImage.NONE, none.get("border-image-source"));
        assertEquals(BorderImageSlice.INITIAL, none.get("border-image-slice"));
        assertEquals(5, none.size());
    }

    @Test
    public void aGradientIsASource() {
        Map<String, Object> d = declared("border-image: linear-gradient(90deg, red, blue) 1;");
        assertEquals(true, d.get("border-image-source") instanceof CgUiImage.Gradient);
    }

    @Test
    public void aBadShorthandSetsNothing() {
        for (String bad : new String[] {"/ 4px", "30 /", "url(a.png) url(b.png)", "30 / 1 / 2 / 3", "wat",
                "url(a.png) 10 / -1px"}) {
            assertEquals(bad, 0, declared("border-image: " + bad + ";").size());
        }
    }

    @Test
    public void maskImageIsMask() {
        Map<String, Object> d = declared("mask-image: url(mymod:m.png);");
        assertEquals(1, d.size());
        assertEquals("mymod:m.png", ((CgUiImage.Picture) d.get(StylePropertyRegistry.MASK_IMAGE.name)).path());
    }
}
