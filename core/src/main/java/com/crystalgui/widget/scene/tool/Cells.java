package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgui.widget.scene.SceneHit;

/** The cell a block tool works on: beside the face pointed at, or on the ground (y 0) where nothing is. */
final class Cells {

    private Cells() {
    }

    /**
     * Where a block placed now goes: against the face met, a block's or a component's, or the ground cell under the
     * pointer; null for none.
     */
    @Nullable
    static CgBlockPos placing(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (hit instanceof SceneHit.Block b) return b.beside();
        if (hit instanceof SceneHit.Component c && c.beside() != null) return c.beside();
        return ground(ctx);
    }

    /** The cell of the ground plane (y 0) under the pointer, as an empty editor's grid; null where the ray misses it. */
    @Nullable
    static CgBlockPos ground(SceneToolContext ctx) {
        Vector3f o = new Vector3f(), d = new Vector3f();
        ctx.ray(o, d);
        if (Math.abs(d.y) < 1e-6f) return null;
        float t = -o.y / d.y;
        if (t <= 0f) return null;
        return new CgBlockPos((int) Math.floor(o.x + d.x * t), 0, (int) Math.floor(o.z + d.z * t));
    }
}
