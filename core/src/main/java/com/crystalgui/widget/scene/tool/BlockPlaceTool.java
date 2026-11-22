package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.property.Property;
import com.crystalgui.widget.scene.SceneHit;

/**
 * Places the brush's block against the face pointed at, or on the ground where nothing is: a ghost of it shows where it
 * would go. Each click is one undo step.
 *
 * <pre>{@code
 * Property<CgBlockState> brush = Property.of(CgBlockState.parse("minecraft:oak_planks"));
 * editor.tool().set(new BlockPlaceTool(brush));
 * palette.onPicked.connect(brush::set);                 // the brush changes; the tool follows
 * }</pre>
 */
public final class BlockPlaceTool implements SceneTool {

    private final Property<CgBlockState> brush;

    public BlockPlaceTool(Property<CgBlockState> brush) {
        this.brush = brush;
    }

    public Property<CgBlockState> brush() {
        return brush;
    }

    @Override
    public void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
        CgBlockPos at = Cells.placing(ctx, hit);
        if (at != null) ctx.preview().ghost(at, brush.get());
    }

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (ctx.button() != CgMouseCodes.LEFT_BUTTON) return false;
        CgBlockPos at = Cells.placing(ctx, hit);
        if (at == null) return false;
        CgBlockState state = brush.get();
        ctx.edit("Place " + state.block(), () -> ctx.setBlock(at, state));
        return true;
    }
}
