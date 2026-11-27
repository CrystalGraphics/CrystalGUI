package com.crystalgui.application.state;

import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetEvent;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetList;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.contract.WidgetFields;
import com.crystalgui.ui.dom.UIElement;

/**
 * A networked object's copy on an application's own thread: one keyed store, read by field, by getter or by name, its
 * values {@link Property}s that change once a frame, all at once, before any listener.
 *
 * <pre>{@code
 * Replica<PetData> pet = app.state(PetApp.PET);
 * pet.value(p -> p.name)                                   // a Property, re-read when a frame lands
 * pet.value(PetApp.CARRIED)                                // a field, by its constant
 * pet.edited(p -> p.sitting, (p, v) -> p.sitting = v)      // two-way: shown at once, sent, settled by the server
 * pet.list(p -> p.tricks)                                  // an ObservableList
 * pet.present()                                            // Property<Boolean>: arrived, not yet ended
 * pet.send(RENAME, name);
 * Replica.Asked<List<String>> found = pet.call(SEARCH, text);   // found.pending() a Property, found.reply() its answer
 * pet.on(JAMMED, shot -> shake());
 * }</pre>
 *
 * <ul>
 *   <li><b>One hop a frame.</b> The object's frame of changes is copied on the client thread into a pooled record and
 *       posted to the application once; there every value is stored, then the properties change in the type's field
 *       order. A quiet tick posts nothing.</li>
 *   <li><b>Values cross, never references.</b> A value field's value is copied as it crosses: what the client thread
 *       updates in place is never seen here.</li>
 *   <li><b>Not there yet.</b> Until the object arrives {@link #present()} is false and each value reads its field's
 *       fallback, or the codec's new instance.</li>
 *   <li>A value read by getter needs a type defined from a codec ({@code CgNetType.define(name, codec)}); a type
 *       declared field by field is read by its fields.</li>
 * </ul>
 */
public final class Replica<T> {

    private final StateKey<T> key;
    private final CgNetType<T> type;
    private final Executor sequence;
    private final Executor client;
    @Nullable
    private final CgObjectCodec<T> codec;
    /** Each field of the type, by index, and its codec key's setter where the type has a codec. */
    private final List<CgNetField<?>> fields;
    @Nullable
    private final BiConsumer<Object, Object>[] setters;

    /** The application's copy: each field's value, by index, and the instance they are written into. */
    private final Object[] store;
    @Nullable
    private final T model;

    private final Property<Boolean> present = Property.of(false);
    private final Property<Boolean> editable = Property.of(true);
    private final Map<Integer, Property<Object>> byField = new HashMap<>();
    private final List<Property<?>> byGetter = new ArrayList<>();
    private final List<Runnable> lists = new ArrayList<>();
    private final Map<Integer, Edited> edited = new HashMap<>();

    /** Client thread: the object, and the listener that hears its frames. */
    @Nullable
    private volatile CgNetObject obj;

    // ── What an inspector reads: counted always, one write each on the application's thread ─────────
    private volatile long sent, asked, refused, edits, editsRefused;
    /** The latest requests, kept only while an inspector is open. Guarded by itself. */
    private final ArrayDeque<Request> recent = new ArrayDeque<>();
    private static final int RECENT = 32;
    private static final AtomicInteger INSPECTORS = new AtomicInteger();
    @Nullable
    private Runnable listening;
    private final ConcurrentLinkedQueue<Frame> pool = new ConcurrentLinkedQueue<>();

