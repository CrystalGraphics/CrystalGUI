package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Walks {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:steps")
            .title("Steps")
            .window(w -> w.size(560, 440))
            .sheet("mymod:steps")        // assets/mymod/ui/styles/steps.css
            .routes(r -> r.page("main", app -> new StepsPage()))
            .start("main")
            .build();

    /** A needle that chases the wind, and a flag, from the end of the lesson. It's finished. */
    public static final ApplicationKind WIND = ApplicationKind.define("mymod:wind")
            .title("Wind")
            .window(w -> w.size(460, 300))
            .sheet("mymod:wind")
            .routes(r -> r.page("main", app -> new WindPage()))
            .start("main")
            .build();

    private Walks() {
    }
}
