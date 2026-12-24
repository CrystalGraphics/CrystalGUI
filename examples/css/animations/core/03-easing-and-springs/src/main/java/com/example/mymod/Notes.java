package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Notes {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:notes")
            .title("Notes")
            .window(w -> w.size(440, 460))
            .sheet("mymod:notes")        // assets/mymod/ui/styles/notes.css
            .routes(r -> r.page("main", app -> new NotesPage()))
            .start("main")
            .build();

    /** The row of springs at the end of the lesson, finished. */
    public static final ApplicationKind TOOLS = ApplicationKind.define("mymod:tools")
            .title("Tools")
            .window(w -> w.size(620, 260))
            .sheet("mymod:tools")
            .routes(r -> r.page("main", app -> new ToolsPage()))
            .start("main")
            .build();

    private Notes() {
    }
}
