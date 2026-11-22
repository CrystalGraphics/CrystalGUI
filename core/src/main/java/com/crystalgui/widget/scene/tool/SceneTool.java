package com.crystalgui.widget.scene.tool;

import javax.annotation.Nullable;

import com.crystalgui.widget.scene.SceneHit;

/**
 * What the left button does in a {@link com.crystalgui.widget.scene.SceneView}: select, move, place, break, fill, or a
 * tool of your own. A tool owns its input and its previews while it is active, and ends completed, accepted or
 * cancelled: Unreal's Interactive Tools Framework ({@code UInteractiveTool}: {@code Setup}, {@code Shutdown}).
 *
 * <pre>{@code
 * public final class PaintTool implements SceneTool {
 *     private final Property<CgBlockState> paint;
 *     public PaintTool(Property<CgBlockState> paint) { this.paint = paint; }
 *
 *     public void hover(SceneToolContext ctx, SceneHit hit) {
 *         if (hit instanceof SceneHit.Block b) ctx.preview().ghost(b.pos(), paint.get());   // kept until the next call
 *     }
 *
 *     public boolean press(SceneToolContext ctx, SceneHit hit) {
 *         if (!(hit instanceof SceneHit.Block b)) return false;                             // not taken: onPick fires
 *         ctx.edit("Paint", () -> ctx.setBlock(b.pos(), paint.get()));                    // one undo step
 *         return true;
 *     }
 * }
 * editor.tool().set(new PaintTool(brush));
 * }</pre>
 *
 * <ul>
 *   <li>The navigation takes its drags first: a tool never sees an orbit.</li>
 *   <li>A hit is null where the pointer is over nothing.</li>
 *   <li>Previews are cleared before each call; a tool draws what it shows again in that call.</li>
 *   <li>A tool that previews before it commits answers {@link #hasAccept}: Enter ends it {@link End#ACCEPTED},
 *       Escape {@link End#CANCELLED}, and the view begins it again.</li>
 *   <li>The document's thread; the level's and scene's changes go through {@link SceneToolContext}.</li>
 * </ul>
 */
public interface SceneTool {

    /** How a tool ended. */
    enum End {
        /** Switched away from, its work already done. */
        COMPLETED,
        /** Enter: what it previewed is committed. */
        ACCEPTED,
        /** Escape: what it previewed is dropped. */
        CANCELLED
    }

    /** It became the view's active tool. */
    default void begin(SceneToolContext ctx) {
    }

    /** The pointer moved over {@code hit}, no button down. */
    default void hover(SceneToolContext ctx, @Nullable SceneHit hit) {
    }

    /** A press the navigation did not take; true where the tool took it, so it sees the drag and release. */
    default boolean press(SceneToolContext ctx, @Nullable SceneHit hit) {
        return false;
    }

    /** The pointer moved with the press held; {@code ctx.pointerX()} and {@code pointerY()} say where. */
    default void drag(SceneToolContext ctx, @Nullable SceneHit hit) {
    }

    /** The press ended. */
    default void release(SceneToolContext ctx, @Nullable SceneHit hit) {
    }

    /** A key while the view has focus; true where the tool took it. */
    default boolean key(SceneToolContext ctx, int key, int modifiers) {
        return false;
    }

    /** It stopped being active, or Enter or Escape ended it. */
    default void end(SceneToolContext ctx, End how) {
    }

    /** Whether it previews work that Enter commits and Escape drops. */
    default boolean hasAccept() {
        return false;
    }
}
