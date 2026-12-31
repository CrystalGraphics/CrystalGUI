package com.crystalgui.language.run.view;

import com.crystalgui.workbench.EditorOpenOptions;
import com.crystalgui.text.lang.ProjectSourcesRegistry;
import com.crystalgui.text.lang.ProjectSources;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.fs.protocol.ScriptingMode;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.extension.WorkbenchExtension;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.data.CommandTarget;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.dispose.Disposable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.Map;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentState;
import com.crystalgui.document.TextDocumentModel;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.text.TextBuffer;
import com.crystalgui.text.syntax.LanguageRegistry;
import com.crystalgui.widget.texteditor.GutterMark;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.texteditor.TextEditor;

import javax.annotation.Nullable;

import java.io.Closeable;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.language.run.RunState;
import com.crystalgui.language.run.ScriptBindings;
import com.crystalgui.language.run.ScriptCommands;
import com.crystalgui.language.run.ScriptRef;
import com.crystalgui.language.run.ScriptRuntime;
import com.crystalgui.language.run.ScriptRuntimes;
import com.crystalgui.language.run.console.ConsoleCommands;
import com.crystalgui.language.run.console.ConsoleFilter;
import com.crystalgui.language.run.console.RunConsole;
import com.crystalgui.language.run.console.RunLevel;
import com.crystalgui.language.run.console.RunMessage;
import com.crystalgui.language.run.console.RunSummary;
import com.crystalgui.language.run.exec.ScriptRefusedException;

/**
 * <b>Scripting, as a workbench feature</b> - the Run command, the console, the indicator and the Run
 * panel.
 *
 * <p>Enable it by naming {@code crystalgui:scripting} in an application's manifest. It is discovered
 * from this jar's services entry, so no host wires it up: {@link #activate} opens whatever engines are
 * available, installs the commands and the panel, and hands back a handle that closes them again.</p>
 *
 * <h3>It names no language</h3>
 *
 * <p>Which file is a script, which runtime compiles it, and what a stack frame looks like in its output
 * are all asked of {@link ScriptRuntimes}. A mod adds what scripts can reach through
 * {@link ScriptBindings}; a language adds that it can run by contributing a runtime. The day a second
 * runtime registers, this class is not edited.</p>
 *
 * <h3>Everything degrades</h3>
 *
 * <p>With no engine band there is no runtime, so {@link #install} answers null and {@code activate}
 * hands back a no-op: the editor still colours and simply offers no Run. That is better than a menu row
 * and an accelerator that do nothing, which teach people the feature is broken rather than unavailable.
 * The same is true one level up - a server may refuse local execution, and then the command is present
 * and disabled with its reason.</p>
 *
 * <h3>Two roles, one class</h3>
 *
 * <p>The public no-argument constructor exists for {@code ServiceLoader} and builds a shell that can
 * answer {@link #id()} and {@link #activate} and nothing else; a <em>running</em> one comes from
 * {@link #install}. Keeping them together is deliberate - a separate {@code ScriptingExtension} beside
 * this would share its lifetime and its id and carry this class's name as its only real content.</p>
 */
public final class ScriptWorkbench implements WorkbenchExtension, Closeable {

    /** What an application's manifest names to enable scripting. @see WorkbenchExtensions */
    public static final String ID = "crystalgui:scripting";

    /**
     * The SERVICE instance — <b>not a running one</b>.
     *
     * <p>{@code ServiceLoader} needs a public no-argument constructor, and what it builds is the thing
     * that answers {@link #id()} and {@link #activate}. A <em>live</em> shell comes from
     * {@link #install}, which is private-constructed with everything it holds. Two roles, one class,
     * because a separate {@code ScriptingExtension} beside this one is a wrapper wearing a boundary's
     * clothes: one lifetime, one id, and the second file's only real content would be the name of the
     * first.</p>
     *
     * <p>The half-built instance is the cost of that, and it is bounded: nothing but {@code id} and
     * {@code activate} may be called on it, and both are static in everything but syntax. Folding the
     * fields below into a nested holder — as {@code ProjectExtension.Live} does — would remove even
     * that, and is the follow-up worth doing when this file is next open for other reasons.</p>
     */
    public ScriptWorkbench() {
        this(null, null, null, null, null);
    }

    @Override
    public String id() {
        return ID;
    }

