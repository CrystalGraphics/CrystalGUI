package com.crystalgui.language.run.view;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.workbench.view.ViewContainerRegistry;
import com.crystalgui.workbench.WorkbenchContext;

import javax.annotation.Nullable;

/**
 * The dot on the Run panel's button while any script is running, as IntelliJ's. Which script it is, the title bar's run
 * section says.
 *
 * <pre>{@code
 * RunIndicators.install(workbench, sessions);
 * }</pre>
 *
 * <p>{@link RunSessions#onDidChange} fires on a script's own thread, so it only schedules: the badge is painted in
 * {@link JobScheduler#drain()}, once for all the changes of a frame.</p>
 */
public final class RunIndicators {

    /** On the stripe button's badge while anything is live. @see #install */
    public static final String RUNNING_BADGE_STATE = "running";

    private final RunSessions sessions;
    private final ViewContainerRegistry containers;
    private final CgJobKey key = CgJobKey.of(RunIndicators.class, "run-indicators");

    @Nullable private Connection watch;

    private RunIndicators(RunSessions sessions, ViewContainerRegistry containers) {
        this.sessions = sessions;
        this.containers = containers;
    }

    /** Starts marking, with what is running already. */
    public static RunIndicators install(WorkbenchContext workbench, RunSessions sessions) {
        RunIndicators indicators = new RunIndicators(sessions, workbench.toolWindowManager().viewContainers());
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
        containers.setBadge(RunPanels.RUN_TYPE, null);
    }

    private void schedule() {
        JobScheduler.shared()
                // NOTHING OFF-THREAD TO DO. The work function exists because that is the shape of a job;
                // the answer is read here rather than in onDone only so that a transition which has since
                // been superseded still reports the state at the moment it was asked, which is what the
                // keyed replacement is entitled to assume.
                .<Boolean>job(key, CgJobLane.LATENCY, context -> !sessions.active().isEmpty())
                .onDone(this::paint)
                .submit();
    }

    private void apply() {
        paint(!sessions.active().isEmpty());
    }

    private void paint(boolean anyActive) {
        containers.setBadge(RunPanels.RUN_TYPE,
                anyActive ? ViewContainerRegistry.DOT : null, RUNNING_BADGE_STATE);
    }
}
