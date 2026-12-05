package com.crystalgui.style.property.visual.filter;

import com.crystalgui.render.image.CgUiImage;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** {@code filter: material()}: what it reads, how it is written back, and how a list holding one changes. */
public class FilterMaterialTest {

    private static FilterList read(String raw) {
        FilterList list = FilterList.parse(raw);
        assertNotNull(raw, list);
        return list;
    }

    @Test
    public void readsAndWritesBackAmongOtherFunctions() {
        String css = "grayscale(1) material(mymod:glitch, _Amount 1, GLOW on)";
        FilterList list = read(css);
        assertEquals(FilterFunction.Kind.MATERIAL, list.get(1).kind());
        assertEquals(new CgUiImage.Material("mymod:glitch", "_Amount 1, GLOW on"), list.get(1).material());
        assertEquals(css, list.toString());
        assertEquals(list, read(list.toString()));
    }

    @Test
    public void refusesWhatIsNotAMaterial() {
        assertNull(FilterList.parse("material()"));
        assertNull(FilterList.parse("material(glitch)"));
        assertNull(FilterList.parse("material(mymod:glitch, )"));
        assertNull(FilterList.parse("url(#glow)"));
    }

    @Test
    public void listsDifferingInAMaterialChangeAtOnce() {
        FilterList from = read("blur(0px) material(mymod:glitch)");
        FilterList to = read("blur(4px) material(mymod:burn)");
        assertEquals(from, FilterList.interpolate(from, to, 0.4f));
        assertEquals(to, FilterList.interpolate(from, to, 0.6f));
        assertEquals(FilterList.NONE, FilterList.interpolate(FilterList.NONE, to, 0.4f));
        assertEquals(to, FilterList.interpolate(FilterList.NONE, to, 0.6f));
    }

    @Test
    public void oneMaterialsArgumentsBlendWithTheRest() {
        FilterList from = read("blur(0px) material(mymod:glitch, _Amount 0)");
        FilterList to = read("blur(4px) material(mymod:glitch, _Amount 1)");
        FilterList between = FilterList.interpolate(from, to, 0.25f);
        assertEquals(1f, between.get(0).amount(), 0f);
        assertEquals(CgUiImage.interpolate(from.get(1).material(), to.get(1).material(), 0.25f),
                between.get(1).material());
        // Written as the end it is nearer
        assertEquals("blur(1px) material(mymod:glitch, _Amount 0)", between.toString());
    }

    @Test
    public void theSameMaterialLetsTheOtherFunctionsBlend() {
        FilterList from = read("blur(0px) material(mymod:glitch)");
        FilterList to = read("blur(4px) material(mymod:glitch)");
        assertEquals(read("blur(2px) material(mymod:glitch)"), FilterList.interpolate(from, to, 0.5f));
    }
}
