package com.crystalgui.app.machine;

import java.util.List;

import com.crystalgraphics.lifecycle.CgEngineLifecycle;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetEvent;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.app.machine.ui.EnginePage;
import com.crystalgui.app.machine.ui.MainPage;
import com.crystalgui.app.machine.ui.StreamsPage;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.state.RowSource;
import com.crystalgui.application.state.RowWindow;
import com.crystalgui.application.state.StateKey;

/**
 * The worked example of an application over server state: one machine on the server, three pages a player opens
 * from the launcher, the server deciding.
 *
 * <pre>{@code
 * MachineExample.registerServer();                         // server init, once
 * MachineExample.KIND.open().show();                       // a client: asks the server, which opens it
 * }</pre>
 *
 * <ul>
 *   <li><b>Settings</b> are the machine's own fields, each edited where it is shown ({@code running}, {@code
 *       throughput}, the engine's {@code load}); a value out of range is refused by the field's range.</li>
 *   <li><b>Its slots</b> are a keyed list: a slot emptied sends that slot.</li>
 *   <li><b>Its log</b> is too long to send, so each viewer sees a window of it ({@link #LOG}).</li>
 *   <li><b>The protocol strip</b> asks the server a typed call ({@link #STATS}), has it tell every viewer an event
 *       ({@link #ANNOUNCE}), asks by name ({@code machine/summary}), and has a rename refused.</li>
 * </ul>
 */
public final class MachineExample {

    /** Its application's id. */
    public static final String ID = "crystalgui:machine-example";

    /** The one machine of the server. */
    static final Machine MACHINE = new Machine();

    public static final CgNetCommand<Void> PURGE = CgNetCommand.of("purge");
    public static final CgNetCommand<Void> RESTART = CgNetCommand.of("restart");
    public static final CgNetCommand<Integer> TAKE = CgNetCommand.of("take", CgCodecs.INT);
    /** Asks the server to tell every viewer something. */
    public static final CgNetCommand<String> SHOUT = CgNetCommand.of("shout", CgCodecs.STRING);
    /** What the server tells every viewer. */
    public static final CgNetEvent<String> ANNOUNCE = CgNetEvent.of("announce", CgCodecs.STRING);
    /** The last {@code n} lines of the log, as one line. */
    public static final CgNetCall<Integer, String> STATS = CgNetCall.of("stats", CgCodecs.INT, CgCodecs.STRING);
    /** A new label; a blank one is refused with a reason. */
    public static final CgNetCall<String, String> RENAME = CgNetCall.of("rename", CgCodecs.STRING, CgCodecs.STRING);
    /** The by-name call's name: a channel with no type, for what has none. */
    public static final String SUMMARY = "machine/summary";
    /** The refusal a blank label gets. */
    public static final String BLANK = "a machine needs a name";

    // COMPARED ON TOUCH: 200 slots encoded each tick to find nothing changed would cost a quiet tick its allocation;
    // its numbers are primitives, compared as they are, and a handler that changes a slot or the label touches it
    public static final CgNetType<Machine> TYPE = CgNetType.define("crystalgui:machine", Machine.CODEC)
            .commands(PURGE, RESTART, TAKE, SHOUT).calls(STATS, RENAME).events(ANNOUNCE).comparesOnTouch().build();
    public static final StateKey<Machine> STATE = StateKey.of(TYPE);
    /** Each viewer's window of the log. */
    public static final RowWindow<Machine.Line> LOG = RowWindow.of("crystalgui:machine/log", Machine.Line.CODEC, l -> l.index);

    public static final ApplicationKind KIND = ApplicationKind.define(ID).title("Machine Example")
            .keywords("machine", "example", "server")
            .state(STATE).perPlayer(LOG.type()).window(w -> w.size(420, 380))
            .routes(r -> r.page("main", MainPage::build).page("engine", EnginePage::build).page("streams", StreamsPage::build))
            .start("main")
            .openedBy((player, page) -> kind().open(player).on(STATE, MACHINE).at(page).show())
            .build();

    private static boolean registered;

    private MachineExample() {
    }

    /** The server's one machine: what its commands change and its viewers see. */
    public static Machine machine() {
        return MACHINE;
    }

    // the handlers below run after KIND is built; a method keeps the static order readable
    private static ApplicationKind kind() {
        return KIND;
    }

    /** Its server half: the machine ticked with the world, its commands, calls and log. Idempotent. */
    public static synchronized void registerServer() {
        if (registered) return;
        registered = true;
        CgEngineLifecycle.onServerTick(MACHINE::tick);
        // a client's launcher asks; the server opens its machine, at the page asked for
        KIND.onAsk(ask -> ask.open().on(STATE, MACHINE).show());
        TYPE.onCommand(PURGE, (m, player, none) -> m.purge());
        TYPE.onCommand(RESTART, (m, player, none) -> {
            if (m.engine.restart()) m.append("engine restarted");
        });
        TYPE.onCommand(TAKE, (m, player, slot) -> {
            if (m.take(slot == null ? -1 : slot)) TYPE.touch(m);
        });
        TYPE.onCommand(SHOUT, (m, player, text) -> {
            m.append("announced: " + text);
            // one object over the machine, whoever watches it: told once, every viewer hears
            TYPE.over(m).emit(ANNOUNCE, text);
        });
        TYPE.onCall(STATS, (m, player, n, reply) -> {
            int count = n == null ? 0 : Math.max(0, Math.min(n, 20));
            List<Machine.Line> last = m.log.subList(Math.max(0, m.log.size() - count), m.log.size());
            StringBuilder out = new StringBuilder();
            for (Machine.Line line : last) out.append(out.length() == 0 ? "" : " | ").append(line.text);
            reply.ok(out.toString());
        });
        TYPE.onCall(RENAME, (m, player, label, reply) -> {
            if (label == null || label.isBlank()) {
                reply.fail(BLANK);
                return;
            }
            m.label = label.strip();
            TYPE.touch(m);
            m.append("renamed to " + m.label);
            reply.ok(m.label);
        });
        KIND.onCall(SUMMARY, (session, payload, reply) -> reply.ok(out -> {
            out.putInt("cycles", MACHINE.cycles);
            out.putInt("lines", MACHINE.logSize());
            out.putBool("running", MACHINE.running);
        }));
        KIND.onOpen(session -> LOG.serve(session, logOf(session.state(STATE))));
    }

    private static RowSource<Machine.Line> logOf(Machine machine) {
        return new RowSource<>() {
            @Override
            public int count() {
                return machine.log.size();
            }

            @Override
            public List<Machine.Line> rows(int from, int to) {
                int start = Math.max(0, Math.min(from, machine.log.size()));
                return List.copyOf(machine.log.subList(start, Math.max(start, Math.min(to, machine.log.size()))));
            }

            @Override
            public long version() {
                return machine.logVersion;
            }
        };
    }
}
