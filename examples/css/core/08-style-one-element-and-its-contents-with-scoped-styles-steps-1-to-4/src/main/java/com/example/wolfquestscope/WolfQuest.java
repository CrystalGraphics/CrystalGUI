package com.example.wolfquestscope;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquestscope:quest")
            .title("Wolf quest")
            .window(w -> w.size(800, 500))
            .sheet("wolfquestscope:quest")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new QuestPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
