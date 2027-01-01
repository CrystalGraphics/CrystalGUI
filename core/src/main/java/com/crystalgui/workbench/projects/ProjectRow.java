package com.crystalgui.workbench.projects;

import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.widget.composite.BrowseTile;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;

/**
 * One project to press, as a tile or a row: its icon and name, the line under an open one, and as a row where it is.
 * A right press offers what can be done with it, for a {@link ProjectWindows} above it.
 */
final class ProjectRow extends BrowseTile implements DataProvider {

    static final String CLASS = "project-row";
    static final String NAME_CLASS = "project-name";
    static final String MARK_CLASS = "project-mark";

    static final MenuId MENU = MenuId.of("project/row");

    static final DataKey<FsMessages.ProjectEntry> ENTRY =
            DataKey.create("projects.entry", FsMessages.ProjectEntry.class);

    private final FsMessages.ProjectEntry entry;

    ProjectRow(WorkspaceClient workspace, FsMessages.ProjectEntry entry, Shape shape, boolean open) {
        super(shape);
        this.entry = entry;
        addClass(CLASS);
        appendToFace(ProjectIcon.of(workspace, entry));
        setName(entry.displayName());
        nameText().addClass(NAME_CLASS);
        setRunning(open);
        if (shape == Shape.ROW) {
            // Empty for a project on another computer
            if (!entry.folder().isEmpty()) setDetail(entry.folder());
            if (open) {
                UIText marked = new UIText("Open");
                marked.addClass(MARK_CLASS);
                marked.setHitTest(false);
                append(marked);
            }
        }
        ContextMenu.attach(this, Commands.process(), pressed -> ContextMenu.of(MENU));
    }

    FsMessages.ProjectEntry entry() {
        return entry;
    }

    @Override
    public Object getData(DataKey<?> key) {
        return key == ENTRY ? entry : null;
    }
}
