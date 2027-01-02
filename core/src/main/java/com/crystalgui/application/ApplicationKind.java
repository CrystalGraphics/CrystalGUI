package com.crystalgui.application;

import com.crystalgraphics.world.placement.CgPlacement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.application.state.Replica;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgraphics.serialization.CgCodecException;
import java.util.function.Predicate;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.application.nav.Routes;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.application.session.ClientSessions;
import com.crystalgui.application.session.KindHandlers;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.CgPermission;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgui.core.notify.Notification;
import java.util.Map;
import java.util.LinkedHashMap;
import com.crystalgui.container.ContainerType;
import java.util.Objects;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.nav.Route;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import com.crystalgui.application.session.OpenCommand;

/**
 * An application's declaration: what it is called, what it shows, what it opens and how each host treats it, all
 * answerable without launching it. Declared once, as a constant in common code, and listed by the jar's
 * {@link com.crystalgui.CrystalGuiPlugin}.
 *
 * <pre>{@code
 * public static final ApplicationKind SETTINGS = ApplicationKind.define("mymod:settings")
 *         .title("@mymod.settings.title")                    // a translation key; plain text works too
 *         .content(app -> new SettingsView())
 *         .build();
 * }</pre>
 *
 * <p>An application that owns more than its page (a workbench, a service) hands over an {@link Application}:</p>
 *
 * <pre>{@code
 * public static final ApplicationKind EDITOR = ApplicationKind.define("mymod:editor")
 *         .title("My Editor").icon("mymod:logo")
 *         .opens(DocumentKind.FilePatterns.extension("java"))
 *         .needs(WorkspaceClient.class)                       // offered only with a server
 *         .window(w -> w.size(1100, 720).minSize(480, 320))
 *         .launch(app -> WorkbenchApplication.of(app).with("crystalgui:explorer").start())
 *         .build();
 * }</pre>
 *
 * <ul>
 *   <li>{@code build()} freezes it; the kind has no setters. One {@code define … build} a kind.</li>
 *   <li>Opening a kind again brings back the instance that is open; {@link Builder#multiInstance()} opens another.</li>
 *   <li>It needs no server unless it says what it needs ({@link Builder#needs}).</li>
 *   <li>Its settings' ids start with its id ({@code mymod:settings} owns {@code mymod.settings.*}); another id
 *       fails at {@code build()}, by name.</li>
 * </ul>
 */
public final class ApplicationKind {

    /**
     * The application an element stands for: a taskbar entry, a pin, a launcher row. What a command placed in
     * {@code MenuId.APPLICATION} or {@code MenuId.TASKBAR_ENTRY} acts on.
     */
    public static final DataKey<ApplicationKind> DATA_KEY = DataKey.create("applicationKind", ApplicationKind.class);

    private final String id;
    private final String title;
    @Nullable
    private final String icon;
    private final List<String> keywords;
    private final List<DocumentKind.Matcher> opens;
    @Nullable
    private final Function<AppContext, Application> factory;
    private final boolean multiInstance;
    private final boolean windowPerResource;
    private final boolean opensByHand;
    private final @Nullable BiFunction<ApplicationRuntime, WorkspaceClient, CgReply<List<Resource>>> resumes;
    private final boolean preventPinning;
    private final @Nullable String startGroup;
    private final String startFolder;
    private final List<Class<?>> needs;
    @Nullable
    private final Supplier<? extends UIElement> loadingView;
    @Nullable
    private final BiFunction<WorkspaceClient, List<Resource>, ? extends UIElement> loadingName;
    @Nullable
    private final Consumer<AppContext> autostart;
    private final Presentation presents;
    private final Window window;
    private final Screen screen;
    private final List<Setting<?>> settings;
    private final List<KindCommand> commands;
    private final List<ServerCommand> serverCommands;
    private final List<StateKey<?>> states;
    private final List<CgNetType<?>> perPlayer;
    @Nullable
    private final ContainerType container;
    @Nullable
    private final String menu;
    private final Map<String, Integer> floors;
    private final float compactBelow;
    @Nullable
    private final Routes routes;
    @Nullable
    private final Object start;
    private final List<String> sheets;
    @Nullable
    private final String theme;
    @Nullable
    private final Opener opener;
    private final boolean offered;
    private final boolean requiresScripts;
    @Nullable
    private final String fromServer;
    @Nullable
    private final Consumer<ApplicationKind> server;
    private final AtomicBoolean served = new AtomicBoolean();

    private ApplicationKind(Builder b) {
        this.id = b.id;
        this.title = b.title == null ? b.id : b.title;
        this.icon = b.icon;
        this.keywords = List.copyOf(b.keywords);
        this.opens = List.copyOf(b.opens);
        this.factory = b.factory;
        this.multiInstance = b.multiInstance;
        this.windowPerResource = b.windowPerResource;
        this.opensByHand = b.opensByHand;
        this.resumes = b.resumes;
        this.preventPinning = b.preventPinning;
        this.startGroup = b.startGroup;
        this.startFolder = b.startFolder;
        this.needs = List.copyOf(b.needs);
        this.loadingView = b.loadingView;
        this.loadingName = b.loadingName;
        this.autostart = b.autostart;
        this.presents = b.presents;
        this.window = b.window;
        this.screen = b.screen;
        this.settings = List.copyOf(b.settings);
        this.commands = List.copyOf(b.commands);
        this.serverCommands = List.copyOf(b.serverCommands);
        this.states = List.copyOf(b.states);
        this.perPlayer = List.copyOf(b.perPlayer);
        this.container = b.container;
        this.menu = b.menu;
        this.floors = Map.copyOf(b.floors);
        this.compactBelow = b.compactBelow;
        this.routes = b.routes;
        this.start = b.start;
        this.sheets = List.copyOf(b.sheets);
        this.theme = b.theme;
        this.opener = b.opener;
        this.offered = b.offered;
        this.requiresScripts = b.requiresScripts;
        this.fromServer = b.fromServer;
        this.server = b.server;
    }

    /**
     * Starts the declaration of the application {@code id}.
     *
     * @param id namespaced and stable: a session record, a window key and its settings' ids are keyed on it
     */
    public static Builder define(String id) {
        return new Builder(id);
    }

    public String id() {
        return id;
    }

    /** Its title in the player's language now: a key it was given as {@code "@key"} translated, else the text itself. */
    public String displayName() {
        return text(title);
    }

    /** {@code "@key"} as the player's language says it now, the key itself where no table holds it; other text as is. */
    public static String text(String declared) {
        if (declared.length() < 2 || declared.charAt(0) != '@') return declared;
        String key = declared.substring(1);
        return CgI18n.translate(key, key);
    }

    /** @see Builder#keywords(String...) */
    public List<String> keywordList() {
        return keywords;
    }

    /** Its icon's name: an SVG's, or an item's ({@link #itemIcon}); null when it names none. */
    @Nullable
    public String icon() {
        return icon;
    }

    private static final String ITEM_ICON = "item:";

    /** The item {@code icon} names, given with {@link Builder#icon(CgItemStack)}; null for an SVG's name. */
    @Nullable
    public static CgItemStack itemIcon(@Nullable String icon) {
        if (icon == null || !icon.startsWith(ITEM_ICON)) return null;
        try {
            return CgItemStack.parse(icon.substring(ITEM_ICON.length()));
        } catch (CgCodecException unreadable) {
            return null;        // a server's file may hold anything
        }
    }

    /** One instance a key: opening it again brings the open one back. False for {@link Builder#multiInstance()}. */
    public boolean isSingleInstance() {
        return !multiInstance;
    }

