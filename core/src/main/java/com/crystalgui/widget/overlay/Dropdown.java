package com.crystalgui.widget.overlay;

import com.crystalgui.widget.text.UIText;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.box.Box;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgCodec;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.UIElement;
import javax.annotation.Nullable;
import lombok.Getter;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.widget.control.Button;
import java.util.function.Supplier;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A select-style control: a button showing the current choice, which opens a {@link Menu} of options —
 * the web's {@code <select>}.
 *
 * <pre>
 * Dropdown quality = new Dropdown("Quality");
 * parent.append(quality);
 * quality.addOption("Low").addOption("Medium").addOption("High");
 * quality.select(1);
 * quality.attachSelectionListener(index -> ...);
 *
 * // In groups: a line, and a heading over what comes next. Neither can be chosen, and neither counts as an index.
 * Dropdown theme = new Dropdown().addOptions("Dark", "Light").addHeading("Custom").addOptions("Harbour", "Neon");
 * </pre>
 *
 * <p>An option can have an icon, made once for its row and again for the closed dropdown while it is chosen. It
 * takes the place of the row's checkmark. A row is in the dropdown's shadow tree, so a sheet that styles the icon by
 * its classes is added there too, or the row's icon goes unstyled:</p>
 *
 * <pre>
 * copy.addOption("Orrery", () -> new ProjectIcon("Orrery", 3));
 * document.styles().addStylesheet(icons, copy.shadowRoot());     // removeStylesheet(icons, copy.shadowRoot()) after
 * </pre>
 *
 * <p>Icons stay on this side: a description of the dropdown carries the labels only.</p>
 *
 * <p>The list is at least as wide as the dropdown, and opens on the chosen option.</p>
 *
 * <h3>A thin composition, on purpose</h3>
 * <p>Everything hard already exists: {@link Popover} does dismissal and placement, {@link Menu} does the
 * item list and the keyboard. This class only owns the selection and keeps the label in step, which is
 * the entire difference between a dropdown and a menu — a menu <em>does</em> things, a dropdown
 * <em>remembers</em> one.</p>
 *
 * <p>The menu is an <b>internal child</b>, promoted to the top layer when open — the same arrangement
 * {@code Dialog}'s backdrop uses. It has to be in the tree to be promoted at all, and being internal keeps
 * it out of public traversal and out of {@code UIDescriptionCodec}, which rebuilds it from the options
 * instead.</p>
 */
public class Dropdown extends Button {

    public static final Name NAME = Name.of("dropdown");

    /**
     * The option labels.
     *
     * <p>Written as {@code [{label: ...}]} rather than a bare array because that is what has always
     * been on the wire, and the description is content-hashed -- changing the shape changes the hash of
     * every description holding a dropdown.</p>
     */
    public static final State<Dropdown, List<String>> OPTIONS =
            State.of("options", StateTypes.stringListUnder("label"),
                    Dropdown::getOptions,
                    // Cleared and refilled, and GUARDED ON NON-EMPTY exactly as the hand-written
                    // readState was: an absent options list means "leave what is there" rather than
                    // "empty the dropdown", which is what an older peer's description looks like.
                    (dropdown, labels) -> {
                        if (labels == null || labels.isEmpty()) return;
                        List<Group> groups = dropdown.groups();
                        dropdown.clearOptions();
                        for (String label : labels) dropdown.addOption(label);
                        dropdown.setGroups(groups);
                    },
                    List.of())
                    .describedAs("The choices, in order.");

    /** A group of options: the index of its first one, and the heading over it, empty for a line alone. */
    public record Group(int at, String heading) {
        private static final CgCodec<Group> CODEC = CgCodecs.record(
                CgCodecs.field("at", CgCodecs.INT, Group::at),
                CgCodecs.fieldOr("heading", CgCodecs.STRING, Group::heading, ""),
                Group::new);
    }

    public static final State<Dropdown, List<Group>> GROUPS =
            State.of("groups", StateType.<List<Group>>of(CgCodecs.listOf(Group.CODEC), List.class)
                            .nullAs(List.of()).absentWhen(List::isEmpty),
                    Dropdown::groups, Dropdown::setGroups, List.of())
                    .describedAs("Where its groups of options start, and their headings.");

    public static final State<Dropdown, Integer> SELECTED =
            State.of("selected", StateTypes.INT, Dropdown::getSelectedIndex, Dropdown::select, -1)
                    .describedAs("The index of the chosen option; -1 chooses none.");

    /**
     * What was chosen. {@code plan/engine-rewrite.md} M1 -- a dropdown could not tell a server ANYTHING
     * before this, which is the sharpest of the E-series findings: the one widget whose entire purpose
     * is to answer a question had no way to give the answer.
     */
    public static final Event<Dropdown, Integer> SELECTION = Event.<Dropdown, Integer>of("select", (dropdown, sink) -> dropdown.onSelectionChanged.connect(sink::accept));

    /** Options before the index, or the index is one into a list that is not there yet. */
    /** An index no legal gesture could have produced is pulled back to one that could. */
    int clampIndex(@Nullable Integer index) {
        int count = getOptions().size();
        if (index == null || count == 0) return -1;
        return index < 0 ? -1 : Math.min(index, count - 1);
    }

