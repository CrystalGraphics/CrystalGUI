package com.crystalgui.fs.client;

import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgDynamicOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.fs.protocol.FsMethod;

import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * <b>One typed call across the wire, as a {@link CgReply}</b> — and the coalescing that goes with it.
 *
 * <p>Every call this client makes goes through here, which buys three things at once. A key
 * <b>coalesces</b>: a second caller asking the same question while the first is in flight gets the same
 * reply rather than a second round trip. A {@link CgReply} can be <b>cancelled</b>, which withdraws the
 * request from the router. And a failure is <b>parsed once</b>, into an {@link FsError} carrying its
 * code and its etag as fields rather than as a sentence to split.</p>
 */
final class FsCall<T> {

    /** How a message reaches the far side. The connection's {@code call}, in production. */
    public interface Caller<T> {
        void call(String method, @Nullable CgStateMap<T> args,
                  Consumer<CgStateMap<T>> onResult, Consumer<String> onError);
    }

    private Caller<T> caller;
    private final CgDynamicOps<T> ops;
    private final Health health;

    /**
     * Calls in flight, by key.
     *
     * <p>The key is the question, not the method — {@code read:proj:a.txt}. Two tabs opening one file
     * on the same frame, the explorer and the index both listing one directory, a save and the reload
     * it triggers: all of them ask the same thing twice, and one of the two is waste.</p>
     */
    private final Map<String, CgPendingReply<?>> inFlight = new LinkedHashMap<>();

    FsCall(Caller<T> caller, CgDynamicOps<T> ops, Health health) {
        this.caller = caller;
        this.ops = ops;
        this.health = health;
    }

    /**
     * Points this at a new wire.
     *
     * <p>Anything in flight over the old one is failed rather than left pending: its answer is never
     * coming, and a reply that never settles is a batch that never completes and a spinner that never
     * comes down.</p>
     */
    private boolean replacing;

    /** True while {@link #rebind} fails what was in flight: that failure says nothing about the request. */
    boolean replacing() {
        return replacing;
    }

    void rebind(Caller<T> next) {
        this.caller = next;
        replacing = true;
        try {
            for (CgPendingReply<?> pending : new java.util.ArrayList<>(inFlight.values())) {
                pending.fail(FsError.of(FsError.FAILED, "the connection was replaced"));
            }
        } finally {
            replacing = false;
        }
        inFlight.clear();
    }

    /** A call nothing else could be asking. Mutations, which must never coalesce. */
    <A, R> CgReply<R> send(FsMethod<A, R> method, A args) {
        CgPendingReply<R> reply = new CgPendingReply<>(null);
        dispatch(method, args, reply);
        return reply;
    }

    /**
     * A call that is the same question as any other with this key.
     *
     * <p>Reads only. A mutation with the same shape as another is still a second mutation — coalescing
     * two writes would be dropping one.</p>
     */
    @SuppressWarnings("unchecked")
    <A, R> CgReply<R> coalesced(String key, FsMethod<A, R> method, A args) {
        CgPendingReply<R> existing = (CgPendingReply<R>) inFlight.get(key);
        if (existing != null && !existing.isDone()) return existing;

        CgPendingReply<R> reply = new CgPendingReply<>(null);
        inFlight.put(key, reply);
        reply.always(() -> inFlight.remove(key, reply));
        dispatch(method, args, reply);
        return reply;
    }

    private <A, R> void dispatch(FsMethod<A, R> method, A args, CgPendingReply<R> reply) {
        CgStateMap<T> encoded = args == null ? null
                : new CgStateMap<>(ops, method.args().encode(ops, args));
        // TIMED HERE, at the one door every call goes through -- which is the whole reason there is one.
        long stamp = health.asked();
        caller.call(method.name(), encoded,
                result -> {
                    health.answered(stamp);
                    try {
                        reply.resolve(result == null ? null : method.result().decode(ops, result.encode()));
                    } catch (RuntimeException undecodable) {
                        // A payload this build cannot read is a protocol failure, not a file one --
                        // reported as itself rather than as a missing file, which is what a caller
                        // would otherwise show the person.
                        reply.fail(FsError.of(FsError.FAILED,
                                "could not decode the answer to " + method.name() + ": " + undecodable));
                    }
                },
                error -> {
                    CgReplyError failure = parse(error);
                    health.failed(failure);
                    reply.fail(failure);
                });
    }

    /**
     * Turns the wire's {@code CODE detail} into a failure: the one place a failure string is read, so a
     * conflict's etag reaches callers as {@link FsError#actualEtag} rather than by splitting a sentence.
     */
    static CgReplyError parse(@Nullable String error) {
        if (error == null || error.isEmpty()) return FsError.of(FsError.FAILED, "no reason given");
        int space = error.indexOf(' ');
        String code = space < 0 ? error : error.substring(0, space);
        String detail = space < 0 ? "" : error.substring(space + 1);
        if (FsError.CONFLICT.equals(code)) {
            // The detail IS the etag on a conflict -- which is exactly the coupling the structured
            // error removes, and which stays here for as long as the far side may be an older build.
            return FsError.conflict("the file changed since you last read it", detail);
        }
        return FsError.of(code, detail);
    }
}
