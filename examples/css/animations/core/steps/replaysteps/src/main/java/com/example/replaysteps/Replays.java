package com.example.replaysteps;

import com.crystalgui.application.ApplicationKind;

public final class Replays {

    public static final ApplicationKind[] STEPS = {step(1), step(2), step(3)};

    private static ApplicationKind step(int step) {
        return ApplicationKind.define("replaysteps:replay" + step)
                .title("Replay")
                .window(w -> w.size(588, 560))
                .sheet("replaysteps:replay")
                .routes(r -> r.page("main", app -> new ReplayPage(step)))
                .start("main")
                .build();
    }

    private Replays() {
    }
}