    /** Whether a new session leaves it closed: {@link Builder#opensByHand()}. */
    public boolean isOpenedByHand() {
        return opensByHand;
    }

    /**
     * What a launch with nothing to open opens instead, one window each and the last in front; none where the kind
     * says nothing. {@link Builder#resumes}
     */
    public CgReply<List<Resource>> resume(ApplicationRuntime runtime, @Nullable WorkspaceClient workspace) {
        return resumes == null ? CgReply.of(List.of()) : resumes.apply(runtime, workspace);
    }

    /** Whether it says what to resume: {@link Builder#resumes}. */
    public boolean isResumable() {
        return resumes != null;
    }

    /** One instance per resource it is launched with: {@link Builder#windowPerResource()}. */
    public boolean isWindowPerResource() {
        return windowPerResource;
    }

    /**
     * The name the main window of an instance opened with {@code open} is remembered by: one a project where the kind
     * has a window per resource, so each comes back at its own size and place.
     *
     * <pre>{@code
     * kind.windowKey(List.of());                                        // "crystalgui:editor"
     * kind.windowKey(List.of(Resource.of(CgPath.ofProject("quest"))));  // "crystalgui:editor.quest"
     * }</pre>
     */
    public String windowKey(List<Resource> open) {
        if (!windowPerResource || open.isEmpty() || !open.get(0).isProject()) return id;
        return id + "." + open.get(0).asPath().project();
    }

    /** Whether a pin could start it again: it has a launch factory and does not {@link Builder#preventPinning}. */
    public boolean isPinnable() {
        return factory != null && !preventPinning;
    }

    /**
     * The pinned folder it starts in, empty for the board itself, null when it doesn't ask to be pinned in the launcher.
     * @see Builder#pinnedToStart
     */
    @Nullable
    public String startGroup() {
        return startGroup;
    }

    /** The folder it is in under the launcher's <em>All apps</em>, {@code "Other"} when it names none. @see Builder#startFolder */
    public String startFolder() {
        return startFolder;
    }

    /** Whether it needs a server: it declared a service only a connection gives. */
    public boolean requiresConnection() {
        return needs.contains(WorkspaceClient.class);
    }

    /** Its own loading view, made fresh each time one shows; null for the host's. @see Builder#loadingView */
    @Nullable
    public UIElement makeLoadingView() {
        return loadingView == null ? null : loadingView.get();
    }

    /** What names the window opening {@code open}, or null. @see Builder#loadingName */
    @Nullable
    public UIElement makeLoadingName(WorkspaceClient workspace, List<Resource> open) {
        return loadingName == null ? null : loadingName.apply(workspace, open);
    }

    /** Whether this application declares it opens {@code resource}. @see Builder#opens */
    public boolean handles(Resource resource) {
        String name = resource.name();
        for (DocumentKind.Matcher matcher : opens) {
            if (matcher.matches(name)) return true;
        }
        return false;
    }

    /** What builds an instance, or null for a kind that launches none. */
    @Nullable
    public Function<AppContext, Application> factory() {
        return factory;
    }

    @Nullable
    Consumer<AppContext> autostartHook() {
        return autostart;
    }

    /** The host it opens in unless an open names another. */
    public Presentation presents() {
        return presents;
    }

    /** How a window treats it. */
    public Window window() {
        return window;
    }

    /** How a game screen treats it. */
    public Screen screen() {
        return screen;
    }

    /** Its settings, listed on its own page of the settings. */
    public List<Setting<?>> settings() {
        return settings;
    }

    /** The settings page its settings are listed on: its id with {@code :} as {@code .}. */
    public String settingsPath() {
        return id.replace(':', '.');
    }

    /** The states it holds, each read by {@code app.state(key)} and by its name in a document. */
    public List<StateKey<?>> states() {
        return states;
    }

    /** Its commands, as declared. */
    public List<KindCommand> commands() {
        return commands;
    }

    /** Its server's commands: each a request the server answers, listed on every client that installs it. */
    public List<ServerCommand> serverCommands() {
        return serverCommands;
    }

    /** Its pages, or null when it declares none. */
    @Nullable
    public Routes routes() {
        return routes;
    }

    /** The client width below which its root carries {@code .compact}; 0 for never. */
    public float compactBelow() {
        return compactBelow;
    }

    /**
     * Opens it on the client: where it presents by default, or where {@link Opening#as} says. A single instance already
     * running moves there with its state.
     *
     * <pre>{@code
     * Trader.KIND.open().show();                              // as the kind presents
     * Trader.KIND.open().as(Presentation.WINDOW).show();      // on the desktop
     * }</pre>
     */
    /** Its per-player states: one object each session spawns on its player, theirs alone. @see Builder#perPlayer */
    public List<CgNetType<?>> perPlayer() {
        return perPlayer;
    }

    /** The container its open holds, the game's menu its slots show; null for none. @see Builder#container */
    @Nullable
    public ContainerType container() {
        return container;
    }

    /**
     * The game's menu type it shows: its container's, or the vanilla menu it claims ({@link Builder#menu}); null for none.
     */
    @Nullable
    public String menuType() {
        return container != null ? container.id() : menu;
    }

    /** Its title as declared: a {@code "@key"} as written, untranslated. @see #displayName */
    public String title() {
        return title;
    }

    /** The route it starts at; null for one without routes. */
    @Nullable
    public Object start() {
        return start;
    }

    /** The theme it starts in, or null for the player's. @see Builder#theme */
    @Nullable
    public String theme() {
        return theme;
    }

    /** The sheets its documents install, in cascade order. @see Builder#sheet */
    public List<String> sheets() {
        return sheets;
    }

    /**
     * Server: how it opens for a player by command, at a page; null for a kind no command opens.
     *
     * <pre>{@code
     * ApplicationKind.define("mybank:bank")...openedBy((player, page) -> APP.open(player).on(ACCOUNT, account(player)).at(page).show())
     * }</pre>
     */
    @FunctionalInterface
    public interface Opener {
        /** Its session for {@code player} at {@code page} (empty for its start); null where it cannot open for them. */
        @Nullable
        AppSession open(UUID player, String page);
    }

    /** How a command opens it, or null. @see Builder#openedBy */
    @Nullable
    public Opener opener() {
        return opener;
    }

    /** Whether its pages cannot work without their scripts. @see Builder#requiresScripts */
    public boolean requiresScripts() {
        return requiresScripts;
    }

    /** Whether every player's launcher lists it, a client without its mod included. @see Builder#offered */
    public boolean offered() {
        return offered;
    }

    /**
     * The namespace of the server whose files declared it on this client, or null for a kind of an installed mod. Such an
     * application wears the host's mark, which its documents cannot remove or cover.
     */
    @Nullable
    public String fromServer() {
        return fromServer;
    }

    /**
     * Server: lists it in {@code player}'s launcher, a client without its mod included: one player's {@link Builder#offered}.
     *
     * <pre>{@code
     * Bank.APP.offerTo(player);       // after the player paid for an account
     * }</pre>
     */
    public void offerTo(Object player) {
        AppSession.Notice.offer(this, player);
    }

    /** The versions a client must have, by namespace, for the server to open it there. @see Builder#floor */
    public Map<String, Integer> floors() {
        return floors;
    }

    /**
     * Server: opens it for {@code player} (a platform player, its {@code UUID} or its {@code CgPeer}), until
     * {@code show()}, which answers the {@link AppSession}.
     *
     * <pre>{@code
     * AppSession session = Shop.KIND.open(player).on(Shop.STOCK, stock).at("buy").show();
     * Pet.KIND.open(player).on(petObject).stillValid(() -> pet.isAlive()).show();
     * }</pre>
     */
    public AppSession.Opening open(Object player) {
        return new AppSession.Opening(this, player);
    }

