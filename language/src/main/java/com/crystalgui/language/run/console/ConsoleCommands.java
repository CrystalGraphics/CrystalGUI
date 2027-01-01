package com.crystalgui.language.run.console;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import java.util.function.Function;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.language.run.ScriptCommands;
import com.crystalgui.language.run.view.RunPanel;
import com.crystalgui.language.run.ScriptCommands;

/**
 * What the console's own controls do, as commands.
 *
 * <h3>The same argument {@link ScriptCommands} makes, arriving from the other side</h3>
 *
 * <p>Run and Stop were commands from the start because a keybinding, a menu row and a toolbar button all
 * have to mean one thing. Clear, Scroll to End and Soft-Wrap were not, because they began as three
 * buttons and nothing else pointed at them — and the moment the console wanted a right-click menu, that
 * was the whole obstacle. A menu row is built from a command; there is no other way to make one, by
 * design, and {@code MenuBuilder} being the single path is an invariant this codebase already paid for.</p>
 *
 * <h3>They close over the panel, and that is deliberate</h3>
 *
 * <p>Not resolved from focus like the editor's own commands. A console command is about <em>this</em>
 * console — the one whose menu you opened — and a workspace has exactly one, so resolving outward would
 * be ceremony that can also fail: right-clicking the transcript resolves a {@code TextEditor}, and every
 * editor in the application is one of those. {@code ScriptCommands} captures its host for the same
 * reason.</p>
 */
public final class ConsoleCommands {

    public static final String CLEAR = "console.clear";
    public static final String SCROLL_TO_END = "console.scrollToEnd";
    public static final String TOGGLE_SOFT_WRAP = "console.toggleSoftWrap";

    /**
     * Where the console's right-click rows are contributed.
     *
     * <p>Its own id rather than {@code MenuId.EDITOR_CONTEXT}, which the transcript would otherwise
     * qualify for by being a {@code TextEditor}: contributing Clear Output there would put it in the
     * right-click menu of every source file in the application. The menu the console actually shows
     * splices the editor's own verbs in above these — see {@code RunPanels}.</p>
     */
    public static final MenuId CONTEXT = MenuId.of("run/console/context");

    /** Removes one script from the rail and the transcript. @see #RAIL_CONTEXT */
    public static final String REMOVE = "console.removeScript";

    /**
     * Where a rail ROW's right-click rows are contributed — a different menu from the transcript's.
     *
     * <p>They are about different subjects: the transcript's verbs act on the console as a whole, and
     * these act on the one script the pointer named. Sharing an id would put Clear Output on a row and
     * Remove on the transcript, each offering to do something to a thing the user did not point at.</p>
     */
    public static final MenuId RAIL_CONTEXT = MenuId.of("run/rail/context");

    private ConsoleCommands() {
    }

    /**
     * Registers the console's verbs against one panel.
     *
     * <p>No default bindings. Soft wrap already has {@code Alt+Z} through the editor's own keymap, which
     * reaches the transcript because the transcript is an editor; inventing a second chord for it would
     * give one setting two accelerators that can drift. Clear and Scroll to End have no accelerator in
     * either reference, and a binding nobody expects is a binding that collides with one somebody does.</p>
     */
    public static void register(Commands registry, Function<CommandContext, RunPanel> at) {
        registry.register(Command.of(CLEAR, "Clear Output")
                .icon(ActionIcons.DELETE)
                .menu(CONTEXT, "2_transcript", 10)
                .menu(MenuId.MAIN_RUN, "4_output", 20)
                .menu(ScriptCommands.TITLE_BAR, "3_output", 10)
                // THE SAME QUESTION THE BUTTON ASKS, from the same method -- a menu row that greys on a
                // different rule from the button beside it is two answers to one question.
                .enabledWhen(context -> at.apply(context) != null && at.apply(context).hasOutput())
                .run(context -> {
                    RunPanel panel = at.apply(context);
                    if (panel != null) panel.onClearRequested.emit();
                }));

        registry.register(Command.of(SCROLL_TO_END, "Scroll to End")
                .menu(CONTEXT, "1_view", 10)
                .run(context -> {
                    RunPanel panel = at.apply(context);
                    if (panel != null) panel.view().scrollToEnd();
                }));

        registry.register(Command.of(REMOVE, "Remove")
                .icon(ActionIcons.DELETE)
                .menu(RAIL_CONTEXT, "2_edit", 10)
                // GREYED FOR A LIVE SCRIPT rather than absent. @see RunPanel#canRemoveContextScript
                .enabledWhen(context -> at.apply(context) != null && at.apply(context).canRemoveContextScript())
                .run(context -> {
                    RunPanel panel = at.apply(context);
                    if (panel != null) panel.removeContextScript();
                }));

        registry.register(Command.of(TOGGLE_SOFT_WRAP, "Soft-Wrap")
                .menu(CONTEXT, "1_view", 20)
                // CHECKED IN THE MENU, which is what a toggle owes a row: the button shows its state with
                // a lit background and a row has no equivalent unless it says so.
                .toggledWhen(context -> at.apply(context) != null && at.apply(context).view().isSoftWrap())
                .run(context -> {
                    RunPanel panel = at.apply(context);
                    if (panel != null) panel.view().setSoftWrap(!panel.view().isSoftWrap());
                }));
    }

    /** Removes them all — for a host that is torn down, and for a test that must not leak them. */
    public static void unregister(Commands registry) {
        registry.unregister(CLEAR);
        registry.unregister(SCROLL_TO_END);
        registry.unregister(TOGGLE_SOFT_WRAP);
        registry.unregister(REMOVE);
    }
}
