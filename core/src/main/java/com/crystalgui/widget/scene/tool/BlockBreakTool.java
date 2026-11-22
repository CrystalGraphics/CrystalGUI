package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.shape.bounds.CgAABBc;
import com.crystalgui.widget.scene.SceneHit;

/**
 * Removes the block clicked; the block pointed at is outlined in the sheet's removal colour. Each click is one undo step.
 *
 * <pre>{@code
 * editor.tool().set(new BlockBreakTool());
 * }</pre>
 */
public final class BlockBreakTool implements SceneTool {

    @Override
    public void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (hit instanceof SceneHit.Block b) for (CgAABBc box : b.outline()) ctx.preview().removal(box);
    }

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (ctx.button() != CgMouseCodes.LEFT_BUTTON || !(hit instanceof SceneHit.Block b)) return false;
        ctx.edit("Break " + b.state().block(), () -> ctx.setBlock(b.pos(), CgBlockState.AIR));
        return true;
    }
}
