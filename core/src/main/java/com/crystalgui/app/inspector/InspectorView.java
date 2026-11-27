package com.crystalgui.app.inspector;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Animation;
import com.crystalgui.widget.text.UIText;

/** The inspector's one page: the snapshot, rebuilt once a second while it is on screen. */
final class InspectorView extends UIElement {

    private static final float PERIOD = 1f;

    private final AppContext app;
    private final Map<String, Long> bytes = new HashMap<>();
    private float waited = PERIOD;
    private final Animation.Hook refresh = this::tick;

    InspectorView(AppContext app) {
        this.app = app;
        addClass("app-inspector");
        // RECENT REQUESTS ARE KEPT ONLY WHILE THIS IS UP; the counts are kept always
        whileConnected(() -> {
            Disposable open = Replica.inspecting();
            if (document() != null) document().animation().everyIfAbsent(this, refresh);
            return open::dispose;
        });
    }

    private boolean tick(float delta) {
        waited += delta;
        if (waited < PERIOD) return true;
        float seconds = waited;
        waited = 0f;
        show(AppInspector.snapshot(app.runtime(), bytes, seconds));
        return true;
    }

    private void show(List<AppInspector.App> apps) {
        removeAll();
        if (apps.isEmpty()) append(line("No application is running.", "inspector-empty"));
        for (AppInspector.App each : apps) {
            append(line(each.kind(), "inspector-app"));
            if (each.states().isEmpty()) append(line("  no server state", "inspector-none"));
            for (AppInspector.State state : each.states()) {
                Replica.Inspection now = state.now();
                append(line("  " + now.key() + " (" + now.type() + ")" + (now.present() ? "" : ", not arrived")
                        + ", " + now.bound() + " bound, " + state.bytesPerSecond() + " B/s", "inspector-state"));
                for (Map.Entry<String, Object> field : now.fields().entrySet()) {
                    append(line("    " + field.getKey() + " = " + field.getValue(), "inspector-field"));
                }
                append(line("    sent " + now.sent() + ", asked " + now.asked() + ", refused " + now.refused()
                        + ", edits " + now.edits() + " (" + now.editsRefused() + " refused)", "inspector-counts"));
                for (Replica.Request r : now.recent()) {
                    append(line("    " + r.name() + ": " + r.outcome(), "inspector-request"));
                }
            }
        }
    }

    private static UIText line(String text, String cls) {
        UIText line = new UIText(text);
        line.addClass(cls);
        return line;
    }
}
