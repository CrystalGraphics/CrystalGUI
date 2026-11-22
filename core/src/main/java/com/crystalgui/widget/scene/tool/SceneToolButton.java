package com.crystalgui.widget.scene.tool;

import java.util.Locale;

import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.scene.SceneView;

/**
 * A toolbar button that makes its tool the view's active one, {@code :checked} while it is: Blender's and Blockbench's
 * tool shelf. A button in every other way, so it takes the theme's button look.
 *
 * <pre>{@code
 * toolbar.append(
 *         SceneToolButton.of(editor, new SelectTool(), "select"),
 *         SceneToolButton.of(editor, new TransformTool(), "move"),
 *         SceneToolButton.of(editor, new BlockPlaceTool(brush), "place"));
 * }</pre>
 *
 * <pre>{@code
 * button.scene-tool:checked { background-color: #3A6EA5FF; }
 * button.tool-place { background-image: url("mymod:textures/gui/place.png"); }
 * }</pre>
 *
 * <ul>
 *   <li>{@code name} is its label and its class, {@code tool-<name>}: a sheet may give it an icon instead.</li>
 *   <li>Pressed while its tool is active, it takes the tool away: presses then reach {@code onPick} alone.</li>
 * </ul>
 */
public class SceneToolButton extends Button {

    /** The class every tool button carries. */
    public static final String CLASS = "scene-tool";

    private final SceneView view;
    private final SceneTool tool;

    protected SceneToolButton(SceneView view, SceneTool tool, String name) {
        super(name);
        this.view = view;
        this.tool = tool;
        addClass(CLASS);
        addClass("tool-" + name.toLowerCase(Locale.ROOT));
        onPressed.connect(() -> view.tool().set(view.tool().get() == tool ? null : tool));
        whileConnected(() -> view.tool().changed.connect((was, now) -> invalidateStyleMatch()));
    }

    public static SceneToolButton of(SceneView view, SceneTool tool, String name) {
        return new SceneToolButton(view, tool, name);
    }

    public SceneTool tool() {
        return tool;
    }

    @Override
    public boolean isChecked() {
        return view.tool().get() == tool;
    }
}
