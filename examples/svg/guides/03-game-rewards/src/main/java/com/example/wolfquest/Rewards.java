package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Rewards {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:rewards")
            .title("Daily Rewards")
            .window(w -> w.size(860, 400))
            .sheet("wolfquest:rewards")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new RewardsPage()))
            .start("main")
            .build();

    private Rewards() {
    }
}
