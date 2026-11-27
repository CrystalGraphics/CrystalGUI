package com.crystalgui.application.session;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetObjects;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.notify.Notification;

/**
 * The applications a server opened on this client, over one connection: each opened in its runtime, its states bound as
 * their objects arrive, its visibility and close told back. What {@code app.call}, {@code app.notify} and
 * {@code app.onNotify} ride, and what a client's {@code KIND.open().show()} asks through for a kind whose state is the
 * server's.
 *
 * <pre>{@code
 * ClientSessions.of(connection).runtime(myRuntime);       // where one process holds several clients: a test rig
 * }</pre>
 *
 * <ul>
 *   <li>A kind this client does not have is answered {@link CloseReason#UNSUPPORTED} at once, and counted.</li>
 *   <li>States not arrived within {@link #notArrivedTicks} close it with its error ({@link CloseReason#NOT_ARRIVED}).</li>
 *   <li>Client thread.</li>
 * </ul>
 */
public final class ClientSessions {

    /** A call's refusal: no session holds the application. */
    public static final String NO_SESSION = "app/no_session";
    /** A call's refusal: the server has no handler for its name. */
    public static final String UNHANDLED = "app/unhandled";

    private static final Set<ClientSessions> LIVE = ConcurrentHashMap.newKeySet();
    private static final Map<AppContext, Session> BY_CONTEXT = Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Map<AppContext, Map<String, Consumer<CgStateMap<Object>>>> NOTICES =
            Collections.synchronizedMap(new IdentityHashMap<>());
    private static final Set<String> LOGGED = ConcurrentHashMap.newKeySet();

    final CgProtocolConnection<Object> connection;
    @Nullable
    private ApplicationRuntime runtime;
    private final Map<Integer, Session> sessions = new LinkedHashMap<>();
    private final Map<Integer, CgPendingReply<Application>> asks = new HashMap<>();
    private final Map<Integer, CloseReason> ended = new HashMap<>();
    private int nextAsk = 1;
    private int unsupported;
    private int notArrivedTicks = 200;

    /** One open session: its kind, its states' object ids, and the application once open. */
    private static final class Session {
        final int id;
        final ApplicationKind kind;
        final Map<String, Integer> states = new LinkedHashMap<>();
        final Map<String, Boolean> bound = new HashMap<>();
        @Nullable
        Application app;
        @Nullable
        AppContext context;
        int waited;
        boolean shown = true;
        String route;
        @Nullable
        CgNetObject object;

        Session(int id, ApplicationKind kind, Map<String, Integer> states, String route) {
            this.id = id;
            this.kind = kind;
            this.states.putAll(states);
            this.route = route;
        }
    }

    private ClientSessions(CgProtocolConnection<Object> connection) {
        this.connection = connection;
        LIVE.add(this);
        connection.onTick(this::tick);
        connection.onClosed(reason -> {
            LIVE.remove(this);
            for (Session s : List.copyOf(sessions.values())) end(s, CloseReason.CONNECTION_LOST, true);
            for (CgPendingReply<Application> ask : asks.values()) ask.fail(new CgReplyError(CloseReason.CONNECTION_LOST.name(), reason));
            asks.clear();
        });
    }

    /** The sessions of {@code connection}, a client's connection to its server. */
    public static ClientSessions of(CgProtocolConnection<Object> connection) {
        return connection.attachment(ClientSessions.class, ClientSessions::new);
    }

    /** The runtime it opens applications in; the process's client runtime unless named. */
    public ClientSessions runtime(ApplicationRuntime runtime) {
        this.runtime = runtime;
        return this;
    }

    /** How long, in ticks, an application waits for its states before it shows its error and closes. */
    public ClientSessions notArrivedTicks(int ticks) {
        this.notArrivedTicks = ticks;
        return this;
    }

    private ApplicationRuntime runtime() {
        ApplicationRuntime r = runtime != null ? runtime : ApplicationRuntime.client();
        if (r == null) throw new IllegalStateException("no client runtime for " + connection);
        return r;
    }

    /** How many opens this client answered {@code UNSUPPORTED}. */
    public int unsupported() {
        return unsupported;
    }

    /** Why the session {@code id} ended here, or null while it is open or was never one. */
    @Nullable
    public CloseReason endedAs(int id) {
        return ended.get(id);
    }