    /**
     * Answers a no-op handle when no language has a runtime.
     *
     * <p>This stack's three-tier degradation rather than a failure: a host with no engine band shows
     * the file and offers no Run, and a menu row that does nothing teaches people the feature is broken
     * rather than unavailable.</p>
     */
    @Override
    public Disposable activate(WorkbenchContext workbench) {
        // THE RUNTIMES ARE CONTRIBUTED BY THE LANGUAGES, so this has to make sure they have registered.
        //
        // Not belt-and-braces: extensions activate while a workbench is being BUILT, before anything has
        // opened a document, so the registry's own read-triggered discovery has not run yet. Without this
        // `ScriptRuntimes.open` answers empty, `install` answers null, and the Run panel is simply absent
        // -- which is indistinguishable from a host with no engine band, and is the one absence this
        // class is documented to produce legitimately.
        //
        // A UI-side call by construction: `.run.view` is the package that may name `com.crystalgui.ui`,
        // so nothing headless reaches this line and no dedicated server loads a grammar through it.
        LanguageRegistry.bootstrap();
        Commands registry = Commands.process();
        Path cacheRoot = workbench.cacheDirectory(CACHE_DIRECTORY);
        ScriptWorkbench[] installed = {install(registry, workbench, cacheRoot)};
        // A RUNTIME THAT ARRIVES LATER STILL GETS ITS PANEL. On a first launch the engine band may not be
        // open when the workbench is built, and a workbench asked only then kept no Run panel for its
        // life. A band that opens later is announced as a capability change, heard on this document.
        Connection late = installed[0] != null ? null : LanguageRegistry.onCapabilityChanged.subscribe(() -> {
            if (installed[0] == null) installed[0] = withRuntimes(registry, workbench, cacheRoot);
        });
        return () -> {
            if (late != null) late.disconnect();
            if (installed[0] == null) {
                MappingCommands.forget(workbench);
                return;
            }
            try {
                installed[0].close();
            } catch (IOException failed) {
                // TEARDOWN IS EXACTLY WHEN A HALF-FINISHED JOB IS WORST, and a workbench closing must
                // not be stopped by an engine band that will not shut down. Said out loud, then dropped.
                //
                // System.err rather than the engine's logger, which this module cannot see: log4j is
                // the host's and `language/` compiles without it -- the same reason LanguageStack
                // reports a grammar that will not load this way.
                System.err.println("[crystalgui] scripting did not close cleanly: " + failed);
            }
        };
    }

    public static final String CACHE_DIRECTORY = "script-cache";

    private final ScriptRuntimes runtimes;
    private final RunConsole console;
    private final RunSessions sessions;
    private final RunPanel panel;
    private final Commands registry;

    private ScriptWorkbench(ScriptRuntimes runtimes, RunConsole console, RunSessions sessions,
                            RunPanel panel, Commands registry) {
        this.runtimes = runtimes;
        this.console = console;
        this.sessions = sessions;
        this.panel = panel;
        this.registry = registry;
    }

    /**
     * Wires scripting into {@code workbench}, or answers null when no language has a runtime.
     *
     * @param cacheRoot where compiled scripts are cached between launches; null for memory only
     */
    @Nullable
    public static ScriptWorkbench install(Commands registry, WorkbenchContext workbench,
                                          @Nullable Path cacheRoot) {
        // BEFORE THE RUNTIME CHECK, deliberately. Remapping a file out of the runtime namespace needs the
        // platform's MAPPING and nothing else -- no engine, no analysis, no way to run anything. A host
        // whose engine band failed to open still shows the file and still wants it readable, so gating
        // this on there being a runtime would withdraw it from the one configuration that is already
        // degraded. It is here rather than in each host for the reason LanguageStack exists: which hosts
        // get a feature is a fact about this module.
        MappingCommands.register(registry, workbench);
        return withRuntimes(registry, workbench, cacheRoot);
    }

