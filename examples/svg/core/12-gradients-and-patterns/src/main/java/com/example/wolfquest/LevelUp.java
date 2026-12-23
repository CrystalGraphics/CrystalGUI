package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class LevelUp {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:level")
            .title("Level")
            .window(w -> w.size(680, 340))
            .sheet("wolfquest:level")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new LevelPage()))
            .start("main")
            .build();

    private LevelUp() {
    }
}
