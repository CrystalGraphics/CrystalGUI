package com.crystalgui.application.session;

import com.crystalgraphics.world.placement.CgPlacement;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.core.command.Commands;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationHost;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.ui.dom.UIDocument;

/**
 * A server and several clients of an application in one test: CrystalGraphics' {@link CgNetTestRig} under it, each
 * client its own runtime, each application its own document on a sequence the rig drains every tick. Open a kind, run a
 * command, read a replica.
 *
 * <pre>{@code
 * try (AppTestRig rig = AppTestRig.of(2, Shop.KIND)) {
 *     AppSession session = Shop.KIND.open(rig.client(0).id()).on(Shop.STOCK, stock).show();
 *     rig.tick(5);
 *     Application app = rig.client(0).running(Shop.KIND).get(0);
 *     assertEquals(3, (int) rig.client(0).state(app, Shop.STOCK).value(s -> s.count).get());
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Every thread is the test's: the server, each client, each document. A tick runs the server and clients, then
 *       drains every document.</li>
 *   <li>No layout: a document with text needs fonts. A test that checks layout runs where fonts are, and lays out its
 *       documents itself.</li>
 *   <li>Close it: the net rig is process-wide.</li>
 * </ul>
 */
public final class AppTestRig implements AutoCloseable {

    private final CgNetTestRig net;
    private final List<Client> clients = new ArrayList<>();

    private AppTestRig(int count, ApplicationKind... kinds) {
        AppSession.declare();
        // THE SERVER HALF AS COMMON INIT RUNS IT, once a process
        for (ApplicationKind kind : kinds) kind.serve();
        net = CgNetTestRig.of(count);
        for (int i = 0; i < count; i++) clients.add(new Client(net.client(i), kinds));
        tick(25);
    }

    /** {@code clients} clients, each with {@code kinds} installed, connected and greeted; each kind's server half run. */
    public static AppTestRig of(int clients, ApplicationKind... kinds) {
        return new AppTestRig(clients, kinds);
    }

    public CgNetTestRig net() {
        return net;
    }

    public Client client(int index) {
        return clients.get(index);
    }

    /** {@code ticks} ticks of latency each way. */
    public AppTestRig latencyTicks(int ticks) {
        net.latencyTicks(ticks);
        return this;
    }

    /** {@code ticks} ticks: the server and clients, then every document's queue, and the hosts' posted work. */
    public AppTestRig tick(int ticks) {
        for (int i = 0; i < ticks; i++) {
            net.tick(1);
            for (int c = 0; c < clients.size(); c++) clients.get(c).drain();
        }
        return this;
    }

    @Override
    public void close() {
        net.close();
    }

    /** One client: its runtime, its host and its applications' documents. */
    public final class Client {
        private final CgNetTestRig.Client net;
        private final ApplicationRuntime runtime = new ApplicationRuntime();
        private final RigHost host = new RigHost();
        private final UIDocument shell = new UIDocument();
        private final List<String> failures = new ArrayList<>();

        Client(CgNetTestRig.Client net, ApplicationKind... kinds) {
            this.net = net;
            runtime.useHost(host);
            runtime.useConfig(new CgInMemoryConfigStorage());
            runtime.useClientThread(Runnable::run);
            runtime.useConnection(net::connection);
            // EACH CLIENT ITS OWN COMMANDS: the process list is one, and the clients share a process
            runtime.useCommands(new Commands());
            runtime.attach(shell);
            for (ApplicationKind kind : kinds) runtime.applications().install(kind);
            ClientSessions.of(net.connection()).runtime(runtime);
        }

        public UUID id() {
            return net.id();
        }

        public CgNetTestRig.Client net() {
            return net;
        }

        public ApplicationRuntime runtime() {
            return runtime;
        }

        public ClientSessions sessions() {
            return ClientSessions.of(net.connection());
        }

        /** Where this client was last told a panel of {@code kind} stands; null where it never was. */
        @Nullable
        public CgPlacement standing(ApplicationKind kind) {
            return host.standing.get(kind);
        }

        public List<Application> running(ApplicationKind kind) {
            return runtime.applications().running(kind);
        }

        /** {@code app}'s state under {@code key}: the replica its documents read. */
        public <T> Replica<T> state(Application app, StateKey<T> key) {
            AppContext context = runtime.applications().contextOf(app);
            if (context == null) throw new IllegalStateException(app + " is not running here");
            return context.state(key);
        }

        public AppContext context(Application app) {
            return runtime.applications().contextOf(app);
        }

        /** {@code app}'s document. */
        @Nullable
        public UIDocument documentOf(Application app) {
            ApplicationDocument document = runtime.applications().documentOf(app);
            return document == null ? null : document.document();
        }

        /** Runs {@code work} on {@code app}'s document's thread, as a player's input runs: to type, press, pick. */
        public void run(Application app, Runnable work) {
            ApplicationDocument document = runtime.applications().documentOf(app);
            if (document == null) throw new IllegalStateException(app + " has no document");
            document.run(work);
        }

        /** Asks to open {@code kind} at {@code route}, as the client's {@code KIND.open().at(route).show()} does. */
        public CgReply<ApplicationView> open(ApplicationKind kind, String route) {
            try (UIDocument.Running ignored = shell.makeCurrent()) {
                ApplicationKind.Opening opening = kind.open();
                if (!route.isEmpty()) opening.at(route);
                return opening.show();
            }
        }