    /** {@link #install}'s runtime half: null while no language can open a runtime. */
    @Nullable
    private static ScriptWorkbench withRuntimes(Commands registry, WorkbenchContext workbench,
                                                @Nullable Path cacheRoot) {
        ScriptRuntimes runtimes = ScriptRuntimes.open(cacheRoot);
        if (runtimes.isEmpty()) return null;

        // THE FILTER CHAIN IS THE CONSOLE'S, not the panel's -- what counts as navigable is a property of
        // the output, and a headless host that keeps a transcript without showing it still wants to know.
        // Each runtime says what in ITS output is a place: a JVM frame for Java, and whatever a Rhino
        // error names for JavaScript, without this class learning either shape.
        RunConsole console = new RunConsole();
        for (ConsoleFilter filter : runtimes.consoleFilters()) console.addFilter(filter);
        RunSessions sessions = new RunSessions();
        runtimes.reportTo(sessions);
        RunPanel panel = RunPanels.install(workbench, console, sessions, runtimes);

        ScriptWorkbench installed =
                new ScriptWorkbench(runtimes, console, sessions, panel, registry);
        ScriptCommands.Host host = new ScriptCommands.Host(runtimes,
                new ScriptCommands.ScriptSource() {
                    @Override
                    public ScriptRuntime.Compiled compile(Resource script) {
                        return installed.compileFor(workbench, script != null ? script : installed.target.chosen());
                    }

                    @Override
                    public void compileAsync(Resource script,
                                             Consumer<ScriptRuntime.Compiled> onReady) {
                        installed.compileSaved(workbench, script != null ? script : installed.target.chosen(), onReady);
                    }

                    @Override
                    public boolean canRunCurrent() {
                        return installed.canRun(workbench);
                    }

                    @Override
                    public Resource current() {
                        return installed.subject(workbench);
                    }

                    @Override
                    public Resource stoppable() {
                        return installed.stoppable(workbench);
                    }
                },
                ScriptBindings::values,
                installed::report,
                // RUNNING SOMETHING BRINGS THE CONSOLE UP, which is what both references do -- output
                // nobody can see is the same as no output, and a first-time user pressing Run and getting
                // no visible response concludes the button is broken rather than that a panel is shut.
                () -> showConsole(workbench));
        installed.host = host;
        installed.workbench = workbench;
        LIVE.put(workbench, installed);
        registry.contribute(ScriptWorkbench.class, ScriptWorkbench::declare);

        panel.onClearRequested.connect(console::clear);
        // THE CONSOLE'S OWN VERBS, AND ITS RIGHT-CLICK MENU. Registered here rather than in RunPanels
        // because this is where the Commands is -- and the menu is the reason they are commands at
        // all: a row is built from one, by design, and MenuBuilder being the single path is an invariant
        // this codebase has already paid for.
        RunPanels.attachContextMenu(registry, panel);
        panel.onStopRequested.connect(runtimes::stop);
        // A SCRIPT THAT STOPS TO ASK A QUESTION MUST BE ABLE TO ASK IT. The input row IS the prompt --
        // §9.5.9's own argument for having no label and no empty state -- and a prompt behind a closed
        // panel is not one: the script simply stops, with nothing anywhere saying why.
        console.onDidChange.connect(() -> installed.inputWanted(workbench));
        // RERUN NAMES ITS SUBJECT, and still goes through the command -- the same reason ScriptCommands
        // exists at all: a Run button wired straight to ScriptRuntime.runAsync would be a second, subtly
        // different way to start a script than the keybinding and the palette.
        panel.onRerunRequested.connect(script -> installed.rerun(workbench, script));

        installed.saves = workbench.documents().onDidSave.connect(document -> installed.saved(workbench, document.resource()));

        installed.target(workbench);
        installed.starts = workbench.eachTextEditor((editor, file) -> installed.markStarts(workbench, editor, file));

        // THE RUN BOUNDARY, driven off the state the host already reports rather than off the Run
        // command -- a script can also end without anybody pressing anything.
        //
        // ⚠ THIS RUNS ON THE SCRIPT'S OWN THREAD. `RunSessions` is written by the thread whose run just
        // changed state, so anything here is off the UI thread and may touch NOTHING the engine owns.
        // `startRun` is safe because the transcript is a ConcurrentLinkedQueue drained during the frame;
        // that is the whole reason it is a queue.
        //
        // The Stop button's enablement used to be pushed from here, and it crashed the application on the
        // first press: `setEnabled` ends in `invalidateStyleMatch()`, which added to `StyleEngine`'s
        // dirty-match HashSet while the UI thread was copying it -- `ArrayIndexOutOfBoundsException` out
        // of `HashMap.keysToArray`, thrown in `advanceFrame` with nothing about the Run panel in the
        // trace. It is gone rather than hopped through `JobScheduler` because `RunPanel.refreshActions`
        // already computes exactly this every frame, on the right thread, from the same source the Stop
        // COMMAND uses. Pull, not push: a per-frame reader cannot race the frame it reads in.
        sessions.onDidChange.connect(script -> {
            if (script == null) return;
            RunSessions.Session session = sessions.sessionOf(script);
            if (session == null) return;
            if (session.state() == RunState.RUNNING) {
                console.startRun(script.name());
                return;
            }
            // AND THE CLOSING ONE. Null for a state that is not an ending -- a script that registered
            // handlers is LIVE, not finished, and saying otherwise is the falsehood RunState exists to
            // avoid. @see RunSummary
            console.endRun(script.name(), RunSummary.of(script.name(), session.state(),
                    session.elapsedNanos(System.nanoTime())));
        });
        return installed;
    }

    @Nullable private Disposable starts;
    private ScriptCommands.Host host;
    private WorkbenchContext workbench;
    private RunBar bar;
    @Nullable private Connection saves;

    /** What Run runs with no script named. */
    private final RunTarget target = new RunTarget();

    /** Follows its script through renames and deletions, keeps it with the session, and shows it in the title bar. */
    private void target(WorkbenchContext workbench) {
        lifetime.add(workbench.registerSessionSlice(target));
        bar = new RunBar(workbench, runtimes, sessions, target);
        lifetime.add(workbench.addToTitleBar(bar));
        Connection renames = sessions.onDidRetarget.connect(target::retarget);
        Connection opens = workbench.documents().onDidOpen.connect(document -> document.onDidChangeResource.connect(target::retarget));
        Connection deletions = workbench.documents().onDidChangeState.connect((document, state) -> {
            if (state == DocumentState.ORPHANED) target.forget(document.resource());
        });
        lifetime.add(() -> {
            renames.disconnect();
            opens.disconnect();
            deletions.disconnect();
        });
    }

    /** Every workbench with scripting, for the commands declared once for all of them. */
    private static final PerWorkbench<ScriptWorkbench> LIVE = new PerWorkbench<>();

