package com.crystalgui.application.session;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import java.util.function.Consumer;
import javax.annotation.Nullable;

import org.apache.logging.log4j.Logger;

import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.CgPeer;
import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.net.CgRequest;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.CrystalGuiCore;

/** One player's open sessions, on the server: ticked with its connection, ended with it. */
final class ServerSessions {

    private static final Logger LOGGER = CrystalGuiCore.LOGGER;
    /** Each session by its object's instance: what the session object's commands and calls are handed. */
    // Threads: guarded by itself
    private static final Map<SessionWire.SessionData, AppSession> BY_DATA = new IdentityHashMap<>();
    /** By-name messages logged once each, by kind and name. */
    private static final Set<String> UNHANDLED = ConcurrentHashMap.newKeySet();
    static final AtomicLong UNSUPPORTED = new AtomicLong();

    final CgProtocolConnection<Object> connection;
    final List<AppSession> open = new ArrayList<>();
    /** Kinds this player's client said it cannot show. */
    final Set<String> unsupported = new HashSet<>();
    /** Notices waiting for the tick, so an {@code at} after {@code notifyUser} lands first. */
    final List<AppSession.Notice> notices = new ArrayList<>();

    private ServerSessions(CgProtocolConnection<Object> connection) {
        this.connection = connection;
        connection.onTick(this::tick);
        connection.onClosed(reason -> {
            for (AppSession session : List.copyOf(open)) session.end(CloseReason.CONNECTION_LOST, reason, false);
        });
    }

    static ServerSessions of(CgProtocolConnection<Object> connection) {
        return connection.attachment(ServerSessions.class, ServerSessions::new);
    }

    static ServerSessions of(CgPeer peer) {
        CgProtocolConnection<Object> connection = CgNetwork.forPlayer(peer.id());
        if (connection == null) throw new IllegalStateException(peer + " has no connection");
        return of(connection);
    }

    void add(AppSession session) {
        open.add(session);
        synchronized (BY_DATA) {
            BY_DATA.put(session.data, session);
        }
    }

    void ended(AppSession session) {
        open.remove(session);
        synchronized (BY_DATA) {
            BY_DATA.remove(session.data);
        }
    }

    private void tick() {
        if (!notices.isEmpty()) {
            for (AppSession.Notice notice : notices) notice.send(connection);
            notices.clear();
        }
        // BACKWARD, NO COPY: a session's tick may end it, removing it from the list; a quiet tick allocates nothing
        for (int i = open.size() - 1; i >= 0; i--) {
            if (i < open.size()) open.get(i).tick();
        }
    }

    /** An open session of {@code kind} over the same states, to bring forward rather than open twice. */
    @Nullable
    AppSession sameAs(ApplicationKind kind, Collection<CgNetObject> objects, Collection<Object> models) {
        for (AppSession session : open) {
            if (session.kind != kind || !session.isOpen()) continue;
            if (kind.isSingleInstance()) return session;
            if (session.states.values().containsAll(objects) && sameModels(session.plainModels, models)) return session;
        }
        return null;
    }

    private static boolean sameModels(List<Object> held, Collection<Object> asked) {
        if (held.size() != asked.size()) return false;
        for (Object model : asked) {
            boolean found = false;
            for (Object h : held) found |= h == model;
            if (!found) return false;
        }
        return true;
    }

    // ── From the client ─────────────────────────────────────────────────────────────────────────

    /** A client's ask, answered by its kind's {@code onAsk}: an open, or a refusal. */
    void asked(SessionWire.Open open) {
        CgPeer peer = (CgPeer) connection.peer();
        KindHandlers handlers = KindHandlers.byId(open.kind());
        if (handlers == null || handlers.ask == null) {
            refuse(open.asked(), "no onAsk for " + open.kind());
            return;
        }
        AppSession.Ask ask = new AppSession.Ask(handlers.kind, peer, open.route(), open.asked(), connection);
        try {
            handlers.ask.accept(ask);
        } catch (RuntimeException failed) {
            LOGGER.error("[cgui] the onAsk of {} failed", open.kind(), failed);
            if (!ask.answered) refuse(open.asked(), "its onAsk failed");
            return;
        }
        if (!ask.answered) refuse(open.asked(), "nothing was opened");
    }

