package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** {@code random()}: each element's own pick, shared by name, and scattered rather than in lines. */
public class RandomFunctionTest {

    private final UIDocument document = new UIDocument();
    private final List<UIElement> stars = new ArrayList<>();

    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(".star { position: absolute; } " + css));
        UIElement sky = new UIElement();
        for (int i = 0; i < 200; i++) {
            UIElement star = new UIElement().addClass("star");
            stars.add(star);
            sky.append(star);
        }
        document.append(sky);
        document.update(400f, 400f);
    }

    @Test
    public void twoPropertiesOfAnElementDoNotMoveTogether() {
        build(".star { width: random(0px, 100px); height: random(0px, 100px); }");
        // A line across the square leaves most of a 4 by 4 grid's cells empty; 200 scattered ones do not
        Set<Integer> cells = new HashSet<>();
        for (UIElement star : stars) {
            cells.add((int) (star.box().width() / 25.001f) * 4 + (int) (star.box().height() / 25.001f));
        }
        assertTrue("only " + cells.size() + " of 16 cells have one", cells.size() >= 14);
    }

    @Test
    public void aNameKeptToTheElementIsOnePickOnIt() {
        build(".star { width: random(element-scoped --size, 4px, 90px); height: random(element-scoped --size, 4px, 90px); }");
        Set<Float> sizes = new HashSet<>();
        for (UIElement star : stars) {
            assertEquals(star.box().width(), star.box().height(), 0.01f);
            sizes.add(star.box().width());
        }
        assertTrue(sizes.size() > 100);
    }

    @Test
    public void aNameAloneIsOnePickForAll() {
        build(".star { width: random(--size, 4px, 90px); }");
        for (UIElement star : stars) assertEquals(stars.get(0).box().width(), star.box().width(), 0.01f);
    }

    @Test
    public void aStepIsCountedFromTheSmallest() {
        build(".star { width: random(20px, 110px, 15px); }");
        for (UIElement star : stars) {
            float width = star.box().width();
            assertTrue(width >= 20f && width <= 110f);
            assertEquals(0f, (width - 20f) % 15f, 0.01f);
        }
    }

    @Test
    public void anElementKeepsItsPick() {
        build(".star { width: random(0px, 100px); } .other { height: 9px; }");
        float before = stars.get(7).box().width();
        stars.get(7).addClass("other");
        document.update(400f, 400f);
        assertEquals(before, stars.get(7).box().width(), 0f);
        assertEquals(9f, stars.get(7).box().height(), 0f);
    }
}
