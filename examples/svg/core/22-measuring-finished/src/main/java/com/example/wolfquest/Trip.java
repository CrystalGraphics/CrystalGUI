package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Trip {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:trip")
            .title("Trip")
            .window(w -> w.size(560, 470))
            .sheet("wolfquest:trip")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new TripPage()))
            .start("main")
            .build();

    private Trip() {
    }
}