        /** The player puts it away: minimised, a screen closed and kept. */
        public void hide(Application app) {
            runtime.applications().hidden(app, Presentation.WINDOW);
        }

        /** The player brings it back. */
        public void show(Application app) {
            runtime.applications().shown(app);
        }

        /** The player closes it. */
        public void close(Application app) {
            host.close(app);
        }

        /** Whether its host shows {@code app}'s loading view now. */
        public boolean loading(Application app) {
            return Boolean.TRUE.equals(host.loading.get(app));
        }

        /** What its host was told failed, by title and message. */
        public List<String> failures() {
            return failures;
        }

        /** The notices shown, newest last. */
        public List<Notification> notices() {
            return runtime.notifications().history();
        }

        void drain() {
            host.drain();
        }

        /** The client's host: no frame, an application's quit on its close, its documents on rig sequences. */
        private final class RigHost implements ApplicationHost {
            final Map<Application, Runnable> quits = new IdentityHashMap<>();
            final Map<Application, Boolean> loading = new IdentityHashMap<>();
            final Map<ApplicationKind, CgPlacement> standing = new IdentityHashMap<>();
            final List<RigDocument> documents = new ArrayList<>();
            final ArrayDeque<Runnable> posted = new ArrayDeque<>();

            void drain() {
                for (int pass = 0; pass < 8; pass++) {
                    boolean any = false;
                    while (!posted.isEmpty()) {
                        posted.poll().run();
                        any = true;
                    }
                    // backward, no copy: a drain may close its document, and the rig adds nothing to a quiet tick
                    for (int d = documents.size() - 1; d >= 0; d--) {
                        if (d < documents.size()) any |= documents.get(d).drain();
                    }
                    if (!any) return;
                }
            }

            @Override
            public ApplicationDocument openDocument(ApplicationKind kind) {
                RigDocument made = new RigDocument(kind.id());
                documents.add(made);
                runtime.attach(made.document);
                return made;
            }

            @Override
            public void launched(Application application, @Nullable ApplicationDocument document, @Nullable Presentation as,
                                 Runnable quit) {
                quits.put(application, quit);
                // ITS CONTENT IN ITS DOCUMENT, as a host mounts it, so a test reads the page it shows
                if (document instanceof RigDocument rig) rig.run(() -> rig.document.root().append(application.content()));
            }

            @Override
            public void present(Application application, Presentation as) {
            }

            @Override
            public void stands(ApplicationKind kind, CgPlacement placement, int cssWidth) {
                standing.put(kind, placement);
            }

            @Override
            public void activate(Application application) {
            }

            @Override
            public void close(Application application) {
                Runnable quit = quits.remove(application);
                if (quit != null) quit.run();
            }

            @Override
            public void hide(Application application) {
                runtime.applications().hidden(application, Presentation.WINDOW);
            }

            @Override
            public void forgotten(Application application, @Nullable ApplicationDocument document) {
                quits.remove(application);
                if (document instanceof RigDocument own) documents.remove(own);
            }

            @Override
            public void couldntStart(ApplicationKind kind, @Nullable Presentation as, FaultReport report) {
                failures.add(report.title() + ": " + report.reason());
            }

            @Override
            public void reportFailure(@Nullable ApplicationKind kind, String title, String message, @Nullable Throwable cause) {
                failures.add(title + ": " + message);
            }

            @Override
            public void execute(Runnable work) {
                work.run();
            }

            @Override
            public void post(Runnable work) {
                posted.add(work);
            }

            @Override
            public void loading(Application application, boolean now) {
                loading.put(application, now);
            }
        }
    }

    /** An application's document on a sequence the rig drains. */
    private static final class RigDocument implements ApplicationDocument {
        final UIDocument document = new UIDocument();
        final ArrayDeque<Runnable> queue = new ArrayDeque<>();
        private String name;
        private boolean draining;
        private boolean closed;

        RigDocument(String name) {
            this.name = name;
            document.own(new UIDocument.Owner() {
                @Override
                public boolean isCurrent() {
                    return draining;
                }

                @Override
                public void execute(Runnable work) {
                    queue.add(work);
                }

                @Override
                public String name() {
                    return RigDocument.this.name;
                }
            });
        }

        boolean drain() {
            if (queue.isEmpty()) return false;
            boolean was = draining;
            draining = true;
            try {
                while (!queue.isEmpty()) queue.poll().run();
            } finally {
                draining = was;
            }
            return true;
        }

        @Override
        public UIDocument document() {
            return document;
        }

        @Override
        public void run(Runnable work) {
            ask(() -> {
                work.run();
                return null;
            });
        }

        @Override
        public <T> T ask(Supplier<T> work) {
            boolean was = draining;
            draining = true;
            try (UIDocument.Running ignored = document.makeCurrent()) {
                return work.get();
            } finally {
                draining = was;
            }
        }

        @Override
        public void execute(Runnable work) {
            if (!closed) document.execute(work);
        }

        @Override
        public void name(String name) {
            this.name = name;
        }

        @Override
        public void close() {
            closed = true;
            queue.clear();
        }
    }
}