    /** The application the session {@code id} opened, or null. */
    @Nullable
    public Application application(int id) {
        Session s = sessions.get(id);
        return s == null ? null : s.app;
    }

    // ── From the server ─────────────────────────────────────────────────────────────────────────

    void opened(SessionWire.Open open) {
        ApplicationRuntime here = runtime();
        if (open.session() == 0) {
            notice(here, open);
            return;
        }
        ApplicationRegistry applications = here.applications();
        ApplicationKind kind = applications.byId(open.kind());
        if (kind == null) {
            unsupported++;
            SessionWire.CLOSE.send(connection, new SessionWire.Close(open.session(), 0, CloseReason.UNSUPPORTED.name(),
                    "this client has no " + open.kind()));
            failAsk(open.asked(), CloseReason.UNSUPPORTED.name(), "this client has no " + open.kind());
            return;
        }
        Session again = sessions.get(open.session());
        if (again != null && again.app != null) {
            // a state made again on the server (a model's object ends while hidden): bound anew by its new id
            for (Map.Entry<String, Integer> e : open.states().entrySet()) {
                Integer was = again.states.put(e.getKey(), e.getValue());
                if (!e.getValue().equals(was)) again.bound.remove(e.getKey());
            }
            Application app = again.app;
            here.host().execute(() -> {
                here.host().activate(app);
                // ITS MENU OPENED AGAIN, as it is shown again
                if (open.menu() >= 0) here.host().menu(app, open.menu());
            });
            if (!open.route().isEmpty()) navigate(again, open.route());
            answerAsk(open.asked(), app);
            return;
        }
        Session s = new Session(open.session(), kind, open.states(), open.route());
        sessions.put(s.id, s);
        Presentation as = Presentation.valueOf(open.as());
        here.host().execute(() -> {
            Application app = applications.open(kind, here.workspace(), as);
            if (app == null) {
                end(s, CloseReason.CLIENT, true);
                failAsk(open.asked(), CloseReason.CLIENT.name(), kind.id() + " did not open");
                return;
            }
            s.app = app;
            s.context = applications.contextOf(app);
            if (s.context != null) BY_CONTEXT.put(s.context, s);
            if (open.menu() >= 0) here.host().menu(app, open.menu());
            if (!s.route.isEmpty()) navigate(s, s.route);
            answerAsk(open.asked(), app);
        });
    }

    void closedByServer(SessionWire.Close close) {
        if (close.session() == 0) {
            failAsk(close.asked(), close.reason(), close.detail());
            return;
        }
        Session s = sessions.get(close.session());
        if (s != null) end(s, CloseReason.parse(close.reason()), false);
        failAsk(close.asked(), close.reason(), close.detail());
    }

    /** Closes {@code s} here: its application, and the server told when {@code tell}. */
    private void end(Session s, CloseReason reason, boolean tell) {
        sessions.remove(s.id);
        ended.put(s.id, reason);
        if (s.context != null) BY_CONTEXT.remove(s.context);
        if (tell && !connection.isClosed() && reason != CloseReason.CONNECTION_LOST) {
            SessionWire.CLOSE.send(connection, new SessionWire.Close(s.id, 0, reason.name(), ""));
        }
        Application app = s.app;
        if (app == null) return;
        ApplicationRuntime here = runtime();
        here.host().execute(() -> {
            if (here.applications().running().contains(app)) here.host().close(app);
        });
    }

    private void tick() {
        ApplicationRuntime here = runtime;
        if (here == null && sessions.isEmpty()) return;
        for (Session s : List.copyOf(sessions.values())) {
            if (s.app == null) continue;
            ApplicationRegistry.Life life = runtime().applications().lifeOf(s.app);
            if (life == ApplicationRegistry.Life.DESTROYED) {
                end(s, CloseReason.CLIENT, true);
                continue;
            }
            CgNetObject object = s.object != null && !s.object.isRemoved() ? s.object : CgNetObjects.find(connection, s.id);
            s.object = object;
            boolean shown = life == ApplicationRegistry.Life.SHOWN;
            if (object != null && shown != s.shown) {
                s.shown = shown;
                object.send(SessionWire.SHOWN, shown);
            }
            if (object != null) {
                SessionWire.SessionData data = SessionWire.SESSION.instance(object);
                if (data != null && !data.route.equals(s.route)) {
                    s.route = data.route;
                    navigate(s, data.route);
                }
            }
            bind(s);
        }
    }

