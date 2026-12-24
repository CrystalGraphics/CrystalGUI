package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class QuickSettings {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:settings")
            .title("Quick Settings")
            .window(w -> w.size(480, 440))
            .sheet("wolfquest:settings")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new SettingsPage()))
            .start("main")
            .build();

    private QuickSettings() {
    }
}
