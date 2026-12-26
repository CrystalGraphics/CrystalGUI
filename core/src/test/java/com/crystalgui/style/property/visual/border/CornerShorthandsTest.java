package com.crystalgui.style.property.visual.border;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.sheet.StyleRule;

/** {@code corner} and the side radii: which longhands each value reaches, and what an omitted half resets. */
public class CornerShorthandsTest {

    /** The longhands {@code name: value} sets, as {@code longhand=value}, in order; null where it is refused. */
    private static List<String> expand(String name, String value) {
        Shorthand shorthand = Shorthands.byName(name);
        List<StyleRule.Declaration> out = new ArrayList<>();
        if (!shorthand.expand(out, value, false)) return null;
        List<String> text = new ArrayList<>();
        for (StyleRule.Declaration d : out) text.add(d.property().name + "=" + d.value().rawValue);
        return text;
    }

    @Test
    public void aSideRadiusSetsItsTwoCornersInTheOrderTheSpecificationGives() {
        assertEquals(List.of("border-top-left-radius-x=1px", "border-top-left-radius-y=1px",
                "border-top-right-radius-x=5%", "border-top-right-radius-y=5%"), expand("border-top-radius", "1px 5%"));
        assertEquals(List.of("border-bottom-left-radius-x=1px", "border-bottom-left-radius-y=3px",
                "border-bottom-right-radius-x=2px", "border-bottom-right-radius-y=4px"),
                expand("border-bottom-radius", "1px 2px / 3px 4px"));
        assertEquals(List.of("border-top-right-radius-x=7px", "border-top-right-radius-y=7px",
                "border-bottom-right-radius-x=7px", "border-bottom-right-radius-y=7px"), expand("border-inline-end-radius", "7px"));
    }

    @Test
    public void aSideRadiusRefusesWhatWptRefuses() {
        for (String bad : List.of("auto", "1px 2px 3px", "-1px", "1px / 2px 3px 4px", "1px / 2px / 3px", "4")) {
            assertEquals(bad, null, expand("border-top-radius", bad));
        }
    }

    @Test
    public void cornerSetsShapesAndRadiiInEitherOrder() {
        List<String> a = expand("corner", "scoop 12px");
        List<String> b = expand("corner", "12px scoop");
        assertEquals(a, b);
        assertTrue(a.contains("corner-top-left-shape=scoop"));
        assertTrue(a.contains("border-bottom-right-radius-x=12px"));
    }

    @Test
    public void aMissingHalfGoesBackToItsInitialValue() {
        List<String> onlyShape = expand("corner-top", "bevel");
        assertTrue(onlyShape.contains("corner-top-left-shape=bevel"));
        assertTrue(onlyShape.stream().anyMatch(s -> s.startsWith("border-top-left-radius-x=")));
        List<String> onlyRadius = expand("corner-top-left", "20px 10px");
        assertTrue(onlyRadius.contains("border-top-left-radius-x=20px"));
        assertTrue(onlyRadius.contains("border-top-left-radius-y=10px"));
        assertTrue(onlyRadius.stream().anyMatch(s -> s.startsWith("corner-top-left-shape=")));
    }

    @Test
    public void aSingleCornerTakesOneShapeAtMost() {
        assertEquals(null, expand("corner-top-left", "bevel scoop 4px"));
        assertFalse(expand("corner-top-left", "squircle 4px").isEmpty());
    }

    @Test
    public void everyCornerNameIsAShorthand() {
        for (String n : List.of("corner", "corner-top", "corner-right", "corner-bottom", "corner-left", "corner-block-start",
                "corner-block-end", "corner-inline-start", "corner-inline-end", "corner-top-left", "corner-top-right",
                "corner-bottom-right", "corner-bottom-left", "corner-start-start", "corner-start-end", "corner-end-start",
                "corner-end-end")) {
            Shorthand s = Shorthands.byName(n);
            assertTrue(n, s != null && !s.longhands().isEmpty());
            for (StyleProperty<?> p : s.longhands()) assertTrue(n + " " + p.name, p != null);
        }
    }
}
