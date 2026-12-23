package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Practice {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:practice")
            .title("Practice")
            .window(w -> w.size(460, 500))
            .sheet("wolfquest:practice")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ChartPage()))
            .start("main")
            .build();

    private Practice() {
    }
}
