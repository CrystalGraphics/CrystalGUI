package com.crystalgui.desktop.app;

import java.util.concurrent.ConcurrentHashMap;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import java.util.HashMap;
import java.util.function.Consumer;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import java.lang.ref.Reference;
import java.lang.ref.WeakReference;

import javax.annotation.Nullable;

import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationHost;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.SizeClasses;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.FaultReport;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.dialog.FailureWindow;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.document.DraggedResources;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.TransferData;

/**
 * How a desktop shows its runtime's applications: their documents, their windows, the Not responding and Stopped
 * working boxes, and the launch gestures that need a window (a loading window, the most recent instance).
 *
 * <pre>{@code
 * DesktopApplicationHost host = desktop.applicationHost();
 * host.useDocuments(kind -> screen.openDocument(kind));        // each application in a document of its own
 * host.activateOrLaunch(VfxLab.KIND, workspace);               // what a key bound to it means
 * }</pre>
 *
 * <ul>
 *   <li>The shell's thread, every method.</li>
 *   <li>With no documents installed, every application builds in the shell's document.</li>
 * </ul>
 */
public final class DesktopApplicationHost implements ApplicationHost {

    private static final int DETAIL_LINES = 12;

    private final Desktop desktop;
    private final ApplicationRuntime runtime;
    @Nullable
    private AppDocuments documents;
    /** Every running application's document, watched once a frame. */
    private final Map<AppDocument, Application> watched = new IdentityHashMap<>();
    /** The Not responding box each hung document has open. */
    private final Map<AppDocument, WindowFrame> hangDialogs = new IdentityHashMap<>();
    /** The Stopped working box each faulted document has open. */
    private final Map<AppDocument, WindowFrame> faultDialogs = new IdentityHashMap<>();
    /** Each application's open failure window, by its kind's id. */
    private final Map<String, WindowFrame> failureWindows = new HashMap<>();
    private boolean watching;
    /** Where each running application shows, opened by its host from its content. */
    // Threads: guarded by its own monitor; weak, so a quit application is not kept by it.
    private static final Map<Application, ApplicationFrame> FRAMES = new WeakHashMap<>();
    /** What each application with a document of its own shows, in whichever frame; guarded by FRAMES. */
    private static final Map<Application, ApplicationView> VIEWS = new WeakHashMap<>();
    /** Applications whose menu was paired before their frame was made; guarded by FRAMES. */
    private static final Set<Application> PAIRING = Collections.newSetFromMap(new WeakHashMap<>());
    @Nullable
    private Screens screens;

    /**
     * What shows an application as a game screen or on the HUD: the client's screen, which installs itself. Without
     * one, a kind asked for there opens in a window.
     */
    public interface Screens {
        /**
         * Shows {@code content} of {@code application} as {@code presentation}, {@link Presentation#SCREEN} or
         * {@link Presentation#HUD}; {@code quit} once the player closes it. {@code application} is null for a
         * launch that failed, shown only to say so.
         */
        ApplicationFrame show(@Nullable Application application, ApplicationKind kind, @Nullable AppDocument document,
                              @Nullable ApplicationView view, UIElement content, Presentation presentation,
                              Runnable quit, Consumer<Boolean> visible, Runnable evict);

        /** Puts the desktop's own screen up: an application moved from a screen to a window is seen there. */
        void showDesktop();

        /**
         * A container application's menu shows in {@code frame}: in {@code window} on the desktop (its client box the
         * panel), or as the application's screen when {@code window} is null.
         */
        void menu(ApplicationFrame frame, @Nullable WindowFrame window, @Nullable UIDocument document);
    }

    /** Where an application asked into the world is to stand. */
    public record Standing(CgPlacement placement, int cssWidth) {}

    private final Map<ApplicationKind, Standing> standing = new ConcurrentHashMap<>();

    @Override
    public void stands(ApplicationKind kind, CgPlacement placement, int cssWidth) {
        standing.put(kind, new Standing(placement, cssWidth));
    }

    /** Where {@code kind} was last asked to stand, or null. */
    @Nullable
    public Standing standingOf(ApplicationKind kind) {
        return standing.get(kind);
    }

    /** Installs what shows an application as a screen or on the HUD. */
    public void useScreens(@Nullable Screens screens) {
        this.screens = screens;
    }

    public DesktopApplicationHost(Desktop desktop, ApplicationRuntime runtime) {
        this.desktop = desktop;
        this.runtime = runtime;
    }