    /**
     * Runs its server half ({@link Builder#server}) once a process; again does nothing. Common init runs it for every
     * kind a plug-in lists, and {@code AppTestRig} for its kinds, so a mod never calls
     * it.
     */
    public void serve() {
        if (server != null && served.compareAndSet(false, true)) server.accept(this);
    }

    /**
     * Server: answers a client's {@code KIND.open().show()}, by opening it or refusing; with none, every ask is refused.
     *
     * <pre>{@code
     * Shop.KIND.onAsk(ask -> ask.open().on(Shop.STOCK, stockFor(ask.player())).show());
     * }</pre>
     */
    public ApplicationKind onAsk(Consumer<AppSession.Ask> handler) {
        KindHandlers.of(this).onAsk(handler);
        return this;
    }

    /** Server: {@code handler} with each session as it opens, before its client is told: where a mod adds its state. */
    public ApplicationKind onOpen(Consumer<AppSession> handler) {
        KindHandlers.of(this).onOpen(handler);
        return this;
    }

    /**
     * Server: answers the by-name call {@code name} ({@code app.call(name, ...)} on the client). A name with no handler
     * is refused, and logged once on each side.
     *
     * <pre>{@code
     * Machine.KIND.onCall("machine/search", (session, payload, reply) ->
     *         reply.ok(out -> out.putInt("found", search(payload.getString("text", "")))));
     * }</pre>
     */
    public ApplicationKind onCall(String name, AppSession.CallHandler handler) {
        KindHandlers.of(this).onCall(name, handler);
        return this;
    }

    /**
     * Server: runs its server command {@code id} ({@code .commands(c -> c.server(id, ...))}) for a player who asked. One
     * without the command's permission is refused before this runs.
     *
     * <pre>{@code
     * Bank.KIND.onServerCommand("bank.interest", (player, reply) -> {
     *     payInterest(player.id());
     *     reply.ok(true);
     * });
     * }</pre>
     */
    public ApplicationKind onServerCommand(String id, AppSession.CommandHandler handler) {
        boolean declared = false;
        for (ServerCommand c : serverCommands) declared |= c.id().equals(id);
        if (!declared) throw new IllegalArgumentException(this.id + " declares no server command '" + id + "'");
        KindHandlers.of(this).onServerCommand(id, handler);
        return this;
    }

    /** Server: hears the by-name notice {@code name} ({@code app.notify(name, ...)} on the client). */
    public ApplicationKind onNotify(String name, AppSession.NotifyHandler handler) {
        KindHandlers.of(this).onNotify(name, handler);
        return this;
    }

    /**
     * Server: whether {@code player}'s client can show it: it greeted with CrystalGUI, meets the kind's floors, and has
     * not answered an open of it {@code UNSUPPORTED} on this connection.
     */
    public boolean availableTo(Object player) {
        CgProtocolConnection<Object> connection = CgNetwork.forPlayer(AppSession.idOf(player));
        if (connection == null || CgNetwork.helloVersion(connection, "crystalgui") < 0) return false;
        for (Map.Entry<String, Integer> floor : floors.entrySet()) {
            if (CgNetwork.helloVersion(connection, floor.getKey()) < floor.getValue()) return false;
        }
        return AppSession.Notice.supported(connection, this);
    }

    /**
     * Server: a toast for {@code player} with no session open; its action opens the kind, at {@link AppSession.Notice#at}
     * where one is given. Sent at the next tick.
     *
     * <pre>{@code
     * Mail.KIND.notifyUser(player, Notification.Severity.INFO, "mymod.mail.new", sender).at("inbox");
     * }</pre>
     */
    public AppSession.Notice notifyUser(Object player, Notification.Severity severity, String key, String... args) {
        return new AppSession.Notice(this, player, severity, key, args);
    }

    public Opening open() {
        return new Opening(this);
    }

    /**
     * Lists this application and opens it: for one no jar lists, as a script's is. Run again, it takes the place of the
     * one that ran before it, closing what is open of that. Any thread.
     *
     * <pre>{@code
     * public class Orrery {
     *     public static final ApplicationKind APP = ApplicationKind.define("orrery:sky")
     *             .title("Orrery")
     *             .sheet("@orrery:orrery")
     *             .routes(r -> r.page("main", app -> new Sky()))
     *             .start("main")
     *             .build();
     *
     *     public static void main(String[] args) {
     *         APP.run();
     *     }
     * }
     * }</pre>
     *
     * <ul>
     *   <li>A jar lists its applications in its {@link com.crystalgui.CrystalGuiPlugin}, and opens them with
     *       {@link #open()}.</li>
     *   <li>The reply fails where the id is an application's that a jar lists.</li>
     * </ul>
     */
    public CgReply<ApplicationView> run() {
        Opening opening = new Opening(this);
        opening.lists = true;
        opening.quiet = QUIET.get() != null;
        return opening.show();
    }

    /** Set on a thread {@link #quietly} runs work on, and on those it starts. */
    private static final InheritableThreadLocal<Boolean> QUIET = new InheritableThreadLocal<>();

    /**
     * Runs {@code work} so that an application it {@link #run}s stays out of the way: its window takes the place of the
     * one it replaces, or opens behind the others, and never takes the keyboard from the window being typed in.
     *
     * <pre>{@code
     * ApplicationKind.quietly(() -> runtime.runAsync(script, bindings, onFailure));      // a script run again on a save
     * }</pre>
     *
     * <ul>
     *   <li>Holds for the threads {@code work} starts too, so a script run on its own thread keeps it.</li>
     *   <li>{@link #open()} isn't changed: it was asked for.</li>
     * </ul>
     */
    public static void quietly(Runnable work) {
        Boolean before = QUIET.get();
        QUIET.set(Boolean.TRUE);
        try {
            work.run();
        } finally {
            if (before == null) QUIET.remove();
        }
    }

    /** Set on a thread {@link #watching} runs work on, and on those it starts. */
    private static final InheritableThreadLocal<Consumer<CgReply<ApplicationView>>> WATCHER = new InheritableThreadLocal<>();

    /**
     * Runs {@code work}, telling {@code opening} of each application it opens, as it asks for it: for knowing what a
     * script has open, to close it with the script.
     *
     * <pre>{@code
     * ApplicationKind.watching(opening -> opening.then(view -> opened.add(view.application())),
     *         () -> runtime.runAsync(script, bindings, onFailure));
     * }</pre>
     *
     * <ul>
     *   <li>Holds for the threads {@code work} starts too, as {@link #quietly} does, and is told on the one that opens.</li>
     *   <li>The reply fails when the application couldn't open.</li>
     * </ul>
     */
    public static void watching(Consumer<CgReply<ApplicationView>> opening, Runnable work) {
        Consumer<CgReply<ApplicationView>> before = WATCHER.get();
        WATCHER.set(opening);
        try {
            work.run();
        } finally {
            if (before == null) WATCHER.remove();
            else WATCHER.set(before);
        }
    }

    /** An open of a kind, until {@link #show()}. */
    public static final class Opening {
        private final ApplicationKind kind;
        private Presentation as;
        @Nullable
        private CgPlacement stands;
        private int cssWidth;
        @Nullable
        private Object at;
        /** Whether it is listed first, {@link ApplicationKind#run}. */
        private boolean lists;
        /** @see ApplicationKind#quietly */
        private boolean quiet;

        Opening(ApplicationKind kind) {
            this.kind = kind;
            this.as = kind.presents;
        }

        /** Where it shows. */
        public Opening as(Presentation presentation) {
            this.as = presentation;
            return this;
        }

