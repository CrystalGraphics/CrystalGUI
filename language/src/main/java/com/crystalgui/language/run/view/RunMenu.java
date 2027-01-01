package com.crystalgui.language.run.view;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.language.run.ScriptCommands;
import com.crystalgui.language.run.ScriptRuntimes;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.workbench.EditorTabCommands;
import com.crystalgui.workbench.WorkbenchContext;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The menu bar's Run menu, past {@link ScriptCommands}' own Run and Stop: running a script again, the ones run lately,
 * and running one again whenever it's saved.
 *
 * <pre>
 * Run 'Orrery.js'          Shift+F10
 * Rerun 'Orrery.java'
 * Recent                           ▸
 * ──────────────────────────────────
 * Stop 'Orrery.js'           Ctrl+F2
 * Stop All
 * ──────────────────────────────────
 * Rerun on Save
 * ──────────────────────────────────
 * Show Run Panel
 * Clear Output
 * </pre>
 *
 * <p>Another module adds a row of its own as to any menu:</p>
 *
 * <pre>{@code
 * registry.register(Command.of("mymod.deploy", "Deploy to Server").menu(MenuId.MAIN_RUN, "5_deploy", 10).run(this::deploy));
 * }</pre>
 */
public final class RunMenu {

    public static final String RERUN = "script.rerun";
    public static final String STOP_ALL = "script.stopAll";
    public static final String RERUN_ON_SAVE_ID = "script.rerunOnSave";
    public static final String SHOW_PANEL = "script.showPanel";

    /** On its row, whose icon has a disabled one of its own. */
    static final String RERUN_CLASS = "script-rerun";

    /** Runs the file in the editor you are in, whatever the title bar's script is, as IntelliJ's Ctrl+Shift+F10. */
    public static final String RUN_FILE = "script.runFile";

    /** Stops the file in the editor you are in. */
    public static final String STOP_FILE = "script.stopFile";

    /** {@code More Run Options}, in the right-click menu of a script. */
    public static final MenuId MORE = MenuId.of("editor/context/run").nestedIn(MenuId.EDITOR_CONTEXT, "More Run Options", "5_run", 30);

    /** Runs a script again each time it's saved, once it has been run. */
    public static final Setting<Boolean> RERUN_ON_SAVE = Setting.bool("run.rerunOnSave", "Rerun on save", false)
            .description("Runs a script again each time you save it, once you've run it. A window it opened is replaced where "
                    + "it is, and doesn't come to the front. A script you stopped stays stopped.");

    /** As many as File's Open Recent is useful for: past this the Run panel's list is the better one. */
    private static final int MOST_RECENT = 10;

    private RunMenu() {
    }

    /** What one workbench's run rows act on. */
    record Here(WorkbenchContext workbench, ScriptRuntimes runtimes, RunSessions sessions, Predicate<CgPath> runnable,
                Consumer<Resource> rerun) {
    }