    @SuppressWarnings("unchecked")
    private Replica(StateKey<T> key, Executor sequence, Executor client) {
        this.key = key;
        this.type = key.type();
        this.sequence = sequence;
        this.client = client;
        this.codec = type.codec();
        this.fields = type.fields();
        this.store = new Object[fields.size()];
        for (int i = 0; i < fields.size(); i++) store[i] = fallbackOf(fields.get(i));
        this.model = codec == null || codec.factory() == null ? null : codec.factory().get();
        if (codec != null) {
            setters = new BiConsumer[fields.size()];
            for (CgObjectCodec.Key<T, ?> k : codec.describe()) {
                int at = indexOf(k.key());
                if (at < 0) continue;
                CgObjectCodec.Key<T, Object> any = (CgObjectCodec.Key<T, Object>) k;
                setters[at] = (m, v) -> {
                    if (v instanceof CgNetList.Entries<?> entries) {
                        // a keyed list arrives as its entries: the instance holds a plain list of them
                        List<Object> rows = (List<Object>) entries.snapshot();
                        List<Object> held = any.setter() == null ? (List<Object>) any.getter().apply((T) m) : null;
                        if (held != null) {
                            held.clear();
                            held.addAll(rows);
                        } else if (any.setter() != null) {
                            ((BiConsumer<Object, Object>) (BiConsumer<?, ?>) any.setter()).accept(m, rows);
                        }
                        return;
                    }
                    if (any.setter() != null) ((BiConsumer<Object, Object>) (BiConsumer<?, ?>) any.setter()).accept(m, v);
                    else any.codec().decode(CgPlainOps.INSTANCE, any.codec().encode(CgPlainOps.INSTANCE, v), any.getter().apply((T) m));
                };
            }
        } else {
            setters = null;
        }
    }

    /**
     * A replica of {@code key}'s state, read on {@code sequence} (an application's thread), its object handed to it
     * later with {@link #bind}. {@code client} runs work on the client thread, where networked objects are touched.
     */
    public static <T> Replica<T> of(StateKey<T> key, Executor sequence, Executor client) {
        return new Replica<>(Objects.requireNonNull(key, "key"), Objects.requireNonNull(sequence, "sequence"),
                Objects.requireNonNull(client, "client"));
    }

    public StateKey<T> key() {
        return key;
    }

    // ── The object ──────────────────────────────────────────────────────────────────────────────

    /** Client thread: follows {@code obj} from now: its every field is copied over now, then each frame of changes. */
    public void bind(CgNetObject obj) {
        if (obj.type() != type) throw new IllegalArgumentException(obj + " is not a " + type.name());
        unbind();
        this.obj = obj;
        listening = type.onReceived((o, changed, count) -> {
            if (o == this.obj) post(o, changed, count);
        });
        int[] all = new int[fields.size()];
        for (int i = 0; i < all.length; i++) all[i] = i;
        post(obj, all, all.length);
    }

    /**
     * Stands {@code values} in for its object, with no server: each named field's plain value (a JSON tree's), the rest
     * their fallbacks. For a page in the harness or a test; what it sends goes nowhere.
     *
     * <pre>{@code
     * app.state(ACCOUNT_KEY).fixture(Map.of("gold", 40, "history", List.of("+40")));
     * }</pre>
     *
     * A name the type lacks is refused, naming it; again replaces the whole state.
     */
    @SuppressWarnings("unchecked")
    public void fixture(Map<String, Object> values) {
        for (String name : values.keySet()) {
            if (indexOf(name) < 0) throw new IllegalArgumentException(type.name() + " has no field " + name);
        }
        unbind();
        Frame frame = new Frame();
        frame.fill(fields.size());
        for (int i = 0; i < fields.size(); i++) {
            CgNetField<?> field = fields.get(i);
            frame.fields[i] = i;
            Object plain = values.get(field.name());
            CgCodec<Object> c = (CgCodec<Object>) field.codec();
            frame.values[i] = plain == null ? fallbackOf(field) : c != null ? c.decode(CgPlainOps.INSTANCE, plain) : number(plain, field.fallback());
        }
        frame.editable = true;
        sequence.execute(frame);
    }

    // a JSON number as the field's own primitive
    private static Object number(Object plain, @Nullable Object like) {
        if (!(plain instanceof Number n)) return plain;
        if (like instanceof Integer) return n.intValue();
        if (like instanceof Long) return n.longValue();
        if (like instanceof Float) return n.floatValue();
        if (like instanceof Double) return n.doubleValue();
        return plain;
    }

    /** Client thread: stops following its object; the application sees it gone ({@link #present()} false). */
    public void unbind() {
        if (listening != null) listening.run();
        listening = null;
        if (obj == null) return;
        obj = null;
        sequence.execute(() -> present.set(false));
    }

