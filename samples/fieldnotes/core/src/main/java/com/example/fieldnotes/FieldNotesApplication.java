package com.example.fieldnotes;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * Field Notes' one window: says which of the jar's variants is running. Needs no server, so it is offered
 * on a title screen as well as in a world.
 *
 * <pre>{@code
 * desktop.applications().launch(FieldNotesApplication.KIND, (WorkspaceClient) null);   // no server needed
 * }</pre>
 */
public final class FieldNotesApplication {

    public static final ApplicationKind KIND = ApplicationKind.define("fieldnotes:notes").title("Field Notes")
            .window(w -> w.size(320, 120))
            .content(app -> page())
            .build();

    private FieldNotesApplication() {
    }

    private static UIElement page() {
        UIElement page = new UIElement();
        page.append(new UIText(FieldNotes.where()), new UIText("Note id: " + FieldNotes.noteId()));
        return page;
    }
}
