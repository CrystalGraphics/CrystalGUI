package com.example.wolfqueststeps;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfqueststeps:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 480))
            .sheet("wolfqueststeps:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
