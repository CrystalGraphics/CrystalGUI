package com.crystalgui.workbench.projects;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.fs.protocol.FsMessages;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** File ▸ New Project and Close Project, and what a project's row offers on a right press. */
public final class ProjectCommands {

    public static final String NEW = "project.new";
    public static final String OPEN_FOLDER = "project.openFolder";
    public static final String RENAME = "project.rename";
    public static final String CLOSE = "project.close";
    public static final String ROW_OPEN_NEW_WINDOW = "project.row.openInNewWindow";
    public static final String ROW_RENAME = "project.row.rename";
    public static final String ROW_DELETE = "project.row.delete";

    private ProjectCommands() {
    }

    /** Registers them; each resolves its window from where it was asked. */
    public static void register() {
        Commands.process().contribute(ProjectCommands.class, ProjectCommands::declare);
    }

    private static void declare(Commands registry) {
        registry.register(Command.of(NEW, "New Project\u2026")
                .menu(MenuId.MAIN_FILE, "1_project", 10)
                .run(context -> windows(context).create())
                .enabledWhen(context -> windows(context) != null));
        registry.register(Command.of(OPEN_FOLDER, "Open Folder\u2026")
                .menu(MenuId.MAIN_FILE, "2_open", 30)
                .run(context -> windows(context).openFolder())
                .enabledWhen(context -> windows(context) != null && windows(context).canOpenFolder()));
        registry.register(Command.of(RENAME, "Rename Project\u2026")
                .menu(MenuId.MAIN_FILE, "1_project", 20)
                .run(context -> own(context, windows(context)::rename))
                .enabledWhen(context -> windows(context) != null && windows(context).project() != null));
        registry.register(Command.of(CLOSE, "Close Project")
                .menu(MenuId.MAIN_FILE, "1_project", 30)
                .run(context -> windows(context).closeProject())
                .enabledWhen(context -> windows(context) != null && windows(context).project() != null));

        row(registry, ROW_OPEN_NEW_WINDOW, "Open in New Window", "1_open",
                (projects, entry) -> projects.openInNewWindow(entry.id()));
        row(registry, ROW_RENAME, "Rename\u2026", "2_change", ProjectWindows::rename);
        row(registry, ROW_DELETE, "Delete\u2026", "2_change", ProjectWindows::delete);
    }

    private static void row(Commands registry, String id, String label, String group,
                            BiConsumer<ProjectWindows, FsMessages.ProjectEntry> run) {
        registry.register(Command.of(id, label)
                .menu(ProjectRow.MENU, group, id.equals(ROW_DELETE) ? 20 : 10)
                .run(context -> run.accept(windows(context), context.data().get(ProjectRow.ENTRY)))
                .enabledWhen(context -> windows(context) != null && context.data().get(ProjectRow.ENTRY) != null));
    }

    private static ProjectWindows windows(CommandContext context) {
        return context.data().get(ProjectWindows.KEY);
    }

    /** Runs {@code with} on the window's own project, listed first for its name. */
    private static void own(CommandContext context, Consumer<FsMessages.ProjectEntry> with) {
        ProjectWindows projects = windows(context);
        projects.list(entries -> entries.stream()
                .filter(entry -> entry.id().equals(projects.project()))
                .findFirst().ifPresent(with));
    }
}