    /** The desktop this shows on. */
    public Desktop desktop() {
        return desktop;
    }

    // ── The window in front ─────────────────────────────────────────────────────────────────────────────────────

    private boolean watchingFront;
    private boolean frontPending;
    /** The application last told it was in front; weak, so it is not kept by this. */
    private Reference<Application> front = new WeakReference<>(null);

    private void watchFront() {
        if (watchingFront) return;
        watchingFront = true;
        desktop.windowManager().registry().onDidChange.connect(this::frontChanged);
    }

    /**
     * Read a frame later: a desktop going down activates each window as the one above it is destroyed, all in one go,
     * and none of those is anybody's choice.
     */
    private void frontChanged() {
        if (frontPending || desktop.document() == null) return;
        frontPending = true;
        post(() -> {
            frontPending = false;
            tellFront();
        });
    }

    private void tellFront() {
        WindowFrame active = desktop.windowManager().activeWindow();
        if (active == null) return;
        WindowFrame main = mainOf(active);
        for (Application each : runtime.applications().running()) {
            if (!(frameOf(each) instanceof WindowHost host) || host.window().frame() != main) continue;
            if (front.get() == each) return;
            front = new WeakReference<>(each);
            if (runtime.applications().documentOf(each) instanceof AppDocument own) own.execute(each::activated);
            else each.activated();
            return;
        }
    }

    /** Runs each application in a document {@code documents} builds. */
    public void useDocuments(@Nullable AppDocuments documents) {
        this.documents = documents;
    }

    // ── ApplicationHost ─────────────────────────────────────────────────────────────────────────────────────────

    @Override
    @Nullable
    public ApplicationDocument openDocument(ApplicationKind kind) {
        if (documents == null) return null;
        AppDocument made = documents.open(kind);
        made.setTheme(kind.theme());
        runtime.attach(made.document());
        return made;
    }

    @Override
    public void launched(Application application, @Nullable ApplicationDocument document, @Nullable Presentation as,
                         Runnable quit) {
        if (document instanceof AppDocument own) {
            own.hungPoke(() -> showNotResponding(own, application));
            watched.put(own, application);
            watch();
        }
        UIElement content = document == null ? application.content() : document.ask(application::content);
        if (content == null) return;
        AppDocument own = document instanceof AppDocument d ? d : null;
        if (own != null) {
            ApplicationView view = own.ask(() -> ApplicationView.open(own, content));
            synchronized (FRAMES) {
                VIEWS.put(application, view);
            }
        }
        show(application, own, content, as == null ? Presentation.WINDOW : as, quit);
        // ASKED FOR AS A WINDOW from outside the desktop: seen there, so the desktop comes up. A desktop gesture names none.
        if (as == Presentation.WINDOW && screens != null) screens.showDesktop();
    }

    /**
     * Shows a running application in another frame: its {@link ApplicationView} stays where it is, so nothing of it
     * restarts. Showing it where it is activates it.
     *
     * <pre>{@code
     * host.present(app, Presentation.SCREEN);     // the window goes, a screen shows the same view
     * }</pre>
     */
    @Override
    public void present(Application application, Presentation as) {
        ApplicationFrame was = frameOf(application);
        // In the world, showing it there again moves it to where it was last asked to stand
        if (was == null || was.presentation() == as && as != Presentation.WORLD) {
            if (was != null) was.activate();
            return;
        }
        ApplicationDocument document = runtime.applications().documentOf(application);
        AppDocument own = document instanceof AppDocument d ? d : null;
        // A HUNG APPLICATION STAYS WHERE IT IS: moving it waits on its thread.
        if (own != null && !own.answers()) return;
        ApplicationView view = viewOf(application);
        UIElement content = view == null ? application.content() : own.ask(view::content);
        if (content == null) return;
        was.leave();
        show(application, own, content, as, () -> runtime.applications().forget(application));
        // A screen put away left it hidden and suspended, and a window starts without saying it shows
        execute(() -> runtime.applications().shown(application));
        // TO A WINDOW, WHICH IS ON THE DESKTOP: with its own screen closed the window would be hidden with the rest.
        if (as == Presentation.WINDOW && screens != null) screens.showDesktop();
    }

