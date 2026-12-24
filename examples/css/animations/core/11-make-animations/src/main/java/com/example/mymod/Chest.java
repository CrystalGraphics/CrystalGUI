package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Chest {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:chest")
            .title("A chest")
            .window(w -> w.size(560, 480))
            .sheet("mymod:chest")        // assets/mymod/ui/styles/chest.css
            .routes(r -> r.page("main", app -> new ChestPage()))
            .start("main")
            .build();

    /** The door that shakes at a wrong password, from the end of the lesson. It's finished. */
    public static final ApplicationKind DOOR = ApplicationKind.define("mymod:door")
            .title("A door")
            .window(w -> w.size(420, 260))
            .sheet("mymod:door")
            .routes(r -> r.page("main", app -> new DoorPage()))
            .start("main")
            .build();

    private Chest() {
    }
}