        /**
         * On a panel standing in the world, laid out {@code cssWidth} CSS pixels wide, its height the panel's shape.
         *
         * <pre>{@code
         * ShopSign.KIND.open().inWorld(new CgPlacement(x, y, z, 0, 0, 4, 2.25f), 960).show();
         * }</pre>
         *
         * <ul>
         *   <li>An application with no document thread of its own opens in a window instead.</li>
         * </ul>
         */
        public Opening inWorld(CgPlacement placement, int cssWidth) {
            this.as = Presentation.WORLD;
            this.stands = Objects.requireNonNull(placement, "placement");
            this.cssWidth = cssWidth;
            return this;
        }

        /** On which page: {@code route} pushed once it is open, a running instance's too. */
        public Opening at(Object route) {
            this.at = route;
            return this;
        }

        /**
         * Opens it: in the runtime of the document whose thread this is, else the client's. Any thread. Answers the
         * application once it is open, with its route pushed; fails when it could not open.
         */
        public CgReply<ApplicationView> show() {
            Presentation where = as;
            CgPendingReply<ApplicationView> reply = new CgPendingReply<>(null);
            Consumer<CgReply<ApplicationView>> watcher = WATCHER.get();
            if (watcher != null) watcher.accept(reply);
            ApplicationRuntime here = ApplicationRuntime.current();
            if (here != null) {
                here.host().execute(() -> openOn(here, where, reply));
                return reply;
            }
            CgHostThread.CLIENT.run(() -> {
                ApplicationRuntime client = ApplicationRuntime.client();
                if (client == null) {
                    reply.fail(CgReplyError.failed(new IllegalStateException("no client runtime here to open '" + kind.id() + "'")));
                    return;
                }
                client.host().execute(() -> openOn(client, where, reply));
            });
            return reply;
        }

        /** The host's thread: opens it, and the reply hears of any failure, so a caller is never left waiting. */
        private void openOn(ApplicationRuntime runtime, Presentation where, CgPendingReply<ApplicationView> reply) {
            if (!quiet) {
                openNow(runtime, where, reply);
                return;
            }
            List<Application> before = runtime.applications().running(kind);
            runtime.host().quietly(kind, before.isEmpty() ? null : before.get(0), () -> openNow(runtime, where, reply));
        }

        private void openNow(ApplicationRuntime runtime, Presentation where, CgPendingReply<ApplicationView> reply) {
            if (stands != null && where == Presentation.WORLD) runtime.host().stands(kind, stands, cssWidth);
            if (lists) {
                try {
                    runtime.applications().installRun(kind);
                } catch (RuntimeException refused) {
                    reply.fail(CgReplyError.failed(refused));
                    throw refused;
                }
            }
            // ITS STATE IS THE SERVER'S: the server opens it, through the kind's onAsk
            CgProtocolConnection<Object> connection = kind.states().isEmpty() ? null : ClientSessions.connectionOf(runtime);
            if (connection != null) {
                String route = at == null ? "" : at.toString();
                runtime.clientThread().execute(() -> ClientSessions.of(connection).ask(kind, route, where)
                        .then(app -> runtime.host().execute(() -> {
                            AppContext context = runtime.applications().contextOf(app);
                            if (context == null) reply.fail(CgReplyError.failed(new IllegalStateException("'" + kind.id() + "' did not open")));
                            else reply.resolve(new ApplicationView(context, app, runtime.applications().documentOf(app)));
                        }))
                        .onError(reply::fail));
                return;
            }
            try {
                opened(runtime, runtime.applications().open(kind, runtime.workspace(), where), reply);
            } catch (RuntimeException | LinkageError failed) {
                reply.fail(CgReplyError.failed(failed));
                throw failed;
            }
        }

        /** The host's thread: the route pushed on the application's own thread, then the answer. */
        private void opened(ApplicationRuntime runtime, @Nullable Application application,
                            CgPendingReply<ApplicationView> reply) {
            AppContext context = application == null ? null : runtime.applications().contextOf(application);
            if (context == null) {
                reply.fail(CgReplyError.failed(new IllegalStateException("'" + kind.id() + "' did not open")));
                return;
            }
            Object route = at;
            if (route != null && kind.routes() == null) {
                reply.fail(CgReplyError.failed(new IllegalStateException("'" + kind.id() + "' declares no routes for at("
                        + route + ")")));
                return;
            }
            // A RUNNING ONE IS MOVED THERE: an open only activates it where it is
            if (stands != null && as == Presentation.WORLD) runtime.host().present(application, as);
            ApplicationView view = new ApplicationView(context, application, runtime.applications().documentOf(application));
            view.execute(() -> {
                if (route != null) context.nav().push(route);
                reply.resolve(view);
            });
        }
    }

    /** @see Window#width() */
    public float windowWidth() {
        return window.width;
    }

    /** @see Window#height() */
    public float windowHeight() {
        return window.height;
    }

    /** @see Window#fraction() */
    public float windowFraction() {
        return window.fraction;
    }

    @Override
    public String toString() {
        return id;
    }

    /**
     * An application's declaration as it is written, frozen by {@link #build()}.
     *
     * <pre>{@code
     * ApplicationKind.define("mymod:cues").title("Cues").window(w -> w.fraction(0.5f)).launch(Cues::new).build();
     * }</pre>
     */
    public static final class Builder {

        private final String id;
        @Nullable
        private String title;
        @Nullable
        private String icon;
        private final List<String> keywords = new ArrayList<>();
        private final List<DocumentKind.Matcher> opens = new ArrayList<>();
        @Nullable
        private Function<AppContext, Application> factory;
        private boolean multiInstance;
        private boolean windowPerResource;
        private boolean opensByHand;
        private @Nullable BiFunction<ApplicationRuntime, WorkspaceClient, CgReply<List<Resource>>> resumes;
        private boolean preventPinning;
        private @Nullable String startGroup;
        private String startFolder = "Other";
        private final List<Class<?>> needs = new ArrayList<>();
        @Nullable
        private Supplier<? extends UIElement> loadingView;
        @Nullable
        private BiFunction<WorkspaceClient, List<Resource>, ? extends UIElement> loadingName;
        @Nullable
        private Consumer<AppContext> autostart;
        private Presentation presents = Presentation.WINDOW;
        private final Window window = new Window();
        private final Screen screen = new Screen();
        private final List<Setting<?>> settings = new ArrayList<>();
        private final List<KindCommand> commands = new ArrayList<>();
        private final List<ServerCommand> serverCommands = new ArrayList<>();
        private final List<StateKey<?>> states = new ArrayList<>();
        private final List<CgNetType<?>> perPlayer = new ArrayList<>();
        @Nullable
        private ContainerType container;
        @Nullable
        private String menu;
        private final Map<String, Integer> floors = new LinkedHashMap<>();
        private final List<String> sheets = new ArrayList<>();
        @Nullable
        private String theme;
        @Nullable
        private Opener opener;
        private boolean offered;
        private boolean requiresScripts;
        @Nullable
        private String fromServer;
        @Nullable
        private Consumer<ApplicationKind> server;
        private float compactBelow;
        @Nullable
        private Routes routes;
        @Nullable
        private BiFunction<AppContext, UIElement, ? extends UIElement> frame;
        @Nullable
        private Object start;
        private int historyLimit = 64;
        private boolean built;

        private Builder(String id) {
            if (id == null || id.indexOf(':') <= 0) throw new IllegalArgumentException("an application's id is namespaced, mymod:name: " + id);
            this.id = id;
        }

        /** Its title: text, or {@code "@key"} for the player's language. Its id when it names none. */
        public Builder title(String text) {
            this.title = text;
            return this;
        }

