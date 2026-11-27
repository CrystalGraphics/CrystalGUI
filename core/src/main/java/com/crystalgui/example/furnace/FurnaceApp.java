package com.crystalgui.example.furnace;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetCommand;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.application.session.CloseReason;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.settings.Setting;

/**
 * A furnace as an application, whole: its state, what a player may ask, its pages, a setting, the server's memory of
 * each player, and the server's half. {@code CGUI_BUILDING_UIS.md} §4 is this class read in order.
 *
 * <pre>{@code
 * add.application(FurnaceApp.KIND);                             // the mod's CrystalGuiPlugin: its server half runs
 * FurnaceApp.open(player, furnace);                             // server: a right click on the block
 * }</pre>
 */
public final class FurnaceApp {

    // ── What crosses ────────────────────────────────────────────────────────────────────────────

    // docs:begin declarations
    /** A command: the server acts, and answers nothing. */
    public static final CgNetCommand<Void> PURGE = CgNetCommand.of("purge");
    /** A call: the server answers once, or refuses with a reason. What must not run twice is a call. */
    public static final CgNetCall<String, String> RENAME = CgNetCall.of("rename", CgCodecs.STRING, CgCodecs.STRING);

    public static final CgNetType<Furnace> TYPE = CgNetType.define("cguiexample:furnace", Furnace.CODEC)
            .commands(PURGE).calls(RENAME).comparesOnTouch().build();
    public static final StateKey<Furnace> STATE = StateKey.of(TYPE);
    // docs:end declarations

    // ── What the player chose, and what the server remembers of them ────────────────────────────

    // docs:begin memory
    /** A preference: this client's, kept with its desktop, listed under the application in Preferences. */
    public static final Setting<Boolean> HINTS = Setting.bool("cguiexample.furnace.hints", "Show hints", true);

    /** The server's memory of a player: their last name for a furnace, saved with the world, theirs on every server. */
    public static final CgNetField<String> LAST_LABEL = CgNetField.of("last_label", CgCodecs.STRING).serverOnly();
    public static final CgNetType<CgNetObject> MEMORY = CgNetType.define("cguiexample:furnace_memory")
            .fields(LAST_LABEL).perHolder().persisted().build();
    // docs:end memory

    // ── The kind ────────────────────────────────────────────────────────────────────────────────

    // docs:begin kind
    public static final ApplicationKind KIND = ApplicationKind.define("cguiexample:furnace").title("Furnace")
            .state(STATE)
            .settings(HINTS)
            .routes(r -> r.page("main", FurnacePage::new).page("stats", StatsPage::new)).start("main")
            // a client command: a key, a menu or a palette runs it, here
            .commands(c -> c.add("cguiexample.furnace.purge", "Purge the furnace", app -> app.state(STATE).send(PURGE, null)))
            .server(FurnaceApp::serve)                                  // its server half, below
            .build();
    // docs:end kind

    private FurnaceApp() {
    }

    // ── The server ──────────────────────────────────────────────────────────────────────────────

    /** The furnace each player is at; a real mod's would be the block entity they clicked. */
    static final Map<UUID, Furnace> FURNACES = new ConcurrentHashMap<>();

    /** The furnace {@code player} is at: one each, made on first ask. */
    public static Furnace furnaceOf(UUID player) {
        return FURNACES.computeIfAbsent(player, id -> new Furnace());
    }

    // docs:begin server
    /** The server's half: what a command and a call do, and what answers a client that asks to open it. */
    private static void serve(ApplicationKind kind) {
        TYPE.onCommand(PURGE, (furnace, player, none) -> {
            furnace.lit = false;
            furnace.burn = 0f;
            TYPE.touch(furnace);                                    // compared on touch: say it changed
        });
        TYPE.onCall(RENAME, (furnace, player, name, reply) -> {
            if (name == null || name.isBlank()) {
                reply.fail("cguiexample.furnace.blank");            // the client's onError gets this as its code
                return;
            }
            furnace.label = name.strip();
            TYPE.touch(furnace);
            MEMORY.of(player.id()).set(LAST_LABEL, furnace.label);
            reply.ok(furnace.label);
        });
        // a client asked (its launcher, a key): open it on the furnace that player is at, or refuse
        kind.onAsk(ask -> {
            Furnace furnace = furnaceOf(ask.player().id());
            ask.open().on(STATE, furnace).stillValid(() -> FURNACES.get(ask.player().id()) == furnace).show();
        });
    }

    /** Opens it for {@code player} on {@code furnace}: what a right click on the block does. Server. */
    public static AppSession open(UUID player, Furnace furnace) {
        AppSession session = KIND.open(player).on(STATE, furnace).stillValid(() -> FURNACES.get(player) == furnace).show();
        session.onClosed(reason -> {
            if (reason == CloseReason.NOT_VALID) FURNACES.remove(player, furnace);
        });
        return session;
    }
    // docs:end server

    /** Server, each tick: every lit furnace burns. */
    public static void tick() {
        for (Furnace furnace : FURNACES.values()) {
            boolean was = furnace.lit;
            furnace.tick();
            if (was) TYPE.touch(furnace);
        }
    }
}
