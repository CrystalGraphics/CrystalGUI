package com.crystalgui.application.session;

import com.crystalgraphics.world.placement.CgPlacement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.CgPeer;
import com.crystalgraphics.net.CgRequest;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.container.ContainerSessions;
import com.crystalgui.container.ServerContainer;
import com.crystalgraphics.platform.world.CgPlayers;

/**
 * One application open for one player, on the server: the states it watches for that player, where it is, and how it
 * ends. Made by {@code KIND.open(player)...show()}, or by a kind's {@code onAsk} answering a client.
 *
 * <pre>{@code
 * AppSession session = Shop.KIND.open(player).on(Shop.STOCK, stock).at("buy").stillValid(() -> shop.isOpen()).show();
 * session.navigate("checkout");
 * session.notify("shop/restocked", p -> p.putInt("items", 12));
 * session.notifyUser(Notification.Severity.INFO, "mymod.shop.restocked");
 * session.onClosed(reason -> shop.release(player));
 * }</pre>
 *
 * <ul>
 *   <li>While shown it watches its states for its player; hidden, it stops; closed, it is gone.</li>
 *   <li>It ends with the player's close, {@link #close}, {@code stillValid} false, a state's object ending, or the
 *       connection going: told to both sides with the same {@link CloseReason}.</li>
 *   <li>Opening the same states again brings the open one forward rather than opening a second.</li>
 *   <li>Server thread only.</li>
 * </ul>
 */
public final class AppSession {

    /** A by-name call's server handler: the session, the payload, the reply. */
    @FunctionalInterface
    public interface CallHandler {
        void call(AppSession session, CgStateMap<Object> payload, Reply reply);
    }

    /** A server command's handler: the player who ran it, and the reply that ends their ask. */
    @FunctionalInterface
    public interface CommandHandler {
        void run(CgPeer player, CgRequest.Reply<Boolean> reply);
    }

    /** A by-name notice's server handler: the session and the payload. */
    @FunctionalInterface
    public interface NotifyHandler {
        void notify(AppSession session, CgStateMap<Object> payload);
    }

    /** How a by-name call is answered: once, with a payload or a reason. */
    public interface Reply {
        void ok(Consumer<CgStateMap<Object>> payload);

        void fail(String reason);
    }

    /** Declares the session's messages and type: at common pre-init, before any connection opens. */
    public static void declare() {
        SessionWire.declare();
    }

    final ApplicationKind kind;
    final UUID player;
    final CgProtocolConnection<Object> connection;
    final int asked;
    final Presentation as;
    @Nullable
    SessionWire.Wall wall;
    @Nullable
    final BooleanSupplier stillValid;
    final Map<StateKey<?>, CgNetObject> states = new LinkedHashMap<>();
    /** {@link #states}' objects, in order, walked by index each tick. */
    private final List<CgNetObject> stateObjects = new ArrayList<>();
    /** Each codec state's model: a model's object ends at its last unwatch, and is made again from it on a show. */
    final Map<StateKey<?>, Object> models = new LinkedHashMap<>();
    /** Objects made for this session (a plain model's, a per-player one), ended with it. */
    final List<CgNetObject> owned = new ArrayList<>();
    /** Its container, while its menu is open; null for none. */
    @Nullable
    ServerContainer container;
    @Nullable
    final SessionWire.SessionData data;
    @Nullable
    final CgNetObject object;
    private final List<Consumer<CloseReason>> closed = new ArrayList<>();
    @Nullable
    private CloseReason endedAs;
    private boolean shown = true;
    /** What fills its container, kept to open its menu again on a show. */
    @Nullable
    Consumer<ServerContainer> fill;
    /** Its menu is being closed for a hide, which does not end it. */
    private boolean hidingMenu;

    private AppSession(Opening o, @Nullable CgProtocolConnection<Object> connection, boolean opens) {
        this.kind = o.kind;
        this.player = o.player;
        this.connection = connection;
        this.asked = o.asked;
        this.as = o.as;
        this.wall = o.wall;
        this.stillValid = o.stillValid;
        if (!opens) {
            data = null;
            object = null;
            return;
        }
        data = new SessionWire.SessionData();
        data.route = o.route;
        object = SessionWire.SESSION.over(data);
    }

    /** The session object's id, which names it on both sides; 0 for an open that never happened. */
    public int id() {
        return object == null ? 0 : object.id();
    }

    public ApplicationKind kind() {
        return kind;
    }

    public UUID player() {
        return player;
    }

    public boolean isOpen() {
        return endedAs == null;
    }

