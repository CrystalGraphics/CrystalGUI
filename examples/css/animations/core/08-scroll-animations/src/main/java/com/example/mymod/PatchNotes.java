package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class PatchNotes {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:patch_notes")
            .title("What's new")
            .window(w -> w.size(480, 540))
            .sheet("mymod:patch-notes")        // assets/mymod/ui/styles/patch-notes.css
            .routes(r -> r.page("main", app -> new PatchNotesPage()))
            .start("main")
            .build();

    /** The rocket at the end of the lesson, finished. */
    public static final ApplicationKind LAUNCH = ApplicationKind.define("mymod:launch")
            .title("To the moon")
            .window(w -> w.size(480, 420))
            .sheet("mymod:launch")
            .routes(r -> r.page("main", app -> new LaunchPage()))
            .start("main")
            .build();

    private PatchNotes() {
    }
}
