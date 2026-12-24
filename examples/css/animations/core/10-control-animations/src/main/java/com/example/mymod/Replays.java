package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Replays {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:replay")
            .title("Replay")
            .window(w -> w.size(588, 560))
            .sheet("mymod:replay")        // assets/mymod/ui/styles/replay.css
            .routes(r -> r.page("main", app -> new ReplayPage()))
            .start("main")
            .build();

    /** The note that leaves by itself, from the end of the lesson. It's finished. */
    public static final ApplicationKind REMINDER = ApplicationKind.define("mymod:reminder")
            .title("Reminder")
            .window(w -> w.size(420, 240))
            .sheet("mymod:reminder")
            .routes(r -> r.page("main", app -> new ReminderPage()))
            .start("main")
            .build();

    private Replays() {
    }
}
