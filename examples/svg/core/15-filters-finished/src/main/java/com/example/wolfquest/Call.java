package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Call {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:call")
            .title("Call")
            .window(w -> w.size(700, 440))
            .sheet("wolfquest:call")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new CallPage()))
            .start("main")
            .build();

    private Call() {
    }
}