    private void show(Application application, @Nullable AppDocument own, UIElement content, Presentation as,
                      Runnable quit) {
        ApplicationKind kind = runtime.applications().kindOf(application);
        ApplicationFrame frame;
        // In the world it is drawn from its own document; one without has nothing to show there
        if (as == Presentation.WORLD && (own == null || standing.get(kind) == null)) as = Presentation.WINDOW;
        ApplicationView view = viewOf(application);
        if (as == Presentation.WINDOW || screens == null) {
            AppContext opened = runtime.applications().contextOf(application);
            String key = kind.windowKey(opened == null ? List.of() : opened.launchedWith());
            WindowSpec spec = WindowSpec.titled(kind.displayName()).key(key).titleShown(kind.window().titleShown())
                    .asMain();
            watchFront();
            if (kind.icon() != null) spec.icon(kind.icon());
            // No size here: the desktop sizes an application's main window from its record, else its kind, as it adds it.
            if (kind.window().hidesOnClose()) spec.hideOnClose();
            // OPENED WHERE ITS CONTENT LIVES, the client built on the application's own thread; setContent, which adopts
            // a content's menu bar into the caption.
            AppWindow main = own == null ? openMain(kind, null, spec, content)
                    : own.ask(() -> openMain(kind, own, spec, view));
            Runnable closed = () -> {
                if (main.frame().closedOnItsOwn()) runtime.applications().dismiss(application);
                else if (main.frame().closedWithOthers()) runtime.applications().dismissWithOthers(application);
                quit.run();
            };
            frame = new WindowHost(main, closed, report -> faultBox(own, application, report),
                    visible(application, Presentation.WINDOW));
            // THE HOST'S MARK on a server's application, in the caption, the shell's own
            if (kind.fromServer() != null) main.frame().markFromServer(kind.fromServer());
        } else {
            frame = screens.show(application, kind, own, view, content, as, quit, visible(application, as),
                    () -> execute(() -> runtime.applications().evict(application)));
        }
        if (own == null) {
            // ITS CONTENT IS IN THE FRAME, and it may have changed its theme while it was built.
            AppContext app = runtime.applications().contextOf(application);
            if (app != null) frame.setTheme(app.theme());
        }
        Presentation shownAs = frame.presentation();
        boolean framed = shownAs == Presentation.SCREEN && own != null && kind.screen().isFramed();
        if (own == null) SizeClasses.follow(content, shownAs, framed, kind.compactBelow());
        else own.execute(() -> SizeClasses.follow(content, shownAs, framed, kind.compactBelow()));
        boolean pairing;
        synchronized (FRAMES) {
            FRAMES.put(application, frame);
            pairing = PAIRING.remove(application);
        }
        if (pairing) pair(application, frame);
        if (own == null) application.shown();
        else own.execute(application::shown);
    }

    @Override
    public void post(Runnable work) {
        UIDocument shell = desktop.home();
        if (shell == null) work.run();
        else shell.post(work);
    }

    @Override
    public void menu(Application application, int menuId) {
        ApplicationFrame frame = frameOf(application);
        if (frame == null) {
            // ITS CONTENT IS STILL BEING BUILT: paired as its frame is made
            synchronized (FRAMES) {
                PAIRING.add(application);
            }
            return;
        }
        pair(application, frame);
    }

    private void pair(Application application, ApplicationFrame frame) {
        if (screens == null) return;
        ApplicationDocument own = runtime.applications().documentOf(application);
        screens.menu(frame, frame instanceof WindowHost window ? window.window().frame() : null,
                own == null ? null : own.document());
    }

    @Override
    public void themed(AppContext app) {
        // BY ITS CONTEXT, which its document has while the application is still being built.
        if (runtime.applications().documentOf(app) instanceof AppDocument own) {
            own.setTheme(app.theme());
            return;
        }
        Application application = runtime.applications().applicationOf(app);
        ApplicationFrame frame = application == null ? null : frameOf(application);
        if (frame != null) frame.setTheme(app.theme());
    }

    /**
     * The theme of the application {@code frame} belongs to, one with no document of its own: the one whose main window
     * owns it, else its kind's. Null for the player's.
     */
    @Nullable
    String themeFor(WindowFrame frame) {
        WindowFrame main = mainOf(frame);
        for (Application each : runtime.applications().running()) {
            if (!(frameOf(each) instanceof WindowHost host) || host.window().frame() != main) continue;
            AppContext app = runtime.applications().contextOf(each);
            if (app != null) return app.theme();
        }
        return main.application() == null ? null : main.application().theme();
    }

