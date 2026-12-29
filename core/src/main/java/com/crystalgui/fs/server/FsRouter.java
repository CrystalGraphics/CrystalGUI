package com.crystalgui.fs.server;

import com.crystalgraphics.net.protocol.CgCall;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsMethod;
import com.crystalgui.fs.CgFileSystemException;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Serves {@link FsMethod}s over one connection: decodes, runs, encodes, and turns what is thrown into the error
 * the client understands.
 *
 * <pre>{@code
 * router.answer(FsMethods.CAPABILITIES, request -> capabilities());      // at once
 * router.file(FsMethods.STAT, request -> FileTask.of(() -> stat(...)));  // reads the disk
 * }</pre>
 */
final class FsRouter<T> {

    private final WorkspaceBinding.Registrar<T> registry;
    private final CgDynamicOps<T> ops;
    private final Supplier<FileLane> lane;
    private final Supplier<FsRefusal> closed;

    /** @param closed why nothing is served on this connection, or null */
    FsRouter(WorkspaceBinding.Registrar<T> registry, CgDynamicOps<T> ops, Supplier<FileLane> lane,
             Supplier<FsRefusal> closed) {
        this.registry = registry;
        this.ops = ops;
        this.lane = lane;
        this.closed = closed;
    }

    /** A request that touches no disk. */
    <A, R> void answer(FsMethod<A, R> method, Function<A, R> now) {
        file(method, request -> FileTask.done(now.apply(request)));
    }

    /** {@code plan} runs on the server thread, where permission is checked, and returns the work. */
    <A, R> void file(FsMethod<A, R> method, Function<A, FileTask<R>> plan) {
        serve(method, closed, plan);
    }

    /** A request served even on a closed connection: the greeting that closes it. */
    <A, R> void greeting(FsMethod<A, R> method, Function<A, R> now) {
        serve(method, () -> null, request -> FileTask.done(now.apply(request)));
    }

    private <A, R> void serve(FsMethod<A, R> method, Supplier<FsRefusal> gate, Function<A, FileTask<R>> plan) {
        registry.register(method.name(), (args, respond) -> {
            try {
                FsRefusal refused = gate.get();
                if (refused != null) throw refused;
                A request = method.args().decode(ops, args.encode());
                plan.apply(request).start(lane.get(),
                        result -> respond.ok(new CgStateMap<>(ops, method.result().encode(ops, result))),
                        failure -> fail(respond, failure));
            } catch (RuntimeException failure) {
                fail(respond, failure);
            }
        });
    }

    private void fail(CgCall.Responder<T> respond, RuntimeException failure) {
        if (failure instanceof FsRefusal refusal) {
            respond.fail(refusal.getMessage());
        } else if (failure instanceof WorkspaceConflictException conflict) {
            respond.fail(FsError.CONFLICT + " " + conflict.getActualEtag());
        } else if (failure instanceof CgFileSystemException failed) {
            respond.fail(FsError.of(failed.getError(), failed.getMessage()).code() + " " + failed.getMessage());
        } else {
            respond.fail(FsError.FAILED + " " + failure);
        }
    }
}
