package com.crystalgui.ui.contract;

import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * One interaction a widget reports, declared once as a {@code static final} on the widget class: its name, and how to
 * listen for it on a widget. A document's {@code on} names it; code attaches to it without knowing the widget's
 * signals.
 *
 * <pre>{@code
 * public static final Event<Slider, Float> VALUE_CHANGED =
 *         Event.of("value", (slider, sink) -> slider.attachListener(sink::accept));
 * public static final Event<Button, Void> ACTIVATE = Event.signal("activate", (button, sink) -> button.onPressed.connect(sink));
 *
 * Slider.VALUE_CHANGED.attach(slider, value -> preview(value));
 * }</pre>
 *
 * @param <W> the widget type
 * @param <P> what each occurrence carries, or {@link Void} for one that carries nothing
 */
public final class Event<W, P> {

    private final String kind;
    private final BiConsumer<W, Consumer<P>> attach;

    private Event(String kind, BiConsumer<W, Consumer<P>> attach) {
        this.kind = Objects.requireNonNull(kind, "kind");
        this.attach = Objects.requireNonNull(attach, "attach");
    }

    /** An event carrying a value: {@code attach} subscribes a sink on a widget, which each occurrence hands its value. */
    public static <W, P> Event<W, P> of(String kind, BiConsumer<W, Consumer<P>> attach) {
        return new Event<>(kind, attach);
    }

    /** An event carrying nothing: a press, a focus change. */
    public static <W> Event<W, Void> signal(String kind, BiConsumer<W, Runnable> attach) {
        return new Event<>(kind, (widget, sink) -> attach.accept(widget, () -> sink.accept(null)));
    }

    public String kind() {
        return kind;
    }

    /** Subscribes {@code sink} to this event on {@code widget}. */
    public void attach(W widget, Consumer<P> sink) {
        attach.accept(widget, sink);
    }

    @Override
    public String toString() {
        return "Event[" + kind + "]";
    }
}
