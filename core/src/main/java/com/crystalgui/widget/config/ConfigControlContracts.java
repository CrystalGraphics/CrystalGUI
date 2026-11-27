package com.crystalgui.widget.config;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;

/**
 * One contract shape for every {@link ValueControl}. {@code plan/engine-rewrite.md} M1.
 *
 * <h3>Why these get contracts at all</h3>
 *
 * <p>Because they are the widgets the whole networked-UI layer exists for. A machine's configuration
 * panel, a block's settings, a mod's options screen — every one of them is a server that owns some
 * values and a client that shows them, which is exactly what a {@code ValueControl} is. They were the
 * largest group of widgets that could carry nothing over a wire.</p>
 *
 * <h3>Why one factory rather than thirteen declarations</h3>
 *
 * <p>{@link ConfigControl} already gives every control a uniform surface — {@code getValueObject},
 * {@code setValueObject}, and a {@code changed} signal — because the Inspector binds them generically.
 * So the only thing that differs between a {@code NumberControl} and a {@code ColorControl} is how
 * their value crosses a {@link CgStateMap}, which is precisely what a {@link StateType} is. Writing the
 * same twelve-line declaration thirteen times would be thirteen places to get the event wiring subtly
 * different.</p>
 *
 * <p><b>Registered per concrete class, not on {@code ValueControl}</b>, because
 * {@link WidgetContracts#of} is an exact-class lookup — the same rule {@code tagName()} follows, and
 * for the same reason: a subclass silently inheriting its parent's answer is how
 * {@code ToolWindowFrame} came to match no rule in the stylesheet.</p>
 */
public final class ConfigControlContracts {

    private ConfigControlContracts() {
    }

    /**
     * The "this control's value changed" event, as a constant the control exposes, so it can be named where it is
     * listened to rather than only dispatched inside its contract.
     *
     * <pre>{@code
     * public static final Event<NumberControl, Double> CHANGED = ConfigControlContracts.changed();
     * }</pre>
     */
    @SuppressWarnings("unchecked")
    public static <C extends ConfigControl, V> Event<C, V> changed() {
        return Event.of("change", (control, sink) -> control.changed.connect(raw -> sink.accept((V) raw)));
    }

    /**
     * A contract for one control kind: its value, and the fact that the value changed.
     *
     * <p>{@link ConfigControl} already gives every control a uniform surface -- {@code getValueObject},
     * {@code setValueObject}, and a {@code changed} signal -- because the Inspector binds them
     * generically. So the only thing that differs between a {@code NumberControl} and a
     * {@code ColorControl} is how its value crosses a {@link CgStateMap}, which is what a
     * {@link StateType} is. Writing the same declaration thirteen times would be thirteen places to
     * get the event wiring subtly different.</p>
     */
    @SuppressWarnings("unchecked")
    public static <C extends ConfigControl, V> WidgetContract<C> register(
            Class<C> type, String name, StateType<V> valueType, V fallback, Event<C, V> changed) {

        State<C, V> value = State.<C, V>of("value", valueType,
                control -> (V) control.getValueObject(),
                (control, next) -> control.setValueObject(next),
                fallback)
                    .describedAs("The field's value.");

        return WidgetContracts.register(WidgetContract.of(type, name)
                .state(value)
                .event(changed)
                .build());
    }
}
