package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Fair {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:fair")
            .title("Summer Fair")
            .window(w -> w.size(760, 540))
            .sheet("mymod:fair")        // assets/mymod/ui/styles/fair.css
            .routes(r -> r.page("main", app -> new StandPage()))
            .start("main")
            .build();

    private Fair() {
    }
}