        /**
         * Its icon, an SVG: {@code "mymod:logo"} is {@code assets/mymod/ui/icons/logo.svg}. One that will not load shows
         * its title's first letter instead.
         */
        public Builder icon(String iconName) {
            this.icon = iconName;
            return this;
        }

        /**
         * Its icon, an item as Minecraft draws it. Where nothing draws items, its title's first letter shows instead.
         *
         * <pre>{@code
         * .icon(CgItemStack.of("minecraft:gold_block", 1))
         * }</pre>
         */
        public Builder icon(CgItemStack item) {
            this.icon = ITEM_ICON + item;
            return this;
        }

        /**
         * Other words the launcher's search finds it by, beside its title: {@code "fps"} for a profiler, {@code "code"}
         * for an editor.
         */
        public Builder keywords(String... words) {
            if (words != null) {
                for (String word : words) {
                    if (word != null && !word.isBlank()) keywords.add(word.trim());
                }
            }
            return this;
        }

        /** The files it opens: answerable with nothing running, which "open with" needs. */
        public Builder opens(DocumentKind.Matcher... files) {
            for (DocumentKind.Matcher matcher : files) opens.add(matcher);
            return this;
        }

        /**
         * What it shows: its one page, built in its own document. The host puts it in its main window.
         *
         * <pre>{@code
         * .content(app -> new SettingsView(app.storage()))
         * }</pre>
         */
        /**
         * A state it holds, under {@code key}: read on the client as {@code app.state(key)}, a {@link Replica}, and by
         * its key's name in a document. Two states of one type take a key each.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:breeding").state(MOTHER).state(FATHER)...build();
         * }</pre>
         *
         * @throws IllegalArgumentException where another state has the same name
         */
        public Builder state(StateKey<?> key) {
            for (StateKey<?> held : states) {
                if (held.name().equals(key.name())) throw new IllegalArgumentException(id + " holds a state named '" + key.name() + "' already");
            }
            states.add(key);
            return this;
        }

        /**
         * State the server keeps about one player's view (a page, a chosen offer): each session spawns one object of
         * {@code type} on its player, theirs alone, for the session's life. Read as {@code app.state(type)} and
         * {@code session.state(type)}. A type defined from a codec with a factory.
         *
         * <pre>{@code
         * .perPlayer(TraderApp.CHOICE)
         * }</pre>
         */
        public Builder perPlayer(CgNetType<?> type) {
            perPlayer.add(type);
            return state(type);
        }

        /**
         * Item slots: each open holds a {@code type} container, the game's own menu, so recipe viewers and sorting mods
         * see it. Its slots bind by name on any page or dialog ({@code new ItemSlot().bind("stock:0")}); the server fills
         * it at the open ({@code .container(c -> c.storage("stock", stock))}). One menu a player: a second container
         * application's menu ends the first's.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:trader").state(TRADER).container(TraderApp.SLOTS).content(app -> new TraderView(app))
         * }</pre>
         */
        public Builder container(ContainerType type) {
            this.container = type;
            return this;
        }

        /**
         * Shows every menu of the game's own {@code menuType} ({@code minecraft:furnace}) the game opens: the client launches
         * it as the menu opens, over that menu, and it ends with it. Its slots bind by index ({@code "slot": 0}). Nothing
         * but the game opens it. A kind holds a {@link #container} or a menu, not both.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:furnace").menu("minecraft:furnace").presents(Presentation.SCREEN)
         *         .screen(s -> s.gameScale()).content(app -> MenuPage.of("mymod:screens/furnace")).build();
         * }</pre>
         */
        public Builder menu(String menuType) {
            this.menu = menuType;
            return this;
        }

        /**
         * The theme it starts in, by id: everything it shows, its popups, and its windows' frames and title bars. Nothing
         * else changes. Without one, it is in the player's theme.
         *
         * <pre>{@code
         * add.theme("mymod:midnight");                        // in your CrystalGuiPlugin: assets/mymod/ui/themes/midnight.css
         * ApplicationKind.define("mymod:quests").theme("mymod:midnight").launch(QuestApp::new).build();
         *
         * app.setTheme("crystalgui:crystal-light");           // its AppContext, while it runs
         * }</pre>
         *
         * <ul>
         *   <li>Until a theme with that id is registered, it is in the player's.</li>
         *   <li>A player who chose a high-contrast theme sees that one here too.</li>
         *   <li>The taskbar, the launcher and notifications are the desktop's, and stay in the player's theme.</li>
         *   <li>To theme one window or one element, use {@code WindowSpec.theme} or {@code UIElement.setTheme}.</li>
         * </ul>
         */
        public Builder theme(String id) {
            this.theme = id;
            return this;
        }

        /**
         * The sheets for its {@link #routes} pages, Java and document alike: {@code "mybank:bank"} is
         * {@code assets/mybank/ui/styles/bank.css}. A document's own sheets follow them.
         *
         * <pre>{@code
         * .sheet("mybank:bank")
         * .sheet("crystalgui:ore", "mybank:shared", "mybank:bank")      // several: the last wins a tie
         * }</pre>
         *
         * <ul>
         *   <li>Between equally specific rules, the sheet named last wins, so put your own after an optional one.</li>
         *   <li>Calling it again adds to the end of the list; it replaces nothing.</li>
         *   <li>A null name throws.</li>
         * </ul>
         */
        public Builder sheet(String... assets) {
            for (String asset : assets) sheets.add(Objects.requireNonNull(asset, "asset"));
            return this;
        }

        /**
         * Lists it in every player's launcher, a client without its mod included: such a client learns it from the
         * server's files as it joins. A kind whose pages are documents is offered to such clients either way; this lists it.
         *
         * <pre>{@code
         * ApplicationKind.define("mybank:bank").state(ACCOUNT).routes(r -> r.page("main", "mybank:ui/bank")).start("main")
         *         .offered().build();
         * }</pre>
         */
        public Builder offered() {
            this.offered = true;
            return this;
        }

        /**
         * How {@code /cgui open <player> <app> [page]} opens it for a player: the states it is opened on are the mod's
         * to find. Opening it for oneself needs nothing; for another player, the {@code crystalgui:app.open} permission.
         *
         * <pre>{@code
         * .openedBy((player, page) -> APP.open(player).on(ACCOUNT_KEY, accounts.of(player)).at(page).show())
         * }</pre>
         */
        public Builder openedBy(Opener opener) {
            this.opener = Objects.requireNonNull(opener, "opener");
            return this;
        }

        /**
         * Its pages cannot work without their scripts: a client that cannot run them (no language mod, or a player who
         * declined the server's scripts) answers {@code UNSUPPORTED} rather than showing the pages without them. A kind
         * without it shows them without, and says so.
         */
        public Builder requiresScripts() {
            this.requiresScripts = true;
            return this;
        }

        /** Marks a kind a client built from {@code namespace}'s files, not from an installed mod. The client's alone. */
        public Builder fromServer(String namespace) {
            this.fromServer = Objects.requireNonNull(namespace, "namespace");
            return this;
        }

        /**
         * Its server half: what its commands and calls do, and what answers a client that asks to open it. Run once a
         * process, at common init, for a kind a plug-in lists, on a dedicated server and on a client (its integrated
         * server) alike; handed the built kind, so its handlers need no reference to the constant being declared.
         *
         * <pre>{@code
         * public static final ApplicationKind KIND = ApplicationKind.define("mymod:shop").state(STOCK)
         *         .content(ShopPage::new).server(Shop::serve).build();
         *
         * static void serve(ApplicationKind kind) {
         *     STOCK_TYPE.onCall(BUY, (stock, player, item, reply) -> reply.ok(stock.sell(item)));
         *     kind.onAsk(ask -> ask.open().on(STOCK, stockOf(ask.player())).show());
         * }
         * }</pre>
         *
         * <ul>
         *   <li>It registers handlers and nothing else: it runs before any world, and on a client that never hosts one.</li>
         *   <li>A kind no plug-in lists is served by nothing; a run that adds one itself calls {@link ApplicationKind#serve}.</li>
         * </ul>
         */
        public Builder server(Consumer<ApplicationKind> half) {
            this.server = Objects.requireNonNull(half, "half");
            return this;
        }