    /** Client thread: a frame copied into a pooled record and posted once. */
    private void post(CgNetObject o, int[] changed, int count) {
        Frame frame = pool.poll();
        if (frame == null) frame = new Frame();
        frame.fill(count);
        for (int i = 0; i < count; i++) {
            int f = changed[i];
            frame.fields[i] = f;
            frame.values[i] = copy(fields.get(f), o.get(fields.get(f)));
        }
        frame.editable = o.isEditable();
        sequence.execute(frame);
    }

    /** One frame of changes, crossing to the application: pooled, run there once. */
    private final class Frame implements Runnable {
        int[] fields = new int[8];
        Object[] values = new Object[8];
        int count;
        boolean editable;

        void fill(int n) {
            if (fields.length < n) {
                fields = new int[n];
                values = new Object[n];
            }
            count = n;
        }

        @Override
        public void run() {
            try {
                apply(this);
            } finally {
                Arrays.fill(values, 0, count, null);
                count = 0;
                pool.offer(this);
            }
        }
    }

    /** The application's thread: every value stored first, then each property in field order, then the rest. */
    private void apply(Frame frame) {
        for (int i = 0; i < frame.count; i++) {
            int f = frame.fields[i];
            Object value = frame.values[i];
            Edited e = edited.get(f);
            if (e != null && e.echo(value)) continue;
            store[f] = value;
            if (model != null && setters != null && setters[f] != null && value != null) setters[f].accept(model, value);
        }
        present.set(true);
        editable.set(frame.editable);
        // read from the store, which holds the whole frame: a listener of one field reads every other one's new value
        for (int i = 0; i < frame.count; i++) {
            Property<Object> p = byField.get(frame.fields[i]);
            if (p != null) p.refresh();
        }
        for (Property<?> p : byGetter) p.refresh();
        for (Runnable list : lists) list.run();
    }

    // ── Reading ─────────────────────────────────────────────────────────────────────────────────

    /** Whether its object has arrived and has not ended. */
    public Property<Boolean> present() {
        return present;
    }

    /** Whether this client may edit it, as the server told it as it started watching. */
    public Property<Boolean> editable() {
        return editable;
    }

    /** {@code field}'s value: its fallback until the object arrives. */
    @SuppressWarnings("unchecked")
    public <V> Property<V> value(CgNetField<V> field) {
        int at = fields.indexOf(field);
        if (at < 0) throw new IllegalArgumentException(type.name() + " has no field " + field.name());
        return (Property<V>) (Property<?>) byField.computeIfAbsent(at, i -> {
            Property<Object> p = Property.derived(() -> store[i]);
            p.refresh();
            return p;
        });
    }

    /** What {@code getter} reads of the instance, re-read when a frame lands. A type defined from a codec. */
    public <V> Property<V> value(Function<? super T, ? extends V> getter) {
        T m = requireModel();
        Property<V> p = Property.derived(() -> getter.apply(m));
        p.refresh();
        byGetter.add(p);
        return p;
    }

    /** What {@code getter} reads of the instance as a list, refilled when a frame changes it. */
    public <E> ObservableList<E> list(Function<? super T, ? extends List<E>> getter) {
        T m = requireModel();
        ObservableList<E> out = new ObservableList<>();
        List<E> now = getter.apply(m);
        if (now != null) out.setAll(now);
        lists.add(() -> {
            List<E> next = getter.apply(m);
            if (next == null) out.clear();
            else if (!next.equals(out.asUnmodifiableList())) out.setAll(next);
        });
        return out;
    }

    /**
     * A value the player changes: shown here at once and sent; the server's value is taken once it differs from what
     * was sent. One send is in flight per field; the last value set always sends. A refusal comes back as
     * {@link Property#reject}, which marks a bound control {@code :invalid}.
     *
     * <pre>{@code
     * Property<Boolean> sitting = pet.edited(p -> p.sitting, (p, v) -> p.sitting = v);
     * checkbox.bindBidirectional(Checkbox.CHECKED, sitting);
     * }</pre>
     */
    public <V> Property<V> edited(Function<? super T, ? extends V> getter, BiConsumer<? super T, ? super V> setter) {
        return editedAt(fieldOf(getter, setter), getter, setter);
    }