    /** The verbs, each acting on the workbench it was invoked in. */
    private static void declare(Commands registry) {
        ScriptCommands.register(registry, context -> {
            ScriptWorkbench at = LIVE.at(context);
            return at == null ? null : at.host;
        });
        // THE CONSOLE'S OWN VERBS, AND ITS RIGHT-CLICK MENU: a row is built from a command, by design.
        ConsoleCommands.register(registry, context -> {
            ScriptWorkbench at = LIVE.at(context);
            return at == null ? null : at.panel;
        });
        RunMenu.register(registry, context -> {
            ScriptWorkbench at = LIVE.at(context);
            return at == null ? null : new RunMenu.Here(at.workbench, at.runtimes, at.sessions,
                    path -> at.isRunnable(at.workbench, path), script -> at.rerun(at.workbench, script));
        });
        registry.register(Command.of(SHOW_TARGET, "Show in Editor")
                .menu(ScriptCommands.TITLE_BAR, "2_show", 10)
                .enabledWhen(context -> LIVE.at(context) != null && LIVE.at(context).target.chosen() != null)
                .run(context -> {
                    ScriptWorkbench at = LIVE.at(context);
                    Resource script = at == null ? null : at.target.chosen();
                    if (script != null) at.workbench.open(Resource.of(script.asPath()));
                }));
        registry.register(Command.of(CHOOSE_TARGET, "Choose a Script...")
                .binding("Alt+Shift+F10")
                .menu(MenuId.MAIN_RUN, "1_run", 40)
                .menu(RunMenu.MORE.at("1_choose", 10).shownWhen(context -> {
                    ScriptWorkbench at = LIVE.at(context);
                    return at != null && RunMenu.scriptOf(context, path -> at.isRunnable(at.workbench, path)) != null;
                }))
                .enabledWhen(context -> LIVE.at(context) != null && LIVE.at(context).bar.hasScripts())
                .run(context -> {
                    ScriptWorkbench at = LIVE.at(context);
                    if (at != null) at.bar.chooseAny();
                }));
    }

    /** Picks what Run runs from every script in the projects, as IntelliJ's Alt+Shift+F10. */
    public static final String CHOOSE_TARGET = "script.chooseTarget";

    /** Opens the script chosen in the title bar. */
    public static final String SHOW_TARGET = "script.showTarget";

    private final List<Disposable> lifetime = new ArrayList<>();

    /** The script chosen in the title bar, else the file in front. */
    @Nullable
    private Resource subject(WorkbenchContext workbench) {
        Resource chosen = target.chosen();
        if (chosen != null) return chosen;
        CgPath path = workbench.activeFilePath();
        return path == null ? null : Resource.of(path);
    }

    /** Whether a language here runs {@code path}, and this workbench may. */
    private boolean isRunnable(WorkbenchContext workbench, CgPath path) {
        return runtimes.forFile(path.name()) != null && scriptingMode(workbench, path).allowsLocalRun();
    }

    /** Whether there is something to run, and this workbench may run it here. */
    private boolean canRun(WorkbenchContext workbench) {
        Resource script = subject(workbench);
        CgPath path = script == null ? null : script.asPath();
        return path != null && (target.chosen() != null || workbench.activeEditor() != null)
                && isRunnable(workbench, path);
    }

    /** What Run would run while it's running, else the script started last. */
    @Nullable
    private Resource stoppable(WorkbenchContext workbench) {
        Resource first = subject(workbench);
        if (first != null && sessions.isActive(first)) return first;
        for (Resource script : sessions.scripts()) {
            if (sessions.isActive(script)) return script;
        }
        return null;
    }

    /** @see RunMenu#RERUN_ON_SAVE */
    private void saved(WorkbenchContext workbench, Resource file) {
        RunState last = sessions.stateOf(file);
        if (last == null || last == RunState.STOPPED || !workbench.resolve(RunMenu.RERUN_ON_SAVE)) return;
        // Closed by hand is done with, and one about to run needn't twice
        if (sessions.closedItsWindows(file) || file.equals(aboutToRun)) return;
        CgPath path = file.asPath();
        if (path == null || !scriptingMode(workbench, path).allowsLocalRun() || workbench.editorFor(path) == null) return;
        // QUIETLY, all of it: a save in the middle of a thought is no reason to raise a panel, a window or a notification
        // about code that doesn't compile yet, which the editor already marks.
        compileForAsync(workbench, file, true, compiled -> {
            if (compiled == null) return;
            ApplicationKind.quietly(() -> {
                try {
                    runtimes.start(compiled, ScriptBindings.values(), this::report);
                } catch (Throwable failed) {
                    report(compiled.ref(), failed);
                }
            });
        });
    }

    /** Puts a run arrow beside each row of a project's file that its language starts from. */
    private void markStarts(WorkbenchContext workbench, TextEditor editor, Resource file) {
        ScriptRuntime runtime = file.asPath() == null ? null : runtimes.forFile(file.name());
        Function<String, List<ScriptRuntime.Start>> starts = runtime == null ? null : runtime.starts();
        if (starts == null) return;
        Runnable run = () -> rerun(workbench, file);
        editor.setGutterMarks(source -> {
            List<GutterMark> marks = new ArrayList<>();
            for (ScriptRuntime.Start start : starts.apply(source)) {
                marks.add(new GutterMark(start.row(), RUN_MARK_STATE, start.title(), run));
            }
            return marks;
        });
    }

