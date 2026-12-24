package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Music {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:music")
            .title("My music")
            .window(w -> w.size(560, 560))
            .sheet("mymod:music")        // assets/mymod/ui/styles/music.css
            .routes(r -> r.page("main", app -> new MusicPage()))
            .start("main")
            .build();

    private Music() {
    }
}
