package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class FlashCards {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:flash_cards")
            .title("Flash cards")
            .window(w -> w.size(460, 500))
            .sheet("mymod:flash-cards")        // assets/mymod/ui/styles/flash-cards.css
            .routes(r -> r.page("main", app -> new FlashCardPage()))
            .start("main")
            .build();

    /** The hand of cards at the end of the lesson, finished. */
    public static final ApplicationKind HAND = ApplicationKind.define("mymod:hand")
            .title("A hand of cards")
            .window(w -> w.size(560, 380))
            .sheet("mymod:hand")
            .routes(r -> r.page("main", app -> new HandPage()))
            .start("main")
            .build();

    private FlashCards() {
    }
}
