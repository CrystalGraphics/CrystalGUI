package com.crystalgui.app.bank;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.state.StateKey;
import javax.annotation.Nullable;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.Presentation;
import com.crystalgui.fs.client.WorkspaceClient;

/**
 * A bank only the server has: a client without its mod opens it from the server's files. Its pages are two
 * {@code .cgui} documents over one account; its Java is this class.
 *
 * <pre>{@code
 * BankExample.register();                                   // a run that serves it
 * BankExample.APP.open(player).on(BankExample.ACCOUNT.over(account)).show();
 * }</pre>
 */
public final class BankExample {

    /** The namespace its files are served under. */
    public static final String NAMESPACE = "cguibank";
    /** Serves it on a server no gauntlet runs on: a dedicated server its clients test against. */
    public static final String PROPERTY = "crystalgui.bank.example";

    /** Each player's account, kept for the server's run. */
    private static final Map<UUID, Account> ACCOUNTS = new ConcurrentHashMap<>();

    /** One player's account: what they hold at the bank, what they carry, what happened. */
    public static final class Account {
        public int gold;
        public int carried = 100;
        public List<String> history = new ArrayList<>();
        public static final CgObjectCodec<Account> CODEC = CgCodecs.fieldsOf(Account.class).build();
    }

    /** Moves gold from what is carried to the bank, answering the new balance; a refusal's reason is its text's key. */
    public static final CgNetCall<Integer, Integer> DEPOSIT = CgNetCall.of("deposit", CgCodecs.INT, CgCodecs.INT);
    /** The other way. */
    public static final CgNetCall<Integer, Integer> WITHDRAW = CgNetCall.of("withdraw", CgCodecs.INT, CgCodecs.INT);
    public static final CgNetType<Account> ACCOUNT = CgNetType.define(NAMESPACE + ":account", Account.CODEC)
            .calls(DEPOSIT, WITHDRAW).build();
    public static final StateKey<Account> ACCOUNT_KEY = StateKey.of(ACCOUNT);
    /** Who may pay the bank's interest: the server's operators. */
    public static final CgPermission PAY_INTEREST = CgPermission.define(NAMESPACE + ":interest")
            .defaultsTo(CgPermission.OPERATORS).build();
    /** A server command: every player's palette lists it, an operator's runs it. */
    public static final String INTEREST = NAMESPACE + ".interest";

    private static final Path FOLDER;
    private static final String[] FILES = {"ui/bank.cgui", "ui/history.cgui", "ui/styles/bank.css",
            "lang/en_us.json", "lang/de_de.json", "ui/scripts/interest.js", "ui/scripts/Chart.java.src"};

    static {
        FOLDER = unpack();
        ApplicationFiles.source(NAMESPACE, FOLDER);
    }

    public static final ApplicationKind APP = ApplicationKind.define(NAMESPACE + ":bank").title("@" + NAMESPACE + ".title")
            .state(ACCOUNT_KEY).sheet(NAMESPACE + ":bank").window(w -> w.size(320, 300))
            .routes(r -> r.page("main", NAMESPACE + ":ui/bank").page("history", NAMESPACE + ":ui/history"))
            .start("main").offered()
            .commands(c -> c.server(INTEREST, "@" + NAMESPACE + ".pay_interest").permission(PAY_INTEREST))
            .openedBy((player, page) -> APP().open(player).on(ACCOUNT_KEY, account(player)).at(page).show())
            .server(BankExample::serve).build();

    private BankExample() {
    }

    // the opener runs after APP is built; a method keeps the static order readable
    private static ApplicationKind APP() {
        return APP;
    }

    /** {@code player}'s account, made on first use. */
    public static Account account(UUID player) {
        return ACCOUNTS.computeIfAbsent(player, id -> new Account());
    }

    /** The account a fixture shows: a balance, what is carried, two lines of history. */
    public static final Map<String, Object> FIXTURE = Map.of("gold", 40, "carried", 60, "history", List.of("+50", "-10"));

    /**
     * Opens the bank in {@code registry} with no server: its files read here, its account {@link #FIXTURE}. What a
     * harness scene shows; its buttons send nowhere.
     */
    @Nullable
    public static Application openFixture(ApplicationRegistry registry, @Nullable WorkspaceClient workspace) {
        CgIO.mount(NAMESPACE, FOLDER);
        ApplicationKind kind = registry.byId(APP.id());
        if (kind == null) {
            registry.install(APP);
            kind = APP;
        }
        // NO SERVER TO ASK: built here, its account given by hand
        Application app = registry.openHere(kind, workspace, Presentation.WINDOW);
        AppContext context = app == null ? null : registry.contextOf(app);
        if (context != null) context.state(ACCOUNT_KEY).fixture(FIXTURE);
        return app;
    }

    /**
     * Serves the example: its files offered, its server half run. Listed by no plug-in, since a client must build it from
     * the server's files, so a run that serves it calls this.
     */
    public static void register() {
        APP.serve();
    }

    /** Its server half: the two calls, and the interest an operator pays. */
    private static void serve(ApplicationKind kind) {
        ACCOUNT.onCall(DEPOSIT, (account, player, amount, reply) -> {
            if (amount == null || amount <= 0 || amount > account.carried) {
                kind.notifyUser(player, Notification.Severity.WARNING, NAMESPACE + ".not_carrying", String.valueOf(amount));
                reply.fail(NAMESPACE + ".not_carrying");
                return;
            }
            account.carried -= amount;
            account.gold += amount;
            account.history.add("+" + amount);
            reply.ok(account.gold);
        });
        ACCOUNT.onCall(WITHDRAW, (account, player, amount, reply) -> {
            if (amount == null || amount <= 0 || amount > account.gold) {
                kind.notifyUser(player, Notification.Severity.WARNING, NAMESPACE + ".not_enough", String.valueOf(amount));
                reply.fail(NAMESPACE + ".not_enough");
                return;
            }
            account.gold -= amount;
            account.carried += amount;
            account.history.add("-" + amount);
            reply.ok(account.gold);
        });
        // a tenth of every account's balance, for whoever an operator is
        kind.onServerCommand(INTEREST, (player, reply) -> {
            for (Account account : ACCOUNTS.values()) {
                int paid = account.gold / 10;
                account.gold += paid;
                if (paid > 0) account.history.add("+" + paid);
            }
            reply.ok(true);
        });
    }

    /** Its files, copied out of the jar into a folder the server can serve. */
    private static Path unpack() {
        try {
            Path folder = Files.createTempDirectory("cguibank");
            for (String file : FILES) {
                try (InputStream in = BankExample.class.getResourceAsStream("/examples/bank/" + file)) {
                    if (in == null) throw new IllegalStateException("the bank's " + file + " is missing from the jar");
                    // A JAVA SCRIPT SHIPS AS .java.src: the build keeps .java files out of the jar's resources
                    Path to = folder.resolve(file.endsWith(".java.src") ? file.substring(0, file.length() - 4) : file);
                    Files.createDirectories(to.getParent());
                    Files.copy(in, to);
                }
            }
            folder.toFile().deleteOnExit();
            return folder;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
