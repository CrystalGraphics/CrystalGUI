package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class PhotoEditor {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:photo_editor")
            .title("Photo editor")
            .window(w -> w.size(640, 460))
            .sheet("mymod:photo-editor")        // assets/mymod/ui/styles/photo-editor.css
            .routes(r -> r.page("main", app -> new EditorPage()))
            .start("main")
            .build();

    /** The group call at the end of the lesson, finished. */
    public static final ApplicationKind CALL = ApplicationKind.define("mymod:call")
            .title("Group call")
            .window(w -> w.size(580, 320))
            .sheet("mymod:call")
            .routes(r -> r.page("main", app -> new CallPage()))
            .start("main")
            .build();

    private PhotoEditor() {
    }
}