    /**
     * {@link #edited(Function, BiConsumer)} by field: what a document's two-way {@code bind} edits, for a type declared in
     * Java or from a file alike.
     *
     * <pre>{@code
     * Property<String> name = pet.edited((CgNetField<String>) PET.field("name"));
     * }</pre>
     */
    @SuppressWarnings("unchecked")
    public <V> Property<V> edited(CgNetField<V> field) {
        int at = fields.indexOf(field);
        if (at < 0) throw new IllegalArgumentException(type.name() + " has no field " + field.name());
        Edited e = edited.computeIfAbsent(at, Edited::new);
        Property<V> p = Property.derived(() -> (V) store[at], v -> {
            store[at] = v;
            e.send(v);
        });
        p.refresh();
        byGetter.add(p);
        e.property = (Property<Object>) (Property<?>) p;
        return p;
    }

    /** Its type. */
    public CgNetType<T> type() {
        return type;
    }

    @SuppressWarnings("unchecked")
    private <V> Property<V> editedAt(int at, Function<? super T, ? extends V> getter, BiConsumer<? super T, ? super V> setter) {
        T m = requireModel();
        Edited e = edited.computeIfAbsent(at, Edited::new);
        Property<V> p = Property.derived(() -> getter.apply(m), v -> {
            setter.accept(m, v);
            store[at] = v;
            e.send(v);
        });
        p.refresh();
        byGetter.add(p);
        e.property = (Property<Object>) (Property<?>) p;
        return p;
    }

    /** One edited field: what was sent, so an echo of an older value never moves it back. */
    private final class Edited {
        final int field;
        final ArrayDeque<Object> sent = new ArrayDeque<>();
        @Nullable
        Property<Object> property;
        boolean inFlight;
        @Nullable
        Object waiting;
        boolean hasWaiting;

        Edited(int field) {
            this.field = field;
        }

        /** Whether {@code incoming} is the echo of a value this replica sent: then the shown one stays. */
        boolean echo(@Nullable Object incoming) {
            for (Object s : sent) {
                if (!Objects.deepEquals(s, incoming)) continue;
                // the server settled on the last value sent: nothing more to wait for
                if (!inFlight && !hasWaiting && Objects.deepEquals(sent.peekLast(), incoming)) sent.clear();
                return true;
            }
            return false;
        }

        void send(Object value) {
            edits++;
            noted(fields.get(field).name(), "edit");
            sent.addLast(value);
            while (sent.size() > 16) sent.pollFirst();
            if (inFlight) {
                waiting = value;
                hasWaiting = true;
                return;
            }
            dispatch(value);
        }

        @SuppressWarnings("unchecked")
        private void dispatch(Object value) {
            inFlight = true;
            CgNetField<Object> f = (CgNetField<Object>) fields.get(field);
            client.execute(() -> {
                CgNetObject o = obj;
                if (o == null) {
                    sequence.execute(this::answered);
                    return;
                }
                o.edit(f, value).always(() -> sequence.execute(this::answered))
                        .onError(error -> sequence.execute(() -> {
                            editsRefused++;
                            noted(f.name(), "edit refused: " + error.code());
                            if (property != null) property.reject(error.code());
                        }));
            });
        }

        private void answered() {
            inFlight = false;
            if (!hasWaiting) return;
            Object next = waiting;
            hasWaiting = false;
            waiting = null;
            dispatch(next);
        }
    }

