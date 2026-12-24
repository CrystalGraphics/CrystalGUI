package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Race {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:race")
            .title("Night race")
            .window(w -> w.size(640, 460))
            .sheet("mymod:race")        // assets/mymod/ui/styles/race.css
            .routes(r -> r.page("main", app -> new FinishPage()))
            .start("main")
            .build();

    private Race() {
    }
}
