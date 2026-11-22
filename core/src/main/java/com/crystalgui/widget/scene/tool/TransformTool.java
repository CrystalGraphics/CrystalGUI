package com.crystalgui.widget.scene.tool;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgui.widget.scene.SceneHit;

/**
 * Moves, turns and scales the selected components with a {@link TransformGizmo} on their median point, as Blender's
 * transform tool: G, R and S switch between moving, turning and scaling; a click off the gizmo selects as
 * {@link SelectTool} does. Each drag is one undo step.
 *
 * <pre>{@code
 * editor.tool().set(new TransformTool());
 * editor.selection().set(cube);                         // the gizmo stands on it
 * }</pre>
 *
 * <ul>
 *   <li>Components only: blocks are placed and broken, never moved.</li>
 *   <li>The gizmo's axes are the world's until {@code gizmo().space(Space.LOCAL)}: then the first selected one's.</li>
 * </ul>
 */
public final class TransformTool implements SceneTool {

    private final TransformGizmo gizmo = new TransformGizmo();
    private final SelectTool select = new SelectTool();
    private boolean selecting;

    /** Where each dragged component started, and the pivot it turns and scales about. */
    private record Start(CgPrimitiveComponent<?> component, double x, double y, double z, Quaternionf rotation,
                         float sx, float sy, float sz) {
    }

    private final List<Start> starts = new ArrayList<>();
    private final Vector3f pivot = new Vector3f();

    public TransformGizmo gizmo() {
        return gizmo;
    }

    @Override
    public void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (!place(ctx)) return;
        gizmo.hover(ctx);
        gizmo.draw(ctx);
    }

    @Override
    public boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (place(ctx) && gizmo.grab(ctx)) {
            starts.clear();
            for (CgPrimitiveComponent<?> c : ctx.selection().components()) {
                starts.add(new Start(c, c.x(), c.y(), c.z(), new Quaternionf(c.rotation()), c.scaleX(), c.scaleY(), c.scaleZ()));
            }
            gizmo.draw(ctx);
            selecting = false;
            return true;
        }
        selecting = select.press(ctx, hit);
        return selecting;
    }

    @Override
    public void drag(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (selecting) {
            select.drag(ctx, hit);
            return;
        }
        TransformGizmo.Delta d = gizmo.drag(ctx);
        if (d != null) for (Start s : starts) apply(ctx, s, d);
        gizmo.draw(ctx);
    }

    @Override
    public void release(SceneToolContext ctx, @Nullable SceneHit hit) {
        if (selecting) {
            selecting = false;
            select.release(ctx, hit);
            return;
        }
        TransformGizmo.Delta d = gizmo.drag(ctx);
        gizmo.release();
        if (d == null || starts.isEmpty()) return;
        // Back to where it started, unrecorded; then to where it ends as one step that undoes to the start
        for (Start s : starts) {
            ctx.transform(s.component(), s.x(), s.y(), s.z(), s.rotation(), s.sx(), s.sy(), s.sz());
        }
        String name = switch (d.mode()) {
            case TRANSLATE -> "Move";
            case ROTATE -> "Rotate";
            case SCALE -> "Scale";
        };
        ctx.edit(name, () -> {
            for (Start s : starts) apply(ctx, s, d);
        });
        starts.clear();
        if (place(ctx)) gizmo.draw(ctx);
    }

    @Override
    public boolean key(SceneToolContext ctx, int key, int modifiers) {
        if ((modifiers & (CgModifiers.CTRL | CgModifiers.ALT)) != 0) return select.key(ctx, key, modifiers);
        TransformGizmo.Mode mode = switch (key) {
            case CgKeyCodes.KEY_G -> TransformGizmo.Mode.TRANSLATE;
            case CgKeyCodes.KEY_R -> TransformGizmo.Mode.ROTATE;
            case CgKeyCodes.KEY_S -> TransformGizmo.Mode.SCALE;
            default -> null;
        };
        if (mode == null) return select.key(ctx, key, modifiers);
        gizmo.mode(mode);
        if (place(ctx)) gizmo.draw(ctx);
        return true;
    }

    @Override
    public void end(SceneToolContext ctx, End how) {
        // A drag cut short goes back to where it started
        for (Start s : starts) ctx.transform(s.component(), s.x(), s.y(), s.z(), s.rotation(), s.sx(), s.sy(), s.sz());
        starts.clear();
        gizmo.release();
        select.end(ctx, how);
        selecting = false;
    }

    // The gizmo onto the selection's median point; false with no component selected
    private boolean place(SceneToolContext ctx) {
        List<CgPrimitiveComponent<?>> selected = ctx.selection().components();
        if (selected.isEmpty()) return false;
        if (gizmo.active() >= 0) return true;
        pivot.zero();
        for (CgPrimitiveComponent<?> c : selected) pivot.add((float) c.x(), (float) c.y(), (float) c.z());
        pivot.div(selected.size());
        gizmo.target(pivot.x, pivot.y, pivot.z, selected.get(0).rotation());
        return true;
    }

    private void apply(SceneToolContext ctx, Start s, TransformGizmo.Delta d) {
        switch (d.mode()) {
            case TRANSLATE -> ctx.transform(s.component(), s.x() + d.offset().x, s.y() + d.offset().y, s.z() + d.offset().z,
                    s.rotation(), s.sx(), s.sy(), s.sz());
            case ROTATE -> {
                Quaternionf turn = new Quaternionf().rotateAxis(d.angle(), d.axis());
                Vector3f arm = new Vector3f((float) s.x() - pivot.x, (float) s.y() - pivot.y, (float) s.z() - pivot.z);
                turn.transform(arm);
                ctx.transform(s.component(), pivot.x + arm.x, pivot.y + arm.y, pivot.z + arm.z,
                        new Quaternionf(turn).mul(s.rotation()), s.sx(), s.sy(), s.sz());
            }
            case SCALE -> {
                // Along the axis: the component's own axis nearest it takes the factor, its distance from the pivot too
                Vector3f arm = new Vector3f((float) s.x() - pivot.x, (float) s.y() - pivot.y, (float) s.z() - pivot.z);
                float along = arm.dot(d.axis());
                arm.fma(along * (d.factor() - 1f), d.axis());
                int local = nearestLocalAxis(s.rotation(), d.axis());
                float f = d.factor();
                ctx.transform(s.component(), pivot.x + arm.x, pivot.y + arm.y, pivot.z + arm.z, s.rotation(),
                        s.sx() * (local == 0 ? f : 1f), s.sy() * (local == 1 ? f : 1f), s.sz() * (local == 2 ? f : 1f));
            }
        }
    }

    private static int nearestLocalAxis(Quaternionf rotation, Vector3f axis) {
        int best = 0;
        float most = -1f;
        for (int i = 0; i < 3; i++) {
            Vector3f a = new Vector3f(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0);
            rotation.transform(a);
            float k = Math.abs(a.dot(axis));
            if (k > most) {
                most = k;
                best = i;
            }
        }
        return best;
    }
}
