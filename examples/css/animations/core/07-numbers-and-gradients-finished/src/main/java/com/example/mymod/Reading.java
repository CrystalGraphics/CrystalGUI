package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Reading {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:reading")
            .title("My year in reading")
            .window(w -> w.size(420, 560))
            .sheet("mymod:reading")        // assets/mymod/ui/styles/reading.css
            .routes(r -> r.page("main", app -> new ReadingPage()))
            .start("main")
            .build();

    /** The four rings at the end of the lesson, finished. */
    public static final ApplicationKind SEASONS = ApplicationKind.define("mymod:seasons")
            .title("Four seasons")
            .window(w -> w.size(560, 400))
            .sheet("mymod:seasons")
            .routes(r -> r.page("main", app -> new SeasonsPage()))
            .start("main")
            .build();

    private Reading() {
    }
}
