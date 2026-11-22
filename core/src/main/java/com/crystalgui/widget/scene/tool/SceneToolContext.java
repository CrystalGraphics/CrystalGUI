package com.crystalgui.widget.scene.tool;

import java.util.List;
import java.util.function.Consumer;

import org.joml.Quaternionfc;
import org.joml.Vector3f;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.mc.render.world.CgPocketLevel;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgui.widget.scene.SceneCamera;
import com.crystalgui.widget.scene.SceneSelection;
import com.crystalgui.widget.scene.SceneView;

/**
 * What a {@link SceneTool} works with: the view's level, scene, selection and camera, where the pointer is, its
 * previews, and edits that become undo steps. Unreal's {@code UInteractiveToolManager} and {@code IToolsContextQueriesAPI}
 * in one.
 *
 * <pre>{@code
 * ctx.edit("Fill", () -> {                                 // one undo step, whatever it changes
 *     for (CgBlockPos p : box) ctx.setBlock(p, brush.get());
 * });
 * ctx.edit("Move", () -> ctx.transform(cube, x, y, z, rotation, 1f, 1f, 1f));
 *
 * Vector3f origin = new Vector3f(), dir = new Vector3f();
 * ctx.ray(origin, dir);                                    // through the pointer, for a gizmo's plane
 * }</pre>
 *
 * <ul>
 *   <li>Change the level and the scene through {@link #setBlock} and {@link #transform} inside {@link #edit}: each
 *       records what it replaced, so the step undoes. A change made around them is not undone.</li>
 *   <li>Without an undo stack ({@code view.editedIn(null)}) edits apply and nothing is kept.</li>
 * </ul>
 */
public interface SceneToolContext {

    SceneView view();

    /** The view's level; it throws, with the reason, where pocket levels cannot exist. */
    CgPocketLevel level();

    CgScene scene();

    SceneSelection selection();

    SceneCamera camera();

    /** What the tool shows this moment: ghost blocks, boxes, lines. Cleared before each call to the tool. */
    ScenePreview preview();

    /** The pointer, in the view's units from its top left. */
    float pointerX();

    float pointerY();

    /** The view's size in its units. */
    float width();

    float height();

    /** The button pressed ({@code CgMouseCodes}); -1 in a hover. */
    int button();

    /** The modifiers held now ({@code CgModifiers}). */
    int modifiers();

    /** The ray through the pointer: origin and unit direction, in the world. */
    void ray(Vector3f origin, Vector3f direction);

    /**
     * The scene's components whose position falls in the rectangle between two corners of the view, in its units:
     * answered on the document's thread a frame later. A box selection's.
     */
    void componentsIn(float x0, float y0, float x1, float y1, Consumer<List<CgPrimitiveComponent<?>>> answer);

    /** Runs {@code change} as one undo step named {@code name}. Nested edits join the outer one. */
    void edit(String name, Runnable change);

    /** {@code state} at {@code pos} in the level; air removes the block. Inside {@link #edit}, recorded. */
    void setBlock(CgBlockPos pos, CgBlockState state);

    /** {@code component} placed, turned and scaled. Inside {@link #edit}, recorded. */
    void transform(CgPrimitiveComponent<?> component, double x, double y, double z, Quaternionfc rotation, float scaleX,
                   float scaleY, float scaleZ);

    /** Ends the active tool as {@code how}; the view begins it again for the next use. */
    void end(SceneTool.End how);
}
