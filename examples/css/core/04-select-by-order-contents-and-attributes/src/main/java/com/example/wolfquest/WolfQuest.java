package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:scores")
            .title("Scores")
            .window(w -> w.size(520, 540))
            .sheet("wolfquest:scores")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ScoresPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
