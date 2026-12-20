package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:signs")
            .title("Signs")
            .window(w -> w.size(800, 470))
            .sheet("wolfquest:signs")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new SignsPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
