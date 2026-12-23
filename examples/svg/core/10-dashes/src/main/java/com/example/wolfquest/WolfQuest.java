package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:brew")
            .title("Brewing")
            .window(w -> w.size(340, 420))
            .sheet("wolfquest:brew")
            .routes(r -> r.page("main", app -> new BrewPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