    /** On a run arrow in the gutter. */
    public static final String RUN_MARK_STATE = "run";

    public ScriptRuntimes runtimes() {
        return runtimes;
    }

    public RunConsole console() {
        return console;
    }

    public RunSessions sessions() {
        return sessions;
    }

    public RunPanel panel() {
        return panel;
    }

    /**
     * Whether a prompt has already brought the panel up for the wait currently in progress.
     *
     * <p>{@code onDidChange} fires on every line a script prints, so this listener is on the hot path of
     * every burst; the flag is what keeps a waiting script from asking for the panel sixty times a
     * second. Cleared when the wait ends, so the <em>next</em> read asks again — a reader who closed the
     * console between two questions has closed it once, not forever.</p>
     */
    private final AtomicBoolean promptShown = new AtomicBoolean();

    /** @see #compileForAsync */
    private final CgJobKey compileKey = CgJobKey.of(ScriptWorkbench.class, "run-compile");

    /**
     * Brings the console up when something blocks reading {@code System.in}.
     *
     * <p><b>⚠ Called on the script's own thread</b>, like everything else {@code RunConsole} announces —
     * so it may touch nothing the engine owns, and opening a tool window builds widgets. The hop is
     * the workbench's own document, as {@code RunIndicators}'. Pulling per frame is
     * the other safe shape and is unavailable here for the reason the bug exists: a closed panel is a
     * detached one, so nothing inside it is running to do the pulling.</p>
     */
    private void inputWanted(WorkbenchContext workbench) {
        if (!console.isAwaitingInput()) {
            promptShown.set(false);
            return;
        }
        UIDocument document = workbench.document();
        if (document == null || !promptShown.compareAndSet(false, true)) return;
        document.execute(() -> showConsole(workbench));
    }

    /**
     * Brings the console forward without taking the caret out of the editor.
     *
     * <p><b>The restore is the point.</b> {@code showPanel} focuses what it shows, deliberately and
     * correctly — Alt+6 should put you <em>in</em> Problems. But Shift+F10 is not a request to go and
     * look at the console; it is a request to run, issued from the editor, usually mid-edit. IntelliJ
     * draws exactly this line: its Run tool window activates and does not take focus unless "Focus tool
     * window" is switched on. Without the restore, running a script silently ends your typing session.</p>
     */
    private static void showConsole(WorkbenchContext workbench) {
        if (workbench.isPanelOpen(RunPanels.RUN_TYPE)) return;
        // ASKED BEFORE, RESTORED AFTER. Only when the editor actually held focus -- a Run started from
        // the file tree or the palette has no caret to return, and taking one there would be theft in
        // the opposite direction.
        TextEditor editor = workbench.activeEditor();
        boolean wasTyping = editor != null && editor.isFocused();
        workbench.showPanel(RunPanels.RUN_TYPE);
        // POINTER focus, never requestFocus: the latter rings, and `:focus-visible` exists to ring
        // KEYBOARD focus and not this.
        if (wasTyping) editor.document().focus().requestPointerFocus(editor);
    }

    /**
     * Runs one named script again — opening it first if it has been closed since it last ran.
     *
     * <p>The rail lists scripts that ran <em>this session</em>, which is not the same as scripts that are
     * still open. Compiling needs source, and the source that matters is the buffer rather than the file
     * on disk (Run executes what is on screen, unsaved edits included) — so a closed script has to be
     * opened before it can be re-run, and {@code open} is asynchronous for a file that is not already
     * there. Hence the continuation: running straight after the call would compile whatever was in front
     * a moment ago, which is the exact bug this method exists to close.</p>
     */
    private void rerun(WorkbenchContext workbench, @Nullable Resource script) {
        // SAID TO BE THIS WORKBENCH'S: one command serves them all, and a rerun may be asked by none of them
        CommandTarget here = workbench instanceof CommandTarget target ? target : null;
        if (script == null) {
            registry.run(ScriptCommands.RUN, CommandContext.of(here));
            return;
        }
        CgPath path = script.asPath();
        if (path == null || workbench.openPaths().contains(path)) {
            registry.run(ScriptCommands.RUN, new CommandContext(here, script));
            return;
        }
        workbench.open(Resource.of(path), EditorOpenOptions.DEFAULT.then(() -> registry.run(ScriptCommands.RUN, new CommandContext(here, script))));
    }

