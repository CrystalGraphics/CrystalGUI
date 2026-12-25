package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Sender {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:send")
            .title("Send files")
            .window(w -> w.size(440, 500))
            .sheet("mymod:send")        // assets/mymod/ui/styles/send.css
            .routes(r -> r.page("main", app -> new SendPage()))
            .start("main")
            .build();

    private Sender() {
    }
}
