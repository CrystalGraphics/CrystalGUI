package com.crystalgui.widget.composite;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.widget.overlay.MenuItem;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.core.signal.Connection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgui.core.command.ActionIcons;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.input.keymap.KeyChord;
import com.crystalgui.ui.input.keymap.Keymap;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.MenuBuilder;
import com.crystalgui.widget.overlay.Tooltip;

/**
 * An icon button for an action — IntelliJ's {@code ActionButton}: a command it runs, or a menu it drops down.
 *
 * <pre>{@code
 * // runs a command against the tree, however far the button is from it
 * ActionButton collapse = ActionButton.command(TreeViewCommands.COLLAPSE_ALL)
 *         .icon(ActionIcons.COLLAPSE_ALL)
 *         .context(tree);
 *
 * // drops a menu down, and wears the dropdown gutter saying so
 * ActionButton add = ActionButton.menu("New File or Directory…", MenuId.EXPLORER_NEW)
 *         .icon(ActionIcons.ADD)
 *         .context(tree);
 * }</pre>
 *
 * <ul>
 *   <li>The tooltip is IntelliJ's help tooltip: the command's label, its <b>live</b> chord beside it from the
 *       context's keymap, and the {@linkplain #description description} or {@linkplain #hint hint} under
 *       them — re-read each time the pointer arrives, after {@link Tooltip#WAIT_CLASS}'s wait.</li>
 *   <li>A command button greys while its command is disabled, re-asked a few times a second while it is in a
 *       tree, and runs nothing then.</li>
 *   <li>{@code context} is what the command and the menu resolve against. Name the element the action is
 *       about; a button in a header is outside the view it acts on, and the data walk only goes outward.</li>
 *   <li>A {@code Button} by tag, carrying {@link #ACTION_STATE}; the icon is written at DEFAULT origin, so a
 *       sheet may still replace it.</li>
 * </ul>
 */
public class ActionButton extends Button {

    /** On every action button, as {@code button:state(action)}. */
    public static final String ACTION_STATE = "action";

    /** How often a command button re-asks whether its command is enabled, in seconds. */
    private static final float REFRESH_SECONDS = 0.25f;

    /** How long a repeating button is held before it repeats, and then how often. */
    private static final float REPEAT_AFTER = 0.4f, REPEAT_EVERY = 0.08f;

    /** The wait for the first repeat, then the repeating, while one is held. */
    private Connection held = Connection.DISCONNECTED;
    /** Whether the press has repeated, so its release is not one more. */
    private boolean repeated;

    private final Commands registry;

    @Nullable
    private final String commandId;

    @Nullable
    private final String menuLabel;

    @Nullable
    private final Supplier<ContextMenu> menu;

    @Nullable
    private Supplier<UIElement> context;

    @Nullable
    private String description;

    @Nullable
    private String hintCommand;

    @Nullable
    private String hintPhrase;

    private final Tooltip tooltip;

    /** The open menu and its submenus, while one is open. */
    private final List<Menu> live = new ArrayList<>();

    /** Asks the command again every {@link #REFRESH_SECONDS} while connected. */
    private Connection refresh = Connection.DISCONNECTED;

    /** A button that runs {@code commandId}, from the global registry. */
    public static ActionButton command(String commandId) {
        return new ActionButton(Commands.process(), Objects.requireNonNull(commandId, "commandId"), null, null);
    }

    /** A button that drops down everything contributed to {@code menu}, named {@code label} in its tooltip. */
    public static ActionButton menu(String label, MenuId menu) {
        Objects.requireNonNull(menu, "menu");
        return menu(label, () -> ContextMenu.of(menu));
    }

    /** A button that drops down the menu {@code build} describes each time it opens. */
    public static ActionButton menu(String label, Supplier<ContextMenu> build) {
        return new ActionButton(Commands.process(), null, Objects.requireNonNull(label, "label"),
                Objects.requireNonNull(build, "build"));
    }

    protected ActionButton(Commands registry, @Nullable String commandId, @Nullable String menuLabel,
                           @Nullable Supplier<ContextMenu> menu) {
        super(Button.NAME, "");
        this.registry = registry;
        this.commandId = commandId;
        this.menuLabel = menuLabel;
        this.menu = menu;
        setState(ACTION_STATE, true);
        // NOT A FOCUS STOP, as IntelliJ's ActionButton is not: pressing one leaves the keys where they were, or
        // with whatever the press lands in around it.
        setFocusPolicy(FocusPolicy.NONE);
        if (menu != null) setDropdownMark(true);
        // BEFORE the tooltip's own listener, so the text is current when it shows.
        onMouseEnter.attachListener((element, event) -> refreshTooltip(), false, false);
        // A WAIT, as Hide has: a title line of glyphs is crossed on the way to the one wanted.
        tooltip = Tooltip.attach(this, "");
        tooltip.addClass(Tooltip.WAIT_CLASS);
        onPressed.connect(this::activate);
        onConnected(this::drawIcon);
    }