    /** Each state's object, bound to its replica once it has arrived; the error and a close once waited too long. */
    private void bind(Session s) {
        AppContext context = s.context;
        if (context == null) return;
        boolean missing = false;
        for (Map.Entry<String, Integer> e : s.states.entrySet()) {
            if (Boolean.TRUE.equals(s.bound.get(e.getKey()))) continue;
            CgNetObject obj = CgNetObjects.find(connection, e.getValue());
            StateKey<?> key = keyNamed(s.kind, e.getKey());
            if (key == null) {
                s.bound.put(e.getKey(), true);    // a state this build does not have: read by name, never bound
                continue;
            }
            if (obj == null) {
                missing = true;
                continue;
            }
            context.state(key).bind(obj);
            s.bound.put(e.getKey(), true);
        }
        if (!missing) return;
        if (++s.waited < notArrivedTicks) return;
        ApplicationRuntime here = runtime();
        here.host().reportFailure(s.kind, s.kind.displayName(), "Its state never arrived from the server.", null);
        end(s, CloseReason.NOT_ARRIVED, true);
    }

    @Nullable
    private static StateKey<?> keyNamed(ApplicationKind kind, String name) {
        for (StateKey<?> key : kind.states()) if (key.name().equals(name)) return key;
        for (var type : kind.perPlayer()) if (StateKey.of(type).name().equals(name)) return StateKey.of(type);
        return null;
    }

    private void navigate(Session s, String route) {
        AppContext context = s.context;
        Application app = s.app;
        if (context == null || app == null || context.kind().routes() == null) return;
        onApplication(context, () -> {
            try {
                context.nav().push(route);
            } catch (RuntimeException unknown) {
                CrystalGuiCore.LOGGER.debug("[cgui] {} skipped the route '{}'", context.kind().id(), route, unknown);
            }
        });
    }

    private void onApplication(AppContext context, Runnable work) {
        ApplicationDocument document = runtime().applications().documentOf(context);
        if (document == null) work.run();
        else document.execute(work);
    }

    private void answerAsk(int token, Application app) {
        CgPendingReply<Application> ask = token == 0 ? null : asks.remove(token);
        if (ask != null) ask.resolve(app);
    }

    private void failAsk(int token, String code, String detail) {
        CgPendingReply<Application> ask = token == 0 ? null : asks.remove(token);
        if (ask != null) ask.fail(new CgReplyError(code, detail));
    }

    /** A notice for a kind no session holds: a toast, whose action opens the kind at its route. */
    private void notice(ApplicationRuntime here, SessionWire.Open open) {
        if (!(open.notice() instanceof Map<?, ?>)) {
            CrystalGuiCore.LOGGER.warn("[cgui] a notice for {} carried no payload: {}", open.kind(), open.notice());
            return;
        }
        ApplicationKind kind = here.applications().byId(open.kind());
        CgStateMap<Object> payload = new CgStateMap<>(CgPlainOps.INSTANCE, open.notice());
        here.host().execute(() -> toast(here, kind, payload));
    }

    private void toast(ApplicationRuntime here, @Nullable ApplicationKind kind, CgStateMap<Object> payload) {
        try {
            showToast(here, kind, payload);
        } catch (RuntimeException malformed) {
            CrystalGuiCore.LOGGER.warn("[cgui] a toast for {} could not be shown", kind == null ? "?" : kind.id(), malformed);
        }
    }

    private void showToast(ApplicationRuntime here, @Nullable ApplicationKind kind, CgStateMap<Object> payload) {
        Notification.Severity severity = payload.getEnum("s", Notification.Severity.class, Notification.Severity.INFO);
        List<String> args = payload.getList("a", in -> in.getString("v", ""));
        String text = String.format(CgI18n.translate(payload.getString("k", ""), payload.getString("k", "")), args.toArray());
        Notification shown = switch (severity) {
            case WARNING -> Notification.warning(text);
            case ERROR -> Notification.error(text);
            default -> Notification.info(text);
        };
        String route = payload.getString("r", "");
        if (kind != null) {
            shown = shown.from(kind.id(), kind.displayName());
            if (!route.isEmpty() || !kind.states().isEmpty()) {
                ApplicationKind opens = kind;
                shown = shown.withAction("Open", () -> ask(opens, route, opens.presents()));
            }
        }
        here.notifications().show(shown);
    }

