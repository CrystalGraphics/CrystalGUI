package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Spyglass {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:night")
            .title("Spyglass")
            .window(w -> w.size(640, 436))
            .sheet("wolfquest:night")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new NightPage()))
            .start("main")
            .build();

    private Spyglass() {
    }
}
