package com.crystalgui.ui.box;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** Where the rules in a container's gaps go: one segment a track a rule runs along, cut where an item spans the gap. */
public class GapRulesTest {

    private static UIElement element(String id, String css) {
        UIElement e = new UIElement();
        e.setId(id);
        return e;
    }

    /** A container {@code #c} of {@code items} blocks {@code #i0}...; {@code css} styles them. */
    private static UIElement container(String css, int items) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css));
        UIElement c = element("c", "");
        for (int i = 0; i < items; i++) c.append(element("i" + i, ""));
        document.append(c);
        document.update(800f, 600f);
        return c;
    }

    private static List<GapRules.Seg> segs(UIElement c) {
        return GapRules.segments(c.box(), c.computedStyle());
    }

    private static void seg(GapRules.Seg s, boolean column, float pos, float a, float b) {
        assertEquals(s.toString(), column, s.column);
        assertEquals("pos of " + s, pos, s.pos, 0.5f);
        assertEquals("from of " + s, a, s.a, 0.5f);
        assertEquals("to of " + s, b, s.b, 0.5f);
    }

    private static final String GRID = "#c { display: grid; grid-template-columns: repeat(3, 100px); "
            + "grid-template-rows: 50px 50px; gap: 20px; column-rule: 4px solid red; } #c > * { height: 50px; } ";

    @Test
    public void aGridRuleSitsInTheMiddleOfEachGapAndIsCutAtEachRow() {
        List<GapRules.Seg> s = segs(container(GRID + "#c { rule-break: intersection; }", 6));
        assertEquals(4, s.size());
        seg(s.get(0), true, 110, 0, 50);
        seg(s.get(1), true, 110, 70, 120);
        seg(s.get(2), true, 230, 0, 50);
        seg(s.get(3), true, 230, 70, 120);
    }

    @Test
    public void noBreakRunsTheRuleOnThroughTheRows() {
        List<GapRules.Seg> s = segs(container(GRID + "#c { rule-break: none; }", 6));
        assertEquals(2, s.size());
        seg(s.get(0), true, 110, 0, 120);
    }

    @Test
    public void anItemSpanningAGapCutsItsSegment() {
        List<GapRules.Seg> s = segs(container(GRID + "#c { rule-break: intersection; } #i3 { grid-column: 1 / 3; }", 5));
        // Row 2 holds a spanner over the first gap: only the second gap's rule runs there
        assertEquals(3, s.size());
        seg(s.get(0), true, 110, 0, 50);
        seg(s.get(1), true, 230, 0, 50);
        seg(s.get(2), true, 230, 70, 120);
    }

    @Test
    public void aRowRuleRunsAcrossTheColumns() {
        List<GapRules.Seg> s = segs(container(GRID + "#c { column-rule: none; row-rule: 2px solid blue; rule-break: none; }", 6));
        assertEquals(1, s.size());
        seg(s.get(0), false, 60, 0, 340);
    }

    @Test
    public void aFlexRowHasARulePerGapBetweenItems() {
        List<GapRules.Seg> s = segs(container("#c { display: flex; flex-direction: row; width: 300px; column-gap: 10px; "
                + "column-rule: 2px solid red; } #c > * { width: 40px; height: 30px; flex-shrink: 0; }", 3));
        assertEquals(2, s.size());
        seg(s.get(0), true, 45, 0, 30);
        seg(s.get(1), true, 95, 0, 30);
    }

    @Test
    public void aWrappingFlexRowHasRowRulesBetweenItsLines() {
        List<GapRules.Seg> s = segs(container("#c { display: flex; flex-direction: row; flex-wrap: wrap; width: 100px; gap: 10px; "
                + "row-rule: 2px solid red; } #c > * { width: 40px; height: 30px; flex-shrink: 0; }", 4));
        // The gaps inside each line come too, whatever their style: only the rows' style draws
        s.removeIf(x -> x.column);
        assertEquals(1, s.size());
        seg(s.get(0), false, 35, 0, 90);
    }

    @Test
    public void aFlexPatternRunsAcrossTheLinesAndFromTheSideItStartsAt() {
        // Three items to a line, two lines: four gaps, numbered 0..3 down the container, not again in each line
        List<GapRules.Seg> s = segs(container("#c { display: flex; flex-direction: row; flex-wrap: wrap; width: 140px; gap: 10px; "
                + "column-rule: 2px solid red; } #c > * { width: 40px; height: 30px; flex-shrink: 0; }", 6));
        s.removeIf(x -> !x.column);
        assertEquals(4, s.size());
        for (int i = 0; i < 4; i++) {
            assertEquals(i, s.get(i).index);
            assertEquals(4, s.get(i).count);
        }
        // From the right when the row is reversed: the first gap of a line is the one at its right
        List<GapRules.Seg> reversed = segs(container("#c { display: flex; flex-direction: row-reverse; width: 300px; column-gap: 10px; "
                + "column-rule: 2px solid red; } #c > * { width: 40px; height: 30px; flex-shrink: 0; }", 3));
        reversed.sort((a, b) -> Float.compare(a.pos, b.pos));
        assertEquals("the left gap is the last", 1, reversed.get(0).index);
        assertEquals("the right gap is the first", 0, reversed.get(1).index);
    }

    @Test
    public void ruleBreakNoneJoinsAGapThatLinesUpAcrossFlexLines() {
        List<GapRules.Seg> s = segs(container("#c { display: flex; flex-direction: row; flex-wrap: wrap; width: 140px; gap: 10px; "
                + "column-rule: 2px solid red; rule-break: none; } #c > * { width: 40px; height: 30px; flex-shrink: 0; }", 6));
        s.removeIf(x -> !x.column);
        // The two gaps of the first line are the two of the second, so two rules, each through both lines
        assertEquals(2, s.size());
        for (GapRules.Seg each : s) {
            assertEquals(0f, each.a, 0.5f);
            assertEquals(70f, each.b, 0.5f);
        }
    }

    @Test
    public void noStyleMeansNoSegmentsAreWorthPainting() {
        UIElement c = container("#c { display: flex; flex-direction: row; column-gap: 10px; } #c > * { width: 40px; height: 30px; }", 3);
        assertTrue(!GapRules.draws(c.computedStyle()));
    }

    @Test
    public void shorthandsSpreadOverTheLonghands() {
        UIElement c = container("#c { display: flex; flex-direction: row; column-gap: 10px; rule: repeat(2, 1px solid red, 3px dashed blue); } "
                + "#c > * { width: 40px; height: 30px; }", 3);
        assertEquals("repeat(2, 1px, 3px)", c.computedStyle().get(com.crystalgui.style.property.visual.rule.GapDecoration.ROW.width).toString());
        assertEquals("repeat(2, solid, dashed)", c.computedStyle().get(com.crystalgui.style.property.visual.rule.GapDecoration.COLUMN.style).toString());
    }
}
