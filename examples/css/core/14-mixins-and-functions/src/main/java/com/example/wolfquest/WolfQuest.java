package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:loot")
            .title("Loot")
            .window(w -> w.size(860, 360))
            .sheet("wolfquest:loot")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new LootPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
