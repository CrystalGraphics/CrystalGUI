package com.crystalgui.viewport;

import com.crystalgraphics.api.canvas.CgCanvasFrame;
import com.crystalgui.style.animation.CompositorAnimation;
import com.crystalgui.style.animation.DocumentTimeline;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.List;

/**
 * One frame a document hands the render thread: what to draw, and what its host reads back without touching the tree.
 * Immutable; built at the end of the document's frame.
 *
 * <ul>
 *   <li>{@code frame} is null when the frame painted nothing.</li>
 *   <li>{@code follow} and {@code motions} are filled only where the compositor moves things between frames.</li>
 *   <li>{@code time} maps the host's time at a present to the document's, which {@code motions} are sampled at.</li>
 * </ul>
 */
record UiCommit(@Nullable CgCanvasFrame frame, Readouts readouts, long index, @Nullable Follow follow,
                List<Motion> motions, DocumentTimeline.Mapping time) {

    /**
     * An animation the compositor plays on one box of this frame. {@code moved} is 0 when the box drew under no node
     * here: the animation's clock still starts when this frame is presented, and nothing is moved.
     *
     * <p>The box's world in its node's parent space is {@code place × M(t)}, M the animation's transform about its
     * origin in box units. The node holds the box drawn from its corner at rest under the scale or turn baked into it,
     * so it takes {@code place × M(t) × placeInverse × translate(corner) × bakedInverse}. Matrices are copies, read on
     * the render thread only.</p>
     */
    record Motion(CompositorAnimation animation, int moved, int faded, Matrix4f place, Matrix4f placeInverse,
                  Matrix4f bakedInverse, float width, float height, float originX, float originY,
                  float cornerX, float cornerY) {
    }

    /**
     * An element the frame recorded mid-gesture, moving one for one with the pointer: its spatial node in this frame and
     * where the pointer was, in surface pixels, when the document recorded it, and how far it may move from there before
     * an edge stops it. What {@code Input.followPointer} declared.
     */
    record Follow(int node, float pointerX, float pointerY, float minX, float maxX, float minY, float maxY) {

        /** No edge. */
        static final float FREE = Float.POSITIVE_INFINITY;
    }
}
