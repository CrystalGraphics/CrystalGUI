package com.crystalgui.ui.event;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.UiClipboard;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * The web's {@code paste}: something is about to be pasted. Sent to the element pasting, and bubbles.
 *
 * <pre>{@code
 * field.events.getGroup(PasteEvent.class).connect(event -> {
 *     if (!event.has(TransferFiles.class)) return;            // the field pastes its own way
 *     event.read(TransferFiles.class).then(files -> { if (files != null) attach(files); });
 *     event.preventDefault();
 * });
 * }</pre>
 *
 * <ul>
 *   <li>{@link #has} answers at once; {@link #read} later, since the system's clipboard is read where the host polls
 *       its window.</li>
 *   <li>Call {@code preventDefault()} before reading: it can't stop anything from the reply.</li>
 * </ul>
 */
public final class PasteEvent extends UIEvent {

    private final Predicate<Class<?>> has;
    private final List<TransferProvider<?>> offers = new ArrayList<>(1);

    public PasteEvent(EventTarget target, Predicate<Class<?>> has) {
        super(target, true);
        this.has = has;
    }

    /** Whether what is being pasted may be read as a {@code type}. */
    public boolean has(Class<?> type) {
        return has.test(type);
    }

    /** What is being pasted as a {@code type}, or null where it is none. */
    public <T> CgReply<T> read(Class<T> type) {
        return UiClipboard.process().read(type);
    }

    /** Offers to take this. @see TransferProvider#on */
    public void offer(TransferProvider<?> provider) {
        offers.add(provider);
    }

    /** Every offer, innermost element first. */
    public List<TransferProvider<?>> offers() {
        return Collections.unmodifiableList(offers);
    }

    /** The innermost element's offer, or null. */
    @Nullable
    public TransferProvider<?> offered() {
        return offers.isEmpty() ? null : offers.get(0);
    }
}
