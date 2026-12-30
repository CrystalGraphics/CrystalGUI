package com.crystalgui.workbench.projects;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.app.WorkbenchApplication;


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
    private final ProjectWindows projects;
    private final Connection greeting;
    /** Whether this window is the one a start opened, and has yet to reopen anything. */
    private boolean startup;

    public WelcomeApplication(AppContext context) {
        this.context = context;
        this.workspace = context.service(WorkspaceClient.class);
        this.view = new WelcomeView(entry -> projects().open(entry.id(), entry.displayName()),
                () -> projects().create());
        this.projects = ProjectWindows.of(context, this, view, null);
        this.listening = workspace.onDidChangeProjects().connect(this::list);
        ProjectCommands.register();
        view.provide(projects);
        // The first window of its kind is a startup: what was open comes back in its place
        this.startup = context.runtime().applications().running(context.kind()).isEmpty();
        this.greeting = workspace.onDidGreet.connect(hello -> greeted());
        if (workspace.hasGreeted()) greeted();
    }

    /** Not before: the greeting names the workspace whose record says what to reopen. */
    private void greeted() {
        if (startup) {
            startup = false;
            projects.reopen();
        }
        list();
    }

    private ProjectWindows projects() {
        return projects;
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

    private void list() {
        if (workspace.hasGreeted()) projects.list(listed -> view.show(listed, projects::isOpen));
    }

    @Override
    public void dispose() {
        greeting.disconnect();
        listening.disconnect();
    }
}
