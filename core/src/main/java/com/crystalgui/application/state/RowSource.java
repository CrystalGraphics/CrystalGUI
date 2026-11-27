package com.crystalgui.application.state;

import java.util.List;

/**
 * A long collection the server holds, which a viewer sees a window of through a {@link RowWindow}.
 *
 * <pre>{@code
 * RowSource<Line> log = new RowSource<>() {
 *     public int count()                    { return machine.log().size(); }
 *     public List<Line> rows(int from, int to) { return machine.log(from, to); }
 *     public long version()                 { return machine.logVersion(); }
 * };
 * }</pre>
 *
 * <pre>{@code
 * RowSource<Line> fixed = RowSource.of(lines);    // a list, re-read every tick
 * }</pre>
 *
 * <ul>
 *   <li>{@link #rows} runs on the server's tick while the window is watched: a slice, never a query.</li>
 *   <li>Without {@link #version} the window re-reads its rows every tick; with it, only when it moves or the
 *       version does.</li>
 * </ul>
 */
public interface RowSource<T> {

    /** How many rows there are. */
    int count();

    /** The rows in {@code [from, to)}, clamped to what exists. */
    List<T> rows(int from, int to);

    /** A number that changes whenever a row does, or -1 to be re-read every tick. */
    default long version() {
        return -1;
    }

    /** Over {@code list}, read where it stands each tick. */
    static <T> RowSource<T> of(List<T> list) {
        return new RowSource<>() {
            @Override
            public int count() {
                return list.size();
            }

            @Override
            public List<T> rows(int from, int to) {
                int start = Math.max(0, Math.min(from, list.size()));
                return List.copyOf(list.subList(start, Math.max(start, Math.min(to, list.size()))));
            }
        };
    }
}
