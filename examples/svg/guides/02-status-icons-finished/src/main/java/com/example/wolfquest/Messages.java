package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class Messages {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:messages")
            .title("Messages")
            .window(w -> w.size(740, 530))
            .sheet("wolfquest:messages")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new MessagesPage()))
            .start("main")
            .build();

    private Messages() {
    }
}
