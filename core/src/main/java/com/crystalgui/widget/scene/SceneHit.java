package com.crystalgui.widget.scene;

import java.util.List;
import java.util.Locale;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.mc.level.CgDirection;
import com.crystalgraphics.render.scene.component.CgPrimitiveComponent;
import com.crystalgraphics.shape.bounds.CgAABBc;
import javax.annotation.Nullable;

/**
 * What a pointer is over in a {@link SceneView}: a {@link Block} of its level or a {@link Component} of its scene, the
 * nearer of the two, with the point met and how far from the eye. A press's hit carries its button and modifiers.
 *
 * <pre>{@code
 * editor.onPick.connect(hit -> {                     // a press no tool took
 *     if (hit instanceof SceneHit.Block b) inspector.show(b.state(), b.pos(), b.face());
 *     else if (hit instanceof SceneHit.Component c) inspector.show(c.component());
 * });
 * editor.hovered().changed.connect((was, hit) -> status.setText(hit == null ? "" : hit.describe()));
 * }</pre>
 *
 * <ul>
 *   <li>A block is met by Minecraft's own clip against its outline shape (a stair's step); a component by its world
 *       box, as the view picks. Either names the face met, and {@code beside()} the cell a block placed against it
 *       goes in.</li>
 *   <li>{@link #button} is -1 for a hover.</li>
 * </ul>
 */
public sealed interface SceneHit permits SceneHit.Block, SceneHit.Component {

    /** The point met, in the world. */
    double x();

    double y();

    double z();

    /** From the eye to the point met, in blocks. */
    double distance();

    /** The pressed button ({@code CgMouseCodes}); -1 for a hover. */
    int button();

    /** The modifiers held ({@code CgModifiers}). */
    int modifiers();

    /** One line for a status bar: the block and where, or the component. */
    String describe();

    /** This hit as a press of {@code button} with {@code modifiers}. */
    SceneHit pressed(int button, int modifiers);

    /** A block of the view's level, the face met, and its outline as the crosshair draws it. */
    record Block(CgBlockPos pos, CgDirection face, CgBlockState state, List<CgAABBc> outline, double x, double y,
                 double z, double distance, int button, int modifiers) implements SceneHit {
        public Block {
            outline = List.copyOf(outline);
        }

        /** The cell beside the face met: where a block placed against it goes. */
        public CgBlockPos beside() {
            return pos.relative(face);
        }

        @Override
        public String describe() {
            return state + " at " + pos.x() + ", " + pos.y() + ", " + pos.z() + " (" + face.name().toLowerCase(Locale.ROOT) + ")";
        }

        @Override
        public Block pressed(int button, int modifiers) {
            return new Block(pos, face, state, outline, x, y, z, distance, button, modifiers);
        }
    }

    /**
     * A component of the view's scene: a mesh, a light, an entity, an item. {@code face} is the side of its world box the
     * ray entered; null where it has no box or the eye is inside it.
     */
    record Component(CgPrimitiveComponent<?> component, @Nullable CgDirection face, double x, double y, double z,
                     double distance, int button, int modifiers) implements SceneHit {
        /** The cell just past the face met, as a block's {@link Block#beside}; null with no face. */
        @Nullable
        public CgBlockPos beside() {
            if (face == null) return null;
            // A hair out along the face, so a face on a cell's edge names the cell past it
            double e = 1e-4;
            return new CgBlockPos((int) Math.floor(x + face.stepX() * e), (int) Math.floor(y + face.stepY() * e),
                    (int) Math.floor(z + face.stepZ() * e));
        }

        @Override
        public String describe() {
            return component.getClass().getSimpleName() + " at " + Math.round(component.x() * 100) / 100.0 + ", "
                    + Math.round(component.y() * 100) / 100.0 + ", " + Math.round(component.z() * 100) / 100.0;
        }

        @Override
        public Component pressed(int button, int modifiers) {
            return new Component(component, face, x, y, z, distance, button, modifiers);
        }
    }
}
