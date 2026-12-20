package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:card")
            .title("Card")
            .window(w -> w.size(720, 450))
            .sheet("wolfquest:card")          // this connects your CSS file
            .routes(r -> r.page("main", app -> new CardPage()))
            .start("main")
            .build();

    public static final ApplicationKind EXAMPLES = ApplicationKind.define("wolfquest:examples")
            .title("Examples")
            .window(w -> w.size(900, 580))
            .sheet("wolfquest:examples")
            .routes(r -> r.page("main", app -> new ExamplesPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
