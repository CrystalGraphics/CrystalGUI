package com.crystalgui.desktop.launcher;

import com.crystalgui.desktop.DesktopKinds;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.property.ObservableList;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.desktop.DesktopCommands;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.collection.list.ListRenderer;
import com.crystalgui.widget.collection.list.ListView;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * <b>What can run</b> — every installed application, searchable, one click from launching.
 *
 * <pre>{@code
 * Launcher launcher = new Launcher();
 * launcher.showFor(startButton);
 * }</pre>
 *
 * <h3>It names no application</h3>
 *
 * <p>Everything here is an {@link ApplicationKind} read out of the desktop's own registry, so a mod
 * whose {@code CrystalGuiPlugin} lists an application appears in this list without editing a line of it —
 * which is the whole point of the manifest seam, and the reason this can live in {@code desktop} at
 * all. A launcher that named Crystal Editor would have to live above it and could never be reached
 * from the taskbar.</p>
 *
 * <h3>Running is not the same as installed</h3>
 *
 * <p>The taskbar beside it shows what <em>is</em> running; this shows what <em>can</em>. A single
 * instance already running is still listed, and activating it raises that one rather than starting a
 * second — the same thing a second {@code open} on macOS does, and what {@code ApplicationRegistry}
 * already does when asked to launch one twice.</p>
 */
public class Launcher extends Popover {

    public static final Name NAME = DesktopKinds.LAUNCHER;

    public static final String ROW_CLASS = "launcher-row";
    public static final String ROW_NAME_CLASS = "launcher-row-name";
    public static final String ROW_RUNNING_CLASS = "launcher-row-running";
    public static final String EMPTY_CLASS = "launcher-empty";

    /** A row's height, a taskbar entry's, so an application is the same height wherever it appears. */
    public static final float ROW_HEIGHT = 56f;

    /** Rows shown before the list scrolls. */
    public static final int VISIBLE_ROWS = 10;

    private final SearchField search = new SearchField();
    private final ObservableList<ApplicationKind> shown = new ObservableList<>();
    private final ListView<ApplicationKind> list = new ListView<>(shown);
    private final UIText empty = new UIText("");

    public Launcher() {
        super(NAME);
        set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        // OVER ITS BUTTON, opening upward off the bar and centred on Start, as Windows 11's. The bar is at the
        // desktop's foot, so naming the side saves relying on the flip; the clamp keeps it on screen at an edge.
        setPreferredSide(AnchoredPlacement.Side.TOP, 6f);
        setCrossAlign(AnchoredPlacement.CrossAlign.CENTER);

        search.setPlaceholder("Search apps");
        search.onQueryChanged.connect(this::refilter);
        // Enter opens the first match
        search.field().onSubmit.connect(query -> launchAt(0));
        appendStructural(search);

        list.setRenderer(new AppRenderer());
        list.setItemHeight(ROW_HEIGHT);
        list.onRowActivated.connect(this::launchAt);
        appendStructural(list);

        empty.addClass(EMPTY_CLASS);
        appendStructural(empty);

        // REFILLED ON EVERY OPEN, never cached: an application registers when its jar's service runs,
        // and a list built once would be a snapshot of whatever had loaded the first time this opened.
        onConnected(this::refill);

        // AN APPLICATION STARTING CLOSES IT, however it was asked for: a row's press hides first, but the row's own
        // menu (Open) launches without passing through here, and the menu stayed up over the window it opened.
        whileConnected(() -> {
            Desktop desktop = Desktop.ifPresent(document());
            if (desktop == null) return Connection.DISCONNECTED;
            running = desktop.applications().running().size();
            return desktop.applications().onDidChange.connect(() -> {
                int now = desktop.applications().running().size();
                boolean started = now > running;
                running = now;
                if (started && isOpen()) hide();
            });
        });
    }

    /** How many applications ran when last looked, to tell one starting from the list merely changing. */
    private int running;

    public SearchField searchField() {
        return search;
    }

    public ListView<ApplicationKind> list() {
        return list;
    }

    /** What is listed right now, after the query. */
    public List<ApplicationKind> shown() {
        return shown.asUnmodifiableList();
    }

    /** Clears the query and rereads the registry — what opening it should always look like. */
    public void refill() {
        search("");
    }

    /**
     * Sets the query and applies it.
     *
     * <p>Separate from {@code searchField().setText(...)}, which is deliberately silent: a
     * {@code SearchField} emits {@code onQueryChanged} for a user's edit and not for a programmatic
     * write, so that setting a box's contents cannot start a feedback loop through whatever wrote it.
     * The launcher owns its query, so this is the door that both sets it and honours it — and it is
     * what a "type to search" gesture on the desktop would eventually call.</p>
     */
    public void search(String query) {
        search.setText(query == null ? "" : query);
        refilter();
    }

