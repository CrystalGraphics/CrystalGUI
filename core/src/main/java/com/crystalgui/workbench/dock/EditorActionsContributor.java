package com.crystalgui.workbench.dock;

import com.crystalgui.widget.composite.ActionButton;

import java.util.List;

/**
 * A tab's content that puts buttons at the end of the tab strip while it is in front, before the {@code ⋮}.
 *
 * <pre>{@code
 * final class MapView extends UIElement implements EditorActionsContributor {
 *     private final List<ActionButton> buttons = List.of(ActionButton.command("map.recentre").context(this));
 *
 *     public List<ActionButton> editorActions() { return buttons; }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>The element itself, or one inside it, is what implements this: the strip finds it wherever it is.</li>
 *   <li>Build the buttons once and hand back the same ones, each with its {@code context}: the strip is outside the content.</li>
 * </ul>
 */
public interface EditorActionsContributor {

    /** The buttons, left to right. */
    List<ActionButton> editorActions();
}
