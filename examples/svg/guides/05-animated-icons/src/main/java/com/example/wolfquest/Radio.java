package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Radio {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:radio")
            .title("Radio")
            .window(w -> w.size(520, 440))
            .sheet("wolfquest:radio")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new RadioPage()))
            .start("main")
            .build();

    private Radio() {
    }
}
