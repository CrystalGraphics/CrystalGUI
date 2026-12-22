package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.style.property.layout.grid.GridTemplateValue;
import com.crystalgui.style.property.layout.grid.GridValue;
import com.crystalgui.style.sheet.StyleSheet;

/** Track lists, line names and {@code subgrid}: what is read, and that it is written as it would be read again. */
public class GridTemplateValueTest {

    private static void writes(String css, String written) {
        GridTemplate template = GridTemplateValue.parse(css);
        assertEquals(css, written, GridTemplateValue.write(template));
        assertEquals(css, template, GridTemplateValue.parse(written));
    }

    @Test
    public void namesAndSubgridsAreWrittenAsTheyWereRead() {
        for (String css : new String[]{"none", "100px 1fr", "[a b] 100px [c]", "[a] repeat(2, [b] 1fr 20px [c]) [d]",
                "repeat(auto-fill, [x] 100px)", "subgrid", "subgrid [a] [b c] []", "subgrid [a] repeat(auto-fill, [b]) [c]",
                "subgrid repeat(2, [a] [b])"}) {
            writes(css, css);
        }
        writes("SUBGRID   [a]", "subgrid [a]");
    }

    @Test
    public void whatCssRefusesIsRefused() {
        for (String css : new String[]{"[a]", "[a] [b] 100px", "[auto] 100px", "[span] 100px", "subgrid 100px",
                "subgrid repeat(auto-fit, [a])", "subgrid repeat(auto-fill, [a]) repeat(auto-fill, [b])", "subgrid repeat(0, [a])",
                "100px subgrid", "repeat(2, subgrid)", "repeat(auto-fill, 1fr)"}) {
            assertNull(css, GridTemplateValue.parse(css));
        }
    }

    @Test
    public void aSubgridChangesHalfway() {
        GridTemplate tracks = GridTemplateValue.parse("100px 200px"), subgrid = GridTemplateValue.parse("subgrid [a]");
        assertSame(tracks, GridTemplate.interpolate(tracks, subgrid, 0.4f));
        assertSame(subgrid, GridTemplate.interpolate(tracks, subgrid, 0.6f));
        assertSame(subgrid, ZoomedLengths.of(subgrid, 2f));
    }

    @Test
    public void supportsAsksForIt() {
        assertEquals(1, StyleSheet.parse("@supports (grid-template-rows: subgrid) { .a { width: 1px; } }").getRules().size());
        assertEquals(0, StyleSheet.parse("@supports (grid-template-rows: subgrid 1px) { .a { width: 1px; } }").getRules().size());
    }

    /** {@code main} can be an area's edge and {@code main 1} can't, so a written number stays. */
    @Test
    public void aGridLineKeepsItsNumber() {
        for (String css : new String[]{"main / main", "main 1 / 3", "main -2 / span main", "2 / span main 3"}) {
            assertEquals(css, GridValue.toString(GridValue.parse(css)));
        }
    }
}
