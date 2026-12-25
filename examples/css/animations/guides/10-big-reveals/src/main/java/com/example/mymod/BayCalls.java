package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class BayCalls {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:calls")
            .title("The Bay Calls")
            .window(w -> w.size(1200, 712))
            .sheet("mymod:bay", "mymod:calls")        // both are in assets/mymod/ui/styles
            .routes(r -> r.page("main", app -> new CallsPage()))
            .start("main")
            .build();

    private BayCalls() {
    }
}
