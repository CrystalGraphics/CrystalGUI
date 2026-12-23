package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:buttons")
            .title("Icon buttons")
            .window(w -> w.size(720, 360))
            .sheet("wolfquest:buttons")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ButtonsPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
