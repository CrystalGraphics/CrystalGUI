package com.crystalgui.workbench.projects;

import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.command.Commands;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;

/**
 * One project as a row to press: its icon and name, and a mark such as <em>Open</em>. A right press offers
 * what can be done with it, for a {@link ProjectWindows} above the row.
 */
final class ProjectRow extends Button implements DataProvider {

    static final String CLASS = "project-row";

    static final MenuId MENU = MenuId.of("project/row");

    static final DataKey<FsMessages.ProjectEntry> ENTRY =
            DataKey.create("projects.entry", FsMessages.ProjectEntry.class);

    private final FsMessages.ProjectEntry entry;

    ProjectRow(WorkspaceClient workspace, FsMessages.ProjectEntry entry, String mark) {
        super("");
        this.entry = entry;
        addClass(CLASS);
        append(ProjectIcon.of(workspace, entry));
        UIText name = new UIText(entry.displayName());
        name.addClass("project-name");
        append(name);
        if (!mark.isEmpty()) {
            UIText marked = new UIText(mark);
            marked.addClass("project-mark");
            append(marked);
        }
        ContextMenu.attach(this, Commands.process(), pressed -> ContextMenu.of(MENU));
    }

    @Override
    public Object getData(DataKey<?> key) {
        return key == ENTRY ? entry : null;
    }
}
