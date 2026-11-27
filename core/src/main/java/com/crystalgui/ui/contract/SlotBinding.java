package com.crystalgui.ui.contract;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Tooltip;

/**
 * One slot of one element bound to a property: what {@code UIElement.bind} and {@code bindBidirectional} make.
 *
 * <ul>
 *   <li>The property is followed while the element is connected: announced, or re-read after layout when polled.</li>
 *   <li>Two-way, what the widget reports is offered to the property: through {@code notifyStateChanged}, or the
 *       slot's own property when it is {@linkplain State#backedBy backed}. A refusal marks the element
 *       {@code :invalid} with the reason as its tooltip; the next accepted edit clears it.</li>
 *   <li>A press on the element to its release holds one merge run of the property's history: a drag is one step.</li>
 * </ul>
 */
final class SlotBinding<V> {

    private final UIElement widget;
    private final Supplier<V> read;
    private final Consumer<V> show;
    private final Function<Runnable, Connection> reports;
    private final Property<V> property;
    private final boolean both;
    private final PropertyWatch watch;
    /** True while this binding writes one side from the other, so the echo is not followed back. */
    private boolean pushing;
    @Nullable
    private UndoStack heldRun;
    @Nullable
    private Tooltip reason;

    private SlotBinding(UIElement widget, Supplier<V> read, Consumer<V> show, Function<Runnable, Connection> reports,
                        Property<V> property, boolean both) {
        this.widget = widget;
        this.read = read;
        this.show = show;
        this.reports = reports;
        this.property = property;
        this.both = both;
        this.watch = new PropertyWatch(widget, property, (was, now) -> follow(now));
    }

    static <W extends UIElement, V> Connection bind(W widget, State<W, V> slot, Property<V> property, boolean both) {
        Objects.requireNonNull(property, "property");
        Property<V> own = slot.backing(widget);
        SlotBinding<V> binding = own != null
                ? new SlotBinding<>(widget, own::get, own::set,
                        listener -> own.changed.connect((was, now) -> listener.run()), property, both)
                : new SlotBinding<>(widget, () -> slot.read(widget), value -> slot.set(widget, value),
                        widget::onStateReported, property, both);
        return binding.start();
    }

    private Connection start() {
        follow(property.get());
        Connection following = widget.whileConnected(() -> {
            // A RE-ATTACH SHOWS WHAT MOVED WHILE DETACHED, which the watch reports only from its next change.
            follow(property.get());
            return watch.start();
        });
        if (!both) return () -> {
            following.disconnect();
            watch.stop();
        };
        Connection reported = reports.apply(this::offer);
        // refused later, by whoever decides it: a server
        Connection rejected = property.rejected.connect(this::refuse);
        Connection pressed = widget.onMouseDown.subscribe((element, event) -> holdRun(), false, true);
        Connection released = widget.onMouseUp.subscribe((element, event) -> releaseRun(), false, true);
        return () -> {
            following.disconnect();
            reported.disconnect();
            rejected.disconnect();
            pressed.disconnect();
            released.disconnect();
            releaseRun();
            watch.stop();
        };
    }

    /** The property moved: the widget shows it, unless it is the echo of this binding's own write. */
    private void follow(@Nullable V value) {
        if (pushing) return;
        if (Objects.deepEquals(read.get(), value)) return;
        pushing = true;
        try {
            show.accept(value);
        } finally {
            pushing = false;
        }
    }

    /** The widget reported a change: what its slot holds now is offered to the property. */
    private void offer() {
        if (pushing) return;
        V now = read.get();
        if (Objects.deepEquals(now, property.get())) {
            accepted();
            return;
        }
        pushing = true;
        String refused;
        try {
            refused = property.offer(now);
        } finally {
            pushing = false;
        }
        if (refused == null) accepted();
        else refuse(refused);
    }

    private void refuse(String why) {
        widget.set(Attribute.INVALID, why);
        if (reason == null) reason = Tooltip.attach(widget, why);
        else reason.setText(why);
    }

    private void accepted() {
        if (widget.get(Attribute.INVALID).isEmpty()) return;
        widget.set(Attribute.INVALID, "");
        if (reason != null) reason.detach();
        reason = null;
    }

    private void holdRun() {
        if (heldRun != null) return;
        heldRun = property.history();
        if (heldRun != null) heldRun.beginMergeRun();
    }

    private void releaseRun() {
        UndoStack run = heldRun;
        heldRun = null;
        if (run != null) run.endMergeRun();
    }
}
