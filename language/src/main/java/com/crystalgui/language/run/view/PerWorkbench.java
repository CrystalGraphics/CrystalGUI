package com.crystalgui.language.run.view;

import com.crystalgui.core.command.CommandContext;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.WorkbenchContext;
import javax.annotation.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What each open workbench holds for commands that are registered once for all of them. A command registry is the
 * process's, so a handler that captured one workbench would act on it from every window, on another window's thread.
 *
 * <pre>{@code
 * private static final PerWorkbench<Deploys> LIVE = new PerWorkbench<>();
 *
 * LIVE.put(workbench, new Deploys(workbench));       // as it opens; remove(workbench) as it closes
 * registry.contribute(Deploys.class, scope -> scope.register(Command.of("mymod.deploy", "Deploy")
 *         .enabledWhen(context -> LIVE.at(context) != null)
 *         .run(context -> {
 *             Deploys here = LIVE.at(context);        // the one the command was invoked in
 *             if (here != null) here.deploy();
 *         })));
 * }</pre>
 */
final class PerWorkbench<T> {

    private final Map<WorkbenchContext, T> held = new ConcurrentHashMap<>();

    void put(WorkbenchContext workbench, T value) {
        held.put(workbench, value);
    }

    void remove(WorkbenchContext workbench) {
        held.remove(workbench);
    }

    /** The one of the workbench {@code context} is in, else of the document running; null where there is none. */
    @Nullable
    T at(CommandContext context) {
        Workbench workbench = context.data().get(Workbench.WORKBENCH);
        if (workbench != null) return held.get(workbench);
        UIDocument running = UIDocument.current();
        for (Map.Entry<WorkbenchContext, T> each : held.entrySet()) {
            if (each.getKey() instanceof Workbench other && other.document() == running) return each.getValue();
        }
        return null;
    }
}
