package com.crystalgui.application.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Function;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.core.undo.UndoStack;

/**
 * A form's copy of a state: widgets edit the draft and nothing is sent until {@link #commit}, which sends what changed
 * in one request. Its edits are undoable ({@link #history()}), so Ctrl+Z and Ctrl+Y work in the form, and
 * {@link #revert} returns to where it started.
 *
 * <pre>{@code
 * Draft<PetData> form = pet.draft();
 * nameBox.bindBidirectional(TextField.TEXT, form.value(p -> p.name, (p, v) -> p.name = v));
 * save.onClick(() -> form.commit().onError(error -> status.setText(error.code())));
 * cancel.onClick(form::revert);
 * }</pre>
 *
 * <ul>
 *   <li>It starts from the whole state as it is when made: a draft of a state not yet arrived throws.</li>
 *   <li>A commit sends the keys that differ from the live state now, all taken or none; once taken the history is
 *       cleared, the form now matching the server.</li>
 *   <li>The live state keeps changing under a draft; a draft does not follow it.</li>
 * </ul>
 */
public final class Draft<T> {

    private final Replica<T> replica;
    private final CgObjectCodec<T> codec;
    private final T live;
    private final T draft;
    private final UndoStack history = new UndoStack();
    private final List<Property<?>> properties = new ArrayList<>();

    Draft(Replica<T> replica, CgObjectCodec<T> codec, T live) {
        this.replica = replica;
        this.codec = codec;
        this.live = live;
        this.draft = copy(codec, live);
        history.onChanged.connect(() -> {
            for (Property<?> p : properties) p.refresh();
        });
    }

    /** Its edits, undone and redone by the form's Ctrl+Z and Ctrl+Y. */
    public UndoStack history() {
        return history;
    }

    /** The draft's instance, as edited so far: read only. */
    public T current() {
        return draft;
    }

    /** One value of the draft, each change an undoable edit. */
    public <V> Property<V> value(Function<? super T, ? extends V> getter, BiConsumer<? super T, ? super V> setter) {
        Property<V> p = Property.<V>derived(() -> getter.apply(draft), v -> {
            V was = getter.apply(draft);
            history.execute(new Edit() {
                @Override
                public void apply() {
                    setter.accept(draft, v);
                }

                @Override
                public void undo() {
                    setter.accept(draft, was);
                }

                @Override
                public String label() {
                    return "edit";
                }
            });
        }).editedIn(history);
        properties.add(p);
        return p;
    }

    /** Undoes every edit since it started. */
    public void revert() {
        while (history.canUndo()) history.undo();
    }

    /** Sends what differs from the live state now, as one edit; answered on the application's thread. */
    public CgReply<Boolean> commit() {
        List<String> keys = new ArrayList<>();
        for (CgObjectCodec.Key<T, ?> k : codec.describe()) {
            if (!Objects.deepEquals(encode(k, draft), encode(k, live))) keys.add(k.key());
        }
        if (keys.isEmpty()) return CgReply.of(true);
        return replica.commit(copy(codec, draft), keys).then(ok -> history.clear());
    }

    @SuppressWarnings("unchecked")
    private static <T> Object encode(CgObjectCodec.Key<T, ?> k, T instance) {
        Object v = ((Function<T, Object>) k.getter()).apply(instance);
        return v == null ? null : ((CgCodec<Object>) k.codec()).encode(CgPlainOps.INSTANCE, v);
    }

    private static <T> T copy(CgObjectCodec<T> codec, T from) {
        return codec.decode(CgPlainOps.INSTANCE, codec.encode(CgPlainOps.INSTANCE, from));
    }
}
