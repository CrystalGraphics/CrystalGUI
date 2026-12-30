package com.crystalgui.workbench.projects;

import com.crystalgui.application.ApplicationRuntime;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.ui.service.UiFileDialog;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowBounds;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Input;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.app.WorkbenchApplication;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The projects as one window deals with them: which there are, and opening, making, renaming, deleting and closing
 * them. The editor and the welcome screen each hold one.
 *
 * <pre>{@code
 * ProjectWindows projects = ProjectWindows.of(context, this, content, "quest-board");
 * projects.open("orrery");          // asks: this window or another
 * projects.openInNewWindow("orrery");
 * projects.closeProject();          // this window becomes the welcome screen
 * }</pre>
 *
 * <ul>
 *   <li>A project already in a window is brought forward, never opened twice.</li>
 *   <li>Unsaved changes stay with their project when a window moves to another.</li>
 * </ul>
 */
public final class ProjectWindows {

    /** The window's own, for commands. */
    public static final DataKey<ProjectWindows> KEY = DataKey.create("projects.windows", ProjectWindows.class);

    /** Where a project opens when this window already shows one. */
    public enum OpenIn {
        ASK, THIS_WINDOW, NEW_WINDOW
    }

    public static final String DIALOG_CLASS = "open-project";

    private final AppContext context;
    private final Application window;
    private final UIElement host;
    private final WorkspaceClient workspace;
    @Nullable
    private final String project;
    private Supplier<OpenIn> preferred = () -> OpenIn.ASK;
    private Consumer<OpenIn> remember = chosen -> {
    };

    private ProjectWindows(AppContext context, Application window, UIElement host, @Nullable String project) {
        this.context = context;
        this.window = window;
        this.host = host;
        this.workspace = context.service(WorkspaceClient.class);
        this.project = project;
    }

    /**
     * @param host    an element of the window, which dialogs are shown from
     * @param project the project the window shows, or null for the welcome screen
     */
    public static ProjectWindows of(AppContext context, Application window, UIElement host, @Nullable String project) {
        return new ProjectWindows(context, window, host, project);
    }

    /** Where the answer to "which window?" is kept. Without it the question is always asked. */
    public ProjectWindows preference(Supplier<OpenIn> preferred, Consumer<OpenIn> remember) {
        this.preferred = preferred;
        this.remember = remember;
        return this;
    }

    WorkspaceClient workspace() {
        return workspace;
    }

    /** The project this window shows, or null. */
    @Nullable
    public String project() {
        return project;
    }

    /** Every project here, the most recently opened first. */
    public void list(Consumer<List<FsMessages.ProjectEntry>> listed) {
        workspace.projects().then(entries -> {
            List<String> recent = recent().ids();
            List<FsMessages.ProjectEntry> sorted = new ArrayList<>(entries);
            sorted.sort(Comparator.<FsMessages.ProjectEntry>comparingInt(entry -> {
                int at = recent.indexOf(entry.id());
                return at < 0 ? recent.size() : at;
            }).thenComparing(FsMessages.ProjectEntry::displayName, String.CASE_INSENSITIVE_ORDER));
            listed.accept(sorted);
        });
    }

    private RecentProjects recent() {
        return new RecentProjects(context.runtime().workspaceStore(WorkbenchApplication.identityFor(workspace)));
    }

    /**
     * The projects that had windows when the client last had one, the front one last: what a kind with a window per
     * project resumes. None before the workspace has greeted.
     *
     * <pre>{@code
     * ApplicationKind.define("mymod:editor").windowPerResource().resumes(ProjectWindows::resumable);
     * }</pre>
     */
    public static CgReply<List<Resource>> resumable(ApplicationRuntime runtime, @Nullable WorkspaceClient workspace) {
        if (workspace == null || !workspace.hasGreeted()) return CgReply.of(List.of());
        List<String> left = new RecentProjects(runtime.workspaceStore(WorkbenchApplication.identityFor(workspace))).toReopen();
        if (left.isEmpty()) return CgReply.of(List.of());
        List<FsMessages.ProjectEntry> heard = workspace.service().projects();
        CgReply<List<FsMessages.ProjectEntry>> listed = heard.isEmpty() ? workspace.projects() : CgReply.of(heard);
        return listed.map(entries -> there(left, entries).stream().map(ProjectWindows::root).toList());
    }

    /** Those of {@code ids} still among {@code entries}. */
    private static List<String> there(List<String> ids, List<FsMessages.ProjectEntry> entries) {
        List<String> there = new ArrayList<>();
        for (String id : ids) {
            if (entries.stream().anyMatch(entry -> entry.id().equals(id))) there.add(id);
        }
        return there;
    }

    /** Opens the projects that had windows when the client last had one, in this window's place. */
    void reopen() {
        list(entries -> {
            List<String> there = there(recent().toReopen(), entries);
            if (there.isEmpty()) return;
            // A turn later: this window may still be being built
            context.runtime().host().post(() -> {
                boolean[] closed = {false};
                for (String id : there) {
                    launch(id).then(opened -> {
                        if (opened == null || closed[0]) return;
                        closed[0] = true;
                        context.runtime().host().close(window);
                    });
                }
            });
        });
    }

    /** Whether some window shows {@code id}. */
    public boolean isOpen(String id) {
        Resource root = root(id);
        for (Application running : context.runtime().applications().running(context.kind())) {
            if (running.claims(root)) return true;
        }
        return false;
    }

