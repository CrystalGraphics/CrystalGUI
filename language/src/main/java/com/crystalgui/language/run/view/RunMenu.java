package com.crystalgui.language.run.view;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuEntry;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.core.settings.Setting;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.core.settings.SettingsLayer;
import com.crystalgui.core.settings.SettingsRegistry;
import com.crystalgui.fs.Resource;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.language.run.ScriptCommands;
import com.crystalgui.language.run.ScriptRuntimes;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.workbench.WorkbenchContext;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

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

    /** Runs a script again each time it's saved, once it has been run. */
    public static final Setting<Boolean> RERUN_ON_SAVE = Setting.bool("run.rerunOnSave", "Rerun on save", false)
            .description("Runs a script again each time you save it, once you've run it. A window it opened is replaced where "
                    + "it is, and doesn't come to the front. A script you stopped stays stopped.");

    /** As many as File's Open Recent is useful for: past this the Run panel's list is the better one. */
    private static final int MOST_RECENT = 10;

    private RunMenu() {
    }

    /**
     * @param rerun runs one script again, opening it first if it has been closed
     * @return withdraws all of it
     */
    static Disposable register(Commands registry, WorkbenchContext workbench, ScriptRuntimes runtimes, RunSessions sessions,
                               Consumer<Resource> rerun) {
        SettingsRegistry.get().register(RERUN_ON_SAVE);

        registry.register(Command.of(RERUN, "Rerun")
                .labelFrom(context -> ScriptCommands.named("Rerun", last(sessions)))
                .icon(ActionIcons.RERUN, RERUN_CLASS)
                .menu(MenuId.MAIN_RUN, "1_run", 20)
                .enabledWhen(context -> !sessions.isEmpty())
                .run(context -> {
                    Resource script = last(sessions);
                    if (script != null) rerun.accept(script);
                }));

        registry.register(Command.of(STOP_ALL, "Stop All")
                .menu(MenuId.MAIN_RUN, "2_stop", 20)
                .enabledWhen(context -> runtimes.isAnyRunning())
                .run(runtimes::stopAll));

        registry.register(Command.of(RERUN_ON_SAVE_ID, "Rerun on Save")
                .menu(MenuId.MAIN_RUN, "3_save", 10)
                .menu(ScriptCommands.TITLE_BAR, "1_save", 10)
                .toggledWhen(context -> workbench.resolve(RERUN_ON_SAVE))
                .run(context -> {
                    Settings settings = context.data().get(UiDataKeys.SETTINGS_HOST);
                    if (settings == null) settings = workbench.settings();
                    settings.set(SettingsLayer.USER, RERUN_ON_SAVE, !workbench.resolve(RERUN_ON_SAVE));
                }));

        registry.register(Command.of(SHOW_PANEL, "Show Run Panel")
                .icon("crystalgui:panels/run")
                .menu(MenuId.MAIN_RUN, "4_output", 10)
                .menu(ScriptCommands.TITLE_BAR, "2_show", 20)
                .run(context -> workbench.showPanel(RunPanels.RUN_TYPE)));

        Disposable recent = registry.contributeMenu(MenuId.MAIN_RUN_RECENT, (menu, context) -> recent(sessions, rerun));
        return () -> {
            recent.dispose();
            for (String id : new String[] {RERUN, STOP_ALL, RERUN_ON_SAVE_ID, SHOW_PANEL}) registry.unregister(id);
        };
    }

    @Nullable
    private static Resource last(RunSessions sessions) {
        List<Resource> scripts = sessions.scripts();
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