    /** The field a getter and setter pair are, found by setting a probe and seeing which key's encoding moved. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private <V> int fieldOf(Function<? super T, ? extends V> getter, BiConsumer<? super T, ? super V> setter) {
        T probe = requireModel();
        CgObjectCodec<T> c = Objects.requireNonNull(codec);
        T fresh = c.factory().get();
        V before = getter.apply(fresh);
        Map<String, Object> was = new HashMap<>();
        for (CgObjectCodec.Key<T, ?> k : c.describe()) was.put(k.key(), encode(k, fresh));
        V other = differentFrom(before, getter.apply(probe));
        setter.accept(fresh, other);
        for (CgObjectCodec.Key<T, ?> k : c.describe()) {
            if (!Objects.deepEquals(was.get(k.key()), encode(k, fresh))) {
                int at = indexOf(k.key());
                if (at >= 0) return at;
            }
        }
        throw new IllegalArgumentException("the setter given to edited changes no key of " + type.name());
    }

    @SuppressWarnings("unchecked")
    private static <V> V differentFrom(@Nullable V before, @Nullable V live) {
        if (live != null && !Objects.equals(live, before)) return live;
        if (before instanceof Boolean b) return (V) Boolean.valueOf(!b);
        if (before instanceof Integer i) return (V) Integer.valueOf(i + 1);
        if (before instanceof Long l) return (V) Long.valueOf(l + 1);
        if (before instanceof Float f) return (V) Float.valueOf(f + 1);
        if (before instanceof Double d) return (V) Double.valueOf(d + 1);
        if (before instanceof String s) return (V) (s + "\u0001");
        throw new IllegalArgumentException("edited needs a primitive or a string, or an instance already holding another value");
    }

    @SuppressWarnings("unchecked")
    private static <T> Object encode(CgObjectCodec.Key<T, ?> k, T instance) {
        Object v = ((Function<T, Object>) k.getter()).apply(instance);
        return v == null ? null : ((CgCodec<Object>) k.codec()).encode(CgPlainOps.INSTANCE, v);
    }

    // ── Binding by name ─────────────────────────────────────────────────────────────────────────

    /**
     * What {@link #bindByName} bound, and what it could not: each widget field matched to a key, each matched one it
     * left alone with why, and the fields no key matches, counted.
     */
    public record Report(Map<String, String> bound, Map<String, String> skipped, List<String> unmatched) {
        /** One line per bound or skipped field: what a host logs. */
        public List<String> lines() {
            List<String> out = new ArrayList<>();
            for (Map.Entry<String, String> e : bound.entrySet()) out.add("bound   " + e.getKey() + " <- " + e.getValue());
            for (Map.Entry<String, String> e : skipped.entrySet()) out.add("SKIPPED " + e.getKey() + ": " + e.getValue());
            return out;
        }
    }

    /**
     * Binds each widget field of {@code view} to the codec key of its name, through the widget's primary slot: both
     * ways for a key a watcher may edit, the value alone for a read-only or server-only one. What it could not bind
     * it says, field by field.
     *
     * <pre>{@code
     * final class PetView extends UIElement { final TextField name = ...; final Slider maxHealth = ...; }
     * Replica.Report report = pet.bindByName(view);
     * report.lines().forEach(LOGGER::info);
     * }</pre>
     *
     * <ul>
     *   <li>A widget is bound only through its contract's {@code primary()}: a widget with no primary is skipped,
     *       never guessed.</li>
     *   <li>A field null when called is skipped: a view builds its widgets in its constructor.</li>
     * </ul>
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public Report bindByName(Object view) {
        CgObjectCodec<T> c = codec;
        if (c == null) throw new IllegalStateException(type.name() + " is declared field by field: bind its fields by hand");
        Map<String, CgObjectCodec.Key<T, ?>> keys = new HashMap<>();
        for (CgObjectCodec.Key<T, ?> k : c.describe()) keys.put(k.key(), k);
        Map<String, String> bound = new LinkedHashMap<>(), skipped = new LinkedHashMap<>();
        List<String> unmatched = new ArrayList<>();
        for (Field f : WidgetFields.of(view.getClass(), level -> true)) {
            String name = f.getName();
            CgObjectCodec.Key<T, Object> k = (CgObjectCodec.Key<T, Object>) keys.get(name);
            int at = indexOf(name);
            if (k == null || at < 0) {
                unmatched.add(name);
                continue;
            }
            UIElement widget;
            try {
                f.setAccessible(true);
                widget = (UIElement) f.get(view);
            } catch (ReflectiveOperationException | RuntimeException blocked) {
                skipped.put(name, "unreadable: " + blocked);
                continue;
            }
            if (widget == null) {
                skipped.put(name, "null when bound: a view builds its widgets in its constructor");
                continue;
            }
            WidgetContract<?> contract = WidgetContracts.of(widget);
            State slot = contract == null ? null : contract.primary();
            if (slot == null) {
                skipped.put(name, contract == null ? "no contract for " + widget.getClass().getSimpleName()
                        : "contract '" + contract.name() + "' has no primary slot: bind it by hand");
                continue;
            }
            CgObjectCodec.Policy policy = k.policy();
            if (policy.readOnly() || policy.serverOnly() || k.setter() == null) {
                widget.bind(slot, value((Function<T, Object>) k.getter()));
                bound.put(name, name + " (read only)");
            } else {
                widget.bindBidirectional(slot, editedAt(at, (Function<T, Object>) k.getter(), (BiConsumer) k.setter()));
                bound.put(name, name);
            }
        }
        return new Report(bound, skipped, unmatched);
    }

    // ── Asking ──────────────────────────────────────────────────────────────────────────────────

    /** Sends {@code command} to the server, fire and forget. */
    public <P> void send(CgNetCommand<P> command, @Nullable P value) {
        sent++;
        noted(command.name(), "sent");
        client.execute(() -> {
            CgNetObject o = obj;
            if (o != null) o.send(command, value);
        });
    }

