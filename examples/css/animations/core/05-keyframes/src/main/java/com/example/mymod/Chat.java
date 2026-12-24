package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Chat {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:chat")
            .title("Chat")
            .window(w -> w.size(400, 560))
            .sheet("mymod:chat")        // assets/mymod/ui/styles/chat.css
            .routes(r -> r.page("main", app -> new ChatPage()))
            .start("main")
            .build();

    private Chat() {
    }
}
