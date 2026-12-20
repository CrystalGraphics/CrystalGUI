package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:pack")
            .title("Pack")
            .window(w -> w.size(760, 560))
            .sheet("wolfquest:pack")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new PackPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
