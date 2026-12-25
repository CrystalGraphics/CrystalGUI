package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Files {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:files")
            .title("Files")
            .window(w -> w.size(700, 470))
            .sheet("mymod:files")        // assets/mymod/ui/styles/files.css
            .routes(r -> r.page("main", app -> new FilesPage()))
            .start("main")
            .build();

    private Files() {
    }
}
