package com.crystalgui.workbench.projects;

import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.command.Commands;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.ui.dom.UIElement;

/**
 * One project as a row to press: its icon, name and folder, and a mark such as <em>Open</em>. A right press offers
 * what can be done with it, for a {@link ProjectWindows} above the row.
 */
final class ProjectRow extends Button implements DataProvider {

    static final String CLASS = "project-row";

    static final MenuId MENU = MenuId.of("project/row");

    static final DataKey<FsMessages.ProjectEntry> ENTRY =
            DataKey.create("projects.entry", FsMessages.ProjectEntry.class);

    private final FsMessages.ProjectEntry entry;

    ProjectRow(FsMessages.ProjectEntry entry, String mark) {
        super("");
        this.entry = entry;
        addClass(CLASS);
        append(new ProjectIcon(entry.displayName(), entry.color()));
        UIElement who = new UIElement();
        who.addClass("project-who");
        UIText name = new UIText(entry.displayName());
        name.addClass("project-name");
        UIText where = new UIText("crystalgui/projects/" + entry.id());
        where.addClass("project-where");
        who.append(name);
        who.append(where);
        append(who);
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
