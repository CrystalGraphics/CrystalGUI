package com.crystalgui.application.session;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgui.application.ApplicationKind;

/**
 * A kind's server side: what its {@code onAsk}, {@code onOpen}, {@code onCall} and {@code onNotify} registered. Reached
 * through the kind's own methods; nothing else makes one.
 *
 * <pre>{@code
 * Shop.KIND.onAsk(ask -> ask.open().on(Shop.STOCK, stockOf(ask.player())).show());
 * Shop.KIND.onCall("shop/search", (session, payload, reply) -> reply.ok(out -> out.putInt("found", 3)));
 * }</pre>
 */
public final class KindHandlers {

    private static final Map<String, KindHandlers> BY_KIND = new ConcurrentHashMap<>();

    final ApplicationKind kind;
    @Nullable
    volatile Consumer<AppSession.Ask> ask;
    final List<Consumer<AppSession>> opens = new CopyOnWriteArrayList<>();
    final Map<String, AppSession.CallHandler> calls = new ConcurrentHashMap<>();
    final Map<String, AppSession.NotifyHandler> notifies = new ConcurrentHashMap<>();
    final Map<String, AppSession.CommandHandler> commands = new ConcurrentHashMap<>();

    private KindHandlers(ApplicationKind kind) {
        this.kind = kind;
    }

    /** {@code kind}'s handlers, made on first use. */
    public static KindHandlers of(ApplicationKind kind) {
        return BY_KIND.computeIfAbsent(kind.id(), id -> new KindHandlers(kind));
    }

    /** The handlers of the kind named {@code id}, or null where it registered none. */
    @Nullable
    static KindHandlers byId(String id) {
        return BY_KIND.get(id);
    }

    /** @see ApplicationKind#onAsk */
    public void onAsk(Consumer<AppSession.Ask> handler) {
        this.ask = handler;
    }

    /** @see ApplicationKind#onOpen */
    public void onOpen(Consumer<AppSession> handler) {
        opens.add(handler);
    }

    /** @see ApplicationKind#onCall */
    public void onCall(String name, AppSession.CallHandler handler) {
        calls.put(name, handler);
    }

    /** @see ApplicationKind#onNotify */
    public void onNotify(String name, AppSession.NotifyHandler handler) {
        notifies.put(name, handler);
    }

    public void onServerCommand(String id, AppSession.CommandHandler handler) {
        commands.put(id, handler);
    }
}
