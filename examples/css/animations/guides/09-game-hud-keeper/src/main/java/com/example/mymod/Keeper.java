package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Keeper {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:keeper")
            .title("The Bay's Keeper")
            .window(w -> w.size(780, 520))
            .sheet("mymod:keeper")        // assets/mymod/ui/styles/keeper.css
            .routes(r -> r.page("main", app -> new FightPage()))
            .start("main")
            .build();

    private Keeper() {
    }
}