    /** Why it ended, or null while open. */
    @Nullable
    public CloseReason closedAs() {
        return endedAs;
    }

    /** The model of its state under {@code key}: the instance a plain model or a codec type's object holds. */
    @SuppressWarnings("unchecked")
    @Nullable
    public <T> T state(StateKey<T> key) {
        CgNetObject obj = states.get(key);
        return obj == null ? null : key.type().instance(obj);
    }

    /** {@link #state(StateKey)} for a type that is its own key, and for a per-player type. */
    @Nullable
    public <T> T state(CgNetType<T> type) {
        return state(StateKey.of(type));
    }

    /** Its state's object under {@code key}, or null. */
    @Nullable
    public CgNetObject object(StateKey<?> key) {
        return states.get(key);
    }

    /** Adds a state while opening, as another mod does in {@code KIND.onOpen}: watched like the kind's own. */
    public AppSession on(CgNetObject obj) {
        return add(StateKey.of(obj.type()), obj, false);
    }

    /** Adds a plain model as a state while opening: networked by its key's codec for this session. */
    public <T> AppSession on(StateKey<T> key, T model) {
        return add(key, key.type().over(model), true);
    }

    private AppSession add(StateKey<?> key, CgNetObject obj, boolean own) {
        if (!kind.states().contains(key)) throw new IllegalArgumentException(kind.id() + " holds no state " + key);
        CgNetObject was = states.put(key, obj);
        if (was != null) stateObjects.set(stateObjects.indexOf(was), obj);
        else stateObjects.add(obj);
        Object model = key.type().codec() == null ? null : key.type().instance(obj);
        if (model != null) models.put(key, model);
        if (own) owned.add(obj);
        if (shown) obj.watch(player);
        return this;
    }

    /** Sends its client to {@code route}; one the client does not know is skipped there. */
    public void navigate(String route) {
        if (data == null) return;
        data.route = route;
        SessionWire.SESSION.touch(data);
    }

    /** A by-name notice to its player: {@code app.onNotify(name, ...)} hears it. */
    public void notify(String name, Consumer<CgStateMap<Object>> payload) {
        if (object == null || !isOpen()) return;
        CgStateMap<Object> map = new CgStateMap<>(CgPlainOps.INSTANCE);
        payload.accept(map);
        object.emit(SessionWire.NOTICE, new SessionWire.Named(name, map.encode()));
    }

    /** A toast for its player: {@code key} translated on the client, {@code args} into it. */
    public void notifyUser(Notification.Severity severity, String key, String... args) {
        notify(SessionWire.TOAST, toast(severity, key, args, ""));
    }

    static Consumer<CgStateMap<Object>> toast(Notification.Severity severity, String key, String[] args, String route) {
        return p -> p.putEnum("s", severity).putString("k", key).putString("r", route)
                .putList("a", List.of(args), (out, arg) -> out.putString("v", arg));
    }

    /** Ends it, telling its client, with {@code reason}. */
    public void close(CloseReason reason) {
        end(reason, "", true);
    }

    /** {@code listener} once it ends, with why. */
    public AppSession onClosed(Consumer<CloseReason> listener) {
        if (endedAs != null) listener.accept(endedAs);
        else closed.add(listener);
        return this;
    }

    void end(CloseReason reason, String detail, boolean tell) {
        if (endedAs != null) return;
        endedAs = reason;
        if (tell && connection != null && !connection.isClosed() && (object != null || asked != 0)) {
            SessionWire.CLOSE.send(connection, new SessionWire.Close(id(), asked, reason.name(), detail));
        }
        // a player who has left is no watcher to unwatch
        if (reason != CloseReason.CONNECTION_LOST) for (CgNetObject obj : states.values()) if (!obj.isRemoved()) obj.unwatch(player);
        for (CgNetObject obj : owned) obj.despawn();
        if (object != null) object.despawn();
        ServerContainer menu = container;
        container = null;
        if (menu != null) ContainerSessions.close(menu);
        if (connection != null && object != null) ServerSessions.of(connection).ended(this);
        for (Consumer<CloseReason> listener : closed) listener.accept(reason);
        closed.clear();
    }