    /** The window that owns {@code frame}, and is owned by none. */
    static WindowFrame mainOf(WindowFrame frame) {
        WindowFrame at = frame;
        while (at.ownerWindow() != null) at = at.ownerWindow();
        return at;
    }

    @Override
    public void loading(Application application, boolean loading) {
        ApplicationFrame frame = frameOf(application);
        if (frame != null) frame.showLoading(loading);
    }

    /** Where {@code application} shows now, or null when it has no frame here. Any thread. */
    @Nullable
    public static ApplicationFrame frameOf(Application application) {
        synchronized (FRAMES) {
            return FRAMES.get(application);
        }
    }

    /** The window {@code application} shows in, or null when it has none here (a game screen has none). Any thread. */
    @Nullable
    public static WindowFrame windowOf(Application application) {
        return frameOf(application) instanceof WindowHost window ? window.window().frame() : null;
    }

    @Nullable
    private static ApplicationView viewOf(Application application) {
        synchronized (FRAMES) {
            return VIEWS.get(application);
        }
    }

    /* A main window around the application's view, on its thread */
    private AppWindow openMain(ApplicationKind kind, AppDocument own, WindowSpec spec, ApplicationView view) {
        AppWindow main = AppWindows.open(desktop, kind, own, spec, view);
        main.adopt(view.captionClients());
        return main;
    }

    private AppWindow openMain(ApplicationKind kind, @Nullable AppDocument own, WindowSpec spec, UIElement content) {
        AppWindow main = AppWindows.open(desktop, kind, own, spec);
        main.setContent(content);
        return main;
    }

    /** What a host's frame reports as it hides and shows: the instance's life, on this host's thread. */
    private Consumer<Boolean> visible(Application application, Presentation as) {
        return shown -> execute(() -> {
            if (shown) runtime.applications().shown(application);
            else runtime.applications().hidden(application, as);
        });
    }

    @Override
    public void hide(Application application) {
        ApplicationFrame frame = frameOf(application);
        if (frame != null) frame.hide();
    }

    @Override
    public void activate(Application application) {
        ApplicationFrame frame = frameOf(application);
        if (frame != null) frame.activate();
    }

    @Override
    public void quietly(ApplicationKind kind, @Nullable Application before, Runnable open) {
        desktop.openNextQuietly(kind.id(), before == null ? null : windowOf(before));
        try {
            open.run();
        } finally {
            // Its window is up by now, unless its server is still being asked for its state
            if (kind.states().isEmpty()) desktop.openNextAsUsual(kind.id());
        }
    }

    @Override
    public void close(Application application) {
        ApplicationFrame frame = frameOf(application);
        if (frame != null) frame.close();
        else runtime.applications().forget(application);
    }

    @Override
    public void forgotten(Application application, @Nullable ApplicationDocument document) {
        ApplicationFrame frame;
        ApplicationView view;
        synchronized (FRAMES) {
            frame = FRAMES.remove(application);
            view = VIEWS.remove(application);
        }
        if (frame != null && !frame.isClosed()) frame.close();
        if (view != null) view.close();
        if (!(document instanceof AppDocument own)) return;
        watched.remove(own);
        destroy(hangDialogs.remove(own));
        destroy(faultDialogs.remove(own));
    }

    @Override
    public void couldntStart(ApplicationKind kind, @Nullable Presentation as, FaultReport report) {
        // ASKED FOR AS A SCREEN, said in a screen: the desktop's box would be behind no desktop at all.
        if (as != null && as != Presentation.WINDOW && screens != null) {
            execute(() -> screens.show(null, kind, null, null, new UIElement(), as, () -> { }, shown -> { }, () -> { }).showFault(report));
            return;
        }
        execute(() -> {
            FailureWindow.Action details = details(kind, report);
            // Said where it was opening, which can try again; in a box where nothing waits
            LoadingView opening = desktop.loadingView(kind);
            if (opening != null) {
                opening.failed(report, List.of(new LoadingView.Choice("Try again", () -> launchAgain(kind)),
                        new LoadingView.Choice(details.label(), details.run()),
                        new LoadingView.Choice("Close", () -> desktop.endLoadingWindow(kind, null))));
                return;
            }
            FailureWindow.open(desktop, kind, kind.displayName(), report.title(), report.reason(),
                    List.of(details, new FailureWindow.Action("Close", () -> { })));
        });
    }

    private void launchAgain(ApplicationKind kind) {
        LoadingView opening = desktop.loadingView(kind);
        if (opening == null) return;
        opening.restart();
        build(kind, runtime.workspace(), desktop.openLoadingWindow(kind));
    }