        /**
         * Opens it only on a client with {@code namespace} at {@code version} or newer; an older one is refused, both
         * versions named. The only refusal a server makes by version.
         */
        public Builder floor(String namespace, int version) {
            floors.put(namespace, version);
            return this;
        }

        /** A state of {@code type}, its own key: {@code .state(PET)} is read as {@code pet}. */
        public Builder state(CgNetType<?> type) {
            return state(StateKey.of(type));
        }

        public Builder content(Function<AppContext, ? extends UIElement> view) {
            this.factory = app -> new Shown(view.apply(app));
            return this;
        }

        /** An application that owns more than its page: {@code factory} answers it, and its {@code content()}. */
        public Builder launch(Function<AppContext, Application> factory) {
            this.factory = factory;
            return this;
        }

        /**
         * One instance for each resource it is launched with, as an editor keeps one window a folder.
         * Launching with a resource an instance {@link Application#claims claims} brings that one forward;
         * launching with none brings forward whichever runs.
         *
         * <pre>{@code
         * applications.launch(EDITOR, workspace, List.of(Resource.of(CgPath.of("quest-board", ""))));
         * }</pre>
         */
        public Builder windowPerResource() {
            this.windowPerResource = true;
            return this;
        }

        /**
         * Only the player opens it: a new session doesn't relaunch it, though it was running when the last one ended.
         * It still gets the state it left once they do.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:editor").title("Editor").opensByHand().launch(Editor::new).build();
         * }</pre>
         */
        public Builder opensByHand() {
            this.opensByHand = true;
            return this;
        }

        /**
         * What a launch with nothing to open goes back to, asked while none of it runs: one window for each, the last
         * in front, each at its own saved place. None of them, and it launches with nothing.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:editor").windowPerResource()
         *         .resumes((runtime, workspace) -> CgReply.of(List.of(Resource.of(CgPath.ofProject("quest")))))
         *         .launch(Editor::new).build();
         * }</pre>
         *
         * <p>Answered later, the window waits for the answer: its size depends on it.</p>
         */
        public Builder resumes(BiFunction<ApplicationRuntime, WorkspaceClient, CgReply<List<Resource>>> resumes) {
            this.resumes = resumes;
            return this;
        }

        /**
         * What names a window in its title bar before the application has built it, where the window borrows another
         * one's bar: it takes the place of what that bar marked {@code WindowChrome.OWN_PART_CLASS}, and so should look
         * like it. Null leaves the place empty.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:editor").windowPerResource()
         *         .loadingName((workspace, open) -> open.isEmpty() ? null : new UIText(open.get(0).name()))
         *         .launch(Editor::new).build();
         * }</pre>
         */
        public Builder loadingName(BiFunction<WorkspaceClient, List<Resource>, ? extends UIElement> name) {
            this.loadingName = name;
            return this;
        }

        /** Opening it again opens another instance, where by default the open one is brought back. */
        public Builder multiInstance() {
            this.multiInstance = true;
            return this;
        }

        /** Never pinned to the taskbar: for one that only makes sense opened from somewhere else. */
        public Builder preventPinning() {
            this.preventPinning = true;
            return this;
        }

        /**
         * Pinned in the launcher until the player arranges it, as an operating system's own applications are in its start
         * menu. Once they have moved anything it does nothing, so it is no way into an arrangement that is theirs.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:atlas").title("Atlas").pinnedToStart()...build();
         * ApplicationKind.define("mymod:probe").title("Probe").pinnedToStart("Tools")...build();   // in a pinned folder, Tools
         * }</pre>
         */
        public Builder pinnedToStart() {
            return pinnedToStart("");
        }

        /** {@link #pinnedToStart()}, in the pinned folder of this name, which it shares with every application that names it. */
        public Builder pinnedToStart(String folder) {
            this.startGroup = folder;
            return this;
        }

        /**
         * The folder it is in under the launcher's <em>All apps</em>, shared with every application that names it.
         *
         * <pre>{@code
         * ApplicationKind.define("mymod:probe").title("Probe").startFolder("Tools")...build();      // beside CrystalGUI's
         * ApplicationKind.define("mymod:spells").title("Spells").startFolder("Magic")...build();    // one of your own
         * }</pre>
         *
         * <p>CrystalGUI's are {@code Create}, {@code Tools}, {@code Game} and {@code Examples}. Without this it is in
         * {@code Other}.</p>
         */
        public Builder startFolder(String folder) {
            this.startFolder = Objects.requireNonNull(folder, "folder");
            return this;
        }

        /**
         * A service it cannot work without. {@code WorkspaceClient.class} is a server's: the kind is offered only with a
         * connection, and its launch without one is refused by name.
         */
        public Builder needs(Class<?> service) {
            needs.add(service);
            return this;
        }

        /**
         * What it shows while it builds and until its states have arrived, in place of the host's own (its icon,
         * growing in). Made fresh each time; centred in its frame.
         *
         * <pre>{@code
         * .loadingView(() -> new UIText("Reaching the shop..."))
         * }</pre>
         */
        public Builder loadingView(Supplier<? extends UIElement> view) {
            this.loadingView = view;
            return this;
        }

        /**
         * Work to do when a runtime starts, whether or not it is ever opened: quick, no window, with its own storage.
         *
         * <pre>{@code
         * .autostart(app -> MySettings.load(app.storage()).applyAtLaunch())
         * }</pre>
         */
        public Builder autostart(Consumer<AppContext> hook) {
            this.autostart = hook;
            return this;
        }

        /** The host it opens in unless an open names another; {@link Presentation#WINDOW} by default. */
        public Builder presents(Presentation host) {
            this.presents = host;
            return this;
        }

        /** How a window treats it. */
        public Builder window(Consumer<Window> edit) {
            edit.accept(window);
            return this;
        }

        /** How a game screen treats it. */
        public Builder screen(Consumer<Screen> edit) {
            edit.accept(screen);
            return this;
        }

        /**
         * Its settings, listed on a page of their own under its title. Each id starts with the kind's id, its {@code :}
         * a dot.
         *
         * <pre>{@code
         * static final Setting<Boolean> HINTS = Setting.bool("mymod.trader.hints", "Show hints", true);
         * ApplicationKind.define("mymod:trader").settings(HINTS)...
         * }</pre>
         */
        public Builder settings(Setting<?>... declared) {
            for (Setting<?> setting : declared) settings.add(setting);
            return this;
        }

        /**
         * Its commands: what keys, menus and buttons run, by id.
         *
         * <pre>{@code
         * .commands(c -> c.add("trader.refresh", "@mymod.trader.refresh", app -> refresh(app)).key("F5"))
         * .commands(c -> c.server("bank.interest", "@mybank.interest").permission(Bank.PAY_INTEREST))
         * }</pre>
         */
        public Builder commands(Consumer<KindCommands> declare) {
            declare.accept(new KindCommands(commands, serverCommands));
            return this;
        }

        /**
         * Its root carries {@code .compact} while its client box is narrower than {@code width}, in any host: one sheet
         * lays it out as a row when wide and a column when narrow.
         */
        public Builder compactBelow(float width) {
            this.compactBelow = width;
            return this;
        }