    /** Declares the rows once, each invocation asking {@code at} for its workbench's own; null dims them there. */
    static void register(Commands registry, Function<CommandContext, Here> at) {
        SettingsRegistry.get().register(RERUN_ON_SAVE);
        Function<CommandContext, Resource> scriptHere = context -> {
            Here found = at.apply(context);
            return found == null ? null : scriptOf(context, found.runnable());
        };
        Predicate<CommandContext> onScript = context -> scriptHere.apply(context) != null;
        Predicate<CommandContext> onRunning = context -> {
            Resource script = scriptHere.apply(context);
            return script != null && at.apply(context).sessions().isActive(script);
        };

        registry.register(Command.of(RUN_FILE, "Run File in Editor")
                .icon(ActionIcons.PLAY, ScriptCommands.RUN_CLASS)
                .toggledWhen(onRunning)
                .whenToggled(ActionIcons.RERUN, "Rerun File in Editor")
                .binding("Mod+Shift+F10")
                .menu(MenuId.EDITOR_CONTEXT.at("5_run", 10).shownWhen(onScript).titled(context ->
                        ScriptCommands.named(onRunning.test(context) ? "Rerun" : "Run", scriptHere.apply(context))))
                .enabledWhen(onScript)
                .run(context -> {
                    Resource script = scriptHere.apply(context);
                    if (script != null) at.apply(context).rerun().accept(script);
                }));

        registry.register(Command.of(STOP_FILE, "Stop File in Editor")
                .icon(ActionIcons.STOP, ScriptCommands.STOP_CLASS)
                .menu(MenuId.EDITOR_CONTEXT.at("5_run", 20).shownWhen(onRunning)
                        .titled(context -> ScriptCommands.named("Stop", scriptHere.apply(context))))
                .enabledWhen(onRunning)
                .run(context -> {
                    Resource script = scriptHere.apply(context);
                    if (script != null) at.apply(context).runtimes().stop(script);
                }));

        registry.register(Command.of(RERUN, "Rerun")
                .labelFrom(context -> ScriptCommands.named("Rerun", last(at.apply(context))))
                .icon(ActionIcons.RERUN, RERUN_CLASS)
                .menu(MenuId.MAIN_RUN, "1_run", 20)
                .enabledWhen(context -> at.apply(context) != null && !at.apply(context).sessions().isEmpty())
                .run(context -> {
                    Resource script = last(at.apply(context));
                    if (script != null) at.apply(context).rerun().accept(script);
                }));

        registry.register(Command.of(STOP_ALL, "Stop All")
                .menu(MenuId.MAIN_RUN, "2_stop", 20)
                .enabledWhen(context -> at.apply(context) != null && at.apply(context).runtimes().isAnyRunning())
                .run(context -> {
                    Here here = at.apply(context);
                    if (here != null) here.runtimes().stopAll();
                }));

        registry.register(Command.of(RERUN_ON_SAVE_ID, "Rerun on Save")
                .menu(MenuId.MAIN_RUN, "3_save", 10)
                .menu(ScriptCommands.TITLE_BAR, "1_save", 10)
                .menu(MORE.at("2_save", 10).shownWhen(onScript))
                .toggledWhen(context -> at.apply(context) != null && at.apply(context).workbench().resolve(RERUN_ON_SAVE))
                .run(context -> {
                    Here here = at.apply(context);
                    if (here == null) return;
                    WorkbenchContext workbench = here.workbench();
                    Settings settings = context.data().get(UiDataKeys.SETTINGS_HOST);
                    if (settings == null) settings = workbench.settings();
                    settings.set(SettingsLayer.USER, RERUN_ON_SAVE, !workbench.resolve(RERUN_ON_SAVE));
                }));

        registry.register(Command.of(SHOW_PANEL, "Show Run Panel")
                .icon("crystalgui:panels/run")
                .menu(MenuId.MAIN_RUN, "4_output", 10)
                .menu(ScriptCommands.TITLE_BAR, "2_show", 20)
                .menu(MORE.at("3_output", 10).shownWhen(onScript))
                .run(context -> {
                    Here here = at.apply(context);
                    if (here != null) here.workbench().showPanel(RunPanels.RUN_TYPE);
                }));

        registry.contributeMenu(MenuId.MAIN_RUN_RECENT, (menu, context) -> {
            Here found = at.apply(context);
            return found == null ? List.of() : recent(found.sessions(), found.rerun());
        });
    }

    /** The script in the editor a command is about, or null when it isn't one that can run here. */
    @Nullable
    static Resource scriptOf(CommandContext context, Predicate<CgPath> runnable) {
        CgPath file = EditorTabCommands.fileOf(context);
        return file != null && runnable.test(file) ? Resource.of(file) : null;
    }

    @Nullable
    private static Resource last(@Nullable Here here) {
        if (here == null) return null;
        List<Resource> scripts = here.sessions().scripts();
        return scripts.isEmpty() ? null : scripts.get(0);
    }

    private static List<MenuEntry> recent(RunSessions sessions, Consumer<Resource> rerun) {
        List<Resource> scripts = sessions.scripts();
        List<MenuEntry> rows = new ArrayList<>();
        for (Resource script : scripts.subList(0, Math.min(MOST_RECENT, scripts.size()))) {
            boolean alone = scripts.stream().filter(other -> other.name().equals(script.name())).count() == 1;
            rows.add(MenuEntry.Item.of(
                    Command.of("script.recent." + script, alone || script.asPath() == null ? script.name() : script.asPath().toString())
                            .run(() -> rerun.accept(script)),
                    "1_recent", rows.size()));
        }
        return rows;
    }
}