    /**
     * The script a Run is about, compiled — or null, with a reason said out loud.
     *
     * <p>Null names the file in front. Read at invoke time and never captured: "the current script" is a
     * question about the application whose answer changes with every tab switch and every keystroke.</p>
     */
    @Nullable
    private ScriptRuntime.Compiled compileFor(WorkbenchContext workbench, @Nullable Resource script) {
        if (script == null) return compileActive(workbench);

        CgPath path = script.asPath();
        if (path == null) {
            Notifications.warning("Run: " + script.name() + " has no file to read");
            return null;
        }
        if (!mayRunHere(workbench, path)) return null;
        // ASKED, NOT documentFor() -- which CREATES a document for any path handed to it. Compiling
        // would then open the file as a side effect, so a toolbar button would grow a tab, and a
        // script deleted since it ran would come back as an empty editor rather than as a refusal.
        if (!workbench.openPaths().contains(path)) {
            Notifications.warning("Run: " + path.name() + " is not open");
            return null;
        }
        TextEditor editor = workbench.editorFor(path);
        if (editor == null) {
            Notifications.warning("Run: " + path.name() + " is not a text file");
            return null;
        }
        return compile(path, editor);
    }

    @Nullable
    private ScriptRuntime.Compiled compileActive(WorkbenchContext workbench) {
        TextEditor editor = workbench.activeEditor();
        if (editor == null) {
            Notifications.warning("Run: no text file is open");
            return null;
        }
        return compile(workbench.activeFilePath(), editor);
    }

    /**
     * The compile, <b>off the frame thread</b> — which is the only place it can succeed.
     *
     * <h3>Two threads, and each does the part only it may do</h3>
     *
     * <p>Everything a compile needs from the application is UI-owned: which files are open, which editor
     * holds one, and its buffer. So the SNAPSHOT is taken here, on the frame thread, exactly as before.
     * The compile itself is a pure function of that snapshot, and {@code AGENTS.md} is explicit that such
     * work belongs on {@link JobScheduler} — the same rule the {@code ui-budget} guard prints when it
     * catches one.</p>
     *
     * <p>It is not a tidiness point. A script naming a project file nobody has open needs that file READ,
     * and on a real host that is a round trip whose answer the frame loop delivers. Compiling on the frame
     * thread therefore waits for a message only it can deliver: the read times out, the type never
     * resolves, and the run fails with {@code cannot be resolved} on a file the editor reports as clean.
     * It worked in the harness throughout, because an in-memory workspace answers inside the call.</p>
     *
     * <p>{@code onDone} runs on the UI thread during {@code drain()}, which is what lets the refusal
     * notification and the console below stay where they are.</p>
     */
    private void compileSaved(WorkbenchContext workbench, @Nullable Resource script,
                              Consumer<ScriptRuntime.Compiled> onReady) {
        CgPath front = workbench.activeFilePath();
        Resource about = script != null ? script : front == null ? null : Resource.of(front);
        Runnable compile = () -> withText(workbench, about, () -> compileForAsync(workbench, script, false, onReady));
        if (workbench.documents().dirty().isEmpty()) {
            compile.run();
            return;
        }
        aboutToRun = about;
        workbench.editors().saveAll().always(() -> {
            aboutToRun = null;
            compile.run();
        });
    }

    /** Being saved to be run, so saving it is no reason to run it again. */
    @Nullable private Resource aboutToRun;

    /** Runs {@code then} with {@code script} read, without opening a tab for it. */
    private void withText(WorkbenchContext workbench, @Nullable Resource script, Runnable then) {
        if (script == null || script.asPath() == null || workbench.documents().get(script) != null) {
            then.run();
            return;
        }
        workbench.documents().open(script).then(read -> {
            then.run();
            read.dispose();
        }).onError(error -> Notifications.warning("Run: " + script.name() + " couldn't be read"));
    }

    private void compileForAsync(WorkbenchContext workbench, @Nullable Resource script, boolean quietly,
                                 Consumer<ScriptRuntime.Compiled> onReady) {
        Snapshot snapshot = snapshotFor(workbench, script);
        if (snapshot == null) {
            onReady.accept(null);
            return;
        }
        JobScheduler.shared()
                .<ScriptRuntime.Compiled>job(compileKey, CgJobLane.LATENCY,
                        context -> snapshot.runtime.compileScript(
                                snapshot.name, snapshot.source, snapshot.bindings, snapshot.project))
                .onDone(compiled -> onReady.accept(finish(snapshot, compiled, quietly)))
                .submit();
    }

    /** What a compile needs from the application, read on the thread that owns it. */
    private static final class Snapshot {

        private final ScriptRuntime runtime;
        private final String name;
        private final String source;
        private final Map<String, String> bindings;
        private final ProjectSources project;
        @Nullable private final CgPath path;

        Snapshot(ScriptRuntime runtime, String name, String source,
                 Map<String, String> bindings, @Nullable CgPath path) {
            this.runtime = runtime;
            this.name = name;
            this.source = source;
            this.bindings = bindings;
            this.path = path;
            this.project = path == null ? ProjectSources.NONE : ProjectSourcesRegistry.of(path.project());
        }
    }

