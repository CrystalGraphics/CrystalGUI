package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.shape.bounds.CgAABB;
import com.crystalgui.core.property.Property;
import com.crystalgui.widget.scene.SceneHit;

/**
 * Fills a box with the brush's block: drag from one corner to the other, then Enter fills it as one undo step and
 * Escape drops it. WorldEdit's {@code //set} over a selection, as a tool.
 *
 * <pre>{@code
 * editor.tool().set(new BoxFillTool(brush));
 * }</pre>
 *
 * <ul>
 *   <li>Each corner is the cell beside the face pointed at, or the ground cell where nothing is.</li>
 *   <li>At most {@link #MAX_BLOCKS} blocks: Enter on a larger box fills nothing.</li>
 * </ul>
 */
public final class BoxFillTool implements SceneTool {

    /** The most blocks one fill sets. */
    public static final int MAX_BLOCKS = 1 << 16;

    private final Property<CgBlockState> brush;
    @Nullable
    private CgBlockPos from, to;

    public BoxFillTool(Property<CgBlockState> brush) {
        this.brush = brush;
    }

    @Override
    public boolean hasAccept() {
        return true;
    }

    @Override
    public void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (from != null && to != null) show(ctx);
        else {
            CgBlockPos at = Cells.placing(ctx, hit);
            if (at != null) ctx.preview().box(cell(at, at));
        }
    }

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (ctx.button() != CgMouseCodes.LEFT_BUTTON) return false;
        CgBlockPos at = Cells.placing(ctx, hit);
        if (at == null) return false;
        from = to = at;
        show(ctx);
        return true;
    }

    @Override
    public void drag(SceneToolContext ctx, @Nullable SceneHit hit) {
        CgBlockPos at = Cells.placing(ctx, hit);
        if (at != null) to = at;
        show(ctx);
    }

    @Override
    public void release(SceneToolContext ctx, @Nullable SceneHit hit) {
        show(ctx);
    }

    @Override
    public void end(SceneToolContext ctx, End how) {
        CgBlockPos a = from, b = to;
        from = to = null;
        if (how != End.ACCEPTED || a == null || b == null) return;
        int x0 = Math.min(a.x(), b.x()), y0 = Math.min(a.y(), b.y()), z0 = Math.min(a.z(), b.z());
        int x1 = Math.max(a.x(), b.x()), y1 = Math.max(a.y(), b.y()), z1 = Math.max(a.z(), b.z());
        long count = (long) (x1 - x0 + 1) * (y1 - y0 + 1) * (z1 - z0 + 1);
        if (count > MAX_BLOCKS) return;
        CgBlockState state = brush.get();
        ctx.edit("Fill " + count + " " + state.block(), () -> {
            for (int x = x0; x <= x1; x++) {
                for (int y = y0; y <= y1; y++) {
                    for (int z = z0; z <= z1; z++) ctx.setBlock(new CgBlockPos(x, y, z), state);
                }
            }
        });
    }

    private void show(SceneToolContext ctx) {
        if (from != null && to != null) ctx.preview().box(cell(from, to));
    }

    private static CgAABB cell(CgBlockPos a, CgBlockPos b) {
        return CgAABB.of(Math.min(a.x(), b.x()), Math.min(a.y(), b.y()), Math.min(a.z(), b.z()),
                Math.max(a.x(), b.x()) + 1, Math.max(a.y(), b.y()) + 1, Math.max(a.z(), b.z()) + 1);
    }
}
