package com.crystalgui.language.run.view;

import com.crystalgui.core.collection.pick.QuickPickItem;
import com.crystalgui.core.collection.pick.QuickPickSource;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.language.run.ScriptCommands;
import com.crystalgui.language.run.ScriptRuntime;
import com.crystalgui.language.run.ScriptRuntimes;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.lang.SymbolModifier;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.workbench.WorkbenchContext;
import com.crystalgui.workbench.chrome.palette.QuickPick;
import com.crystalgui.workbench.extension.ProblemsExtension;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The run section at the end of the title bar, as IntelliJ's: the script Run runs, whose list picks another, then Run,
 * Stop and a menu. Not shown while the workbench has no scripts.
 *
 * <p>Another module adds a row to its menu as to any other:</p>
 *
 * <pre>{@code
 * registry.register(Command.of("mymod.deploy", "Deploy to Server").menu(ScriptCommands.TITLE_BAR, "4_deploy", 10).run(this::deploy));
 * }</pre>
 */
final class RunBar extends UIElement {

    static final String BAR_CLASS = "run-bar";
    static final String PICK_CLASS = "run-bar-pick";
    static final String FAILED_CLASS = "run-bar-failed";
    static final String RUN_CLASS = "run-bar-run";
    static final String STOP_CLASS = "run-bar-stop";
    static final String MORE_CLASS = "run-bar-more";
    /** On Run while its script is running, which a press then runs again. */
    static final String RUNNING_STATE = "running";

    private static final String CURRENT_FILE = "Current File";
    /** How often it looks at what no signal tells it: which file is in front, and what a script declares. */
    private static final float LOOK_SECONDS = 0.2f;

    private final WorkbenchContext workbench;
    private final ScriptRuntimes runtimes;
    private final RunSessions sessions;
    private final RunTarget target;

    private final ActionButton pick = ActionButton.menu("Choose what Run runs", this::choices);
    private final Button failed = new Button("");
    private final Tooltip failure = Tooltip.attach(failed, "");
    private final ActionButton run = ActionButton.command(ScriptCommands.RUN);

    /** What is shown, to compare with. */
    private record Shown(@Nullable Resource script, boolean chosen, @Nullable SymbolInfo symbol, int icons,
                         @Nullable RunTarget.Failure failure, boolean running) {
    }

    @Nullable private Shown shown;
    private int seenTarget = -1, seenSessions = -1, seenFiles = -1;
    private float since = LOOK_SECONDS;

    RunBar(WorkbenchContext workbench, ScriptRuntimes runtimes, RunSessions sessions, RunTarget target) {
        this.workbench = workbench;
        this.runtimes = runtimes;
        this.sessions = sessions;
        this.target = target;
        addClass(BAR_CLASS);
        setDisplayed(false);

        pick.addClass(PICK_CLASS);
        pick.setDropdownMark(false);
        pick.setPostIcon(new UIElement());
        failed.addClass(FAILED_CLASS);
        failed.setDisplayed(false);
        failed.onPressed.connect(this::showFailure);
        run.addClass(RUN_CLASS);
        ActionButton stop = ActionButton.command(ScriptCommands.STOP);
        stop.addClass(STOP_CLASS);
        ActionButton more = ActionButton.menu("More", ScriptCommands.TITLE_BAR);
        more.setDropdownMark(false);
        more.addClass(MORE_CLASS);
        append(pick, failed, run, stop, more);
        onConnected(() -> document().scheduler().every(this, this::look));
    }

    /** What Run would run: the script chosen, or the file in front when it's one. */
    @Nullable
    private Resource subject() {
        Resource chosen = target.chosen();
        if (chosen != null) return chosen;
        CgPath front = workbench.activeFilePath();
        return front == null || runtimes.forFile(front.name()) == null ? null : Resource.of(front);
    }