    private void refuse(int token, String reason) {
        SessionWire.CLOSE.send(connection, new SessionWire.Close(0, token, CloseReason.REFUSED.name(), reason));
    }

    /** The client ended a session: closed by its player, unable to show it, or its state never arrived. */
    void closedByClient(SessionWire.Close close) {
        for (AppSession session : List.copyOf(open)) {
            if (session.id() != close.session()) continue;
            CloseReason reason = CloseReason.parse(close.reason());
            if (reason == CloseReason.UNSUPPORTED) {
                unsupported.add(session.kind.id());
                UNSUPPORTED.incrementAndGet();
            }
            session.end(reason == CloseReason.UNKNOWN ? CloseReason.CLIENT : reason, close.detail(), false);
        }
    }

    @Nullable
    private static AppSession sessionOf(SessionWire.SessionData data, CgPeer peer) {
        AppSession session;
        synchronized (BY_DATA) {
            session = BY_DATA.get(data);
        }
        return session != null && session.player.equals(peer.id()) ? session : null;
    }

    static void shown(SessionWire.SessionData data, CgPeer peer, Boolean shown) {
        AppSession session = sessionOf(data, peer);
        if (session != null) session.shown(Boolean.TRUE.equals(shown));
    }

    static void notified(SessionWire.SessionData data, CgPeer peer, SessionWire.Named named) {
        AppSession session = sessionOf(data, peer);
        if (session == null) return;
        KindHandlers handlers = KindHandlers.byId(session.kind.id());
        AppSession.NotifyHandler handler = handlers == null ? null : handlers.notifies.get(named.name());
        if (handler == null) {
            unhandled(session.kind, named.name());
            return;
        }
        handler.notify(session, new CgStateMap<>(CgPlainOps.INSTANCE, named.payload()));
    }

    /** A client ran {@code run}'s server command: refused without its permission, else its kind's handler answers. */
    static void ran(CgPeer peer, SessionWire.Run run, CgRequest.Reply<Boolean> reply) {
        KindHandlers handlers = KindHandlers.byId(run.kind());
        ApplicationKind.ServerCommand declared = null;
        if (handlers != null) for (ApplicationKind.ServerCommand c : handlers.kind.serverCommands()) if (c.id().equals(run.command())) declared = c;
        if (declared == null) {
            reply.fail(ClientSessions.NO_COMMAND);
            return;
        }
        if (declared.permission() != null) {
            CgPermission permission = CgPermission.named(declared.permission());
            if (permission == null || !permission.has(peer)) {
                reply.fail(ClientSessions.NOT_PERMITTED);
                return;
            }
        }
        AppSession.CommandHandler handler = handlers.commands.get(declared.id());
        if (handler == null) {
            unhandled(handlers.kind, declared.id());
            reply.fail(ClientSessions.UNHANDLED);
            return;
        }
        handler.run(peer, reply);
    }

    static void called(SessionWire.SessionData data, CgPeer peer, SessionWire.Named named, CgNetCall.Reply<Object> reply) {
        AppSession session = sessionOf(data, peer);
        if (session == null) {
            reply.fail(ClientSessions.NO_SESSION);
            return;
        }
        KindHandlers handlers = KindHandlers.byId(session.kind.id());
        AppSession.CallHandler handler = handlers == null ? null : handlers.calls.get(named.name());
        if (handler == null) {
            unhandled(session.kind, named.name());
            reply.fail(ClientSessions.UNHANDLED);
            return;
        }
        handler.call(session, new CgStateMap<>(CgPlainOps.INSTANCE, named.payload()), new AppSession.Reply() {
            @Override
            public void ok(Consumer<CgStateMap<Object>> payload) {
                CgStateMap<Object> out = new CgStateMap<>(CgPlainOps.INSTANCE);
                payload.accept(out);
                reply.ok(out.encode());
            }

            @Override
            public void fail(String reason) {
                reply.fail(reason);
            }
        });
    }

    private static void unhandled(ApplicationKind kind, String name) {
        if (UNHANDLED.add(kind.id() + " " + name)) {
            LOGGER.warn("[cgui] {} has no handler for '{}' on the server: refused", kind.id(), name);
        }
    }
}
