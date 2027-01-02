package com.crystalgui.application.session;

import javax.annotation.Nullable;
import com.crystalgraphics.world.placement.CgPlacement;
import java.util.Map;

import com.crystalgraphics.net.CgMessage;
import com.crystalgraphics.net.CgRequest;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetEvent;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;

/**
 * What a session puts on the wire: CrystalGUI's two messages, open and close, and the session's own networked object,
 * whose commands, call and event carry everything else (visibility, the by-name channel, navigation).
 */
final class SessionWire {

    private SessionWire() {
    }

    /**
     * An open, either way. Server to client: {@code session} the session object's id, {@code states} each state's
     * object id by its key's name, {@code asked} the client's token when it asked. Client to server: an ask, with
     * {@code session} 0 and {@code asked} its token. With {@code session} and {@code asked} both 0, a notice for the
     * kind, which no session holds.
     */
    record Open(String kind, int session, int asked, Map<String, Integer> states, String route, String as, Object notice,
                int menu, @Nullable Wall wall) {
        static final CgCodec<Open> CODEC = CgCodecs.record(
                CgCodecs.field("k", CgCodecs.STRING, Open::kind),
                CgCodecs.field("s", CgCodecs.INT, Open::session),
                CgCodecs.field("a", CgCodecs.INT, Open::asked),
                CgCodecs.field("o", CgCodecs.mapOf(CgCodecs.STRING, CgCodecs.INT), Open::states),
                CgCodecs.field("r", CgCodecs.STRING, Open::route),
                CgCodecs.field("p", CgCodecs.STRING, Open::as),
                CgCodecs.field("n", CgCodecs.PLAIN, Open::notice),
                CgCodecs.field("m", CgCodecs.INT, Open::menu),
                CgCodecs.optionalField("w", Wall.CODEC, Open::wall, null),
                Open::new);
    }

    /** Where a panel the server opens stands, and the CSS width it is laid out at. */
    record Wall(CgPlacement at, int cssWidth) {
        static final CgCodec<Wall> CODEC = CgCodecs.record(
                CgCodecs.field("p", CgPlacement.CODEC, Wall::at),
                CgCodecs.field("w", CgCodecs.INT, Wall::cssWidth),
                Wall::new);
    }

    /** A close, either way: a session by its id, or a refused ask by its token, with a {@link CloseReason} name. */
    record Close(int session, int asked, String reason, String detail) {
        static final CgCodec<Close> CODEC = CgCodecs.record(
                CgCodecs.field("s", CgCodecs.INT, Close::session),
                CgCodecs.field("a", CgCodecs.INT, Close::asked),
                CgCodecs.field("r", CgCodecs.STRING, Close::reason),
                CgCodecs.field("d", CgCodecs.STRING, Close::detail),
                Close::new);
    }

    /** A by-name message: its name and a payload a {@code CgStateMap} wrote. */
    record Named(String name, Object payload) {
        static final CgCodec<Named> CODEC = CgCodecs.record(
                CgCodecs.field("n", CgCodecs.STRING, Named::name),
                CgCodecs.field("p", CgCodecs.PLAIN, Named::payload),
                Named::new);
    }

    /** The session's object: the route the server navigated it to. */
    record Run(String kind, String command) {
        static final CgCodec<Run> CODEC = CgCodecs.record(
                CgCodecs.field("k", CgCodecs.STRING, Run::kind),
                CgCodecs.field("c", CgCodecs.STRING, Run::command),
                Run::new);
    }

    public static final class SessionData {
        public String route = "";
        static final CgObjectCodec<SessionData> CODEC = CgCodecs.fieldsOf(SessionData.class).readOnly("route").build();
    }

    static final CgMessage<Open> OPEN = CgMessage.both("crystalgui:app/open", Open.CODEC);
    static final CgMessage<Close> CLOSE = CgMessage.both("crystalgui:app/close", Close.CODEC);
    /** A server command, run by a client: answered once the kind's handler has. */
    static final CgRequest<Run, Boolean> RUN = CgRequest.toServer("crystalgui:app/run", Run.CODEC, CgCodecs.BOOL);

    /** Client: shown or hidden, so the server watches its states or stops. */
    static final CgNetCommand<Boolean> SHOWN = CgNetCommand.of("shown", CgCodecs.BOOL);
    /** Client: a by-name notice to the server. */
    static final CgNetCommand<Named> NOTIFY = CgNetCommand.of("notify", Named.CODEC);
    /** Client: a by-name call, answered with a payload. */
    static final CgNetCall<Named, Object> CALL = CgNetCall.of("call", Named.CODEC, CgCodecs.PLAIN);
    /** Server: a by-name notice to its one player. */
    static final CgNetEvent<Named> NOTICE = CgNetEvent.of("notice", Named.CODEC);

    // compared on touch: navigate, its one writer, touches it
    static final CgNetType<SessionData> SESSION = CgNetType.define("crystalgui:app/session", SessionData.CODEC)
            .commands(SHOWN, NOTIFY).calls(CALL).events(NOTICE).comparesOnTouch().build();

    /** The reserved by-name notice a session's {@code notifyUser} sends: a toast on the client. */
    static final String TOAST = "crystalgui:toast";

    static {
        OPEN.onReceiveFrom((peer, open) -> ServerSessions.of(peer).asked(open));
        OPEN.onReceiveOn((connection, open) -> ClientSessions.of(connection).opened(open));
        CLOSE.onReceiveFrom((peer, close) -> ServerSessions.of(peer).closedByClient(close));
        CLOSE.onReceiveOn((connection, close) -> ClientSessions.of(connection).closedByServer(close));
        RUN.onServer(ServerSessions::ran);
        SESSION.onCommand(SHOWN, (data, peer, shown) -> ServerSessions.shown(data, peer, shown));
        SESSION.onCommand(NOTIFY, (data, peer, named) -> ServerSessions.notified(data, peer, named));
        SESSION.onCall(CALL, (data, peer, named, reply) -> ServerSessions.called(data, peer, named, reply));
        SESSION.onEvent(NOTICE, ClientSessions::noticed);
    }

    /** Declares the messages and the type: before any connection opens, so the hello lists them. */
    static void declare() {
    }
}
