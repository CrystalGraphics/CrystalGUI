package com.crystalgui.workbench.projects;

import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.ScrollerView;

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
public final class WelcomeView extends UIElement {

    public static final String CLASS = "welcome-view";
    public static final String ROW_CLASS = "welcome-row";
    public static final String NEW_CLASS = "welcome-new";

    private final Consumer<String> open;
    private final UIElement column = new UIElement();
    private final UIElement empty = new UIElement();
    private final ScrollerView scroller = new ScrollerView();
    private final TextField search = new TextField();

    private List<FsMessages.ProjectEntry> entries = List.of();
    private Predicate<String> openAlready = id -> false;

    public WelcomeView(Consumer<String> open, Runnable create) {
        this.open = open;
        addClass(CLASS);

        column.addClass("welcome-column");
        UIElement head = new UIElement();
        head.addClass("welcome-head");
        UIText title = new UIText("Projects");
        title.addClass("welcome-title");
        head.append(title);
        head.append(newProject(create));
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
        empty.append(newProject(create));
        UIText note = new UIText("Projects are saved with this world, in crystalgui/projects.");
        note.addClass("welcome-note");
        empty.append(note);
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
        Button row = new Button("");
        row.addClass(ROW_CLASS);
        row.append(new ProjectIcon(entry.displayName(), entry.color()));
        UIElement who = new UIElement();
        who.addClass("welcome-who");
        UIText name = new UIText(entry.displayName());
        name.addClass("welcome-name");
        UIText where = new UIText("crystalgui/projects/" + entry.id());
        where.addClass("welcome-where");
        who.append(name);
        who.append(where);
        row.append(who);
        if (openAlready.test(entry.id())) {
            UIText mark = new UIText("Open");
            mark.addClass("welcome-open");
            row.append(mark);
        }
        row.onPressed.connect(() -> open.accept(entry.id()));
        return row;
    }
}