    /** What {@code app} says it is doing: on its opening window, or over its page while that waits. */
    @Override
    public void loading(AppContext app, String doing, float progress) {
        LoadingView opening = desktop.loadingView(app.kind());
        if (opening != null) {
            opening.says(doing, progress);
            return;
        }
        Application application = runtime.applications().applicationOf(app);
        ApplicationFrame frame = application == null ? null : frameOf(application);
        if (frame != null) frame.loading(doing, progress);
    }

    /** One box an application: a second failure brings the open one forward. A desktop with no document reports nothing. */
    @Override
    public void reportFailure(@Nullable ApplicationKind kind, String title, String message, @Nullable Throwable cause) {
        UIDocument document = desktop.home();
        if (document == null) return;
        document.execute(() -> {
            String id = kind == null ? null : kind.id();
            WindowFrame open = id == null ? null : failureWindows.get(id);
            if (open != null && open.state() != WindowState.DESTROYED && !open.isClosing()) {
                desktop.windowManager().activateByUser(open);
                return;
            }
            WindowFrame box = FailureWindow.open(desktop, kind, title, message, cause);
            if (id != null) {
                failureWindows.put(id, box);
                box.onDestroyed.connect(() -> failureWindows.remove(id, box));
            }
        });
    }

    @Override
    public void execute(Runnable work) {
        // ITS HOME, attached or not: a suspended desktop's applications still run on the shell's thread.
        UIDocument shell = desktop.home();
        if (shell == null) work.run();
        else shell.execute(work);
    }

    // ── The launch gestures ─────────────────────────────────────────────────────────────────────────────────────

    /**
     * Launches {@code kind} as a click on Start, a pin or a key does: its window opens on this frame showing its
     * {@link LoadingView}, and the application builds on its own thread and takes the window's place once it has drawn.
     *
     * <ul>
     *   <li>A single-instance kind already running is brought forward, with no window.</li>
     *   <li>A kind that cannot start here (no factory, no server it needs), or that shows elsewhere than a window, is
     *       launched as it is, with no loading window.</li>
     *   <li>Closing the loading window before the build lands cancels the launch: the application quits unseen.</li>
     *   <li>One that fails says so in that window, and can be tried again there.</li>
     * </ul>
     */
    public void launchBehindLoading(ApplicationKind kind, @Nullable WorkspaceClient workspace) {
        launchBehindLoading(runtime.applications(), kind, workspace, List.of());
    }

    @Override
    public CgReply<Application> launchBehindLoading(ApplicationRegistry applications, ApplicationKind kind,
                                                    @Nullable WorkspaceClient workspace, List<Resource> open) {
        applications.bootstrap();
        // Asked before any window shows: what comes back decides the window's size
        if (open.isEmpty() && kind.isResumable() && applications.running(kind).isEmpty()) {
            if (desktop.isLoading(kind) && loadingAnswers.containsKey(kind.id())) {
                desktop.windowManager().activate(desktop.openLoadingWindow(kind));
                return loadingAnswers.get(kind.id());
            }
            return resume(applications, kind, workspace);
        }
        return launchOpening(applications, kind, workspace, open);
    }

    /** Each kind's launch still waiting to hear what it resumes. */
    private final Map<String, CgPendingReply<Application>> resuming = new HashMap<>();

    /** Launches what {@code kind} says it left open, the front one answering; itself with nothing where that is none. */
    private CgReply<Application> resume(ApplicationRegistry applications, ApplicationKind kind,
                                        @Nullable WorkspaceClient workspace) {
        CgPendingReply<Application> waiting = resuming.get(kind.id());
        if (waiting != null) return waiting;
        CgPendingReply<Application> answer = new CgPendingReply<>(null);
        resuming.put(kind.id(), answer);
        Consumer<List<Resource>> go = left -> {
            resuming.remove(kind.id());
            if (left.isEmpty()) {
                launchOpening(applications, kind, workspace, left).then(answer::resolve);
                return;
            }
            Resource front = left.get(left.size() - 1);
            // Asked for by hand, so it shows though it was left minimised
            desktop.showWhenOpened(kind.windowKey(List.of(front)));
            for (Resource each : left) {
                CgReply<Application> opened = launchOpening(applications, kind, workspace, List.of(each));
                if (each.equals(front)) opened.then(answer::resolve);
            }
        };
        kind.resume(runtime, workspace).onError(failed -> go.accept(List.of())).then(go);
        return answer;
    }

