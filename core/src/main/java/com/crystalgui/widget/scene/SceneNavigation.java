package com.crystalgui.widget.scene;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.platform.input.CgMouseCodes;

/**
 * How the pointer and keys move a {@link SceneView}'s camera: which drag orbits, pans, dollies or looks, and whether
 * W, A, S and D fly. Four come built in; {@link #builder} makes a map of your own.
 *
 * <pre>{@code
 * editor.navigation().set(SceneNavigation.BLENDER);       // middle drag orbits, Shift pans, Ctrl dollies
 * editor.navigation().set(SceneNavigation.builder()      // your own
 *         .drag(SceneNavigation.Action.ORBIT, CgMouseCodes.RIGHT_BUTTON, CgModifiers.NONE)
 *         .drag(SceneNavigation.Action.PAN, CgMouseCodes.RIGHT_BUTTON, CgModifiers.SHIFT)
 *         .build());
 * }</pre>
 *
 * <table>
 *   <tr><th>Map</th><th>Orbit</th><th>Pan</th><th>Dolly</th><th>From</th></tr>
 *   <tr><td>{@link #ORBIT}</td><td>left drag</td><td>right drag</td><td>wheel</td><td>GuideME, model-viewer</td></tr>
 *   <tr><td>{@link #BLENDER}</td><td>middle drag</td><td>Shift middle</td><td>Ctrl middle, wheel</td><td>Blender</td></tr>
 *   <tr><td>{@link #BLOCKBENCH}</td><td>left drag over nothing</td><td>right drag</td><td>wheel</td><td>Blockbench</td></tr>
 *   <tr><td>{@link #FLY}</td><td>left or right drag looks</td><td>middle drag</td><td>wheel</td><td>Unreal, Unity</td></tr>
 * </table>
 *
 * <ul>
 *   <li>The navigation takes its drags before the active tool, so a tool never sees an orbit.</li>
 *   <li>Every map takes Blender's view keys while the view has focus: numpad 1, 3 and 7 (Ctrl for the opposite side),
 *       5 for orthographic, numpad period frames the selection, Home everything.</li>
 *   <li>{@link #FLY} flies with W, A, S and D (Q and E down and up, Ctrl faster) while the view has focus.</li>
 * </ul>
 */
public final class SceneNavigation {

    /** What a drag does to the camera. */
    public enum Action {
        /** Turns the eye about the target. */
        ORBIT,
        /** Slides the eye and the target across the view. */
        PAN,
        /** Moves the eye toward the target, or away. */
        DOLLY,
        /** Turns the view about the eye. */
        LOOK
    }

    private record Binding(Action action, int button, int modifiers, boolean overNothing) {
    }

    /** The presets by name, as a {@code .cgui} writes them: {@code "navigation": "blender"}. */
    public enum Preset {
        ORBIT, BLENDER, BLOCKBENCH, FLY;

        /** The preset's navigation. */
        public SceneNavigation navigation() {
            return switch (this) {
                case ORBIT -> SceneNavigation.ORBIT;
                case BLENDER -> SceneNavigation.BLENDER;
                case BLOCKBENCH -> SceneNavigation.BLOCKBENCH;
                case FLY -> SceneNavigation.FLY;
            };
        }
    }

    /** A viewer's: left drag orbits, right drag pans, the wheel dollies. What a new view has. */
    public static final SceneNavigation ORBIT = builder()
            .drag(Action.ORBIT, CgMouseCodes.LEFT_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.RIGHT_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.LEFT_BUTTON, CgModifiers.SHIFT)
            .drag(Action.PAN, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.NONE)
            .build();

    /** Blender's: middle drag orbits, Shift middle pans, Ctrl middle dollies; the left button is the tool's. */
    public static final SceneNavigation BLENDER = builder()
            .drag(Action.ORBIT, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.SHIFT)
            .drag(Action.DOLLY, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.CTRL)
            .drag(Action.ORBIT, CgMouseCodes.LEFT_BUTTON, CgModifiers.ALT)
            .build();

    /** Blockbench's: a left drag over nothing orbits, over something it is the tool's; right drag pans. */
    public static final SceneNavigation BLOCKBENCH = builder()
            .dragOverNothing(Action.ORBIT, CgMouseCodes.LEFT_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.RIGHT_BUTTON, CgModifiers.NONE)
            .drag(Action.ORBIT, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.SHIFT)
            .build();

    /** A fly camera's: drags look about, the middle drag pans, W, A, S and D fly. */
    public static final SceneNavigation FLY = builder()
            .drag(Action.LOOK, CgMouseCodes.LEFT_BUTTON, CgModifiers.NONE)
            .drag(Action.LOOK, CgMouseCodes.RIGHT_BUTTON, CgModifiers.NONE)
            .drag(Action.PAN, CgMouseCodes.MIDDLE_BUTTON, CgModifiers.NONE)
            .flies()
            .build();

    private final List<Binding> bindings;
    private final boolean flies;

    private SceneNavigation(List<Binding> bindings, boolean flies) {
        this.bindings = List.copyOf(bindings);
        this.flies = flies;
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * What a press of {@code button} with {@code modifiers} does, given whether it is over nothing (no block, no
     * component); null where it is the tool's.
     */
    @Nullable
    public Action drag(int button, int modifiers, boolean overNothing) {
        int held = modifiers & (CgModifiers.SHIFT | CgModifiers.CTRL | CgModifiers.ALT);
        for (Binding b : bindings) {
            if (b.button == button && b.modifiers == held && (!b.overNothing || overNothing)) return b.action;
        }
        return null;
    }

    /** Whether W, A, S and D fly while the view has focus. */
    public boolean flies() {
        return flies;
    }

    /** Builds a map: the first binding that matches a press wins. */
    public static final class Builder {
        private final List<Binding> bindings = new ArrayList<>();
        private boolean flies;

        /** A drag of {@code button} with exactly {@code modifiers} ({@code CgModifiers}) does {@code action}. */
        public Builder drag(Action action, int button, int modifiers) {
            bindings.add(new Binding(action, button, modifiers, false));
            return this;
        }

        /** As {@link #drag}, only where the press is over nothing: over a block or component it is the tool's. */
        public Builder dragOverNothing(Action action, int button, int modifiers) {
            bindings.add(new Binding(action, button, modifiers, true));
            return this;
        }

        /** W, A, S and D fly while the view has focus. */
        public Builder flies() {
            flies = true;
            return this;
        }

        public SceneNavigation build() {
            return new SceneNavigation(bindings, flies);
        }
    }
}
