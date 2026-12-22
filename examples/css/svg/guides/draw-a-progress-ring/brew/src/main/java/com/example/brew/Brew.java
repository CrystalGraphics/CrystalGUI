package com.example.brew;

import com.crystalgui.application.ApplicationKind;

public final class Brew {

    public static final ApplicationKind APP = ApplicationKind.define("brew:brew")
            .title("Brewing")
            .window(w -> w.size(320, 380))
            .sheet("brew:brew")        // assets/brew/ui/styles/brew.css
            .routes(r -> r.page("main", app -> new BrewPage()))
            .start("main")
            .build();

    private Brew() {
    }
}
