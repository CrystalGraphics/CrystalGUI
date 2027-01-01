package com.crystalgui.workbench.projects;

import com.crystalgui.core.data.DataKey;
import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.BrowseTile;
import com.crystalgui.widget.composite.NameMatch;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.composite.TileCursor;
import com.crystalgui.widget.composite.ViewChoice;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The projects to choose from, as a grid or a list, with a search over them and New Project: what an editor shows with
 * none open.
 *
 * <pre>{@code
 * WelcomeView welcome = new WelcomeView(id -> openProject(id), () -> askForANewOne());
 * welcome.show(entries, id -> isOpen(id));      // most recent first, again whenever they change
 * welcome.focusSearch();                        // so that typing searches
 * }</pre>
 *
 * <p>The search box keeps the keyboard: the arrows move a highlight over the projects, and Enter opens it.</p>
 */
public final class WelcomeView extends UIElement implements DataProvider {

    public static final String CLASS = "welcome-view";
    public static final String ROW_CLASS = "welcome-row";
    public static final String NEW_CLASS = "welcome-new";
    public static final String OPEN_CLASS = "welcome-open";

    /** The dialogs' pair of answers, which the foot's two buttons are drawn as. */
    private static final String ANSWERS_CLASS = "confirmation-actions";
    private static final String PRIMARY_STATE = "primary";

    private enum View {
        GRID("Grid", BrowseTile.Shape.TILE, "welcome-grid"),
        LIST("List", BrowseTile.Shape.ROW, "welcome-rows");

        private final String label;
        private final BrowseTile.Shape shape;
        private final String itemsClass;

        View(String label, BrowseTile.Shape shape, String itemsClass) {
            this.label = label;
            this.shape = shape;
            this.itemsClass = itemsClass;
        }
    }

    // One in the list's foot and one on the empty screen
    private final List<Button> openFolders = new ArrayList<>(2);

    private final Consumer<FsMessages.ProjectEntry> open;
    private final UIElement column = new UIElement();
    private final UIElement empty = new UIElement();
    private final ScrollerView scroller = new ScrollerView();
    private final SearchField search = new SearchField();
    private final UIElement head = new UIElement();
    private final Dropdown viewChoice = ViewChoice.create(List.of(View.GRID.label, View.LIST.label));
    private final UIElement items = new UIElement();
    private final UIText nothing = new UIText("");
    private final TileCursor<ProjectRow> cursor = new TileCursor<>();
    /** Kept while the projects are the same, so typing doesn't fetch every icon again. */
    private final Map<String, ProjectRow> rows = new LinkedHashMap<>();
    /** A number for each project's picture, the same in either view. */
    private final Map<String, Integer> pictureNames = new HashMap<>();
    private final List<ProjectRow> shown = new ArrayList<>();

    private List<FsMessages.ProjectEntry> entries = List.of();
    private Predicate<String> openAlready = id -> false;
    private View view = View.GRID;
    private boolean viewRead;
    @Nullable
    private ProjectWindows projects;

    public WelcomeView(Consumer<FsMessages.ProjectEntry> open, Runnable create) {
        this.open = open;
        addClass(CLASS);

        column.addClass("welcome-column");
        search.addClass("search-pill");
        search.setPlaceholder("Search projects");
        search.field().setPlaceholderShownUnfocused(true);
        search.onQueryChanged.connect(this::list);
        search.field().onSubmit.connect(typed -> openCurrent());
        cursor.drive(search.field(), key -> cursor.move(key, shown, !searching()));
        column.append(search);
        // Its glass reads past the window's (apps/projects.css), which only the window's side of the page can draw
        onConnected(() -> {
            ClientRoot client = ClientRoot.of(this);
            if (client != null) client.drawBehind(search);
        });

        head.addClass("welcome-head");
        UIText title = new UIText("Projects");
        title.addClass("welcome-title");
        head.append(title);
        viewChoice.select(view.ordinal());
        viewChoice.attachSelectionListener(this::choose);
        head.append(viewChoice);
        column.append(head);

        items.addClass(view.itemsClass);
        scroller.addClass("welcome-list");
        scroller.addClass(ViewChoice.SWAP_CLASS);
        scroller.append(items);
        nothing.addClass("welcome-nothing");
        scroller.append(nothing);
        column.append(scroller);

        UIElement foot = answers(create);
        foot.addClass("welcome-foot");
        column.append(foot);

        empty.addClass("welcome-empty");
        UIText none = new UIText("No projects yet");
        none.addClass("welcome-none");
        empty.append(none);
        empty.append(answers(create));
        UIText note = new UIText("Projects are saved with this world, in crystalgui/projects.");
        note.addClass("welcome-note");
        empty.append(note);
    }