    /** As a press on its row: a new window with Ctrl or Shift held, and otherwise as the preference has it. */
    public void open(String id, String name) {
        int held = Input.modifiersNow();
        if (id.equals(project)) return;
        if (project == null) replace(id);
        else if (CgModifiers.hasCtrl(held) || CgModifiers.hasShift(held) || isOpen(id)) openInNewWindow(id);
        else if (preferred.get() == OpenIn.THIS_WINDOW) replace(id);
        else if (preferred.get() == OpenIn.NEW_WINDOW) openInNewWindow(id);
        else ask(id, name);
    }

    /** In a window of its own, or the one already showing it. */
    public void openInNewWindow(String id) {
        context.runtime().host().execute(() -> launch(id));
    }

    /** In this window's place. */
    private void replace(String id) {
        context.runtime().host().execute(() -> {
            // A window showing it already is brought forward, and this one stays
            boolean alreadyOpen = isOpen(id);
            AppWindow from = DesktopApplicationHost.mainOf(window);
            WindowBounds bounds = from == null || project == null ? null : from.bounds(0, 0);
            boolean maximized = bounds != null && from.frame().isMaximized();
            launch(id).then(opened -> {
                if (opened == null || opened == window || alreadyOpen && project != null) return;
                AppWindow to = DesktopApplicationHost.mainOf(opened);
                if (!alreadyOpen && to != null && bounds != null) {
                    if (maximized) to.frame().maximize();
                    else to.moveTo(bounds.left(), bounds.top()).resizeTo(bounds.width(), bounds.height());
                }
                // Switched away from, so it isn't one of those to reopen
                if (project != null) recent().closed(project);
                context.runtime().host().close(window);
            });
        });
    }

    private CgReply<Application> launch(String id) {
        return context.runtime().host().launchBehindLoading(context.runtime().applications(), context.kind(), workspace,
                List.of(root(id)));
    }

    private static Resource root(String id) {
        return Resource.of(CgPath.ofProject(id));
    }

    /** Asks for a new project, then opens it. */
    public void create() {
        list(entries -> NewProjectDialog.open(host, workspace, entries, project != null,
                preferred.get() == OpenIn.THIS_WINDOW, (id, newWindow) -> {
                    workspace.markNew(id);
                    if (project != null && newWindow) openInNewWindow(id);
                    else replace(id);
                }));
    }

    /** Whether {@link #openFolder} can: there is a system dialog, and the server is on this computer. */
    public boolean canOpenFolder() {
        return CgFileDialog.isAvailable() && workspace.onThisComputer();
    }

    /** Asks for a folder with the system's dialog, and opens it as a project. */
    public void openFolder() {
        UiFileDialog.show(CgFileDialog.folder(), chosen -> workspace.openFolder(chosen.get(0).toString())
                .then(entry -> open(entry.id(), entry.displayName()))
                .onError(failure -> Notifications.show(Notification.error("Could not open the folder")
                        .withDetail(failure.detail()))));
    }

    public void rename(FsMessages.ProjectEntry entry) {
        InputDialog.ask(host, "Rename Project", "Name", entry.displayName(),
                typed -> workspace.renameProject(entry.id(), typed.trim()));
    }

    /** Asks first. Every window showing it becomes the welcome screen. */
    public void delete(FsMessages.ProjectEntry entry) {
        String name = "\u201c" + entry.displayName() + "\u201d";
        InputDialog.confirm(host, entry.opened() ? "Remove Folder" : "Delete Project",
                entry.opened() ? "Remove " + name + " from your projects? The folder stays where it is."
                        : "Delete " + name + "?",
                entry.opened() ? "Remove" : "Delete", () -> workspace.deleteProject(entry.id())
                        .onError(failure -> Notifications.show(Notification.error("Delete failed")
                                .withDetail(entry.displayName() + " \u2014 " + failure.detail()))));
    }

    /** This window becomes the welcome screen. */
    public void closeProject() {
        if (project == null) return;
        context.runtime().host().execute(() -> {
            recent().closed(project);
            ApplicationRegistry applications = context.runtime().applications();
            Application welcome = applications.openAnother(context.kind(), workspace);
            if (welcome != null) context.runtime().host().close(window);
        });
    }

    private void ask(String id, String name) {
        UIDocument document = host.document();
        if (document == null) return;
        Dialog dialog = new Dialog("Open Project");
        dialog.addClass(DIALOG_CLASS);
        UIElement content = dialog.getContent();
        content.append(new UIText("Where would you like to open \u201c" + name + "\u201d?"));
        Checkbox keep = new Checkbox("Don't ask again");
        content.append(keep);
        UIElement actions = new UIElement();
        actions.addClass("open-project-actions");
        Button cancel = new Button("Cancel");
        cancel.onPressed.connect(dialog::close);
        Button another = new Button("New Window");
        another.onPressed.connect(() -> {
            dialog.close();
            if (keep.isChecked()) remember.accept(OpenIn.NEW_WINDOW);
            openInNewWindow(id);
        });
        Button here = new Button("This Window");
        here.addClass("open-project-here");
        here.onPressed.connect(() -> {
            dialog.close();
            if (keep.isChecked()) remember.accept(OpenIn.THIS_WINDOW);
            replace(id);
        });
        actions.append(cancel);
        actions.append(another);
        actions.append(here);
        content.append(actions);
        document.addOverlay(dialog, null);
        dialog.removeWhenClosed();
        dialog.showModal();
        document.focus().requestFocus(here);
    }
}
