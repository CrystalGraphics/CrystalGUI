package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:reward")
            .title("Reward")
            .window(w -> w.size(560, 440))
            .sheet("wolfquest:reward")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new RewardPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
