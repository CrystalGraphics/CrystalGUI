package com.crystalgui.language.run.view;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.workbench.view.ViewContainerRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.decoration.FileDecorations;

import javax.annotation.Nullable;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The dot on the Run panel's button while any script is running, as IntelliJ's, and the one on each such script's icon
 * ({@link RunningFiles}).
 *
 * <pre>{@code
 * RunIndicators.install(workbench, sessions);
 * }</pre>
 *
 * <p>{@link RunSessions#onDidChange} fires on a script's own thread, so it is painted later, on the
 * workbench's, once for all the changes made meanwhile.</p>
 */
public final class RunIndicators {

    /** On the stripe button's badge while anything is live. @see #install */
    public static final String RUNNING_BADGE_STATE = "running";

    private final WorkbenchContext workbench;
    private final RunSessions sessions;
    private final ViewContainerRegistry containers;
    private final FileDecorations files;
    private final AtomicBoolean scheduled = new AtomicBoolean();

    @Nullable private Connection watch;
    @Nullable private Disposable marks;

    private RunIndicators(WorkbenchContext workbench, RunSessions sessions) {
        this.workbench = workbench;
        this.sessions = sessions;
        this.containers = workbench.toolWindowManager().viewContainers();
        this.files = workbench.decorations();
    }

    /** Starts marking, with what is running already. */
    public static RunIndicators install(WorkbenchContext workbench, RunSessions sessions) {
        RunIndicators indicators = new RunIndicators(workbench, sessions);
        indicators.marks = workbench.decorations().addProvider(new RunningFiles(sessions));
        indicators.watch = sessions.onDidChange.connect(script -> indicators.schedule());
        indicators.apply();
        return indicators;
    }

    /** Stops marking and clears the badge. */
    public void dispose() {
        if (watch != null) {
            watch.disconnect();
            watch = null;
        }
        if (marks != null) marks.dispose();
        containers.setBadge(RunPanels.RUN_TYPE, null);
    }

    private void schedule() {
        // THE WORKBENCH'S OWN THREAD, never the one that says so: a script's, or the desktop's as a window closes
        UIDocument document = workbench.document();
        if (document == null || !scheduled.compareAndSet(false, true)) return;
        document.execute(() -> {
            scheduled.set(false);
            apply();
        });
    }

    private void apply() {
        paint(!sessions.active().isEmpty());
    }

    private void paint(boolean anyActive) {
        containers.setBadge(RunPanels.RUN_TYPE,
                anyActive ? ViewContainerRegistry.DOT : null, RUNNING_BADGE_STATE);
        // What shows a file asks for its marks only when it draws the file again
        files.invalidate();
    }
}