    public static final WidgetContract<Dropdown> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Dropdown.class, "dropdown")
                    .state(OPTIONS)
                    .state(GROUPS)
                    .state(SELECTED)
                    .event(SELECTION)
                    .primary(SELECTED)
                    .build());

    /** The options menu. {@code dropdown::part(menu)} in a sheet. */
    public static final String MENU_PART = "menu";
    /** One of its options, {@code dropdown::part(option)} in a sheet; {@code :checked} is the chosen one. */
    public static final String OPTION_PART = "option";
    /** The heading over a group, {@code dropdown::part(heading)} in a sheet. */
    public static final String HEADING_PART = "heading";
    /** The line before a group, {@code dropdown::part(separator)} in a sheet. */
    public static final String SEPARATOR_PART = "separator";
    /** On each option's row: {@code menuitem:state(option)::part(pre-icon)} is a dropdown's tick and no other menu's. */
    public static final String OPTION_STATE = "option";
    /** On an option that has an icon. */
    private static final String PICTURED_STATE = "pictured";
    /** On its list: {@code menu:state(options)::part(scroller)} is what scrolls in it. */
    public static final String LIST_STATE = "options";
    /** Set on its list: how wide the dropdown is, in the list's own pixels. */
    public static final String WIDTH_VARIABLE = "--dropdown-width";

    /**
     * The disclosure arrow — {@code dropdown::part(post-icon)} in a sheet, not {@code ::part(chevron)}.
     *
     * <p>It goes in through {@link Button#setPostIcon}, which names what it holds: a dropdown's
     * chevron IS its post-icon, and the slot's name is the honest one. Naming it {@code chevron} here
     * and letting {@code setPostIcon} rename it to {@code post-icon} gave the sheet a name nothing
     * carried, so every chevron rule matched nothing and the arrow was a 0x0 box.</p>
     */
    public static final String CHEVRON_PART = Button.POST_ICON_PART;

    /** Fires with the newly selected index. Never fires for a re-selection of the same index. */
    public final Signal.Value<Integer> onSelectionChanged = new Signal.Value<>();

    @Getter
    private final Menu menu = new OptionList();

    private final List<String> options = new ArrayList<>();
    private final Map<Integer, Supplier<? extends UIElement>> icons = new HashMap<>();
    /** The chosen option's icon, on the closed dropdown. */
    @Nullable
    private UIElement face;
    private final List<Group> groups = new ArrayList<>();
    /** The lines and headings in the menu, made from {@link #groups}. */
    private final List<UIElement> dividers = new ArrayList<>();
    @Getter
    private int selectedIndex = -1;

    /** Shown while nothing is selected — a {@code <select>} with no selection has to say something. */
    private final String placeholder;

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    /** The no-argument constructor the registry's factory needs. @see Button#Button() */
    public Dropdown() {
        this("");
    }

    public Dropdown(String placeholder) {
        super(NAME, placeholder == null ? "" : placeholder);
        this.placeholder = placeholder == null ? "" : placeholder;

        // In the SHADOW tree: the menu is the dropdown's own structure, not content a caller
        // supplies, and it promotes itself to the top layer when it opens.
        menu.set(Attribute.PART, MENU_PART);
        menu.setState(LIST_STATE, true);
        shadow().append(menu);

        // The closed-state marker, via Button's post-icon slot: `dropdown { justify-content:
        // space-between }` in the built-in stylesheet has had nothing to space against until now, so a dropdown
        // and a text field differed only by face colour. `overlay: shape("chevron-down")` in CSS draws
        // it — this constructor only claims the slot.
        UIElement chevron = new UIElement();
        setPostIcon(chevron);

        // Toggle rather than open: pressing the button of an open dropdown should shut it. Light dismiss
        // deliberately spares the invoker (see UIDocument.lightDismiss), so without this the press would be
        // ignored and the menu would look stuck.
        attachListener(() -> {
            if (menu.isOpen()) menu.hide();
            else menu.showFor(this, this);
        });
    }

    // ── Options ─────────────────────────────────────────────────────────────

    public Dropdown addOption(String label) {
        int index = options.size();
        options.add(label);
        MenuItem option = menu.addCheckableItem(label);
        option.set(Attribute.PART, OPTION_PART);
        option.setState(OPTION_STATE, true);
        option.attachListener(() -> select(index));
        // The option list is state -- writeState says so -- so adding to it has to be announced.
        // Nothing else on this path would: applyLabel() is not called (the shown label does not
        // change when an option is appended to a non-empty list), so an option added after the
        // window opened simply never reached the far side.
        notifyStateChanged();
        return this;
    }

    /**
     * Adds an option drawn with an icon before its label.
     *
     * <pre>{@code
     * dropdown.addOption("Orrery", () -> ProjectIcon.of(project, "Orrery", 3));
     * }</pre>
     *
     * @param icon asked for a new element each time: one for the row, and one for the closed dropdown
     */
    public Dropdown addOption(String label, Supplier<? extends UIElement> icon) {
        addOption(label);
        int index = options.size() - 1;
        icons.put(index, icon);
        MenuItem row = menu.getItems().get(index);
        // Appended, not put in the pre-icon slot: a class rule can't reach into the row's shadow tree
        row.setState(PICTURED_STATE, true);
        row.setPreIcon(null);
        row.append(icon.get());
        return this;
    }

    public Dropdown addOptions(String... labels) {
        for (String label : labels) addOption(label);
        return this;
    }

    /** Starts a group: the options added next are under {@code heading}, with a line above it unless it comes first. */
    public Dropdown addHeading(String heading) {
        return addGroup(new Group(options.size(), heading));
    }

    /** Starts a group with a line and no heading. */
    public Dropdown addSeparator() {
        return addGroup(new Group(options.size(), ""));
    }

    private Dropdown addGroup(Group group) {
        groups.add(group);
        divide();
        notifyStateChanged();
        return this;
    }

    /** Its groups, in order. Unmodifiable. */
    public List<Group> groups() {
        return List.copyOf(groups);
    }

    public Dropdown setGroups(List<Group> next) {
        if (next == null || next.equals(groups)) return this;
        groups.clear();
        groups.addAll(next);
        divide();
        notifyStateChanged();
        return this;
    }

    /** Puts a line and a heading before the first option of each group; one with no options yet goes last. */
    private void divide() {
        for (UIElement each : dividers) menu.remove(each);
        dividers.clear();
        for (Group group : groups) {
            if (group.at() > 0) divider(new UIElement(), SEPARATOR_PART, group.at());
            if (!group.heading().isEmpty()) divider(new UIText(group.heading()), HEADING_PART, group.at());
        }
    }

    private void divider(UIElement each, String part, int at) {
        each.set(Attribute.PART, part);
        each.setHitTest(false);
        dividers.add(each);
        if (at >= 0 && at < options.size()) menu.insertAt(menu.indexOf(menu.getItems().get(at)), each);
        else menu.append(each);
    }

    public void clearOptions() {
        options.clear();
        icons.clear();
        groups.clear();
        divide();
        menu.clearItems();
        selectedIndex = -1;
        applyLabel();
        notifyStateChanged();
    }

    /** The options in order. Unmodifiable. */
    public List<String> getOptions() {
        return Collections.unmodifiableList(options);
    }

    public int getOptionCount() {
        return options.size();
    }

    // ── Selection ───────────────────────────────────────────────────────────

    /** Selects by index. Out-of-range and unchanged indices are ignored, so callers need not check. */
    public Dropdown select(int index) {
        if (index < 0 || index >= options.size() || index == selectedIndex) return this;
        if (selectedIndex >= 0) menu.getItems().get(selectedIndex).setSelected(false);
        selectedIndex = index;
        menu.getItems().get(selectedIndex).setSelected(true);
        applyLabel();
        // Explicit rather than relying on applyLabel: that reaches notifyStateChanged only through
        // the LABEL changing, so two options spelled the same way would move the selection and
        // announce nothing.
        notifyStateChanged();
        onSelectionChanged.emit(index);
        return this;
    }

    /** Selects by label — the first exact match. Ignored when nothing matches. */
    public Dropdown select(String label) {
        return select(options.indexOf(label));
    }

    /** The selected label, or {@code null} while nothing is selected. */
    public String getSelectedOption() {
        return selectedIndex < 0 ? null : options.get(selectedIndex);
    }

    public Dropdown attachSelectionListener(Signal.Value.Listener<Integer> action) {
        onSelectionChanged.connect(action);
        return this;
    }

    /** The list: at least as wide as the dropdown, and open on the chosen option, as a select's is. */
    private final class OptionList extends Menu {
        private float measured = -1f;

        @Override
        public void reposition() {
            measure();
            super.reposition();
        }

        private void measure() {
            Box anchor = Dropdown.this.box(), own = box();
            if (!isOpen() || anchor == null) return;
            float width = own == null ? anchor.width() : anchor.width() * anchor.zoom() / own.zoom();
            if (width == measured) return;
            measured = width;
            setVariable(WIDTH_VARIABLE, width + "px");
        }

        @Override
        protected void onOpened() {
            super.onOpened();
            UIDocument window = document();
            if (window == null || selectedIndex < 0) return;
            MenuItem chosen = getItems().get(selectedIndex);
            // Once it has a box: a row that isn't laid out can't take the focus
            window.scheduler().afterLayout(this, (delta, self) -> {
                self.disconnect();
                if (!isOpen() || chosen.box() == null) return;
                window.focus().requestPointerFocus(chosen);
                chosen.box().scrollIntoView(Box.Reach.NEAREST);
            });
        }
    }

    private void applyLabel() {
        setText(selectedIndex < 0 ? placeholder : options.get(selectedIndex));
        Supplier<? extends UIElement> icon = icons.get(selectedIndex);
        if (face != null) face.removeSelf();
        face = icon == null ? null : icon.get();
        setState(PICTURED_STATE, face != null);
        if (face != null) {
            face.setHitTest(false);
            append(face);
        }
    }

}