    private CgReply<Application> launchOpening(ApplicationRegistry applications, ApplicationKind kind,
                                               @Nullable WorkspaceClient workspace, List<Resource> open) {
        boolean runsAlready = applications.instanceFor(kind, open) != null;
        boolean refused = kind.factory() == null || (kind.requiresConnection() && workspace == null)
                || runtime.config() == null;
        if (runsAlready || refused || desktop.document() == null || kind.presents() != Presentation.WINDOW) {
            Application launched = applications.launch(kind, workspace, open);
            if (launched != null) activate(launched);
            return CgReply.of(launched);
        }
        CgPendingReply<Application> answer = loadingAnswers.get(kind.id());
        if (desktop.isLoading(kind) && answer != null) {
            desktop.windowManager().activate(desktop.openLoadingWindow(kind));
            if (open.equals(loadingOpens.get(kind.id()))) return answer;
            // ONE LOADING WINDOW A KIND: another of it takes its turn
            CgPendingReply<Application> after = new CgPendingReply<>(null);
            answer.then(first -> launchBehindLoading(applications, kind, workspace, open).then(after::resolve));
            return after;
        }
        CgPendingReply<Application> built = new CgPendingReply<>(null);
        loadingAnswers.put(kind.id(), built);
        loadingOpens.put(kind.id(), open);
        WindowFrame loading = desktop.openLoadingWindow(kind, kind.windowKey(open),
                kind.makeLoadingName(workspace != null ? workspace : runtime.workspace(), open));
        boolean[] sent = {false};
        Connection[] waiting = {Connection.DISCONNECTED};
        // ONCE THE LOADING WINDOW HAS A BOX: a build faster than a frame would take its place from one never laid out.
        // On the desktop, again on every connect: a hook goes with its node.
        waiting[0] = desktop.whileConnected(() -> {
            UIDocument at = desktop.document();
            if (sent[0] || at == null) return Connection.DISCONNECTED;
            boolean[] stopped = {false};
            at.scheduler().afterLayout(desktop, (delta, self) -> {
                if (!stopped[0] && !sent[0]) {
                    sent[0] = true;
                    waiting[0].disconnect();
                    build(kind, workspace, loading);
                }
                self.disconnect();
            });
            return () -> stopped[0] = true;
        });
        return built;
    }

    /** What each loading launch answers and opens, by kind id. */
    private final Map<String, CgPendingReply<Application>> loadingAnswers = new HashMap<>();
    private final Map<String, List<Resource>> loadingOpens = new HashMap<>();

    /** Builds {@code kind} behind its opening window: on its own thread, so the window's open is not held by it. */
    private void build(ApplicationKind kind, @Nullable WorkspaceClient workspace, WindowFrame loading) {
        runtime.applications().launchLater(kind, workspace, loadingOpens.getOrDefault(kind.id(), List.of()))
                .then(application -> {
                    handOver(kind, loading, application);
                    CgPendingReply<Application> answer = loadingAnswers.remove(kind.id());
                    // Null where its window was closed meanwhile, which quit it
                    if (answer != null) answer.resolve(application != null && mainOf(application) != null ? application : null);
                });
    }

    /**
     * The build has landed, its main window already in the loading window's place: the launch is ended here when that
     * closed meanwhile (the application quits unseen) or when no main window came to take it.
     */
    private void handOver(ApplicationKind kind, WindowFrame loading, @Nullable Application application) {
        AppWindow main = application == null ? null : mainOf(application);
        if (desktop.takeCancelledLoading(kind)) {
            // IN THIS TASK, BEFORE A FRAME: its window was added as it finished, and destroying it now shows nothing
            if (main != null) main.frame().destroy();
            else if (application != null) close(application);
            return;
        }
        // It failed, and the opening window says so: it stays for its answer
        LoadingView view = desktop.loadingView(kind);
        if (application == null && view != null && view.hasState(LoadingView.FAILED_STATE)) return;
        boolean away = loading.state() == WindowState.HIDDEN || loading.isMinimizing();
        if (desktop.isLoading(kind)) desktop.endLoadingWindow(kind, main == null ? null : main.frame());
        if (application != null && !away) activate(application);
    }

