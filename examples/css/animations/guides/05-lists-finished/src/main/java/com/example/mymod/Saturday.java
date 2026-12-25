package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Saturday {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:saturday")
            .title("Saturday")
            .window(w -> w.size(440, 600))
            .sheet("mymod:saturday")        // assets/mymod/ui/styles/saturday.css
            .routes(r -> r.page("main", app -> new ListPage()))
            .start("main")
            .build();

    private Saturday() {
    }
}
