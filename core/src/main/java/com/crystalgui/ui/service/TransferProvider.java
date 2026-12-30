package com.crystalgui.ui.service;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.event.PasteEvent;

import java.util.function.Consumer;
import java.util.function.Predicate;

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
 *
 * <p>A drop is the same: a drag whose payload has a {@code type} is taken, and the element is
 * {@code :state(drop-target)} while it is over it.</p>
 *
 * <pre>{@code
 * chat:state(drop-target) { outline: 1px solid var(--accent); }
 * }</pre>
 */
public record TransferProvider<T>(Class<T> type, String label, Consumer<T> take, Predicate<? super T> accepts) {

    public static <T> TransferProvider<T> of(Class<T> type, String label, Consumer<T> take) {
        return new TransferProvider<>(type, label, take, value -> true);
    }

    /**
     * Takes only the drops {@code accepts} passes, leaving the rest to the elements around this one. A paste is not
     * asked first, so {@code take} still has to ignore what it cannot use.
     *
     * <pre>{@code
     * TransferProvider.of(TransferFiles.class, "Add pictures", files -> add(files.files()))
     *         .only(files -> files.files().stream().allMatch(Gallery::isPicture))
     *         .on(gallery);
     * }</pre>
     */
    public TransferProvider<T> only(Predicate<? super T> accepts) {
        return new TransferProvider<>(type, label, take, accepts);
    }

    /** What {@link #on} sets on the element while a drag it would take is over it. */
    public static final String DROP_STATE = "drop-target";

    /** Offers this for what is pasted or dropped on {@code element}, until disconnected. */
    public Connection on(UIElement element) {
        Connection pasted = element.events.getGroup(PasteEvent.class).connect(event -> {
            if (event.has(type)) event.offer(this);
        });
        Connection over = element.events.getGroup(DragEvent.Over.class).connect(event -> {
            if (event.isDefaultPrevented()) return;
            T value = TransferData.find(event.getPayload(), type);
            if (value == null || !accepts.test(value)) return;
            event.preventDefault();
            element.setState(DROP_STATE, true);
        });
        Connection left = element.events.getGroup(DragEvent.Leave.class).connect(event -> {
            if (event.getTarget() == element) element.setState(DROP_STATE, false);
        });
        Connection dropped = element.events.getGroup(DragEvent.Drop.class).connect(event -> {
            element.setState(DROP_STATE, false);
            T value = TransferData.find(event.getPayload(), type);
            if (event.isDefaultPrevented() || value == null || !accepts.test(value)) return;
            event.preventDefault();
            take.accept(value);
        });
        return () -> {
            pasted.disconnect();
            over.disconnect();
            left.disconnect();
            dropped.disconnect();
            element.setState(DROP_STATE, false);
        };
    }
}
