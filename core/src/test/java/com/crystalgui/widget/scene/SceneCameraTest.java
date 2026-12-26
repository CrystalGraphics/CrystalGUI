package com.crystalgui.widget.scene;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.joml.Vector3f;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.shape.bounds.CgAABB;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** The orbit camera's projection, rays, framing and moves, and the navigation maps' bindings. */
public class SceneCameraTest {

    private static final float W = 640f, H = 400f;

    @Test
    public void aRayThroughAProjectedPointMeetsIt() {
        for (SceneCamera.Projection projection : SceneCamera.Projection.values()) {
            SceneCamera c = new SceneCamera();
            c.projection().set(projection);
            c.target().set(new Vector3f(2f, 1f, 3f));
            for (float[] p : new float[][]{{2f, 1f, 3f}, {4f, 0f, 1f}, {-1f, 3f, 5f}}) {
                Vector3f screen = new Vector3f(), o = new Vector3f(), d = new Vector3f();
                assertTrue(c.project(p[0], p[1], p[2], W, H, screen));
                c.ray(screen.x, screen.y, W, H, o, d);
                Vector3f to = new Vector3f(p[0], p[1], p[2]).sub(o);
                float off = new Vector3f(to).sub(new Vector3f(d).mul(to.dot(d))).length();
                assertEquals(projection + " ray misses " + p[0] + "," + p[1] + "," + p[2], 0f, off, 1e-3f);
            }
        }
    }

    @Test
    public void framingShowsTheBoxWhole() {
        SceneCamera c = new SceneCamera();
        c.frame(CgAABB.of(0, 0, 0, 5, 7, 5), false);
        Vector3f s = new Vector3f();
        for (int i = 0; i < 8; i++) {
            float x = (i & 1) * 5f, y = (i >> 1 & 1) * 7f, z = (i >> 2 & 1) * 5f;
            assertTrue(c.project(x, y, z, W, H, s));
            assertTrue("corner " + i + " at " + s, s.x >= 0f && s.x <= W && s.y >= 0f && s.y <= H);
        }
    }

    @Test
    public void theFrontViewLooksNorthFromTheSouth() {
        SceneCamera c = new SceneCamera();
        c.target().set(new Vector3f(1f, 2f, 3f));
        c.view(SceneCamera.View.FRONT, false);
        Vector3f eye = c.eye(new Vector3f());
        assertEquals(1f, eye.x, 1e-4f);
        assertEquals(2f, eye.y, 1e-4f);
        assertTrue(eye.z > 3f);
    }

    /** A move plays on its owner's document's time, arrives, and a write of the camera's own ends one under way. */
    @Test
    public void anAnimatedViewArrivesAndAWriteEndsIt() {
        long[] now = { 1_000_000_000L };
        UIDocument document = new UIDocument();
        document.timeline().virtualClock(() -> now[0]);
        UIElement view = new UIElement();
        document.append(view);
        SceneCamera c = new SceneCamera();
        c.owner(view);
        Runnable frame = () -> {
            now[0] += 16_000_000L;
            document.frame(0.016f, 200f, 200f);
        };
        float start = c.pitch().get();
        c.view(SceneCamera.View.TOP);
        frame.run();
        assertTrue("on its way", c.moving());
        for (int i = 0; i < 4; i++) frame.run();
        assertTrue("partway", c.pitch().get() > start && c.pitch().get() < 1.5f);
        for (int i = 0; i < 30; i++) frame.run();
        assertTrue("arrived", c.pitch().get() > 1.5f);
        assertTrue(!c.moving());
        c.view(SceneCamera.View.FRONT);
        frame.run();
        frame.run();
        c.yaw().set(1f);
        float pitch = c.pitch().get();
        frame.run();
        assertEquals("a write ends the move", pitch, c.pitch().get(), 0f);
    }

    /** Without an owner in a document there is no time to play on: a move is at once. */
    @Test
    public void withNoOwnerAMoveIsAtOnce() {
        SceneCamera c = new SceneCamera();
        c.view(SceneCamera.View.TOP);
        assertTrue(c.pitch().get() > 1.5f);
    }

    @Test
    public void dollyKeepsThePointUnderThePointer() {
        SceneCamera c = new SceneCamera();
        c.view(SceneCamera.View.FRONT, false);
        Vector3f o = new Vector3f(), d = new Vector3f(), before = new Vector3f(), after = new Vector3f();
        c.ray(500f, 120f, W, H, o, d);
        // Where the ray meets the plane through the target facing the eye
        before.set(o).fma(new Vector3f(c.target().get()).sub(o).dot(d), d);
        float distance = c.distance().get();
        c.dolly(1.25f, 500f, 120f, W, H);
        assertTrue(c.distance().get() < distance);
        c.ray(500f, 120f, W, H, o, d);
        float along = new Vector3f(before).sub(o).dot(d);
        after.set(o).fma(along, d);
        assertEquals("the new ray through the pixel meets the same point", 0f, after.distance(before), 1e-3f);
    }

    @Test
    public void anOrbitKeepsTheDistance() {
        SceneCamera c = new SceneCamera();
        Vector3f t = new Vector3f(c.target().get());
        float d = c.distance().get();
        c.orbit(120f, -40f, H);
        assertEquals(d, c.eye(new Vector3f()).distance(t), 1e-3f);
    }

    @Test
    public void eachMapTakesItsOwnDrags() {
        assertEquals(SceneNavigation.Action.ORBIT, SceneNavigation.BLENDER.drag(CgMouseCodes.MIDDLE_BUTTON, 0, false));
        assertEquals(SceneNavigation.Action.PAN, SceneNavigation.BLENDER.drag(CgMouseCodes.MIDDLE_BUTTON, CgModifiers.SHIFT, false));
        assertNull("the left button is the tool's", SceneNavigation.BLENDER.drag(CgMouseCodes.LEFT_BUTTON, 0, true));
        assertEquals(SceneNavigation.Action.ORBIT, SceneNavigation.BLOCKBENCH.drag(CgMouseCodes.LEFT_BUTTON, 0, true));
        assertNull(SceneNavigation.BLOCKBENCH.drag(CgMouseCodes.LEFT_BUTTON, 0, false));
        assertEquals(SceneNavigation.Action.ORBIT, SceneNavigation.ORBIT.drag(CgMouseCodes.LEFT_BUTTON, 0, false));
        assertTrue(SceneNavigation.FLY.flies());
    }
}