    /** A request in flight: its answer, and whether it is still waiting. */
    public record Asked<R>(CgReply<R> reply, Property<Boolean> pending) {
    }

    /**
     * Asks {@code call} of the server. {@code pending} is true from now until the answer, a refusal or the timeout, all
     * on the application's thread: a button disabled by it does not send twice.
     *
     * <pre>{@code
     * Replica.Asked<Integer> buying = shop.call(BUY, 2);
     * buy.setEnabled(false);
     * buying.pending().changed.connect((was, now) -> buy.setEnabled(!now));   // enabled again at the answer
     * buying.reply().then(left -> stock.setText(left + " left"));
     * }</pre>
     */
    public <A, R> Asked<R> call(CgNetCall<A, R> call, @Nullable A value) {
        CgPendingReply<R> answer = new CgPendingReply<>(null);
        Property<Boolean> pending = Property.of(true);
        asked++;
        String name = call.name();
        answer.then(result -> noted(name, "answered")).onError(error -> {
            refused++;
            noted(name, "refused: " + error.code());
        });
        client.execute(() -> {
            CgNetObject o = obj;
            if (o == null) {
                sequence.execute(() -> {
                    pending.set(false);
                    answer.fail(new CgReplyError(CgNetCommand.REFUSED_GONE, "not arrived"));
                });
                return;
            }
            o.call(call, value)
                    .then(result -> sequence.execute(() -> {
                        pending.set(false);
                        answer.resolve(result);
                    }))
                    .onError(error -> sequence.execute(() -> {
                        pending.set(false);
                        answer.fail(error);
                    }));
        });
        return new Asked<>(answer, pending);
    }

    /** {@code listener}, on the application's thread, with each {@code event} its object receives. */
    public <P> void on(CgNetEvent<P> event, Consumer<? super P> listener) {
        type.onEvent(event, (o, payload) -> {
            if (o == obj) sequence.execute(() -> listener.accept(payload));
        });
    }

    // ── Inspection ──────────────────────────────────────────────────────────────────────────────

    /** One request this replica made, and what became of it. */
    public record Request(String name, String outcome, long atMillis) {
    }

    /**
     * What an inspector shows of a replica: its key and type, whether it has arrived, each field's value, how many
     * properties read it, what it asked and what was refused, and the bytes its object has cost.
     */
    public record Inspection(String key, String type, boolean present, boolean editable, Map<String, Object> fields,
                             int bound, long sent, long asked, long refused, long edits, long editsRefused, long bytes,
                             List<Request> recent, List<Counted> declared) {
    }

