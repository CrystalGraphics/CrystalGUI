package com.example.tips;

import com.crystalgui.application.ApplicationKind;

public final class Tips {

    public static final ApplicationKind APP = ApplicationKind.define("tips:tip")
            .title("Tip of the day")
            .window(w -> w.size(420, 240))
            .sheet("tips:tips")        // assets/tips/ui/styles/tips.css
            .routes(r -> r.page("main", app -> new TipPage()))
            .start("main")
            .build();

    private Tips() {
    }
}
