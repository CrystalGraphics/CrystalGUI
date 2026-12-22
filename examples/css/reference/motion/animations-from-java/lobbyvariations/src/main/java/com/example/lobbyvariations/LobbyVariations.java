package com.example.lobbyvariations;

import com.crystalgui.application.ApplicationKind;

/** <em>Lobby</em> with each of <em>Control animations from Java</em>'s variations, so that all of them really run. */
public final class LobbyVariations {

    public static final ApplicationKind DETAILS = ApplicationKind.define("lobbyvariations:details")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new DetailsPage()))
            .start("main")
            .build();

    public static final ApplicationKind MOMENT = ApplicationKind.define("lobbyvariations:moment")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new SkyPage()))
            .start("main")
            .build();

    public static final ApplicationKind SCROLL = ApplicationKind.define("lobbyvariations:scroll")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new ScrollPage()))
            .start("main")
            .build();

    public static final ApplicationKind DRAG = ApplicationKind.define("lobbyvariations:drag")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new DragPage()))
            .start("main")
            .build();

    public static final ApplicationKind TRIGGER = ApplicationKind.define("lobbyvariations:trigger")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new TriggerPage()))
            .start("main")
            .build();

    public static final ApplicationKind KEYFRAMES = ApplicationKind.define("lobbyvariations:keyframes")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new AlertPage()))
            .start("main")
            .build();

    public static final ApplicationKind PLUS_ONE = ApplicationKind.define("lobbyvariations:plusone")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new PlusOnePage()))
            .start("main")
            .build();

    public static final ApplicationKind LEAVING = ApplicationKind.define("lobbyvariations:leaving")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new LeavingPage()))
            .start("main")
            .build();

    public static final ApplicationKind FOUND = ApplicationKind.define("lobbyvariations:found")
            .title("Lobby")
            .window(w -> w.size(480, 400))
            .sheet("lobby:lobby")        // assets/lobby/ui/styles/lobby.css
            .routes(r -> r.page("main", app -> new FoundPage()))
            .start("main")
            .build();

    private LobbyVariations() {
    }
}