    /** Client shown or hidden: watching its states, or nothing, so a hidden one costs no bytes. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    void shown(boolean now) {
        if (shown == now || !isOpen()) return;
        shown = now;
        boolean remade = false;
        // HIDDEN, ITS MENU CLOSES; shown, it opens again: one menu a player, and a hidden one costs nothing
        if (!now && container != null) {
            ServerContainer menu = container;
            container = null;
            hidingMenu = true;
            ContainerSessions.close(menu);
            hidingMenu = false;
        } else if (now && kind.container() != null && container == null) {
            remade = openMenu();
        }
        for (Map.Entry<StateKey<?>, CgNetObject> e : states.entrySet()) {
            CgNetObject obj = e.getValue();
            if (!now) {
                obj.unwatch(player);
                continue;
            }
            Object model = models.get(e.getKey());
            if (obj.isRemoved() && model != null) {
                CgNetObject again = ((CgNetType) e.getKey().type()).over(model);
                if (owned.remove(obj)) owned.add(again);
                e.setValue(again);
                stateObjects.set(stateObjects.indexOf(obj), again);
                obj = again;
                remade = true;
            }
            obj.watch(player);
        }
        // its client rebinds what was made again, by the open's new ids
        if (remade) sendOpen();
    }

    /** Opens its container's menu: true when it opened, its id then in the next open sent. */
    boolean openMenu() {
        ServerContainer made = ContainerSessions.begin(kind.container(), CgPlayers.player(player));
        if (fill != null) fill.accept(made);
        container = made;
        if (ContainerSessions.open(made, kind.displayName(), this::isOpen, () -> {
            if (!hidingMenu && container == made) end(CloseReason.CLIENT, "its menu closed", true);
        })) return true;
        container = null;
        return false;
    }

    /** Server thread, each tick: whether it should end. */
    void tick() {
        if (!isOpen()) return;
        if (stillValid != null && !stillValid.getAsBoolean()) {
            end(CloseReason.NOT_VALID, "", true);
            return;
        }
        // hidden, a model's object has ended at its unwatch, and is made again on the show
        if (!shown) return;
        for (int i = 0; i < stateObjects.size(); i++) {
            if (stateObjects.get(i).isRemoved()) {
                end(CloseReason.SERVER, "its state ended", true);
                return;
            }
        }
    }

    /** The open again: its client brings it forward. */
    void reopen(String route) {
        if (!route.isEmpty()) navigate(route);
        sendOpen();
    }

    void sendOpen() {
        Map<String, Integer> ids = new LinkedHashMap<>();
        for (Map.Entry<StateKey<?>, CgNetObject> e : states.entrySet()) ids.put(e.getKey().name(), e.getValue().id());
        SessionWire.OPEN.send(connection, new SessionWire.Open(kind.id(), id(), asked, ids,
                data == null ? "" : data.route, as.name(), Map.of(), container == null ? -1 : container.menuId(), wall));
    }

    // ── Opening ─────────────────────────────────────────────────────────────────────────────────

    /**
     * An open of a kind for one player, until {@link #show()}.
     *
     * <pre>{@code
     * Breeding.KIND.open(player).on(MOTHER, a.data).on(FATHER, b.data).show();
     * Pet.KIND.open(player).on(petObject).as(Presentation.SCREEN).show();
     * }</pre>
     */
    public static final class Opening {
        final ApplicationKind kind;
        final UUID player;
        private final Map<StateKey<?>, Object> plain = new LinkedHashMap<>();
        private final Map<StateKey<?>, CgNetObject> objects = new LinkedHashMap<>();
        String route = "";
        @Nullable
        BooleanSupplier stillValid;
        @Nullable
        Consumer<ServerContainer> container;
        Presentation as;
        int asked;
        @Nullable
        SessionWire.Wall wall;

        /** {@code player}: a platform player, its {@code UUID}, or its {@link CgPeer}. */
        public Opening(ApplicationKind kind, Object player) {
            this.kind = kind;
            this.player = idOf(player);
            this.as = kind.presents();
        }

        /** A networked object as a state, under its type's own key. */
        public Opening on(CgNetObject obj) {
            objects.put(declared(StateKey.of(obj.type())), obj);
            return this;
        }

        /** A plain model as the state under {@code key}, networked by its codec. */
        public <T> Opening on(StateKey<T> key, T model) {
            plain.put(declared(key), Objects.requireNonNull(model, "model"));
            return this;
        }

        /** {@link #on(StateKey, Object)} for a type that is its own key. */
        public <T> Opening on(CgNetType<T> type, T model) {
            return on(StateKey.of(type), model);
        }

        /** The page it opens on: a route name its kind declares. */
        public Opening at(String route) {
            this.route = Objects.requireNonNull(route, "route");
            return this;
        }

        /** Asked each tick while open; false ends it as {@link CloseReason#NOT_VALID}. */
        public Opening stillValid(BooleanSupplier check) {
            this.stillValid = check;
            return this;
        }

