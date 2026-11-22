package com.crystalgui.widget.scene.tool;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.shape.bounds.CgAABBc;

/**
 * What a {@link SceneTool} shows without changing anything: a ghost of a block where it would go, a box, a line, a
 * marquee. Drawn in the view's scene beside the level's depth, never picked; cleared before each call to the tool.
 *
 * <pre>{@code
 * ctx.preview().ghost(hit.beside(), brush.get());                // the block Minecraft would draw there
 * ctx.preview().box(CgAABB.of(x0, y0, z0, x1 + 1, y1 + 1, z1 + 1));   // in the sheet's preview colour
 * ctx.preview().removal(hit.outline().get(0));                    // in the sheet's removal colour
 * ctx.preview().marquee(startX, startY, ctx.pointerX(), ctx.pointerY());
 * }</pre>
 *
 * <p>The colours are the sheet's: {@code sceneview::part(preview)}'s and {@code ::part(removal)}'s outline,
 * {@code ::part(marquee)}'s outline and background.</p>
 */
public interface ScenePreview {

    /** {@code state} drawn at {@code pos} as Minecraft draws it, outlined in the preview colour. */
    ScenePreview ghost(CgBlockPos pos, CgBlockState state);

    /** A box's edges in the preview colour, hidden where blocks are in front. */
    ScenePreview box(CgAABBc box);

    /** A box's edges in the removal colour: what a press would take away. */
    ScenePreview removal(CgAABBc box);

    /** A box's edges, ARGB, hidden where blocks are in front. */
    ScenePreview box(CgAABBc box, int argb);

    /** A line, ARGB, hidden where blocks are in front. */
    ScenePreview line(double x0, double y0, double z0, double x1, double y1, double z1, int argb);

    /** A line drawn over everything: a gizmo's handle. */
    ScenePreview lineOnTop(double x0, double y0, double z0, double x1, double y1, double z1, int argb);

    /** A rectangle over the view, between two corners in its units: a box selection's. */
    ScenePreview marquee(float x0, float y0, float x1, float y1);
}