    /**
     * Brings back the application if it runs, and launches it behind its loading window if not: what a key bound to it,
     * or a click on its button, means. Of several running, the one whose window was active most recently.
     *
     * @return the instance brought back, or null when one was launched, since it builds a frame later
     */
    @Nullable
    public Application activateOrLaunch(ApplicationKind kind, @Nullable WorkspaceClient workspace) {
        Application recent = null;
        int best = Integer.MAX_VALUE;
        List<WindowFrame> mru = desktop.windowManager().registry().mruOrder();
        for (Application live : runtime.applications().running(kind)) {
            AppWindow main = mainOf(live);
            int at = main == null ? -1 : mru.indexOf(main.frame());
            if (recent == null || (at >= 0 && at < best)) {
                recent = live;
                if (at >= 0) best = at;
            }
        }
        if (recent == null) {
            launchBehindLoading(kind, workspace);
            return null;
        }
        activate(recent);
        return recent;
    }

    /**
     * The primary application with a window: the running one, else launched now. What a host's "open the editor" key
     * asks for before it raises the window.
     *
     * <ul>
     *   <li>Null when no primary is installed, or it refused to launch yet: a host retries next frame.</li>
     *   <li>Launches nothing when one runs, so a second key press raises rather than duplicates.</li>
     * </ul>
     */
    public CgReply<Application> openPrimary(@Nullable WorkspaceClient workspace) {
        ApplicationKind kind = runtime.applications().primary();
        if (kind == null) return CgReply.of(null);
        for (Application live : runtime.applications().running(kind)) {
            if (mainOf(live) != null) return CgReply.of(live);
        }
        try {
            return launchBehindLoading(runtime.applications(), kind, workspace, List.of());
        } catch (RuntimeException refused) {
            CrystalGuiCore.LOGGER.debug("[cgui] '{}' cannot launch yet", kind.id(), refused);
            return CgReply.of(null);
        }
    }

    /** A value drag from {@code from}'s application released on the bare desktop: its resources open there. */
    void openDropped(AppDocument from, Object payload) {
        DraggedResources dragged = TransferData.find(payload, DraggedResources.class);
        Application source = runtime.applications().applicationOf(from);
        if (dragged == null || source == null) return;
        runtime.applications().openDropped(source, dragged.resources());
    }

    /** A value drag released on {@code target}'s window that no element took: the application is offered its resources. */
    void offerDropped(AppDocument target, Object payload) {
        DraggedResources dragged = TransferData.find(payload, DraggedResources.class);
        Application receiver = runtime.applications().applicationOf(target);
        if (dragged == null || receiver == null) return;
        target.execute(() -> {
            for (Resource resource : dragged.resources()) receiver.open(resource);
        });
    }

    // ── The watch ───────────────────────────────────────────────────────────────────────────────────────────────

    private void watch() {
        if (watching) return;
        watching = true;
        desktop.everyFrame(delta -> check(System.nanoTime()));
    }

    /**
     * Once a frame: dims the windows of a document that does not answer and offers its box, climbs the close ladder of
     * one being closed, and finishes a close that has ended.
     */
    public void check(long now) {
        UIMedia.answerSystemControls();
        for (Map.Entry<AppDocument, Application> entry : new ArrayList<>(watched.entrySet())) {
            AppDocument document = entry.getKey();
            Application application = entry.getValue();
            for (Throwable cause; (cause = document.pollFault()) != null; ) fault(document, application, cause, now);
            AppHealth health = document.health();
            if (health.step(now)) {
                if (health.state() == AppHealth.State.NOT_RESPONDING) document.hungSince(now);
                document.showHealth();
            }
            if (health.state() == AppHealth.State.NOT_RESPONDING && !health.isPatient()
                    && document.hungFor(now) >= AppHealth.HANG_NANOS) {
                showNotResponding(document, application);
            }
            if (health.state() == AppHealth.State.RESPONDING) {
                WindowFrame box = hangDialogs.remove(document);
                if (box != null && box.state() != WindowState.DESTROYED) box.requestClose();
                document.showHealth();
            }
            for (WindowFrame frame : document.frames()) frame.media(document.document().media());
            if (health.ended()) finishClose(document, application);
        }
    }

