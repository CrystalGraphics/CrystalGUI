package com.crystalgui.style;

import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import com.crystalgui.style.property.visual.BackgroundShorthand;
import com.crystalgui.style.sheet.StyleRule;

/** {@code background} writes each part it names into its longhand, and resets the rest. */
public class BackgroundShorthandTest {

    @Test
    public void eachPartLandsInItsLonghand() {
        List<String> parts = parts("url(a.png) center/cover no-repeat #222");
        assertContains(parts, "background-image=url(a.png)", "background-color=#222", "background-position-x=50.0%",
                "background-position-y=50.0%", "background-size=cover", "background-repeat=no-repeat");
        parts = parts("#222 no-repeat url(a.png) left top / 100% 100% content-box border-box");
        assertContains(parts, "background-position-x=0.0%", "background-position-y=0.0%",
                "background-size=100% 100%",
                "background-origin=content-box", "background-clip=border-box");
        assertContains(parts("url(a.png) padding-box"), "background-origin=padding-box", "background-clip=padding-box");
    }

    @Test
    public void whatIsRefused() {
        assertTrue(parts("url(a.png) / cover").isEmpty());                       // a size needs a place
        assertTrue(parts("url(a.png) 0 url(b.png) / cover").isEmpty());          // the size follows its place
        assertContains(parts("url(a.png) no-repeat, url(b.png) repeat-x"),
                "background-repeat=no-repeat, repeat-x");
        assertContains(parts("url(a.png) local, url(b.png)"), "background-attachment=local, scroll");
        assertTrue(parts("red, url(a.png)").isEmpty());                          // the colour comes last
        assertTrue(parts("url(a.png) url(b.png)").isEmpty());
        assertTrue(parts("url(a.png) center / wide").isEmpty());                 // no size
        assertContains(parts("url(a.png) right 4px top 30% / 32px auto"), "background-position-x=right 4.0px",
                "background-position-y=30.0%",
                "background-size=32px auto");
        assertTrue(!parts("url(a.png) no-repeat, url(b.png) no-repeat red").isEmpty());
        assertTrue(!parts("linear-gradient(red, blue), #222").isEmpty());
    }

    /** What the shorthand declares, as {@code name=value}; empty when it refuses. */
    private static List<String> parts(String value) {
        List<StyleRule.Declaration> out = new ArrayList<>();
        List<String> parts = new ArrayList<>();
        if (!new BackgroundShorthand().expand(out, value, false)) return parts;
        for (StyleRule.Declaration each : out) parts.add(each.property().name + "=" + each.value().rawValue);
        return parts;
    }

    private static void assertContains(List<String> parts, String... expected) {
        for (String each : expected) assertTrue(each + " in " + parts, parts.contains(each));
    }
}
