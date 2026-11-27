package com.crystalgui.app.vfxlab;

import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.frame.CgWorld;
import com.crystalgraphics.render.CgFrameClock;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The Lab's clock is only the ticks it was given; its release runs once, on the render thread's runner. */
public class VfxLabLifeTest {

    private static final double STEP = 1.0 / 60.0;

    private final CgWorld world = new CgWorld();
    private final List<Double> rendered = new ArrayList<>();
    private final List<Runnable> onRender = new ArrayList<>();
    private int deleted;
    private double now = 1.0;
    private VfxLab.Instance lab;

    @Before
    public void arrange() {
        lab = new VfxLab.Instance(null, world, rendered::add, () -> deleted++, onRender::add);
        frame();
    }

    // The world's frame clamps a step to 0.4 s, so time is walked a frame at a time
    private void frames(double seconds) {
        for (double end = now + seconds; now < end - 1e-9; ) frame();
    }

    private void frame() {
        now += STEP;
        CgFrameClock.set(now);
        world.frame(null);
    }

    private double last() {
        return rendered.get(rendered.size() - 1);
    }

    @Test
    public void hiddenTimeIsNeverHandedToItsClock() {
        frames(0.5);
        double before = last();
        int renders = rendered.size();
        lab.hidden();
        frames(5.0);
        assertEquals("hidden, it renders nothing", renders, rendered.size());
        lab.shown();
        frame();
        frame();
        double moved = last() - before;
        assertTrue("shown, its clock moved by a frame or two, never the hidden 5 s: " + moved, moved <= 2 * STEP + 1e-6);
    }

    @Test
    public void releasedOnceOnTheRenderThreadAndItsTickClosed() {
        lab.dispose();
        lab.dispose();
        assertEquals("one release, handed to the render thread", 1, onRender.size());
        onRender.forEach(Runnable::run);
        assertEquals(1, deleted);
        int renders = rendered.size();
        frames(0.2);
        assertEquals("no render after its end", renders, rendered.size());
        lab.shown();
        frames(0.2);
        assertEquals("nor once shown again", renders, rendered.size());
    }

    @Test
    public void itRunsWhileTheGameIsPaused() {
        world.paused(() -> true);
        int renders = rendered.size();
        frames(0.2);
        assertTrue("paused, it still renders", rendered.size() > renders);
    }
}