        /**
         * Its pages: a route each, a value, and the element its page is built from. Its view is then its navigator,
         * {@code app.nav()}, at {@link #start}.
         *
         * <pre>{@code
         * .routes(r -> r.page("offers", OffersView::new).page(Offer.class, (app, o) -> new OfferView(app, o)))
         * .start(Route.named("offers"))
         * }</pre>
         */
        public Builder routes(Consumer<Routes> declare) {
            if (routes == null) routes = new Routes();
            declare.accept(routes);
            return this;
        }

        /**
         * What stands round every page of its {@link #routes} and stays while they change, such as a menu's title and tabs.
         * Built once with the application; it places {@code pages}, the element the current page shows in.
         *
         * <pre>{@code
         * .routes(r -> r.page("status", StatusPage::new).page("skills", SkillsPage::new)).start("status")
         * .frame(MenuFrame::new)
         *
         * MenuFrame(AppContext app, UIElement pages) {
         *     Button skills = new Button("Skills");
         *     skills.onPressed.connect(() -> app.nav().replace("skills"));     // Escape closes the menu from any tab
         *     app.nav().onPageReveal.connect(move -> mark(app.nav().current()));  // the tab of the page now shown
         *     mark(app.nav().current());                                          // and of the first
         *     append(title, skills, new UIElement().addClass("content").append(pages));
         * }
         * }</pre>
         *
         * <ul>
         *   <li>{@code open().at(route)} shows the route's page inside it, and a dialog of {@code app.nav()} covers all of it.</li>
         *   <li>{@code pages} fills what is left of a column; in a row, give it a column of its own.</li>
         *   <li>A frame that does not place {@code pages} fails the launch.</li>
         * </ul>
         */
        public Builder frame(BiFunction<AppContext, UIElement, ? extends UIElement> frame) {
            this.frame = Objects.requireNonNull(frame, "frame");
            return this;
        }

        /** The page it opens on. Required with {@link #routes}. */
        public Builder start(Object route) {
            // a name is the page of that name, as a document names one
            this.start = route instanceof String name ? Route.named(name) : route;
            return this;
        }

        /** How many places its history keeps, 64 by default; the oldest page past it is dropped. */
        public Builder historyLimit(int entries) {
            this.historyLimit = entries;
            return this;
        }

        /** Freezes it. Once a builder. */
        public ApplicationKind build() {
            if (built) throw new IllegalStateException("'" + id + "' is built already");
            built = true;
            String path = id.replace(':', '.') + ".";
            for (Setting<?> setting : settings) {
                if (!setting.getId().startsWith(path)) {
                    throw new IllegalStateException("'" + id + "' declares setting '" + setting.getId()
                            + "', whose id must start with '" + path + "' to list on its page");
                }
            }
            if (frame != null && routes == null) throw new IllegalStateException("'" + id + "' declares frame(...) and no routes(...)");
            if (routes != null) {
                if (start == null) throw new IllegalStateException("'" + id + "' declares routes and no start(...)");
                Routes pages = routes;
                Object first = start;
                int limit = historyLimit;
                BiFunction<AppContext, UIElement, ? extends UIElement> round = frame;
                Function<AppContext, Application> given = factory;
                // THE NAVIGATOR FIRST, so a launch factory finds app.nav(); a kind with only routes shows it.
                factory = app -> {
                    Navigator nav = new Navigator(app, pages, first, limit);
                    app.useNav(nav);
                    if (round != null) nav.useFrame(shown -> round.apply(app, shown));
                    return given != null ? given.apply(app) : new Shown(app.nav());
                };
            }
            ApplicationKind kind = new ApplicationKind(this);
            // PAGES FROM DOCUMENTS: checked, and offered to clients without the mod (a client's own build offers nothing)
            if (fromServer == null && kind.routes != null && !kind.routes.documents().isEmpty()) ApplicationFiles.offer(kind);
            if (opener != null) OpenCommand.openable(kind);
            return kind;
        }
    }

    /** How a window treats an application. */
    public static final class Window {
        private float width;
        private float height;
        private float fraction;
        private float minWidth;
        private float minHeight;
        private boolean hideOnClose;
        private boolean untitled;
        private boolean glass;

        Window() {
        }

        /** The size its main window opens at, in logical pixels, until one is recorded; clamped to the desktop. */
        public Window size(float width, float height) {
            this.width = width;
            this.height = height;
            return this;
        }

        /** The size it opens at as a fraction of the desktop, for a small tool; a pixel size wins over it. */
        public Window fraction(float fraction) {
            this.fraction = fraction;
            return this;
        }

        /**
         * The smallest its main window can be made, in logical pixels, title bar included. A stylesheet's
         * {@code min-width} or what its content needs may keep it larger.
         */
        public Window minSize(float width, float height) {
            this.minWidth = width;
            this.minHeight = height;
            return this;
        }

        /** Its X hides it rather than ending it. */
        public Window hideOnClose() {
            this.hideOnClose = true;
            return this;
        }

        /** Its caption shows no title text, for a product whose icon is its name; the taskbar still reads the title. */
        public Window untitled() {
            this.untitled = true;
            return this;
        }

        /**
         * Its window's frosted glass shows behind its page, which paints its own tint over it. By default the page is
         * over a solid background. A page with a {@code backdrop-filter} of its own needs no call: its window shows that.
         *
         * <pre>{@code
         * .window(w -> w.size(440, 624).glass())      // and in its sheet:  .page { background: #161a23d9; }
         * }</pre>
         */
        public Window glass() {
            this.glass = true;
            return this;
        }

        public boolean titleShown() {
            return !untitled;
        }

        /** @see #glass() */
        public boolean isGlass() {
            return glass;
        }

        /** 0 when it names none. */
        public float width() {
            return width;
        }

        /** 0 when it names none. */
        public float height() {
            return height;
        }

        /** 0 when it names none. */
        public float fraction() {
            return fraction;
        }

        public float minWidth() {
            return minWidth;
        }

        public float minHeight() {
            return minHeight;
        }

        public boolean hidesOnClose() {
            return hideOnClose;
        }
    }

    /**
     * How a game screen treats an application.
     *
     * <p><b>Closing a screen does not end the application</b> unless the kind says so. The screen's close button is a
     * minimise: the application keeps running, on the taskbar, and comes back as it was left. Escape and the closing
     * keys put it away the same way.</p>
     *
     * <pre>{@code
     * .screen(s -> s.fills())                       // kept: a video keeps playing, a form keeps what was typed
     * .screen(s -> s.destroyOnClose())              // a plain game screen: gone once closed, fresh the next time
     * .screen(s -> s.destroyOnClose().frameless())  // and with no window round it, drawing its own
     * }</pre>
     *
     * <p>A framed screen has the window an application has on the desktop, without minimise and maximise: a button
     * beside the close button shows it as a window, and a right-click on the title bar offers <i>Show As</i>.</p>
     */
    public static final class Screen {
        private boolean pausesGame;
        private boolean destroyOnClose;
        private boolean neverTimesOut;
        private Background background = Background.DIM;
        private boolean fills;
        private boolean frameless;
        private boolean gameScale;
        private float designWidth, designHeight;
        private int[] closeKeys = new int[0];

        /** What is drawn behind its content. */
        public enum Background {
            /** The game, as it is. */
            NONE,
            /** The game, darkened. */
            DIM,
            /** The game, blurred. */
            BLUR
        }

        Screen() {
        }

        /** What is drawn behind it; the game darkened by default. */
        public Screen background(Background background) {
            this.background = background;
            return this;
        }

