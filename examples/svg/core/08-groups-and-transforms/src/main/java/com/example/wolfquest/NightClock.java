package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class NightClock {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:clock")
            .title("Night clock")
            .window(w -> w.size(480, 480))
            .sheet("wolfquest:clock")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ClockPage()))
            .start("main")
            .build();

    private NightClock() {
    }
}
