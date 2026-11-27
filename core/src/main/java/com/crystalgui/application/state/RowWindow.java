package com.crystalgui.application.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.core.property.Property;
import com.crystalgui.widget.collection.list.ListView;

/**
 * A list too long to send, shown a window at a time: each viewer's window is a per-player object whose bounds the
 * client sets as it scrolls, and the server fills it with those rows alone, keyed, so only what changed crosses.
 *
 * <pre>{@code
 * public static final RowWindow<Line> LOG = RowWindow.of("mymod:machine/log", Line.CODEC, Line::index);
 *
 * KIND = ApplicationKind.define("mymod:machine").perPlayer(LOG.type())...build();
 * KIND.onOpen(session -> LOG.serve(session, machine.logSource()));       // the server
 *
 * RowWindow.Rows<Line> rows = LOG.rows(app);                              // the client
 * ListView<Line> view = new ListView<>(rows.model()).setRenderer(...);
 * rows.follow(view);
 * }</pre>
 *
 * <ul>
 *   <li>The kind must list {@link #type()} with {@code .perPlayer}, or {@link #serve} throws.</li>
 *   <li>A row not yet arrived is {@code null} in {@link Rows#model()}: a renderer draws a placeholder for it. A row
 *       scrolled away keeps what it last showed until the window covers it again.</li>
 *   <li>A window is at most {@link #MAX_SIZE} rows, whatever a client asks.</li>
 * </ul>
 */
public final class RowWindow<T> {

    /** The most rows one window holds. */
    public static final int MAX_SIZE = 512;
    /** Rows asked for either side of what a list shows, so a small scroll is already there. */
    static final int MARGIN = 16;

    private final CgNetType<Window<T>> type;

    private RowWindow(CgNetType<Window<T>> type) {
        this.type = type;
    }

    /** A window over rows of {@code rows}, each keyed by {@code key}, which must not change for a row's life. */
    public static <T> RowWindow<T> of(String name, CgCodec<T> rows, Function<? super T, ?> key) {
        CgObjectCodec<Window<T>> codec = CgCodecs.<Window<T>>object(Window::new)
                .field("from", CgCodecs.INT, CgObjectCodec.readsInt(w -> w.from), (w, v) -> w.from = v)
                .field("size", CgCodecs.INT, CgObjectCodec.readsInt(w -> w.size), (w, v) -> w.size = v)
                .field("total", CgCodecs.INT, CgObjectCodec.readsInt(Window::total), (w, v) -> w.total = v)
                .field("at", CgCodecs.INT, CgObjectCodec.readsInt(Window::at), (w, v) -> w.at = v)
                .field("rows", CgCodecs.keyedListOf(rows, key), Window::rows, (w, v) -> w.rows = v)
                .range("from", 0, Integer.MAX_VALUE).range("size", 0, MAX_SIZE)
                .readOnly("total").readOnly("at").readOnly("rows").build();
        // COMPARED ON TOUCH: a window encoded each tick to find its rows unchanged would cost a quiet tick a list's
        // encoding a viewer; a window touches itself when its rows move, and a client's edit of its bounds touches it
        return new RowWindow<>(CgNetType.define(name, codec).comparesOnTouch().build());
    }

    /** The per-player type the kind lists with {@code .perPlayer}. */
    public CgNetType<Window<T>> type() {
        return type;
    }

    /** Server: fills {@code session}'s window from {@code source}, from its next tick. */
    public void serve(AppSession session, RowSource<T> source) {
        Window<T> window = session.state(type);
        if (window == null) throw new IllegalStateException(session.kind().id() + " does not list " + type.name() + " with perPlayer");
        window.source = Objects.requireNonNull(source, "source");
        window.type = type;
    }

    /** Client: {@code app}'s rows, as long as the whole list. */
    public Rows<T> rows(AppContext app) {
        return new Rows<>(app.state(type));
    }

    /** One viewer's window: the bounds its client sets, and the rows the server put in it. */
    public static final class Window<T> {
        int from, size;
        int total, at;
        List<T> rows = new ArrayList<>();
        // the server's alone: never encoded
        @Nullable
        RowSource<T> source;
        @Nullable
        CgNetType<Window<T>> type;
        private long seen = Long.MIN_VALUE;

        int total() {
            refresh();
            return total;
        }

        int at() {
            refresh();
            return at;
        }

        List<T> rows() {
            refresh();
            return rows;
        }

        // on the server: the rows of the asked bounds, read again only once something moved
        private void refresh() {
            RowSource<T> s = source;
            if (s == null) return;
            int count = s.count();
            int start = Math.max(0, Math.min(from, count));
            int end = Math.min(count, start + Math.min(Math.max(size, 0), MAX_SIZE));
            long version = s.version();
            if (version != -1 && version == seen && count == total && start == at && end - start == rows.size()) return;
            seen = version;
            total = count;
            at = start;
            rows = s.rows(start, end);
            if (type != null) type.touch(this);
        }
    }

    /** A client's view of the whole list: {@link #model()} to show, {@link #showing} or {@link #follow} to scroll. */
    public static final class Rows<T> {

        private final ObservableList<T> model = new ObservableList<>();
        private final Property<Integer> total, at;
        private final ObservableList<T> arrived;
        private final Property<Integer> from, size;

        Rows(Replica<Window<T>> replica) {
            total = replica.value(Window::total);
            at = replica.value(Window::at);
            arrived = replica.list(Window::rows);
            from = replica.edited(w -> w.from, (w, v) -> w.from = v);
            size = replica.edited(w -> w.size, (w, v) -> w.size = v);
            total.changed.connect((was, now) -> sync());
            at.changed.connect((was, now) -> sync());
            arrived.onChange(change -> sync());
            sync();
        }

        /** As long as the list, a row not yet arrived {@code null}. What a {@code ListView} is built over. */
        public ObservableList<T> model() {
            return model;
        }

        /** How many rows the server's list holds. */
        public int total() {
            return model.size();
        }

        /** Asks for rows {@code first} to {@code last}, with a margin either side; nothing is sent when they stay. */
        public void showing(int first, int last) {
            if (first < 0 || last < first) return;
            int start = Math.max(0, first - MARGIN);
            int want = Math.min(MAX_SIZE, last - start + 1 + MARGIN);
            if (!Objects.equals(from.get(), start)) from.set(start);
            if (!Objects.equals(size.get(), want)) size.set(want);
        }

        /** Asks for what {@code view} shows, as it scrolls. */
        public void follow(ListView<?> view) {
            view.onWindowMoved.connect(() -> showing(view.firstShown(), view.lastShown()));
            showing(view.firstShown(), view.lastShown());
        }

        private void sync() {
            int n = total.get() == null ? 0 : total.get();
            while (model.size() > n) model.removeAt(model.size() - 1);
            if (model.size() < n) {
                List<T> grown = new ArrayList<>(model.asUnmodifiableList());
                while (grown.size() < n) grown.add(null);
                model.setAll(grown);
            }
            int start = at.get() == null ? 0 : at.get();
            for (int i = 0; i < arrived.size() && start + i < n; i++) {
                T row = arrived.get(i);
                if (!Objects.equals(model.get(start + i), row)) model.set(start + i, row);
            }
        }
    }
}
