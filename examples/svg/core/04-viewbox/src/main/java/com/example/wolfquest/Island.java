package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Island {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:map")
            .title("Island map")
            .window(w -> w.size(560, 360))
            .sheet("wolfquest:map")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new MapPage()))
            .start("main")
            .build();

    private Island() {
    }
}
