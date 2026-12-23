package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Award {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:award")
            .title("Award")
            .window(w -> w.size(520, 470))
            .sheet("wolfquest:award")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new AwardPage()))
            .start("main")
            .build();

    private Award() {
    }
}
