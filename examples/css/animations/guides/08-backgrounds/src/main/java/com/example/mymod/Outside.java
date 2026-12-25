package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Outside {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:outside")
            .title("Outside")
            .window(w -> w.size(760, 500))
            .sheet("mymod:outside")        // assets/mymod/ui/styles/outside.css
            .routes(r -> r.page("main", app -> new WeatherPage()))
            .start("main")
            .build();

    private Outside() {
    }
}
