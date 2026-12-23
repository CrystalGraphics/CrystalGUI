package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Notes {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:notes")
            .title("Notes")
            .window(w -> w.size(460, 360))
            .sheet("wolfquest:notes")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new NotesPage()))
            .start("main")
            .build();

    private Notes() {
    }
}
