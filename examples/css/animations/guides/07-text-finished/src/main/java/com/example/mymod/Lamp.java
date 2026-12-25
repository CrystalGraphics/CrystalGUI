package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Lamp {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:lamp")
            .title("The Lamp That Stayed Lit")
            .window(w -> w.size(740, 500))
            .sheet("mymod:lamp")        // assets/mymod/ui/styles/lamp.css
            .routes(r -> r.page("main", app -> new TalkPage()))
            .start("main")
            .build();

    private Lamp() {
    }
}
