package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:title")
            .title("Title")
            .window(w -> w.size(700, 500))
            .sheet("wolfquest:title")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new TitlePage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
