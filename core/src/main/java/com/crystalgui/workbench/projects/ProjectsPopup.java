package com.crystalgui.workbench.projects;

import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the title bar's project widget opens: <em>New Project…</em>, the projects in windows and the others, filtered
 * as you type. Enter opens the first one listed.
 *
 * <pre>{@code
 * ProjectsPopup.show(widget, projects);
 * }</pre>
 */
public final class ProjectsPopup extends Popover {

    public static final String CLASS = "projects-popup";

    private final ProjectWindows projects;
    private final TextField search = new TextField();
    private final ScrollerView rows = new ScrollerView();
    private List<FsMessages.ProjectEntry> entries = List.of();

    private ProjectsPopup(ProjectWindows projects) {
        this.projects = projects;
        addClass(CLASS);
        setMode(Mode.AUTO);
        Button create = new Button("+  New Project\u2026");
        create.addClass("projects-new");
        create.onPressed.connect(() -> {
            hide();
            projects.create();
        });
        append(create);
        search.setPlaceholder("Search projects");
        search.setPlaceholderShownUnfocused(true);
        search.onTextChanged.connect(typed -> list());
        search.onSubmit.connect(typed -> {
            List<FsMessages.ProjectEntry> found = matching();
            if (!found.isEmpty()) choose(found.get(0));
        });
        append(search);
        rows.addClass("projects-rows");
        append(rows);
        removeWhenHidden();
    }

    /** Under {@code anchor}. A second press on the anchor closes it. */
    public static ProjectsPopup show(UIElement anchor, ProjectWindows projects) {
        ProjectsPopup popup = new ProjectsPopup(projects);
        UIDocument window = anchor.document();
        if (window == null) return popup;
        projects.list(listed -> {
            popup.entries = listed;
            popup.list();
        });
        popup.showFor(anchor, anchor);
        window.focus().requestFocus(popup.search);
        return popup;
    }

    private List<FsMessages.ProjectEntry> matching() {
        String typed = search.getText().trim().toLowerCase(Locale.ROOT);
        List<FsMessages.ProjectEntry> open = new ArrayList<>();
        List<FsMessages.ProjectEntry> closed = new ArrayList<>();
        for (FsMessages.ProjectEntry entry : entries) {
            if (!entry.displayName().toLowerCase(Locale.ROOT).contains(typed)) continue;
            (projects.isOpen(entry.id()) ? open : closed).add(entry);
        }
        open.addAll(closed);
        return open;
    }

    private void list() {
        rows.removeAll();
        String heading = null;
        for (FsMessages.ProjectEntry entry : matching()) {
            String group = projects.isOpen(entry.id()) ? "Open Projects" : "Recent Projects";
            if (!group.equals(heading)) {
                heading = group;
                UIText title = new UIText(group);
                title.addClass("projects-heading");
                rows.append(title);
            }
            ProjectRow row = new ProjectRow(entry, mark(entry));
            row.onPressed.connect(() -> choose(entry));
            rows.append(row);
        }
    }

    private String mark(FsMessages.ProjectEntry entry) {
        @Nullable String here = projects.project();
        return entry.id().equals(here) ? "This window" : "";
    }

    private void choose(FsMessages.ProjectEntry entry) {
        hide();
        projects.open(entry.id(), entry.displayName());
    }
}
