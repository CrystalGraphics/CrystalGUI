package com.example.leaving;

import com.crystalgui.application.ApplicationKind;

/** Three names that leave when they're pressed, for the picture of {@code exitOnRemove} in the animations reference. */
public final class Leaving {

    public static final ApplicationKind APP = ApplicationKind.define("leaving:leaving")
            .title("Players")
            .window(w -> w.size(480, 220))
            .sheet("leaving:leaving")
            .routes(r -> r.page("main", app -> new LeavingPage()))
            .start("main")
            .build();

    private Leaving() {
    }
}
