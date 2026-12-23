package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Badges {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:badges")
            .title("Badges")
            .window(w -> w.size(620, 470))
            .sheet("wolfquest:badges")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new BadgePage()))
            .start("main")
            .build();

    private Badges() {
    }
}
