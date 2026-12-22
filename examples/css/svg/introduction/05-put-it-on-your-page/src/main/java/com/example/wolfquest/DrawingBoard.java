package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

public final class DrawingBoard {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:drawing")
            .title("Drawing board")
            .window(w -> w.size(440, 440))
            .sheet("wolfquest:drawing")
            .routes(r -> r.page("main", app -> new UIElement().addClass("board")))
            .start("main")
            .build();

    private DrawingBoard() {
    }
}
