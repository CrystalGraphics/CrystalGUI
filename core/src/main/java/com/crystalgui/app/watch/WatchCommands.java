package com.crystalgui.app.watch;

import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

/** What Watch Together's menus run. The rows of a video's menu, in Up next and in the playlist, are in {@link #QUEUE_ITEM}. */
final class WatchCommands {

    static final String REMOVE_FROM_QUEUE = "watch.queue.remove";
    static final MenuId QUEUE_ITEM = MenuId.of("watch/queue-item");

    private WatchCommands() {
    }

    /** Once, however often it is asked. */
    static void register() {
        Commands.process().contribute(WatchCommands.class, registry -> registry.register(
                Command.of(REMOVE_FROM_QUEUE, "Remove from queue")
                        .icon("crystalgui:actions/delete")
                        .menu(QUEUE_ITEM, "1_queue", 1)
                        .run(context -> {
                            UIElement on = UIElement.sourceOf(context);
                            WatchView view = viewOf(on);
                            if (view != null) view.unqueue(on);
                        })
                        .shownWhen(context -> viewOf(UIElement.sourceOf(context)) != null)));
    }

    @Nullable
    private static WatchView viewOf(@Nullable UIElement element) {
        for (UIElement at = element; at != null; at = at.parentElement()) {
            if (at instanceof WatchView view) return view;
        }
        return null;
    }
}
