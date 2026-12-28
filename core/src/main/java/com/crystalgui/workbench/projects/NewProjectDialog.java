package com.crystalgui.workbench.projects;

import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Dialog;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * Asks for a project's name and what it starts with, then has the server make it.
 *
 * <pre>{@code
 * NewProjectDialog.open(view, workspace, existingIds, id -> openProject(id));
 * }</pre>
 *
 * <p>{@code from} must be in a document; with none, nothing opens.</p>
 */
public final class NewProjectDialog {

    public static final String CLASS = "new-project";

    private final Dialog dialog = new Dialog("New Project");
    private final TextField name = new TextField();
    private final UIText note = new UIText("");
    private final Checkbox java = new Checkbox("Java");
    private final Checkbox js = new Checkbox("JavaScript");
    private final Button create = new Button("Create");
    private final WorkspaceClient workspace;
    private final Collection<String> taken;
    private final Consumer<String> made;

    public static NewProjectDialog open(UIElement from, WorkspaceClient workspace, Collection<String> taken,
                                        Consumer<String> made) {
        NewProjectDialog asked = new NewProjectDialog(workspace, taken, made);
        UIDocument window = from.document();
        if (window == null) return asked;
        window.addOverlay(asked.dialog, null);
        asked.dialog.removeWhenClosed();
        asked.dialog.showModal();
        window.focus().requestFocus(asked.name);
        asked.name.selectAll();
        return asked;
    }

    private NewProjectDialog(WorkspaceClient workspace, Collection<String> taken, Consumer<String> made) {
        this.workspace = workspace;
        this.taken = taken;
        this.made = made;
        dialog.addClass(CLASS);

        UIElement content = dialog.getContent();
        content.append(line("Name", name));
        note.addClass("new-project-note");
        content.append(note);
        java.setChecked(true);
        content.append(line("Start with", java, js));

        UIElement actions = new UIElement();
        actions.addClass("new-project-actions");
        Button cancel = new Button("Cancel");
        cancel.onPressed.connect(dialog::close);
        create.addClass("new-project-create");
        create.onPressed.connect(this::create);
        actions.append(cancel);
        actions.append(create);
        content.append(actions);

        name.onTextChanged.connect(typed -> check());
        name.onSubmit.connect(typed -> create());
        name.setText(untitled());
        check();
    }

    private static UIElement line(String label, UIElement... fields) {
        UIElement line = new UIElement();
        line.addClass("new-project-line");
        UIText caption = new UIText(label);
        caption.addClass("new-project-label");
        line.append(caption);
        for (UIElement field : fields) line.append(field);
        return line;
    }

    private String untitled() {
        String free = "untitled";
        for (int i = 1; taken.contains(free); i++) free = "untitled" + i;
        return free;
    }

    /** Says where it will go, or why it cannot, and answers whether it can. */
    private boolean check() {
        String id = ProjectFolders.idFor(name.getText());
        String wrong = id.isEmpty() ? "Use at least one letter or number."
                : taken.contains(id) ? "A project called \u201c" + id + "\u201d already exists." : null;
        say(wrong == null ? "Will be created in crystalgui/projects/" + id : wrong, wrong != null);
        create.setEnabled(wrong == null);
        return wrong == null;
    }

    private void say(String text, boolean wrong) {
        note.setText(text);
        note.setState("error", wrong);
        name.setState("error", wrong);
    }

    private void create() {
        if (!check()) return;
        create.setEnabled(false);
        workspace.createProject(name.getText().trim(), java.isChecked(), js.isChecked())
                .then(entry -> {
                    dialog.close();
                    made.accept(entry.id());
                })
                .onError(failure -> {
                    say("The server could not create it: " + failure.detail(), true);
                    create.setEnabled(true);
                });
    }
}
