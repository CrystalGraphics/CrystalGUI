package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class WolfQuest {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:shop")
            .title("Shop")
            .window(w -> w.size(700, 480))
            .sheet("wolfquest:shop")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new ShopPage()))
            .start("main")
            .build();

    private WolfQuest() {
    }
}