    /** Open Folder and New Project. */
    private UIElement answers(Runnable create) {
        UIElement answers = new UIElement();
        answers.addClass(ANSWERS_CLASS);
        Button folder = new Button("Open Folder\u2026");
        folder.addClass(OPEN_CLASS);
        folder.setEnabled(false);
        folder.onPressed.connect(() -> projects.openFolder());
        openFolders.add(folder);
        answers.append(folder);
        Button made = new Button("New Project");
        made.addClass(NEW_CLASS);
        made.setState(PRIMARY_STATE, true);
        made.onPressed.connect(create::run);
        answers.append(made);
        return answers;
    }

    /** What a row's commands act through. */
    void provide(ProjectWindows projects) {
        this.projects = projects;
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == ProjectWindows.KEY ? projects : null;
    }

    /** Lists {@code entries} in the order given, marking those {@code openAlready} accepts. */
    public void show(List<FsMessages.ProjectEntry> entries, Predicate<String> openAlready) {
        this.entries = List.copyOf(entries);
        this.openAlready = openAlready;
        rows.clear();
        // Not in provide: which record is the player's is known only once the workspace has greeted
        if (projects != null && !viewRead) {
            viewRead = true;
            view = View.LIST.name().equals(projects.recent().view()) ? View.LIST : View.GRID;
            viewChoice.select(view.ordinal());
        }
        for (Button button : openFolders) button.setEnabled(projects != null && projects.canOpenFolder());
        UIElement wanted = entries.isEmpty() ? empty : column;
        if (wanted.parentElement() != this) {
            (entries.isEmpty() ? column : empty).removeSelf();
            append(wanted);
        }
        list();
    }

    /** Gives the search box the keyboard, once it is laid out. */
    public void focusSearch() {
        UIDocument document = document();
        if (document == null) return;
        document.scheduler().afterLayout(this, (delta, self) -> {
            if (search.box() == null) return;
            self.disconnect();
            document().focus().requestPointerFocus(search.field());
        });
    }

    private void choose(int chosen) {
        view = View.values()[chosen];
        if (projects != null) projects.recent().view(view.name());
        ViewChoice.swap(scroller, this::list);
    }

    private boolean searching() {
        return !search.getText().trim().isEmpty();
    }

    private void list() {
        String typed = search.getText().trim();
        boolean searching = !typed.isEmpty();
        // A search's best match leads, as a row whatever the view
        View as = searching ? View.LIST : view;
        cursor.set(null);
        items.removeAll();
        shown.clear();
        for (View each : View.values()) items.removeClass(each.itemsClass);
        items.removeClass("welcome-found");
        items.addClass(searching ? "welcome-found" : as.itemsClass);
        head.setDisplayed(!searching);

        List<FsMessages.ProjectEntry> found = new ArrayList<>(entries);
        if (searching) {
            found.removeIf(entry -> NameMatch.rank(entry.displayName(), typed) == NameMatch.NONE);
            found.sort(Comparator.comparingInt(entry -> NameMatch.rank(entry.displayName(), typed)));
        }
        for (FsMessages.ProjectEntry entry : found) {
            ProjectRow row = rows.computeIfAbsent(as + " " + entry.id(), key -> row(entry, as.shape));
            shown.add(row);
            items.append(row);
        }
        nothing.setText(found.isEmpty() && searching ? "No project matches \u201C" + typed + "\u201D." : "");
        nothing.setDisplayed(found.isEmpty());
        search.setNotFound(searching && found.isEmpty());
        if (searching && !shown.isEmpty()) cursor.set(shown.get(0));
    }

    private ProjectRow row(FsMessages.ProjectEntry entry, BrowseTile.Shape shape) {
        ProjectRow row = new ProjectRow(projects.workspace(), entry, shape, openAlready.test(entry.id()));
        row.addClass(ROW_CLASS);
        row.setPictureName("project-" + pictureNames.computeIfAbsent(entry.id(), id -> pictureNames.size()));
        row.onPressed.connect(() -> open.accept(entry));
        return row;
    }

    private void openCurrent() {
        ProjectRow current = cursor.current();
        if (current != null) open.accept(current.entry());
    }
}
