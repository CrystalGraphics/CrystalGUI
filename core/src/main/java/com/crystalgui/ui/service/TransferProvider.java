package com.crystalgui.ui.service;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.PasteEvent;

import java.util.function.Consumer;

/**
 * Something an element can do with what is pasted on it, named for a menu.
 *
 * <pre>{@code
 * TransferProvider.of(TransferFiles.class, "Attach files", files -> attachAll(files.files())).on(chat);
 * TransferProvider.of(TransferHtml.class, "Paste formatted", html -> insertFormatted(html.html())).on(chat);
 * }</pre>
 *
 * <p>When something is pasted on the element or inside it, the innermost provider whose type the clipboard may hold
 * takes it, the first registered where one element has several, and the widget does not paste its own way.</p>
 */
public record TransferProvider<T>(Class<T> type, String label, Consumer<T> take) {

    public static <T> TransferProvider<T> of(Class<T> type, String label, Consumer<T> take) {
        return new TransferProvider<>(type, label, take);
    }

    /** Offers this for what is pasted on {@code element}, until disconnected. */
    public Connection on(UIElement element) {
        return element.events.getGroup(PasteEvent.class).connect(event -> {
            if (event.has(type)) event.offer(this);
        });
    }
}
