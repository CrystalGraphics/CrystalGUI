package com.example.queue;

import com.crystalgui.application.ApplicationKind;

/** Two queues of notes, for the picture of {@code animation-delay-end} in the animations reference. */
public final class Queue {

    public static final ApplicationKind APP = ApplicationKind.define("queue:queue")
            .title("Notes")
            .window(w -> w.size(480, 220))
            .sheet("queue:queue")
            .routes(r -> r.page("main", app -> new QueuePage()))
            .start("main")
            .build();

    private Queue() {
    }
}
