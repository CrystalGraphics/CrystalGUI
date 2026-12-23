package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Travel {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:travel")
            .title("Travel")
            .window(w -> w.size(640, 440))
            .sheet("wolfquest:travel")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new MapPage()))
            .start("main")
            .build();

    private Travel() {
    }
}
