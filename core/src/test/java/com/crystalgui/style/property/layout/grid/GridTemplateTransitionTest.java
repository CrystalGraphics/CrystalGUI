package com.crystalgui.style.property.layout.grid;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import com.crystalgui.style.property.layout.LayoutProperties;

/** grid-template-columns and -rows transition track by track, and change at once where tracks cannot blend. */
public class GridTemplateTransitionTest {

    private static GridTemplate css(String value) {
        return LayoutProperties.GRID_TEMPLATE_COLUMNS.valueParser.parse(value).compute();
    }

    private static String written(GridTemplate template) {
        return LayoutProperties.GRID_TEMPLATE_COLUMNS.write(template);
    }

    private static GridTemplate halfway(String from, String to) {
        return GridTemplate.interpolate(css(from), css(to), 0.5f);
    }

    @Test
    public void tracksBlendOneByOne() {
        assertTrue(LayoutProperties.GRID_TEMPLATE_COLUMNS.isAllowTransition());
        assertTrue(LayoutProperties.GRID_TEMPLATE_ROWS.isAllowTransition());
        assertEquals(css("120px 1.5fr"), halfway("0px 1fr", "240px 2fr"));
        assertEquals(css("minmax(50px, 2fr) 25%"), halfway("minmax(0px, 1fr) 10%", "minmax(100px, 3fr) 40%"));
        assertEquals(css("repeat(3, 60px)"), halfway("repeat(3, 40px)", "repeat(3, 80px)"));
    }

    @Test
    public void templatesThatCannotBlendChangeHalfway() {
        GridTemplate from = css("auto 1fr"), to = css("50% 1fr");
        assertEquals(written(from), written(GridTemplate.interpolate(from, to, 0.4f)));
        assertEquals(written(to), written(GridTemplate.interpolate(from, to, 0.6f)));
        GridTemplate two = css("1fr 1fr"), three = css("1fr 1fr 1fr");
        assertSame(three, GridTemplate.interpolate(two, three, 0.6f));
    }
}
