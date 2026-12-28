package com.crystalgui.workbench.projects;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.app.WorkbenchApplication;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * An editor with no project open. Choosing one launches the same kind over it and closes this.
 *
 * <pre>{@code
 * .launch(context -> WorkbenchApplication.projectOf(context.launchedWith()) == null
 *         ? new WelcomeApplication(context)
 *         : WorkbenchApplication.of(context).start())
 * }</pre>
 *
 * <p>Its kind must be {@link com.crystalgui.application.ApplicationKind.Builder#windowPerResource()} and need a
 * {@link WorkspaceClient}.</p>
 */
public final class WelcomeApplication implements Application {

    private final AppContext context;
    private final WorkspaceClient workspace;
    private final WelcomeView view;
    private final Connection listening;
    private List<FsMessages.ProjectEntry> entries = List.of();

    public WelcomeApplication(AppContext context) {
        this.context = context;
        this.workspace = context.service(WorkspaceClient.class);
        this.view = new WelcomeView(this::openProject, this::newProject);
        this.listening = workspace.onDidChangeProjects().connect(this::refresh);
        refresh();
    }

    @Override
    public UIElement content() {
        return view;
    }

    @Override
    public boolean claims(Resource resource) {
        return !resource.isProject();
    }

    @Override
    public void shown() {
        list();
    }

    private void refresh() {
        workspace.projects().then(listed -> {
            entries = listed;
            list();
        });
    }

    private void list() {
        List<String> recent = new RecentProjects(context.runtime()
                .workspaceStore(WorkbenchApplication.identityFor(workspace))).ids();
        List<FsMessages.ProjectEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.<FsMessages.ProjectEntry>comparingInt(entry -> {
            int at = recent.indexOf(entry.id());
            return at < 0 ? recent.size() : at;
        }).thenComparing(FsMessages.ProjectEntry::displayName, String.CASE_INSENSITIVE_ORDER));
        view.show(sorted, this::isOpen);
    }

    private boolean isOpen(String id) {
        Resource root = Resource.of(CgPath.ofProject(id));
        for (Application running : context.runtime().applications().running(context.kind())) {
            if (running != this && running.claims(root)) return true;
        }
        return false;
    }

    private void openProject(String id) {
        context.runtime().host().execute(() -> {
            ApplicationRegistry applications = context.runtime().applications();
            Application opened = applications.launch(context.kind(), workspace,
                    List.of(Resource.of(CgPath.ofProject(id))));
            if (opened != null && opened != this) context.close();
        });
    }

    private void newProject() {
        List<String> taken = new ArrayList<>();
        for (FsMessages.ProjectEntry entry : entries) taken.add(entry.id());
        NewProjectDialog.open(view, workspace, taken, this::openProject);
    }

    @Override
    public void dispose() {
        listening.disconnect();
    }
}