    /** The Not responding box for {@code document}: End Process or Wait. One a document. */
    private void showNotResponding(AppDocument document, Application application) {
        if (document.health().state() != AppHealth.State.NOT_RESPONDING) return;
        WindowFrame open = hangDialogs.get(document);
        if (open != null && open.state() != WindowState.DESTROYED && !open.isClosing()) {
            desktop.windowManager().activateByUser(open);
            return;
        }
        FaultReport report = document.health().report();
        ApplicationKind kind = runtime.applications().kindOf(application);
        String name = kind.displayName();
        // WINDOWS' WORDING; the stack is for the log below, which means nothing to the person at the box.
        WindowFrame box = FailureWindow.open(desktop, kind, name, name + " is not responding.",
                "The program may respond again if you wait.\nDo you want to end this process?", List.of(
                        new FailureWindow.Action("End Process", () -> document.health().close(System.nanoTime())),
                        new FailureWindow.Action("Wait", () -> document.health().patient())));
        centreOver(box, application);
        hangDialogs.put(document, box);
        if (report != null) CrystalGuiCore.LOGGER.warn("[cgui] {}", report.text());
    }

    /**
     * An exception escaped {@code document}'s frame, a window's build or handler: its windows stay, dimmed, and the box
     * offers Details or Close. A third fault of the kind within a minute is titled "keeps stopping".
     */
    private void fault(AppDocument document, Application application, Throwable cause, long now) {
        if (document.isStoppedWorking()) return;
        ApplicationKind kind = runtime.applications().kindOf(application);
        FaultReport report = FaultReport.of(FaultReport.Kind.STOPPED, kind.displayName(), cause);
        if (runtime.applications().recordFault(kind.id(), now) >= ApplicationRegistry.LOOP_FAULTS) {
            report = report.as(FaultReport.Kind.KEEPS_STOPPING);
        }
        document.stoppedWorking();
        CrystalGuiCore.LOGGER.error("[cgui] {}", report.text());
        ApplicationFrame frame = frameOf(application);
        if (frame != null) frame.showFault(report);
        else faultBox(document, application, report);
    }

    /** A window's fault view: the Stopped working box over it, its Close the hang ladder's. */
    private void faultBox(@Nullable AppDocument document, Application application, FaultReport report) {
        ApplicationKind kind = runtime.applications().kindOf(application);
        List<FailureWindow.Action> actions = new ArrayList<>();
        actions.add(details(kind, report));
        actions.add(new FailureWindow.Action("Close", () -> {
            if (document != null) document.health().close(System.nanoTime());
            else runtime.applications().forget(application);
        }));
        WindowFrame box = FailureWindow.open(desktop, kind, kind.displayName(), report.title(), report.reason(), actions);
        centreOver(box, application);
        if (document != null) faultDialogs.put(document, box);
    }

    /** The ladder ended: the application's windows go and it is taken off the list. */
    private void finishClose(AppDocument document, Application application) {
        destroy(hangDialogs.remove(document));
        destroy(faultDialogs.remove(document));
        for (WindowFrame frame : new ArrayList<>(document.frames())) frame.dismiss();
        watched.remove(document);
        runtime.applications().forget(application);
    }

    /** The Details button: a second box with the report's top lines, and Copy for the whole of it. */
    private FailureWindow.Action details(ApplicationKind kind, FaultReport report) {
        return FailureWindow.Action.opening("Details", () -> {
            String text = report.text();
            // THE FONT HAS NO TAB GLYPH: it draws as a box and ends the line's wrap opportunities.
            String[] lines = text.replace("\t", "  ").split("\n");
            int first = lines.length > 0 && lines[0].equals(report.title()) ? 1 : 0;
            int last = Math.min(lines.length, first + DETAIL_LINES);
            StringBuilder shown = new StringBuilder();
            for (int i = first; i < last; i++) shown.append(lines[i]).append('\n');
            if (lines.length > last) shown.append("... ").append(lines.length - last).append(" more");
            FailureWindow.openReport(desktop, kind, kind.displayName(), report.title(), shown.toString(), List.of(
                    new FailureWindow.Action("Copy", () -> UiClipboard.process().setText(text)),
                    new FailureWindow.Action("Close", () -> { })));
        });
    }

    /** A message about {@code application} opens on its main window, not the middle of the desktop. */
    private static void centreOver(WindowFrame box, Application application) {
        AppWindow main = mainOf(application);
        if (main != null && main.frame() != null) box.setCentreOver(main.frame());
    }

    /** {@code application}'s main window on a desktop, or null when it shows elsewhere or not at all. Any thread. */
    @Nullable
    public static AppWindow mainOf(Application application) {
        return frameOf(application) instanceof WindowHost window ? window.window() : null;
    }

    private static void destroy(@Nullable WindowFrame box) {
        if (box != null && box.state() != WindowState.DESTROYED) box.destroy();
    }
}