    private void look(float seconds) {
        since += seconds;
        int files = workbench.projects().indexRevision(), targets = target.version(), runs = sessions.version();
        if (since < LOOK_SECONDS && files == seenFiles && targets == seenTarget && runs == seenSessions) return;
        since = 0f;
        if (files != seenFiles) setDisplayed(hasScripts = !scripts().isEmpty());
        seenFiles = files;
        seenTarget = targets;
        seenSessions = runs;
        Resource script = subject();
        Shown now = new Shown(script, target.chosen() != null, script == null ? null : workbench.workspace().symbolOf(script),
                FileIconTheme.generation(), target.failureOf(script), script != null && sessions.isActive(script));
        if (now.equals(shown)) return;
        Shown before = shown;
        shown = now;

        pick.setText(now.chosen ? script.name() : CURRENT_FILE);
        if (before == null || !Objects.equals(before.script, script) || !Objects.equals(before.symbol, now.symbol) || before.icons != now.icons
                || before.running != now.running) {
            pick.setPreIcon(script == null ? null : new SymbolIcon().showFile(script.name(), now.symbol).setRunning(now.running));
        }
        run.setState(RUNNING_STATE, now.running);
        run.refreshEnabled();
        failed.setDisplayed(now.failure != null);
        if (now.failure != null) {
            failure.setText(script.name() + (now.failure == RunTarget.Failure.COMPILE ? " has errors" : " failed"));
        }
    }

    /** Every file of the projects that Run could run: a language's that says where a run starts, only once it has a start. */
    private List<Resource> scripts() {
        List<Resource> found = new ArrayList<>();
        for (CgPath path : workbench.projects().knownFiles()) {
            ScriptRuntime runtime = runtimes.forFile(path.name());
            if (runtime == null) continue;
            Resource file = Resource.of(path);
            SymbolInfo symbol = runtime.starts() == null ? null : workbench.workspace().symbolOf(file);
            if (symbol == null || symbol.modifiers().contains(SymbolModifier.RUNNABLE)) found.add(file);
        }
        return found;
    }

    private ContextMenu choices() {
        return ContextMenu.builder().rows(menu -> {
            menu.setState(Menu.HAS_ICONS_STATE, true);
            menu.addItem(CURRENT_FILE).attachListener(() -> target.choose(null));
            List<Resource> recent = target.recent();
            if (!recent.isEmpty()) menu.addSeparator();
            for (Resource script : recent) {
                boolean alone = recent.stream().filter(other -> other.name().equals(script.name())).count() == 1;
                MenuItem row = menu.addItem(alone ? script.name() : String.valueOf(script.asPath()));
                row.setPreIcon(new SymbolIcon().showFile(script.name(), workbench.workspace().symbolOf(script))
                        .setRunning(sessions.isActive(script)));
                row.attachListener(() -> target.choose(script));
            }
        }).separator().item(ScriptWorkbench.CHOOSE_TARGET);
    }

    /** Whether the projects have anything to choose. */
    boolean hasScripts() {
        return hasScripts;
    }

    private boolean hasScripts;
    /** The one open, since the shortcut can be pressed again over it. */
    @Nullable private QuickPick picker;

    /** Searches the projects' scripts for the one Run should run. */
    void chooseAny() {
        if (picker != null && picker.isOpen()) return;
        List<QuickPickItem> rows = new ArrayList<>();
        for (Resource script : scripts()) {
            CgPath folder = script.asPath().parent();
            QuickPickItem row = QuickPickItem.of(script.toString(), script.name())
                    .withDescription(folder == null ? null : folder.toString());
            SymbolInfo symbol = workbench.workspace().symbolOf(script);
            rows.add(symbol != null ? row.withKind(symbol.kind(), symbol.modifiers())
                    : row.withIconName(FileIconTheme.getDefault().iconFor(script.name(), false, false)));
        }
        picker = new QuickPick();
        picker.setTitle("Choose a Script");
        picker.setPlaceholder("Name of a script");
        picker.setSource(QuickPickSource.of(rows));
        picker.onAccepted.connect(id -> target.choose(Resource.parse(id)));
        picker.removeWhenHidden();
        picker.open(workbench.document());
    }

    private void showFailure() {
        Resource script = subject();
        if (script == null) return;
        if (target.failureOf(script) != RunTarget.Failure.COMPILE) {
            workbench.showPanel(RunPanels.RUN_TYPE);
            return;
        }
        workbench.open(Resource.of(script.asPath()));
        workbench.showPanel(ProblemsExtension.TYPE);
    }
}
