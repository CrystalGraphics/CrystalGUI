package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Nightshift {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:nightshift")
            .title("Nightshift")
            .window(w -> w.size(600, 500))
            .sheet("mymod:nightshift")        // assets/mymod/ui/styles/nightshift.css
            .routes(r -> r.page("main", app -> new StaffPage()))
            .start("main")
            .build();

    private Nightshift() {
    }
}
