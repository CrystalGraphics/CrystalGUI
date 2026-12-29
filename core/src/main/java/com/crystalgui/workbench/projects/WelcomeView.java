package com.crystalgui.workbench.projects;

import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import org.jetbrains.annotations.Nullable;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.ScrollerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * The projects to choose from, and New Project: what an editor shows with none open.
 *
 * <pre>{@code
 * WelcomeView welcome = new WelcomeView(id -> openProject(id), () -> askForANewOne());
 * welcome.show(entries, id -> isOpen(id));      // most recent first, again whenever they change
 * }</pre>
 */
public final class WelcomeView extends UIElement implements DataProvider {

    public static final String CLASS = "welcome-view";
    public static final String ROW_CLASS = "welcome-row";
    public static final String NEW_CLASS = "welcome-new";
    public static final String OPEN_CLASS = "welcome-open";

    // One in the list's head and one on the empty screen
    private final List<Button> openFolders = new ArrayList<>(2);

    private final Consumer<FsMessages.ProjectEntry> open;
    private final UIElement column = new UIElement();
    private final UIElement empty = new UIElement();
    private final ScrollerView scroller = new ScrollerView();
    private final TextField search = new TextField();

    private List<FsMessages.ProjectEntry> entries = List.of();
    private Predicate<String> openAlready = id -> false;
    @Nullable
    private ProjectWindows projects;

    public WelcomeView(Consumer<FsMessages.ProjectEntry> open, Runnable create) {
        this.open = open;
        addClass(CLASS);

        column.addClass("welcome-column");
        UIElement head = new UIElement();
        head.addClass("welcome-head");
        UIText title = new UIText("Projects");
        title.addClass("welcome-title");
        head.append(title);
        UIElement buttons = new UIElement();
        buttons.addClass("welcome-buttons");
        buttons.append(openFolder());
        buttons.append(newProject(create));
        head.append(buttons);
        column.append(head);
        search.setPlaceholder("Search projects");
        search.setPlaceholderShownUnfocused(true);
        search.onTextChanged.connect(typed -> list());
        column.append(search);
        scroller.addClass("welcome-list");
        column.append(scroller);

        empty.addClass("welcome-empty");
        UIText none = new UIText("No projects yet");
        none.addClass("welcome-title");
        empty.append(none);
        UIElement either = new UIElement();
        either.addClass("welcome-buttons");
        either.append(openFolder());
        either.append(newProject(create));
        empty.append(either);
        UIText note = new UIText("Projects are saved with this world, in crystalgui/projects.");
        note.addClass("welcome-note");
        empty.append(note);
    }

    /** What a row's commands act through. */
    private Button openFolder() {
        Button button = new Button("Open Folder\u2026");
        button.addClass(OPEN_CLASS);
        button.setEnabled(false);
        button.onPressed.connect(() -> projects.openFolder());
        openFolders.add(button);
        return button;
    }

    void provide(ProjectWindows projects) {
        this.projects = projects;
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == ProjectWindows.KEY ? projects : null;
    }

    private static Button newProject(Runnable create) {
        Button button = new Button("New Project");
        button.addClass(NEW_CLASS);
        button.onPressed.connect(create::run);
        return button;
    }

    /** Lists {@code entries} in the order given, marking those {@code openAlready} accepts. */
    public void show(List<FsMessages.ProjectEntry> entries, Predicate<String> openAlready) {
        this.entries = List.copyOf(entries);
        this.openAlready = openAlready;
        for (Button button : openFolders) button.setEnabled(projects != null && projects.canOpenFolder());
        UIElement wanted = entries.isEmpty() ? empty : column;
        if (wanted.parentElement() != this) {
            (entries.isEmpty() ? column : empty).removeSelf();
            append(wanted);
        }
        list();
    }

    private void list() {
        scroller.removeAll();
        String typed = search.getText().trim().toLowerCase(Locale.ROOT);
        for (FsMessages.ProjectEntry entry : entries) {
            if (!entry.displayName().toLowerCase(Locale.ROOT).contains(typed)) continue;
            scroller.append(row(entry));
        }
    }

    private Button row(FsMessages.ProjectEntry entry) {
        ProjectRow row = new ProjectRow(projects.workspace(), entry, openAlready.test(entry.id()) ? "Open" : "");
        row.addClass(ROW_CLASS);
        row.onPressed.connect(() -> open.accept(entry));
        return row;
    }
}
