package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 480))
            .theme("wolfquest:wolf-den")
            .sheet("wolfquest:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage(app)))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
