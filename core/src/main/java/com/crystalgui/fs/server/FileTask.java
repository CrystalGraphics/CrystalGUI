package com.crystalgui.fs.server;

import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A request's answer in steps: disk work on the file thread, what follows it on the server thread.
 *
 * <pre>{@code
 * return FileTask.of(() -> files.write(path, content))     // file thread
 *         .then(etag -> hub.noteChanged(path, etag))       // server thread
 *         .map(FsMessages.EtagResponse::new);
 * }</pre>
 */
@FunctionalInterface
interface FileTask<R> {

    void start(FileLane lane, Consumer<R> done, Consumer<RuntimeException> failed);

    static <R> FileTask<R> of(Supplier<R> work) {
        return (lane, done, failed) -> lane.run(() -> {
            R result;
            try {
                result = work.get();
            } catch (RuntimeException thrown) {
                lane.onServer(() -> failed.accept(thrown));
                return;
            }
            lane.onServer(() -> done.accept(result));
        });
    }

    /** Work on a lane of its own, whichever lane the request runs on. */
    static <R> FileTask<R> on(FileLane own, Supplier<R> work) {
        FileTask<R> task = of(work);
        return (lane, done, failed) -> task.start(own, done, failed);
    }

    /** Already known: nothing to read. */
    static <R> FileTask<R> done(R result) {
        return (lane, done, failed) -> done.accept(result);
    }

    default FileTask<R> then(Consumer<R> onServer) {
        return map(result -> {
            onServer.accept(result);
            return result;
        });
    }

    default <S> FileTask<S> map(Function<R, S> onServer) {
        return next(result -> done(onServer.apply(result)));
    }

    /** Another step, planned on the server thread from this one's result. */
    default <S> FileTask<S> next(Function<R, FileTask<S>> onServer) {
        return (lane, done, failed) -> start(lane, result -> {
            FileTask<S> following;
            try {
                following = onServer.apply(result);
            } catch (RuntimeException thrown) {
                failed.accept(thrown);
                return;
            }
            following.start(lane, done, failed);
        }, failed);
    }
}
