package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class DrawingBoard {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:drawing")
            .title("Drawing board")
            .window(w -> w.size(440, 440))
            .sheet("wolfquest:drawing")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new BoardPage()))
            .start("main")
            .build();

    private DrawingBoard() {
    }
}
