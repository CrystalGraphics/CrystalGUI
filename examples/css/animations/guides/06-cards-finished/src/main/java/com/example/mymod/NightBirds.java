package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class NightBirds {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:birds")
            .title("Night Birds")
            .window(w -> w.size(720, 560))
            .sheet("mymod:birds")        // assets/mymod/ui/styles/birds.css
            .routes(r -> r.page("main", app -> new TablePage()))
            .start("main")
            .build();

    private NightBirds() {
    }
}