    /** Draws {@code iconName} — {@code ActionIcons.ADD} — as the button's glyph. */
    public ActionButton icon(String iconName) {
        this.iconName = iconName;
        if (document() != null) drawIcon();
        return this;
    }

    @Nullable
    private String iconName;

    /**
     * Reads the icon once the button is on a surface.
     *
     * <p>NOT FROM {@link #icon}: an SVG is read through CrystalGraphics' {@code CgIO}, which a dedicated server
     * does not have, and a view built there — a {@code ViewContainer} decoded by kind — calls {@code icon} from
     * its constructor.</p>
     */
    private void drawIcon() {
        String shown = showingToggled ? toggledIconName : iconName;
        if (shown == null) return;
        CgUiImage glyph = CgUiImage.findIcon(shown);
        CgUiImage drawn = glyph == null ? CgUiImage.NONE : glyph;
        StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.overlay(drawn));
    }

    /** What the command and the menu resolve against. This button itself when none is named. */
    public ActionButton context(UIElement element) {
        Objects.requireNonNull(element, "element");
        this.context = () -> element;
        return this;
    }

    /**
     * As {@link #context(UIElement)}, asked each time — for a view whose content is replaced under the button,
     * as a tool window that follows the active editor replaces its panel. A null answer means this button.
     */
    public ActionButton context(Supplier<UIElement> element) {
        this.context = Objects.requireNonNull(element, "element");
        return this;
    }

    /**
     * A second face for a toggle: {@code iconName} and {@code label} replace the button's own while its command is
     * toggled, so the button shows what a press switches to.
     *
     * <pre>{@code
     * ActionButton.command(TOGGLE_ROWS).icon(ActionIcons.VIEW_ROWS)          // "Show as Rows"
     *         .whenToggled(ActionIcons.VIEW_CARDS, "Show as Cards");
     * }</pre>
     *
     * <p>Followed on the button's refresh, a few times a second; a command that is not checkable never shows it.</p>
     */
    public ActionButton whenToggled(String iconName, String label) {
        this.toggledIconName = Objects.requireNonNull(iconName, "iconName");
        this.toggledLabel = Objects.requireNonNull(label, "label");
        refreshFace();
        return this;
    }

    @Nullable
    private String toggledIconName;

    @Nullable
    private String toggledLabel;

    /** Whether the toggled face is the one shown. */
    private boolean showingToggled;

    /** A second tooltip line. */
    public ActionButton description(@Nullable String text) {
        this.description = text;
        return this;
    }

    /**
     * A second tooltip line naming another command's live chord — {@code {}} is replaced by it, and the line
     * is left out while that command has no chord.
     *
     * <pre>{@code
     * expand.hint(TreeViewCommands.EXPAND_ALL, "Press {} to expand all nodes");
     * }</pre>
     */
    public ActionButton hint(String commandId, String phrase) {
        this.hintCommand = Objects.requireNonNull(commandId, "commandId");
        this.hintPhrase = Objects.requireNonNull(phrase, "phrase");
        return this;
    }

    /**
     * Holding it down runs its command again and again, as holding a key does: for a step, such as a frame on.
     *
     * <pre>{@code
     * ActionButton.command("picture.nextFrame").icon(ActionIcons.NEXT_FRAME).holdToRepeat();
     * }</pre>
     *
     * <p>A click still runs it once, on release.</p>
     */
    public ActionButton holdToRepeat() {
        onMouseDown.connect(event -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            repeated = false;
            UIDocument window = document();
            if (window == null || !isEnabled()) return;
            held.disconnect();
            held = window.scheduler().after(this, REPEAT_AFTER, () -> {
                if (!isPressed()) return;
                held = window.scheduler().repeat(this, REPEAT_EVERY, this::again);
                again();
            });
        });
        onMouseUp.connect(event -> held.disconnect());
        return this;
    }

    private void again() {
        if (!isPressed()) {
            held.disconnect();
            return;
        }
        run();
        repeated = true;
    }

    /** The command this runs, or null for a menu button. */
    @Nullable
    public String commandId() {
        return commandId;
    }

    /** Whether a press drops a menu down rather than running a command. */
    public boolean opensMenu() {
        return menu != null;
    }

    /** Whether the menu it drops down is open. */
    public boolean isMenuOpen() {
        return !live.isEmpty();
    }

    /** The tooltip, brought up to date: the label, the live chord as its shortcut, the description or hint. */
    public Tooltip tooltip() {
        refreshTooltip();
        return tooltip;
    }

    private UIElement source() {
        UIElement named = context == null ? null : context.get();
        return named != null ? named : this;
    }

    private void activate() {
        UIDocument window = document();
        if (menu != null) {
            // A SECOND PRESS CLOSES what the first opened: the button is the menu's invoker, so light dismiss
            // leaves the menu to it.
            if (!live.isEmpty()) {
                MenuBuilder.discard(live);
                return;
            }
            if (window == null) return;
            Menu built = menu.get().build(registry, source());
            if (built.getItemCount() == 0) return;
            UIElement before = window.focus().focused();
            live.addAll(MenuBuilder.present(built, this, window));
            built.onClosed.connect(() -> {
                MenuBuilder.discard(live);
                // THE KEYS GO BACK where they were: the menu took them for its rows, and a detached row is
                // nowhere a keymap or an undo scope can resolve from. ContextMenu.attach does the same.
                if (before != null && before.document() != null && window.focus().focusable(before)) {
                    window.focus().requestPointerFocus(before);
                }
            });
            built.showFor(this, this);
            return;
        }
        if (repeated) {
            repeated = false;
            return;
        }
        run();
    }

    private void run() {
        Command command = registry.get(commandId);
        if (command != null && command.isEnabled(CommandContext.of(source()))) {
            registry.run(commandId, CommandContext.of(source()));
            // AT ONCE, not on the next refresh: a toggle's face is the answer to the press.
            refreshFace();
        }
    }

    /**
     * Adds what this button does to {@code menu} as a row, for a bar with no room for the button: its command, or its
     * own menu as a submenu.
     */
    public MenuItem addTo(Menu menu) {
        MenuItem row = this.menu != null ? menu.addSubmenu(menuLabel, this.menu.get().build(registry, source()))
                : MenuBuilder.row(menu, registry, source(), commandId, null);
        if (iconName != null) {
            row.setIcon(showingToggled ? toggledIconName : iconName, null);
            menu.setState(Menu.HAS_ICONS_STATE, true);
        }
        return row;
    }

    /** Greys the button while its command is disabled. A menu button is always live. */
    public void refreshEnabled() {
        if (commandId == null) return;
        Command command = registry.get(commandId);
        boolean enabled = command != null && command.isEnabled(CommandContext.of(source()));
        if (enabled != isEnabled()) setEnabled(enabled);
    }

    /** Shows the toggled face while the command is toggled. @see #whenToggled */
    private void refreshFace() {
        if (commandId == null || toggledIconName == null) return;
        Command command = registry.get(commandId);
        boolean toggled = command != null && command.isCheckable() && command.isToggled(CommandContext.of(source()));
        if (toggled == showingToggled) return;
        showingToggled = toggled;
        if (document() != null) drawIcon();
        refreshTooltip();
    }

    private void refreshTooltip() {
        String label = menuLabel;
        KeyChord chord = null;
        if (commandId != null) {
            Command command = registry.get(commandId);
            label = command == null ? commandId : showingToggled ? toggledLabel : command.labelFor(CommandContext.of(source()));
            chord = Keymap.acceleratorFor(source(), commandId);
        }
        String detail = description;
        KeyChord hinted = hintCommand == null ? null : Keymap.acceleratorFor(source(), hintCommand);
        if (hinted != null) detail = hintPhrase.replace("{}", hinted.toString());
        if (!label.equals(tooltip.getBaseText())) tooltip.setText(label);
        String shown = chord == null ? "" : chord.toString();
        if (!shown.equals(tooltip.getShortcut())) tooltip.setShortcut(shown);
        String line = detail == null ? "" : detail;
        if (!line.equals(tooltip.getDescription())) tooltip.setDescription(line);
    }

    @Override
    protected void connected() {
        super.connected();
        refreshEnabled();
        refreshFace();
        UIDocument window = document();
        if (commandId == null || window == null) return;
        refresh.disconnect();
        refresh = window.scheduler().repeat(this, REFRESH_SECONDS, () -> {
            refreshEnabled();
            refreshFace();
        });
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        held.disconnect();
        MenuBuilder.discard(live);
    }
}
