package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Radar {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:radar")
            .title("Radar")
            .window(w -> w.size(520, 490))
            .sheet("wolfquest:radar")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new RadarPage()))
            .start("main")
            .build();

    private Radar() {
    }
}