    private void refilter() {
        Desktop desktop = Desktop.ifPresent(document());
        List<ApplicationKind> matches = new ArrayList<>();
        if (desktop != null) {
            String query = search.getText().trim().toLowerCase(Locale.ROOT);
            for (ApplicationKind kind : desktop.applications().listed()) {
                if (rank(kind, query) < NO_MATCH) matches.add(kind);
            }
            matches.sort(Comparator.comparingInt((ApplicationKind kind) -> rank(kind, query))
                    .thenComparing(ApplicationKind::displayName, String.CASE_INSENSITIVE_ORDER));
        }
        shown.setAll(matches);
        // A virtualised list has no content height of its own, so it is given the rows it shows
        float rows = Math.min(matches.size(), VISIBLE_ROWS);
        list.layout(l -> l.height(rows * ROW_HEIGHT));

        boolean nothing = matches.isEmpty();
        // TWO DIFFERENT EMPTIES. "Nothing installed" is a broken classpath and "no match" is a typo,
        // and a launcher that said the same thing for both would send somebody looking in the wrong
        // place for a missing jar.
        empty.setText(nothing
                ? (search.getText().isBlank() ? "No applications installed." : "No app matches that.")
                : "");
        search.setNotFound(nothing && !search.getText().isBlank());
    }

    /**
     * How well {@code kind} answers {@code query}: its name first, then its keywords, then its id, lowest best.
     *
     * <p>Substring rather than prefix, on the display name, the keywords and the id. Prefix matching
     * is what makes a launcher feel broken when somebody types the second word of a two-word name —
     * "profiler" has to find "Frame Profiler".</p>
     */
    private static int rank(ApplicationKind kind, String query) {
        if (query.isEmpty()) return 0;
        String name = kind.displayName().toLowerCase(Locale.ROOT);
        if (name.startsWith(query)) return 0;
        if (name.contains(" " + query)) return 1;
        if (name.contains(query)) return 2;
        for (String keyword : kind.keywordList()) {
            if (keyword.toLowerCase(Locale.ROOT).contains(query)) return 3;
        }
        return kind.id().toLowerCase(Locale.ROOT).contains(query) ? 4 : NO_MATCH;
    }

    private static final int NO_MATCH = 5;

    private void launchAt(@Nullable Integer index) {
        if (index == null || index < 0 || index >= shown.size()) return;
        launch(shown.get(index));
    }

    private void launch(ApplicationKind kind) {
        Desktop desktop = Desktop.ifPresent(document());
        if (desktop == null) return;
        // HIDE FIRST. Launching raises a window, and a popover still open over the thing it just
        // opened is the one frame everybody notices.
        hide();
        DesktopCommands.open(desktop, kind);
    }

    /** Name on the left of its icon, a note on the right when it is already running. */
    private final class AppRenderer implements ListRenderer<ApplicationKind> {

        @Override
        public UIElement createTemplate() {
            AppRow row = new AppRow();
            row.addClass(ROW_CLASS);
            // A SINGLE LEFT PRESS LAUNCHES, as Start does and the command palette's rows: the list's own activation is
            // Enter or a double-click. Read from the row at press time, as a template is a different row each bind.
            row.onMouseDown.connect(event -> {
                if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || row.kind == null) return;
                // The row's context menu is its child, so a press on one of ITS items bubbles here: only a press on the row.
                for (UIElement at = event.getTarget() instanceof UIElement t ? t : null; at != null && at != row; at = at.parentElement()) {
                    if (at instanceof Popover) return;
                }
                event.stopPropagation();
                launch(row.kind);
            });
            // OPEN AND PIN, the application's own menu, as Windows' Start offers on a right-click
            ContextMenu.attach(row, Commands.process(), pressed -> ContextMenu.of(MenuId.APPLICATION));
            row.append(new WindowIcon());
            UIText name = new UIText("");
            name.addClass(ROW_NAME_CLASS);
            row.append(name);
            UIText note = new UIText("");
            note.addClass(ROW_RUNNING_CLASS);
            row.append(note);
            return row;
        }

        @Override
        public void bind(ApplicationKind item, int index, UIElement template) {
            List<UIElement> parts = template.children();
            if (parts.size() < 3) return;
            if (template instanceof AppRow row) row.kind = item;
            // THE WINDOW'S OWN ICON WIDGET, so an application with no icon gets the same coloured
            // monogram tile in the launcher that its window and taskbar entry already draw. One
            // application, one mark, wherever it appears.
            ((WindowIcon) parts.get(0)).show(item.icon(), item.displayName());
            ((UIText) parts.get(1)).setText(item.displayName());

            Desktop desktop = Desktop.ifPresent(document());
            boolean running = desktop != null && !desktop.applications().running(item).isEmpty();
            ((UIText) parts.get(2)).setText(running ? "running" : "");
        }

        @Override
        public String copyTextFor(ApplicationKind item) {
            return item.displayName();
        }
    }

    /** A row, answering for the application it shows so its menu acts on that one. */
    private static final class AppRow extends UIElement implements DataProvider {

        @Nullable
        private ApplicationKind kind;

        @Override
        @Nullable
        public Object getData(DataKey<?> key) {
            return key == ApplicationKind.DATA_KEY ? kind : null;
        }
    }
}