    /**
     * Whether this workbench may run {@code path} <b>here</b>, and a refusal that says why if not.
     *
     * <p>Asked at the ONE place both routes pass through — Shift+F10 and the palette compile whatever
     * is in front, the rail's Rerun names a file, and both arrive at a snapshot. Asking at the command
     * instead would leave the rail's route open, and asking in each would be two answers to one
     * question.</p>
     *
     * <p>What it enforces is a <em>server's</em> statement about its own files: on a dedicated server
     * the Run command compiles the buffer in front and executes it in the PLAYER's JVM, which is a live
     * scripting environment inside every client reachable from any project they can edit. A stock
     * client offers none of that unless the server says so. It stops nothing on a modified client, and
     * nothing can — {@code ScriptPolicy}'s javadoc says the trust model is the answer.</p>
     */
    private static boolean mayRunHere(WorkbenchContext workbench, @Nullable CgPath path) {
        if (path == null) return true;
        ScriptingMode mode = scriptingMode(workbench, path);
        if (mode.allowsLocalRun()) return true;
        Notifications.show(Notification.warning("Run: " + path.name() + " may not be run here")
                .withDetail(mode == ScriptingMode.AUTHORIZED
                        ? "This server runs scripts itself and sends what it has checked. Nothing "
                                + "compiled here will execute."
                        : "No server speaks for this project while you are connected to another one."));
        return false;
    }

    private static ScriptingMode scriptingMode(WorkbenchContext workbench, CgPath path) {
        return workbench.workspace().capabilities().scriptingMode(Resource.of(path));
    }

    /** The UI-thread half of a run: which file, which runtime, and what it says right now. */
    @Nullable
    private Snapshot snapshotFor(WorkbenchContext workbench, @Nullable Resource script) {
        CgPath path;
        TextBuffer text;
        if (script == null) {
            TextEditor editor = workbench.activeEditor();
            text = editor == null ? null : editor.buffer();
            if (text == null) {
                Notifications.warning("Run: no text file is open");
                return null;
            }
            path = workbench.activeFilePath();
            if (!mayRunHere(workbench, path)) return null;
        } else {
            path = script.asPath();
            if (path == null) {
                Notifications.warning("Run: " + script.name() + " has no file to read");
                return null;
            }
            if (!mayRunHere(workbench, path)) {
                return null;
            }
            // ASKED, NOT documentFor() -- see compileFor.
            Document document = workbench.documents().get(script);
            if (document == null) {
                Notifications.warning("Run: " + path.name() + " is not open");
                return null;
            }
            if (!(document.model() instanceof TextDocumentModel model)) {
                Notifications.warning("Run: " + path.name() + " is not a text file");
                return null;
            }
            text = model.buffer();
        }

        String name = path == null ? "Script" : path.name();
        ScriptRuntime runtime = runtimes.forFile(name);
        if (runtime == null) {
            Notifications.warning("Run: " + name + " is not a script this workbench can run ("
                    + runtimes.languageNames() + ")");
            return null;
        }
        // THE BUFFER, READ HERE. It is the editor's text rather than the file on disk, so Run executes
        // what is on screen including unsaved edits -- and a buffer may only be read on this thread.
        return new Snapshot(runtime, name, text.document().toString(),
                ScriptBindings.types(), path);
    }

    /** The UI-thread half again: refuse with a reason, or name the file the run came from. */
    @Nullable
    private ScriptRuntime.Compiled finish(Snapshot snapshot, @Nullable ScriptRuntime.Compiled compiled, boolean quietly) {
        if (compiled == null) return null;
        Resource script = snapshot.path == null ? null : Resource.of(snapshot.path);
        if (!compiled.successful()) {
            if (script != null) target.failed(script, RunTarget.Failure.COMPILE);
            if (!quietly) refuse(snapshot.name, compiled);
            return null;
        }
        if (script != null) target.ran(script);
        return snapshot.path == null ? compiled : compiled.withSource(Resource.of(snapshot.path));
    }

    /**
     * One compile, whichever way the script was named.
     *
     * <p>It is the <b>editor's buffer</b> rather than the file on disk, so Run executes what is on screen
     * including unsaved edits — which is what an author expects and what every IDE with a scratch file
     * does.</p>
     */
    @Nullable
    private ScriptRuntime.Compiled compile(@Nullable CgPath path, TextEditor editor) {
        String name = path == null ? "Script" : path.name();
        // WHICH RUNTIME is the file's language's, and the file's language is the registry's answer -- the
        // same one that chose the editor's tokenizer. A file no runtime claims is refused with the list
        // of what would have worked, which is a better message than "not a Java file" the moment there
        // are two.
        ScriptRuntime runtime = runtimes.forFile(name);
        if (runtime == null) {
            Notifications.warning("Run: " + name + " is not a script this workbench can run ("
                    + runtimes.languageNames() + ")");
            return null;
        }
        ScriptRuntime.Compiled compiled = runtime.compileScript(
                name, editor.buffer().document().toString(), ScriptBindings.types(),
                path == null ? ProjectSources.NONE : ProjectSourcesRegistry.of(path.project()));
        if (!compiled.successful()) {
            refuse(name, compiled);
            return null;
        }
        // THE FILE IT CAME FROM, which is what attributes its output and marks it as running. Built from
        // the CgPath rather than from a scheme and a string: only that carries a path, and a resource
        // without one looks up correctly everywhere and is silently skipped by folder bubbling.
        return path == null ? compiled : compiled.withSource(Resource.of(path));
    }

