package com.example.lobby;

import com.crystalgui.application.ApplicationKind;

public final class Lobby {

    public static final ApplicationKind APP = ApplicationKind.define("lobby:lobby")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new LobbyPage()))
            .start("main")
            .build();

    private Lobby() {
    }
}
