package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Sync {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:sync")
            .title("Sync")
            .window(w -> w.size(560, 420))
            .sheet("wolfquest:sync")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new SyncPage()))
            .start("main")
            .build();

    private Sync() {
    }
}