        /**
         * Fills its container ({@code ApplicationKind.Builder.container}): storages, counts, the server's refusals. Its menu
         * opens with the session and closes with it; the player closing it ends the session.
         *
         * <pre>{@code
         * .container(c -> c.storage("stock", trader.stock).refuse((slot, stack) -> trader.closed()))
         * }</pre>
         */
        public Opening container(Consumer<ServerContainer> fill) {
            if (kind.container() == null) throw new IllegalStateException(kind.id() + " holds no container: declare it with .container(type)");
            this.container = fill;
            return this;
        }

        /** Where the client shows it; the kind's default otherwise. */
        /**
         * On a panel standing in the player's world, laid out {@code cssWidth} CSS pixels wide, marked as the server's
         * where its files came from the server.
         *
         * <pre>{@code
         * ShopSign.KIND.open(player).on(stock).inWorld(new CgPlacement(x, y, z, 0, 0, 4, 2.25f), 960).show();
         * }</pre>
         *
         * <ul>
         *   <li>One player's panel: to show it to everyone near, open it for each.</li>
         * </ul>
         */
        public Opening inWorld(CgPlacement placement, int cssWidth) {
            this.as = Presentation.WORLD;
            this.wall = new SessionWire.Wall(Objects.requireNonNull(placement, "placement"), cssWidth);
            return this;
        }

        public Opening as(Presentation presentation) {
            this.as = presentation;
            return this;
        }

        private StateKey<?> declared(StateKey<?> key) {
            if (!kind.states().contains(key)) throw new IllegalArgumentException(kind.id() + " holds no state " + key);
            return key;
        }

        /**
         * Opens it: its states watched for the player and the client told. Answers the session, already closed when it
         * could not open: no connection ({@code CONNECTION_LOST}), a client that cannot show the kind
         * ({@code UNSUPPORTED}) or one under a floor the kind names ({@code REFUSED}).
         */
        @SuppressWarnings({"unchecked", "rawtypes"})
        public AppSession show() {
            CgProtocolConnection<Object> connection = CgNetwork.forPlayer(player);
            if (connection == null || connection.isClosed()) return refused(null, CloseReason.CONNECTION_LOST, "no connection");
            ServerSessions sessions = ServerSessions.of(connection);
            if (sessions.unsupported.contains(kind.id())) return refused(connection, CloseReason.UNSUPPORTED, "its client cannot show " + kind.id());
            for (Map.Entry<String, Integer> floor : kind.floors().entrySet()) {
                int theirs = CgNetwork.helloVersion(connection, floor.getKey());
                if (theirs < floor.getValue()) {
                    return refused(connection, CloseReason.REFUSED, kind.id() + " needs " + floor.getKey() + " "
                            + floor.getValue() + ", the client has " + (theirs < 0 ? "none" : String.valueOf(theirs)));
                }
            }
            AppSession again = sessions.sameAs(kind, objects.values(), plain.values());
            if (again != null) {
                if (wall != null) again.wall = wall;
                again.reopen(route);
                return again;
            }
            AppSession session = new AppSession(this, connection, true);
            session.object.watch(player);
            for (Map.Entry<StateKey<?>, CgNetObject> e : objects.entrySet()) session.add(e.getKey(), e.getValue(), false);
            for (Map.Entry<StateKey<?>, Object> e : plain.entrySet()) {
                session.add(e.getKey(), ((CgNetType) e.getKey().type()).over(e.getValue()), true);
                session.plainModels.add(e.getValue());
            }
            for (CgNetType<?> type : kind.perPlayer()) {
                if (type.codec() == null || type.codec().factory() == null) {
                    throw new IllegalStateException(type.name() + " is per-player: define it from a codec with a factory");
                }
                session.add(StateKey.of(type), ((CgNetType) type).over(type.codec().factory().get()), true);
            }
            KindHandlers handlers = KindHandlers.byId(kind.id());
            if (handlers != null) for (Consumer<AppSession> open : handlers.opens) open.accept(session);
            sessions.add(session);
            // ITS MENU FIRST, then the open naming it: the client pairs them by the menu's id
            session.fill = container;
            if (kind.container() != null && !session.openMenu()) {
                session.end(CloseReason.UNSUPPORTED, "this server cannot open " + kind.container().id(), false);
                return session;
            }
            session.sendOpen();
            return session;
        }

        private AppSession refused(@Nullable CgProtocolConnection<Object> connection, CloseReason reason, String detail) {
            AppSession session = new AppSession(this, connection, false);
            session.end(reason, detail, asked != 0);
            return session;
        }
    }

    /** The plain models this session networks, by identity: what opening the same again matches. */
    final List<Object> plainModels = new ArrayList<>();

