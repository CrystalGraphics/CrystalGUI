package com.crystalgui.style.property.visual.rule;

import org.junit.Test;

import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class RuleListTest {

    /** Entries are plain integers; anything else is refused. */
    private static final Function<String, Integer> INT = s -> s.matches("-?[0-9]+") ? Integer.valueOf(s) : null;

    private static RuleList<Integer> parse(String raw) {
        return RuleList.parse(raw, INT);
    }

    @Test
    public void aShortListRepeatsFromItsStart() {
        RuleList<Integer> list = parse("1, 2, 3");
        assertEquals(1, (int) list.at(0, 7));
        assertEquals(3, (int) list.at(2, 7));
        assertEquals(1, (int) list.at(3, 7));
        assertEquals(2, (int) list.at(7, 9));
    }

    @Test
    public void aRepeatCountsAndKeepsItsOrder() {
        RuleList<Integer> list = parse("9, repeat(2, 1, 2), 8");
        int[] want = {9, 1, 2, 1, 2, 8};
        for (int i = 0; i < want.length; i++) assertEquals(want[i], (int) list.at(i, want.length));
    }

    @Test
    public void autoFillsWhatTheOthersLeave() {
        RuleList<Integer> list = parse("9, repeat(auto, 1, 2), 8");
        // 6 gaps: 9, then auto takes 6 - 2 fixed = 4 values (two runs), then 8 closes the list's fixed part
        assertEquals(9, (int) list.at(0, 6));
        assertEquals(1, (int) list.at(1, 6));
        assertEquals(2, (int) list.at(2, 6));
        assertEquals(1, (int) list.at(3, 6));
        assertEquals(2, (int) list.at(4, 6));
        assertEquals(8, (int) list.at(5, 6));
    }

    @Test
    public void autoRunsAtLeastOnce() {
        RuleList<Integer> list = parse("repeat(auto, 4, 5), 6");
        assertEquals(4, (int) list.at(0, 1));
        assertEquals(5, (int) list.at(1, 1));
    }

    @Test
    public void refusesWhatWptRefuses() {
        assertNull(parse("repeat(0, 1, 2)"));
        assertNull(parse("repeat(-1, 1)"));
        assertNull(parse("repeat(auto, 1), 2, repeat(auto, 3)"));
        assertNull(parse("repeat(2)"));
        assertNull(parse("1,, 2"));
        assertNull(parse("x"));
        assertNull(parse("repeat(auto, 1 2)"));
        assertNotNull(parse("repeat(auto, 1, 2), 3"));
    }
}
