package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Harbour {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:harbour")
            .title("The Frozen Harbour")
            .window(w -> w.size(860, 560))
            .sheet("mymod:menu")        // assets/mymod/ui/styles/menu.css
            .routes(r -> r.page("main", app -> new MenuPage()))
            .start("main")
            .build();

    private Harbour() {
    }
}