    /** The id {@code player} names: a platform player, its {@code UUID} or its {@link CgPeer}. */
    public static UUID idOf(Object player) {
        if (player instanceof UUID id) return id;
        if (player instanceof CgPeer peer) return peer.id();
        CgProtocolConnection<Object> connection = CgNetwork.forPlayer(player);
        if (connection != null && connection.peer() instanceof CgPeer peer) return peer.id();
        throw new IllegalArgumentException(player + " is not a connected player");
    }

    // ── A notice with no session ────────────────────────────────────────────────────────────────

    /**
     * A toast for a player with no session of its kind open, sent at the next tick: its action opens the kind, at
     * {@link #at} where one is given, through the kind's {@code onAsk}.
     *
     * <pre>{@code
     * Mail.KIND.notifyUser(player, Notification.Severity.INFO, "mymod.mail.new", sender).at("inbox");
     * }</pre>
     */
    public static final class Notice {
        final ApplicationKind kind;
        private final Notification.Severity severity;
        private final String key;
        private final String[] args;
        String route = "";

        public Notice(ApplicationKind kind, Object player, Notification.Severity severity, String key, String... args) {
            this.kind = kind;
            this.severity = severity;
            this.key = key;
            this.args = args.clone();
            CgProtocolConnection<Object> connection = CgNetwork.forPlayer(idOf(player));
            if (connection != null && !connection.isClosed()) ServerSessions.of(connection).notices.add(this);
        }

        /**
         * Lists {@code kind} in {@code player}'s launcher, sent at the next tick: what {@code ApplicationKind.offerTo} sends,
         * a notice that toasts nothing.
         */
        public static Notice offer(ApplicationKind kind, Object player) {
            Notice n = new Notice(kind, player, Notification.Severity.INFO, OFFER);
            n.offered = true;
            return n;
        }

        /** A notice's key when it lists its kind rather than toasting. */
        static final String OFFER = "@offer";
        boolean offered;

        /** The page its action opens the kind at. */
        public Notice at(String route) {
            this.route = Objects.requireNonNull(route, "route");
            return this;
        }

        void send(CgProtocolConnection<Object> connection) {
            CgStateMap<Object> map = new CgStateMap<>(CgPlainOps.INSTANCE);
            toast(severity, key, args, route).accept(map);
            SessionWire.OPEN.send(connection, new SessionWire.Open(kind.id(), 0, 0, Map.of(), route, kind.presents().name(),
                    map.encode(), -1, null));
        }

        /** Whether {@code connection}'s client has not answered an open of {@code kind} unsupported. */
        public static boolean supported(CgProtocolConnection<Object> connection, ApplicationKind kind) {
            return !ServerSessions.of(connection).unsupported.contains(kind.id());
        }
    }

    // ── A client's ask ──────────────────────────────────────────────────────────────────────────

    /**
     * A client asking to open a kind whose state is the server's ({@code KIND.open().at(route).show()} on the client):
     * what the kind's {@code onAsk} answers, by opening or refusing.
     *
     * <pre>{@code
     * Shop.KIND.onAsk(ask -> {
     *     Shop shop = shopNear(ask.player());
     *     if (shop == null) ask.refuse("mymod.shop.none_near");
     *     else ask.open().on(Shop.STOCK, shop.stock).show();
     * });
     * }</pre>
     *
     * <ul>
     *   <li>One that neither opens nor refuses is refused for it.</li>
     *   <li>The refusal reaches the client's {@code show()} as its error, with the reason.</li>
     * </ul>
     */
    public static final class Ask {
        private final ApplicationKind kind;
        private final CgPeer player;
        private final String route;
        private final int token;
        private final CgProtocolConnection<Object> connection;
        boolean answered;

        Ask(ApplicationKind kind, CgPeer player, String route, int token, CgProtocolConnection<Object> connection) {
            this.kind = kind;
            this.player = player;
            this.route = route;
            this.token = token;
            this.connection = connection;
        }

        public CgPeer player() {
            return player;
        }

        /** The page it asked for, empty for the kind's start. */
        public String route() {
            return route;
        }

        /** An open answering it: at its route, for its player. */
        public Opening open() {
            answered = true;
            Opening opening = new Opening(kind, player.id()).at(route);
            opening.asked = token;
            return opening;
        }

        /** Refuses it with {@code reason}, which its client's {@code show()} fails with. */
        public void refuse(String reason) {
            answered = true;
            SessionWire.CLOSE.send(connection, new SessionWire.Close(0, token, CloseReason.REFUSED.name(), reason));
        }
    }
}