    /**
     * One of its type's commands or calls, and what the server dropped and counted of it: in this process, so a
     * single-player game's or a test rig's; a dedicated server keeps its own.
     */
    public record Counted(String name, long refused, long dropped, long malformed) {
    }

    /**
     * Its state now, for an inspector. Read from any thread: the counts and fields are the latest the application's
     * thread wrote.
     *
     * <pre>{@code
     * Disposable open = Replica.inspecting();           // recent requests kept from now
     * Replica.Inspection now = bank.inspect();
     * show(now.fields(), now.refused(), now.bytes());
     * open.dispose();
     * }</pre>
     */
    public Inspection inspect() {
        Map<String, Object> values = new LinkedHashMap<>();
        for (int i = 0; i < fields.size(); i++) values.put(fields.get(i).name(), store[i]);
        List<Request> last;
        synchronized (recent) {
            last = List.copyOf(recent);
        }
        List<Counted> declared = new ArrayList<>();
        for (CgNetCommand<?> c : type.commands()) declared.add(new Counted(c.name(), c.refused(), c.dropped(), c.malformed()));
        CgNetObject o = obj;
        return new Inspection(key.name(), type.name(), present.get(), editable.get(), values,
                byGetter.size() + byField.size() + edited.size(), sent, asked, refused, edits, editsRefused,
                o == null ? 0 : o.bytesReceived(), last, declared);
    }

    /**
     * Opens an inspection: while any is open, every replica keeps its latest requests; closed, they keep nothing but
     * their counts.
     */
    public static Disposable inspecting() {
        INSPECTORS.incrementAndGet();
        boolean[] closed = {false};
        return () -> {
            if (closed[0]) return;
            closed[0] = true;
            INSPECTORS.decrementAndGet();
        };
    }

    private void noted(String name, String outcome) {
        if (INSPECTORS.get() == 0) return;
        synchronized (recent) {
            recent.addLast(new Request(name, outcome, System.currentTimeMillis()));
            while (recent.size() > RECENT) recent.pollFirst();
        }
    }

    /** A draft of its instance: edited here, sent only by {@link Draft#commit}. Read whole, once it has arrived. */
    public Draft<T> draft() {
        if (!present.get()) throw new IllegalStateException(key + " has not arrived: a draft starts from the whole of it");
        return new Draft<>(this, Objects.requireNonNull(codec, "a draft needs a type defined from a codec"), requireModel());
    }

    /** Client thread: sends {@code keys} of {@code changed} as one edit; answered on the application's thread. */
    CgReply<Boolean> commit(T changed, List<String> keys) {
        CgPendingReply<Boolean> answer = new CgPendingReply<>(null);
        client.execute(() -> {
            CgNetObject o = obj;
            if (o == null) {
                sequence.execute(() -> answer.fail(new CgReplyError(CgNetCommand.REFUSED_GONE, "not arrived")));
                return;
            }
            type.edit(o, changed, keys)
                    .then(ok -> sequence.execute(() -> answer.resolve(ok)))
                    .onError(error -> sequence.execute(() -> answer.fail(error)));
        });
        return answer;
    }

    // ── Helpers ─────────────────────────────────────────────────────────────────────────────────

    private T requireModel() {
        if (model == null) throw new IllegalStateException(type.name() + " is read by its fields: define it from a codec to read it by getter");
        return model;
    }

    private int indexOf(String name) {
        for (int i = 0; i < fields.size(); i++) if (fields.get(i).name().equals(name)) return i;
        return -1;
    }

    @Nullable
    private static Object fallbackOf(CgNetField<?> field) {
        return field.fallback();
    }

    /** A value as it crosses threads: a value field's copied through its codec, never the client's instance. */
    @SuppressWarnings("unchecked")
    @Nullable
    private static Object copy(CgNetField<?> field, @Nullable Object value) {
        CgCodec<Object> c = (CgCodec<Object>) field.codec();
        if (value == null || c == null) return value;
        return c.decode(CgPlainOps.INSTANCE, c.encode(CgPlainOps.INSTANCE, value));
    }
}
