package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Town {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:town")
            .title("Town map")
            .window(w -> w.size(420, 560))
            .sheet("mymod:town")        // assets/mymod/ui/styles/town.css
            .routes(r -> r.page("main", app -> new TownPage()))
            .start("main")
            .build();

    /** The page you can turn, from the end of the lesson. It's finished. */
    public static final ApplicationKind BOOK = ApplicationKind.define("mymod:book")
            .title("A book")
            .window(w -> w.size(560, 400))
            .sheet("mymod:book")
            .routes(r -> r.page("main", app -> new BookPage()))
            .start("main")
            .build();

    /** The volume knob, from the end of the lesson. It's finished, too. */
    public static final ApplicationKind KNOB = ApplicationKind.define("mymod:knob")
            .title("Volume")
            .window(w -> w.size(300, 300))
            .sheet("mymod:knob")
            .routes(r -> r.page("main", app -> new KnobPage()))
            .start("main")
            .build();

    private Town() {
    }
}
