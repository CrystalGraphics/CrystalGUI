package com.crystalgui.workbench.projects;

import com.crystalgui.core.command.Commands;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.workbench.chrome.menu.MenuBarView;

import java.util.List;

/**
 * The menu the title bar's project widget opens: <em>New Project…</em>, then the projects in windows and the others.
 * A right press on one offers what can be done with it.
 *
 * <pre>{@code
 * ProjectsPopup.show(widget, projects);
 * }</pre>
 */
public final class ProjectsPopup extends Menu {

    public static final String CLASS = "projects-popup";

    private final ProjectWindows projects;

    private ProjectsPopup(ProjectWindows projects) {
        this.projects = projects;
        addClass(CLASS);
        MenuItem create = addItem("New Project\u2026").setIcon("crystalgui:actions/add", null);
        create.onPressed.connect(projects::create);
        if (projects.canOpenFolder()) {
            addItem("Open Folder\u2026").setIcon("crystalgui:files/folder", null).onPressed.connect(projects::openFolder);
        }
        removeWhenHidden();
    }

    /** Under {@code anchor}, once the project list has been answered. {@code anchor} is {@code :state(open)} while it shows. */
    public static ProjectsPopup show(UIElement anchor, ProjectWindows projects) {
        ProjectsPopup menu = new ProjectsPopup(projects);
        projects.list(entries -> {
            if (anchor.document() == null) return;
            menu.group("Open Projects", entries.stream().filter(entry -> projects.isOpen(entry.id())).toList());
            menu.group("Recent Projects", entries.stream().filter(entry -> !projects.isOpen(entry.id())).toList());
            // Whole before it shows, or it grows while it fades in
            menu.showFor(anchor, anchor);
            anchor.setState(MenuBarView.OPEN_STATE, true);
            menu.onClosed.connect(() -> anchor.setState(MenuBarView.OPEN_STATE, false));
        });
        return menu;
    }

    private void group(String heading, List<FsMessages.ProjectEntry> entries) {
        if (entries.isEmpty()) return;
        addSeparator();
        addHeading(heading);
        for (FsMessages.ProjectEntry entry : entries) {
            Item item = new Item(entry, ProjectIcon.of(projects.workspace(), entry));
            item.onPressed.connect(() -> projects.open(entry.id(), entry.displayName()));
            addItem(item);
        }
    }

    private static final class Item extends MenuItem implements DataProvider {

        private final FsMessages.ProjectEntry entry;

        Item(FsMessages.ProjectEntry entry, ProjectIcon icon) {
            // The label is what a typed letter finds; the icon is appended, and the sheet puts it first
            super(entry.displayName());
            this.entry = entry;
            addClass("project-item");
            setPreIcon(null);
            append(icon);
            ContextMenu.attach(this, Commands.process(), pressed -> ContextMenu.of(ProjectRow.MENU));
        }

        @Override
        public Object getData(DataKey<?> key) {
            return key == ProjectRow.ENTRY ? entry : null;
        }
    }
}
