package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.BeforeClass;
import org.junit.Test;

import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.svg.SvgPictureEngine;
import com.crystalgui.core.async.UiSequence;

/** An SVG file that needs more than the basic reader, drawn by the cascade. */
public class SvgPictureCascadeTest {

    private static final String OPEN = "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>";

    @BeforeClass
    public static void engine() {
        CgPlatform.provide(SvgPictureEngine.SERVICE, new SvgPictureCascade());
    }

    private static int fill(SvgDocument document, String id) {
        return document.find(id).svgStyle().fill().argb();
    }

    @Test
    public void aPlainIconOpensNothing() {
        SvgPicture icon = SvgPicture.parse(OPEN + "<rect width='10' height='10' fill='red'/></svg>");
        assertNull(icon.live());
    }

    @Test
    public void variablesResolve() {
        SvgPicture picture = SvgPicture.parse(OPEN + "<style>svg { --c: #00ff00; } rect { fill: var(--c); }</style>"
                + "<rect id='r' width='10' height='10'/></svg>");
        SvgPictureEngine.Live live = picture.live();
        assertNotNull(live);
        assertEquals(0xFF00FF00, fill(live.frame(100, 100), "r"));
    }

    @Test
    public void mediaQueriesAskTheSizeItIsDrawnAt() {
        SvgPicture picture = SvgPicture.parse(OPEN + "<style>rect { fill: #ff0000; } @media (max-width: 50px) { rect { fill: #0000ff; } }</style>"
                + "<rect id='r' width='10' height='10'/></svg>");
        SvgPictureEngine.Live live = picture.live();
        assertEquals(0xFF0000FF, fill(live.frame(40, 40), "r"));
        assertEquals(0xFFFF0000, fill(live.frame(100, 100), "r"));
    }

    @Test
    public void smilRuns() {
        SvgPicture picture = SvgPicture.parse(OPEN + "<rect id='r' width='10' height='10'>"
                + "<animate attributeName='x' from='0' to='50' dur='1s' fill='freeze'/></rect></svg>");
        assertTrue(picture.animates());
        SvgPictureEngine.Live live = picture.live();
        SvgDocument document = live.frame(100, 100);
        document.setCurrentTime(5f);
        assertEquals(50f, live.frame(100, 100).find("r").svgStyle().x(100f), 0.01f);
    }

    @Test
    public void aMovingIconKeepsTheColourItIsDrawnIn() {
        String moves = "<animate attributeName='opacity' values='1;0' dur='1s'/>";
        SvgPicture picture = SvgPicture.parse("<svg viewBox='0 0 100 100' stroke='currentColor'>"
                + "<path id='line' d='M0 0 H9'>" + moves + "</path>"
                + "<path id='own' d='M0 0 H9' color='red'/><path id='fixed' d='M0 0 H9' stroke='blue'/></svg>");
        SvgDocument document = picture.live().frame(100, 100);
        assertTrue(document.find("line").svgStyle().stroke().current());
        assertFalse(document.find("own").svgStyle().stroke().current());
        assertFalse(document.find("fixed").svgStyle().stroke().current());
        assertEquals(0xFFFF0000, document.find("own").svgStyle().stroke().argb());
    }

    @Test
    public void keyframesRun() throws InterruptedException {
        SvgPicture picture = SvgPicture.parse(OPEN + "<style>@keyframes go { to { fill: #0000ff; } }"
                + "rect { fill: #ff0000; animation: go 0.05s linear forwards; }</style><rect id='r' width='10' height='10'/></svg>");
        assertTrue(picture.animates());
        SvgPictureEngine.Live live = picture.live();
        live.frame(100, 100);
        // Real time, so a busy machine may need many more frames than the animation's length
        long limit = System.nanoTime() + 10_000_000_000L;
        while (fill(live.frame(100, 100), "r") != 0xFF0000FF && System.nanoTime() < limit) Thread.sleep(10);
        assertEquals(0xFF0000FF, fill(live.frame(100, 100), "r"));
    }

    /** An animation's events belong to the application that runs it, so a second one drawing the file needs its own. */
    @Test
    public void twoApplicationsDrawTheSameMovingFile() {
        SvgPicture picture = SvgPicture.parse(OPEN + "<style>@keyframes go { to { fill: #0000ff; } }"
                + "rect { animation: go 1s infinite; }</style><rect id='r' width='10' height='10'/></svg>");
        SvgPictureEngine.Live live = picture.live();
        UiSequence one = UiSequence.create("one"), two = UiSequence.create("two");
        SvgDocument[] drawn = new SvgDocument[3];
        one.runNow(() -> drawn[0] = live.frame(100, 100));
        two.runNow(() -> drawn[1] = live.frame(100, 100));
        one.runNow(() -> drawn[2] = live.frame(100, 100));
        assertNotNull(drawn[1]);
        assertNotSame(drawn[0], drawn[1]);
        assertSame(drawn[0], drawn[2]);
        one.close();
        two.close();
    }

    @Test
    public void aSymbolOfAFileKeepsItsPart() {
        SvgPicture sheet = SvgPicture.parse(OPEN + "<style>rect { fill: var(--c, #00ff00); }</style>"
                + "<symbol id='one' viewBox='0 0 10 10'><rect width='10' height='10'/></symbol>"
                + "<rect id='other' width='5' height='5'/></svg>");
        SvgPictureEngine.Live live = sheet.symbol("one").live();
        assertNotNull(live);
        assertNull(live.frame(10, 10).find("other"));
    }

    @Test
    public void aFileFromOutsideIsStyledAndReachesNothing() throws Exception {
        String svg = OPEN + "<style>@font-face { font-family: x; src: url(mymod:a.ttf); }"
                + "rect:first-of-type { fill: #00ff00; } #b { fill: material(mymod:fire); }"
                + "#c { fill: u\\72l(mymod:a.png); } #d { fill: url( 'crystalgui:b.png' ); }</style>"
                + "<rect id='a' width='1' height='1'/><rect id='b' width='1' height='1' fill='url(mymod:c.png)'/>"
                + "<rect id='c' width='1' height='1'/><rect id='d' width='1' height='1' style='fill: url(http://x/y.png)'/></svg>";
        SvgPicture picture = SvgPicture.untrusted(svg, "test", null);
        SvgPictureEngine.Live live = picture.live();
        assertNotNull(live);
        SvgDocument document = live.frame(100, 100);
        assertEquals(0xFF00FF00, fill(document, "a"));
        for (String id : new String[] {"b", "c", "d"}) {
            assertNull(id, document.find(id).svgStyle().fill().server());
        }
    }
}
