package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.shape.bounds.CgAABBc;
import com.crystalgui.core.property.Property;
import com.crystalgui.widget.scene.SceneHit;

/**
 * Takes the clicked block's state into the brush, as vanilla's pick block takes it into the hand. Changes nothing in
 * the level, so it makes no undo step.
 *
 * <pre>{@code
 * editor.tool().set(new BlockPickTool(brush));          // click a block: the place and fill tools now use it
 * }</pre>
 */
public final class BlockPickTool implements SceneTool {

    private final Property<CgBlockState> brush;

    public BlockPickTool(Property<CgBlockState> brush) {
        this.brush = brush;
    }

    @Override
    public void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (hit instanceof SceneHit.Block b) for (CgAABBc box : b.outline()) ctx.preview().box(box);
    }

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (!(hit instanceof SceneHit.Block b)) return false;
        brush.set(b.state());
        return true;
    }
}