        /**
         * Laid out in the game's GUI units, at the game's GUI scale: a page drawn as vanilla draws a container, its sheet
         * in vanilla's units. In every host.
         */
        public Screen gameScale() {
            this.gameScale = true;
            this.designWidth = this.designHeight = 0f;
            return this;
        }

        /** Whether it is laid out at the game's GUI scale. @see #gameScale() */
        public boolean followsGameScale() {
            return gameScale;
        }

        /**
         * The game window its sheet is written for: in any other, the whole page is drawn larger or smaller to fit, as a
         * game's own menus are. The default draws every window at the same scale, with more or less room.
         *
         * <pre>{@code
         * .screen(s -> s.fills().designedFor(1920, 1080))     // 100px is 100 pixels at 1080p, 200 at 4K, 67 at 720p
         * }</pre>
         *
         * <p>Until the player zooms it, the room it is laid out in is never smaller than the size it names, and is larger along one side in a window
         * of another shape, so pin what belongs at an edge to that edge:</p>
         *
         * <pre>{@code
         * // 2560 x 1080, a wide window: laid out in 2560 x 1080.  1024 x 768: in 1920 x 1440, at 53 %
         * .points { position: absolute; left: 16px; bottom: 16px; }
         * }</pre>
         *
         * <ul>
         *   <li>The display's scaling and the desktop's do not apply; the player's zoom of the application still does.</li>
         *   <li>In a desktop window it keeps the scale the game window gives it, and reflows as any other page.</li>
         *   <li>Of this and {@link #gameScale}, the last one called holds.</li>
         * </ul>
         *
         * @throws IllegalArgumentException for a size that is not positive
         */
        public Screen designedFor(float width, float height) {
            if (!(width > 0f) || !(height > 0f)) throw new IllegalArgumentException("designed for " + width + " x " + height);
            this.designWidth = width;
            this.designHeight = height;
            this.gameScale = false;
            return this;
        }

        /** Whether it names the window it is {@link #designedFor}. */
        public boolean hasDesignSize() {
            return designWidth > 0f;
        }

        /** Device pixels a CSS pixel in a game window of this size, where it {@link #hasDesignSize}; 1 where it has none. */
        public float designScale(int windowWidth, int windowHeight) {
            return hasDesignSize() ? Math.min(windowWidth / designWidth, windowHeight / designHeight) : 1f;
        }

        /** Its content fills the game window, where by default it is centred at its own size. */
        public Screen fills() {
            this.fills = true;
            return this;
        }

        /**
         * Shows the content with no window frame round it, for a screen that draws its own: a radial menu, a
         * full-screen game interface.
         *
         * <pre>{@code
         * .screen(s -> s.frameless())
         * }</pre>
         */
        public Screen frameless() {
            this.frameless = true;
            return this;
        }

        public boolean isFramed() {
            return !frameless;
        }

        /** Keys that close it while no text field has focus, beside Escape: {@code CgKeyCodes.KEY_E} for an inventory. */
        public Screen closedBy(int... keys) {
            this.closeKeys = keys.clone();
            return this;
        }

        public Background background() {
            return background;
        }

        public boolean filling() {
            return fills;
        }

        public boolean closesOn(int key) {
            for (int k : closeKeys) if (k == key) return true;
            return false;
        }

        /**
         * Whether a single-player game pauses under it; by default it keeps running.
         *
         * <pre>{@code
         * .screen(s -> s.pausesGame(true))        // a settings page that never asks the server anything
         * }</pre>
         *
         * <p>Leave it off for an application whose state is the server's: a paused single-player server stops answering.</p>
         */
        public Screen pausesGame(boolean pauses) {
            this.pausesGame = pauses;
            return this;
        }

        /**
         * Closing the screen ends the application: a plain game screen, with nothing to come back to. The close button
         * reads <i>Close</i> instead of <i>Minimize</i>.
         */
        public Screen destroyOnClose() {
            this.destroyOnClose = true;
            return this;
        }

        /** Hidden, it is kept however long it stays hidden. */
        public Screen neverTimesOut() {
            this.neverTimesOut = true;
            return this;
        }

        public boolean pausesGame() {
            return pausesGame;
        }

        public boolean destroysOnClose() {
            return destroyOnClose;
        }

        public boolean neverTimesOutWhenHidden() {
            return neverTimesOut;
        }
    }

    /** A command a kind declares: run by id from a key, a menu or a button. */
    public record KindCommand(String id, String label, Consumer<AppContext> run, @Nullable String key,
                              @Nullable Predicate<AppContext> enabled) {
    }

    /**
     * A command the server answers: listed in the palette, keymap and menus of every client that installs its kind
     * (one from a server's files included), enabled by its permission, and run on the server by the kind's
     * {@code onServerCommand}, which the server refuses for a player without the permission.
     */
    public record ServerCommand(String id, String label, @Nullable String permission, @Nullable String key) {
    }

    /** Where a kind's commands are declared. */
    public static final class KindCommands {
        private final List<KindCommand> into;
        private final List<ServerCommand> servers;

        KindCommands(List<KindCommand> into, List<ServerCommand> servers) {
            this.into = into;
            this.servers = servers;
        }

        /**
         * A command the server runs, its label text or {@code "@key"}: anyone's palette lists it, and it asks the server,
         * whose {@code onServerCommand(id, ...)} answers. No application need be open.
         */
        public ServerAdded server(String id, String label) {
            servers.add(new ServerCommand(id, label, null, null));
            return new ServerAdded(servers, servers.size() - 1);
        }

        /** A server's command just added. */
        public static final class ServerAdded {
            private final List<ServerCommand> into;
            private final int at;

            ServerAdded(List<ServerCommand> into, int at) {
                this.into = into;
                this.at = at;
            }

            /** Enabled for a player who has {@code permission}, and refused by the server for one who has not. */
            public ServerAdded permission(CgPermission permission) {
                return permission(permission.id());
            }

            /** {@link #permission(CgPermission)} by id: what a kind from a server's files names. */
            public ServerAdded permission(String permission) {
                ServerCommand c = into.get(at);
                into.set(at, new ServerCommand(c.id(), c.label(), permission, c.key()));
                return this;
            }

            /** Its default key, as the keymap writes one. */
            public ServerAdded key(String stroke) {
                ServerCommand c = into.get(at);
                into.set(at, new ServerCommand(c.id(), c.label(), c.permission(), stroke));
                return this;
            }
        }

        /** A command, its label text or {@code "@key"}. */
        public Added add(String id, String label, Consumer<AppContext> run) {
            into.add(new KindCommand(id, label, run, null, null));
            return new Added(into, into.size() - 1);
        }

        /** A command just added, to bind a key to. */
        public static final class Added {
            private final List<KindCommand> into;
            private final int at;

            Added(List<KindCommand> into, int at) {
                this.into = into;
                this.at = at;
            }

            /** Its default key, as the keymap writes one ({@code "F5"}, {@code "Ctrl+R"}). */
            public Added key(String stroke) {
                KindCommand c = into.get(at);
                into.set(at, new KindCommand(c.id(), c.label(), c.run(), stroke, c.enabled()));
                return this;
            }

            /** When it can run, asked of the application in scope; a control bound to it is disabled otherwise. */
            public Added enabledWhen(Predicate<AppContext> enabled) {
                KindCommand c = into.get(at);
                into.set(at, new KindCommand(c.id(), c.label(), c.run(), c.key(), enabled));
                return this;
            }
        }
    }

    /** The application a {@link Builder#content} kind runs: its one page, nothing else. */
    private static final class Shown implements Application {
        private final UIElement view;

        Shown(UIElement view) {
            this.view = view;
        }

        @Override
        public UIElement content() {
            return view;
        }
    }
}
