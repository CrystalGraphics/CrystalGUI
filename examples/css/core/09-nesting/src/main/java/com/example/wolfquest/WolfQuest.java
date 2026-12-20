package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:abilities")
            .title("Abilities")
            .window(w -> w.size(640, 380))
            .sheet("wolfquest:abilities")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new AbilityPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
