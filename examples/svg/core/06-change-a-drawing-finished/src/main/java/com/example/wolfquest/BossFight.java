package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class BossFight {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:boss")
            .title("Boss fight")
            .window(w -> w.size(640, 540))
            .sheet("wolfquest:boss")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new BossPage()))
            .start("main")
            .build();

    private BossFight() {
    }
}
