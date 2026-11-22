package com.crystalgui.widget.scene.tool;

import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgui.widget.scene.SceneHit;
import com.crystalgui.widget.scene.SceneSelection;

/**
 * Selects as Blender's select tool does: a click selects what it is on, Shift adds or removes it, a click on nothing
 * clears, and a drag from nothing draws a box that selects the components in it. Escape clears.
 *
 * <pre>{@code
 * editor.tool().set(new SelectTool());
 * editor.selection().changed.connect(() -> inspector.show(editor.selection().components()));
 * }</pre>
 *
 * <ul>
 *   <li>Blocks are selected by clicking: a box selects components only, as Blender's leaves what it cannot see.</li>
 *   <li>A box shorter than a few pixels is a click.</li>
 * </ul>
 */
public final class SelectTool implements SceneTool {

    /** How far, in the view's units, a press moves before it is a box. */
    private static final float BOX_AFTER = 4f;

    private float startX, startY;
    private boolean boxing;
    @Nullable
    private SceneHit pressed;

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (ctx.button() != CgMouseCodes.LEFT_BUTTON) return false;
        startX = ctx.pointerX();
        startY = ctx.pointerY();
        boxing = false;
        pressed = hit;
        return true;
    }

    @Override
    public void drag(SceneToolContext ctx, @Nullable SceneHit hit) {
        float dx = ctx.pointerX() - startX, dy = ctx.pointerY() - startY;
        if (!boxing && pressed == null && dx * dx + dy * dy > BOX_AFTER * BOX_AFTER) boxing = true;
        if (boxing) ctx.preview().marquee(startX, startY, ctx.pointerX(), ctx.pointerY());
    }

    @Override
    public void release(SceneToolContext ctx, @Nullable SceneHit hit) {
        SceneSelection selection = ctx.selection();
        boolean adding = CgModifiers.hasShift(ctx.modifiers());
        if (boxing) {
            boxing = false;
            ctx.componentsIn(startX, startY, ctx.pointerX(), ctx.pointerY(), inside -> {
                if (!adding) selection.clear();
                for (CgPrimitiveComponent<?> c : inside) selection.add(c);
            });
            return;
        }
        SceneHit h = pressed;
        pressed = null;
        if (h instanceof SceneHit.Component c) {
            if (adding) selection.toggle(c.component());
            else selection.set(c.component());
        } else if (h instanceof SceneHit.Block b) {
            if (adding) selection.toggle(b.pos());
            else selection.setBlocks(List.of(b.pos()));
        } else if (!adding) {
            selection.clear();
        }
    }

    @Override
    public boolean key(SceneToolContext ctx, int key, int modifiers) {
        if (key != CgKeyCodes.KEY_ESCAPE || ctx.selection().isEmpty()) return false;
        ctx.selection().clear();
        return true;
    }

    @Override
    public void end(SceneToolContext ctx, End how) {
        boxing = false;
        pressed = null;
    }
}
