package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Explorer {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:explore")
            .title("Explorer")
            .window(w -> w.size(720, 500))
            .sheet("wolfquest:explore")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ExplorePage()))
            .start("main")
            .build();

    private Explorer() {
    }
}
