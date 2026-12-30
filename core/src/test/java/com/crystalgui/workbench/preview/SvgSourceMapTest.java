package com.crystalgui.workbench.preview;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class SvgSourceMapTest {

    private static final String TEXT = "<?xml version=\"1.0\"?>\n<!-- <rect/> -->\n"
            + "<svg viewBox=\"0 0 1 1\">\n  <g data-x=\"a>b\">\n    <rect/>\n  </g>\n  <circle r=\"1\"/>\n</svg>";

    @Test
    public void numbersElementsInTheOrderTheirStartTagsCome() {
        SvgSourceMap map = SvgSourceMap.of(TEXT);
        assertEquals(TEXT.indexOf("<svg"), map.start(0));
        assertEquals(TEXT.indexOf("<g "), map.start(1));
        assertEquals(TEXT.indexOf("<rect/>\n  </g>"), map.start(2));
        assertEquals(TEXT.indexOf("<circle"), map.start(3));
    }

    @Test
    public void findsTheInnermostElementAroundAnOffset() {
        SvgSourceMap map = SvgSourceMap.of(TEXT);
        assertEquals(2, map.at(TEXT.indexOf("<rect/>\n  </g>") + 2));
        assertEquals(1, map.at(TEXT.indexOf("</g>")));
        assertEquals(0, map.at(TEXT.indexOf("</svg>")));
        assertEquals(-1, map.at(0));
        assertEquals(1, map.parent(2));
    }

    @Test
    public void readsATagStillBeingTyped() {
        SvgSourceMap map = SvgSourceMap.of("<svg><rect x=\"1\n</svg>");
        assertEquals(1, map.at(12));
    }
}
