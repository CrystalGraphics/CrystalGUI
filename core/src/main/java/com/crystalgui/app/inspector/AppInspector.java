package com.crystalgui.app.inspector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;

/**
 * The application inspector: every running application of this client, its replicas as a tree (each field's value,
 * how many properties read it), what each asked of the server and what was refused, and the bytes a second its state
 * costs. Opened from the launcher; it reads counters every replica keeps anyway, and keeps recent requests only while
 * it is open.
 *
 * <pre>{@code
 * List<AppInspector.App> now = AppInspector.snapshot(runtime, previous, 1f);   // what the view shows, once a second
 * }</pre>
 */
public final class AppInspector {

    /** Its application's id. */
    public static final String ID = "crystalgui:app-inspector";

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Application Inspector")
            .icon("crystalgui:apps/app-inspector").pinnedToStart("Tools")
            .keywords("inspector", "applications", "state", "network", "replica")
            .window(w -> w.size(520, 420)).content(InspectorView::new).build();

    private AppInspector() {
    }

    /** One application as the inspector shows it. */
    public record App(String kind, List<State> states) {
    }

    /** One replica, and the bytes a second its object cost since the last snapshot. */
    public record State(Replica.Inspection now, long bytesPerSecond) {
    }

    /**
     * Every running application of {@code runtime} but the inspector itself, with each replica's state. Bytes a second
     * are from {@code previous}'s byte counts (by application and key) over {@code seconds}; the map is refilled.
     */
    public static List<App> snapshot(ApplicationRuntime runtime, Map<String, Long> previous, float seconds) {
        ApplicationRegistry applications = runtime.applications();
        List<App> out = new ArrayList<>();
        Map<String, Long> now = new HashMap<>();
        for (Application app : applications.running()) {
            AppContext context = applications.contextOf(app);
            if (context == null || context.kind() == KIND) continue;
            List<State> states = new ArrayList<>();
            for (Map.Entry<StateKey<?>, Replica<?>> e : context.replicas().entrySet()) {
                Replica.Inspection seen = e.getValue().inspect();
                String at = context.kind().id() + "#" + System.identityHashCode(app) + "/" + seen.key();
                Long was = previous.get(at);
                long perSecond = was == null || seconds <= 0 ? 0 : Math.round((seen.bytes() - was) / seconds);
                now.put(at, seen.bytes());
                states.add(new State(seen, perSecond));
            }
            out.add(new App(context.kind().id(), states));
        }
        previous.clear();
        previous.putAll(now);
        return out;
    }
}
