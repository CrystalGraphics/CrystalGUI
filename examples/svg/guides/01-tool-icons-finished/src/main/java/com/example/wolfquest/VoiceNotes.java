package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class VoiceNotes {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:notes")
            .title("Voice Notes")
            .window(w -> w.size(720, 500))
            .sheet("wolfquest:notes")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new NotesPage()))
            .start("main")
            .build();

    private VoiceNotes() {
    }
}
