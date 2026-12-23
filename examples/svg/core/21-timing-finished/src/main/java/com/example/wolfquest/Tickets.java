package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Tickets {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:tickets")
            .title("Tickets")
            .window(w -> w.size(520, 440))
            .sheet("wolfquest:tickets")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new TicketsPage()))
            .start("main")
            .build();

    private Tickets() {
    }
}