    // ── To the server ───────────────────────────────────────────────────────────────────────────

    /** Asks the server to open {@code kind} at {@code route}: answered with the application, or its refusal. */
    public CgReply<Application> ask(ApplicationKind kind, String route, Presentation as) {
        int token = nextAsk++;
        CgPendingReply<Application> answer = new CgPendingReply<>(null);
        asks.put(token, answer);
        SessionWire.OPEN.send(connection, new SessionWire.Open(kind.id(), 0, token, Map.of(), route, as.name(), Map.of(), -1));
        return answer;
    }

    /** The client's connection, for {@code runtime}: its own where it names one, else the process's. */
    @Nullable
    public static CgProtocolConnection<Object> connectionOf(ApplicationRuntime runtime) {
        CgProtocolConnection<Object> own = runtime.connection();
        return own != null ? own : CgNetwork.client();
    }

    /** @see AppContext#call */
    public static CgReply<CgStateMap<Object>> call(AppContext context, String name, Consumer<CgStateMap<Object>> payload) {
        Session s = BY_CONTEXT.get(context);
        CgNetObject obj = s == null ? null : s.object;
        if (obj == null) return CgReply.failed(new CgReplyError(NO_SESSION, context.kind().id() + " is not open by a server"));
        CgStateMap<Object> out = new CgStateMap<>(CgPlainOps.INSTANCE);
        payload.accept(out);
        CgPendingReply<CgStateMap<Object>> answer = new CgPendingReply<>(null);
        obj.call(SessionWire.CALL, new SessionWire.Named(name, out.encode()))
                .then(result -> answer.resolve(new CgStateMap<>(CgPlainOps.INSTANCE, result)))
                .onError(error -> {
                    if (UNHANDLED.equals(error.code()) && LOGGED.add(context.kind().id() + " " + name)) {
                        CrystalGuiCore.LOGGER.warn("[cgui] the server has no handler for '{}' of {}: refused", name, context.kind().id());
                    }
                    answer.fail(error);
                });
        return answer;
    }

    /** @see AppContext#notify(String, Consumer) */
    public static void notify(AppContext context, String name, Consumer<CgStateMap<Object>> payload) {
        Session s = BY_CONTEXT.get(context);
        CgNetObject obj = s == null ? null : s.object;
        if (obj == null) return;
        CgStateMap<Object> out = new CgStateMap<>(CgPlainOps.INSTANCE);
        payload.accept(out);
        obj.send(SessionWire.NOTIFY, new SessionWire.Named(name, out.encode()));
    }

    /** @see AppContext#onNotify */
    public static void onNotify(AppContext context, String name, Consumer<CgStateMap<Object>> handler) {
        NOTICES.computeIfAbsent(context, c -> new ConcurrentHashMap<>()).put(name, handler);
    }

    /** The session object heard a by-name notice from the server. */
    static void noticed(CgNetObject obj, SessionWire.Named named) {
        for (ClientSessions sessions : LIVE) {
            for (Session s : sessions.sessions.values()) {
                if (s.object != obj || s.context == null) continue;
                CgStateMap<Object> payload = new CgStateMap<>(CgPlainOps.INSTANCE, named.payload());
                ApplicationRuntime here = sessions.runtime();
                if (SessionWire.TOAST.equals(named.name())) {
                    here.host().execute(() -> sessions.toast(here, s.kind, payload));
                    return;
                }
                Map<String, Consumer<CgStateMap<Object>>> handlers = NOTICES.get(s.context);
                Consumer<CgStateMap<Object>> handler = handlers == null ? null : handlers.get(named.name());
                if (handler == null) {
                    if (LOGGED.add(s.kind.id() + " notice " + named.name())) {
                        CrystalGuiCore.LOGGER.warn("[cgui] {} has no onNotify for '{}': dropped", s.kind.id(), named.name());
                    }
                    return;
                }
                sessions.onApplication(s.context, () -> handler.accept(payload));
                return;
            }
        }
    }

    /** The sessions open now, by id: tests. */
    List<Integer> openIds() {
        return new ArrayList<>(sessions.keySet());
    }
}
