package com.crystalgui.app.cinema;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/** What Crystal Cinema's menus run. The rows of a video's menu, in Up next and in the playlist, are in {@link #QUEUE_ITEM}. */
final class CinemaCommands {

    static final String REMOVE_FROM_QUEUE = "cinema.queue.remove";
    static final MenuId QUEUE_ITEM = MenuId.of("cinema/queue-item");

    private CinemaCommands() {
    }

    /** Once, however often it is asked. */
    static void register() {
        Commands.process().contribute(CinemaCommands.class, registry -> registry.register(
                Command.of(REMOVE_FROM_QUEUE, "Remove from queue")
                        .icon("crystalgui:actions/delete")
                        .menu(QUEUE_ITEM, "1_queue", 1)
                        .run(context -> {
                            UIElement on = UIElement.sourceOf(context);
                            CinemaView view = viewOf(on);
                            if (view != null) view.unqueue(on);
                        })
                        .shownWhen(context -> viewOf(UIElement.sourceOf(context)) != null)));
    }

    @Nullable
    private static CinemaView viewOf(@Nullable UIElement element) {
        for (UIElement at = element; at != null; at = at.parentElement()) {
            if (at instanceof CinemaView view) return view;
        }
        return null;
    }
}
