package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class FrozenBay {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:bay")
            .title("The Frozen Bay")
            .window(w -> w.size(1200, 712))
            .sheet("mymod:bay", "mymod:hud")
            .routes(r -> r.page("main", app -> new BayPage()))
            .start("main")
            .build();

    private FrozenBay() {
    }
}