    /**
     * Says a run was refused, and why when there is a why.
     *
     * <p>ONE of these, because both compile paths reach it and a second copy would drift.</p>
     */
    private static void refuse(String name, ScriptRuntime.Compiled compiled) {
        {
            // THE DIAGNOSTICS USUALLY SAY WHAT IS WRONG, in the editor, on the line -- so the headline
            // stays terse rather than repeating a compiler message in a worse place.
            //
            // BUT A REFUSAL WITH NOTHING TO SHOW IS A DEAD END, and that premise fails more often than it
            // reads. `messages()` is documented as "what went wrong, for a run that was refused" and was
            // being discarded here, so a compile that failed WITHOUT producing diagnostics -- a unit that
            // never reached the requestor, a project source that could not be read in time, an
            // environment that refused a name -- announced only that something had gone wrong, on a file
            // the editor was simultaneously reporting as clean. There was then nowhere left to look: the
            // Problems panel is empty because the analyser is happy, and the one component that knows the
            // reason threw it away. @see ScriptRuntime.Compiled#messages
            //
            // Shown as DETAIL rather than in the headline, so the common case reads exactly as before.
            List<String> why = compiled.messages();
            Notification refused = Notification.error("Run: " + name + " has compile errors");
            if (why != null && !why.isEmpty()) {
                StringBuilder detail = new StringBuilder();
                for (int at = 0; at < why.size() && at < 3; at++) {
                    if (detail.length() > 0) detail.append('\n');
                    detail.append(why.get(at));
                }
                if (why.size() > 3) detail.append("\n(+").append(why.size() - 3).append(" more)");
                refused = refused.withDetail(detail.toString());
            }
            Notifications.show(refused);
        }
    }

    /**
     * A thrown exception, into the console rather than onto the real stderr.
     *
     * <p>Which is the whole point of having a console: {@code printStackTrace} here would go to the
     * game's log, because this runs after the invocation unwound and the output marker is gone.
     * Appending explicitly puts the trace where the author is already looking — one row per frame, so
     * they can be read and navigated individually rather than arriving as one block.</p>
     *
     * <p><b>Attributed from the run that threw</b>, which the runtime hands over, rather than from
     * a "last compiled" field this used to keep. That field was written when a compile <em>began</em>,
     * so pressing Run on a file with errors re-labelled the script still running, and its next exception
     * arrived in the transcript under a filename that had never executed a line — filtered to the wrong
     * rail row, and navigating to the wrong file.</p>
     */
    private void report(@Nullable ScriptRef script, Throwable failure) {
        String name = script == null ? "script" : script.name();
        if (script != null) target.failed(script.file(), RunTarget.Failure.RUN);

        // A REFUSAL IS NOT A CRASH, and printing it as one told the author nothing. Every frame in its
        // trace is ours -- it is thrown out of `prepare`, before a line of the script has run -- so the
        // stack was twenty rows of internals under a notification carrying the whole refused list, which
        // is what a balloon is worst at. The list is the entire content, one class per row, in the place
        // the author is already looking; the balloon says only that it happened and how much.
        ScriptRefusedException refused = refusalIn(failure);
        if (refused != null) {
            int count = refused.refused().size();
            Notifications.error(name + ": " + count + (count == 1 ? " class" : " classes")
                    + " refused by the script policy — see the Run console");
            console.append(RunMessage.of(name, RunLevel.ERROR,
                    "Refused before running. This script reaches classes the deployment's "
                            + "ScriptPolicy does not allow:"));
            for (String each : refused.refused()) {
                console.append(RunMessage.of(name, RunLevel.ERROR, "    " + each));
            }
            return;
        }

        Notifications.error("Script failed: " + failure);
        // And the log, which a bug report carries and the console does not.
        CrystalGuiCore.LOGGER.warn("Script {} failed", name, failure);
        StringWriter trace = new StringWriter();
        failure.printStackTrace(new PrintWriter(trace));
        for (String line : trace.toString().split("\\R")) {
            if (!line.isBlank()) console.append(RunMessage.of(name, RunLevel.ERROR, line));
        }
    }

    /**
     * The refusal anywhere in a failure's cause chain, or null.
     *
     * <p>Walked rather than tested at the top, because a runtime is free to wrap what {@code prepare}
     * threw — the Java host throws it bare today and a future one need not, and a refusal reported as a
     * stack trace because somebody added a wrapper is a regression nobody would look for.</p>
     */
    @Nullable
    private static ScriptRefusedException refusalIn(@Nullable Throwable failure) {
        for (Throwable at = failure; at != null; at = at.getCause()) {
            if (at instanceof ScriptRefusedException) return (ScriptRefusedException) at;
            if (at.getCause() == at) break;
        }
        return null;
    }

    @Override
    public void close() throws IOException {
        if (starts != null) starts.dispose();
        if (workbench != null) LIVE.remove(workbench);
        if (saves != null) saves.disconnect();
        for (Disposable each : lifetime) each.dispose();
        if (workbench != null) MappingCommands.forget(workbench);
        runtimes.close();
    }
}
